import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

plugins { id("wpcleaner.module.java-library") }

dependencies {
  api(enforcedPlatform(project(":wpcleaner-dependencies")))
  api(project(":wpcleaner-api"))
  implementation("org.springframework.boot:spring-boot-starter")
  testFixturesApi(testFixtures(project(":wpcleaner-api")))
  testImplementation(testFixtures(project(":wpcleaner-api")))
  testImplementation("org.springframework.boot:spring-boot-starter-test")
}

testing {
  suites {
    register<JvmTestSuite>("apiTest") {
      dependencies {
        implementation(project())
        implementation("org.springframework.boot:spring-boot-starter-test")
      }
      targets.configureEach {
        testTask.configure {
          description =
            "Runs tests that are actually calling MediaWiki API and Check Wiki on real servers"
        }
      }
    }
  }
}

val isbnRangesFile =
  layout.projectDirectory.file(
    "src/main/resources/org/wpcleaner/lib/check/algorithm/identifier/isbn/isbn-ranges.txt",
  )

tasks.register("updateIsbnRanges") {
  group = "wpcleaner"
  description = "Downloads the ISBN ranges from the International ISBN Agency into isbn-ranges.txt"
  val outputFile = isbnRangesFile.asFile
  outputs.file(outputFile)
  outputs.upToDateWhen { false }
  val relativeDir = rootDir

  doLast {
    val agencyUrl = "https://www.isbn-international.org"
    val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
    val userAgent = "WPCleanerNG (https://github.com/WPCleaner/wpcleaner-ng)"
    val form =
      mapOf("format" to "1", "language" to "en", "translatedTexts" to "Printed;Last Change")
        .map { (key, value) ->
          "${URLEncoder.encode(key, StandardCharsets.UTF_8)}=" +
            URLEncoder.encode(value, StandardCharsets.UTF_8)
        }
        .joinToString("&")
    val generation =
      client.send(
        HttpRequest.newBuilder(URI.create("$agencyUrl/bl_proxy/GetRangeInformations"))
          .header("User-Agent", userAgent)
          .header("Content-Type", "application/x-www-form-urlencoded")
          .POST(HttpRequest.BodyPublishers.ofString(form))
          .build(),
        HttpResponse.BodyHandlers.ofString(),
      )
    if (generation.statusCode() != 200) {
      throw GradleException("Range file generation failed: HTTP ${generation.statusCode()}")
    }
    @Suppress("UNCHECKED_CAST")
    val result =
      ((groovy.json.JsonSlurper().parseText(generation.body()) as Map<String, Any?>)["result"]
        as? Map<String, Any?>)
        ?: throw GradleException("Unexpected range file generation answer: ${generation.body()}")
    val value = result["value"]?.toString()?.takeIf { it.matches(Regex("[0-9]+")) }
    val filename = result["filename"]?.toString()?.takeIf { it.matches(Regex("[A-Za-z0-9._-]+")) }
    if (value == null || filename == null) {
      throw GradleException("Unexpected range file generation answer: ${generation.body()}")
    }
    val download =
      client.send(
        HttpRequest.newBuilder(URI.create("$agencyUrl/download_range/$value/$filename"))
          .header("User-Agent", userAgent)
          .GET()
          .build(),
        HttpResponse.BodyHandlers.ofInputStream(),
      )
    if (download.statusCode() != 200) {
      throw GradleException("Range file download failed: HTTP ${download.statusCode()}")
    }

    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
    factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
    factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
    factory.isXIncludeAware = false
    factory.isExpandEntityReferences = false
    val root = download.body().use { factory.newDocumentBuilder().parse(it).documentElement }

    fun Element.children(name: String): List<Element> =
      (0 until childNodes.length)
        .map { childNodes.item(it) }
        .filterIsInstance<Element>()
        .filter { it.tagName == name }

    fun Element.child(name: String): Element =
      children(name).singleOrNull() ?: throw GradleException("Expected one <$name> in <$tagName>")

    fun Element.text(name: String): String = child(name).textContent.trim()

    fun rangeLines(keyword: String, range: Element): List<String> =
      listOf("$keyword\t${range.text("Prefix")}\t${range.text("Agency")}") +
        range.child("Rules").children("Rule").map { rule ->
          val bounds = rule.text("Range").split("-")
          if (bounds.size != 2) {
            throw GradleException("Unexpected range ${rule.text("Range")}")
          }
          "rule\t${bounds[0]}\t${bounds[1]}\t${rule.text("Length")}"
        }

    val lines =
      listOf(
        "# ISBN ranges of the International ISBN Agency, message of ${root.text("MessageDate")}",
        "# Updated with ./gradlew :wpcleaner-lib-check:updateIsbnRanges",
      ) +
        root.child("EAN.UCCPrefixes").children("EAN.UCC").flatMap { rangeLines("prefix", it) } +
        root.child("RegistrationGroups").children("Group").flatMap { rangeLines("group", it) }
    outputFile.parentFile.mkdirs()
    outputFile.writeText(lines.joinToString("\n", postfix = "\n"), StandardCharsets.UTF_8)
    logger.lifecycle("Updated ${outputFile.relativeTo(relativeDir)}: ${lines.size} lines")
  }
}
