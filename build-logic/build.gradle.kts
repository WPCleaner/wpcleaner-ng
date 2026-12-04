import com.diffplug.spotless.LineEnding
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
  embeddedKotlin("jvm") apply false
  id("com.diffplug.spotless") version "8.10.4"
}

allprojects {
  version = "0.0.1-SNAPSHOT"
  group = "org.wpcleaner.buildlogic"
  repositories {
    mavenLocal()
    mavenCentral()
    gradlePluginPortal()
  }

  tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_21)
  }
}

fun aggregateSubModuleTask(taskName: String) {
  if (taskName in tasks.names) {
    tasks.named(taskName) { dependsOn(subprojects.map { "${it.name}:$taskName" }) }
  } else {
    tasks.register(taskName) {
      description = "Aggregated task for $taskName"
      dependsOn(subprojects.map { "${it.name}:$taskName" })
    }
  }
}

spotless {
  lineEndings = LineEnding.UNIX
  kotlin {
    toggleOffOn()
    ktfmt("0.65").googleStyle()
    target("**/src/**/*.kt")
    targetExclude("**/build/**")
  }
  kotlinGradle {
    toggleOffOn()
    ktfmt("0.65").googleStyle()
    target("**/*.gradle.kts")
    targetExclude("**/build/**")
  }
}

tasks.named("spotlessCheck") { dependsOn(tasks.named("spotlessApply")) }

aggregateSubModuleTask("build")

aggregateSubModuleTask("check")

aggregateSubModuleTask("clean")

aggregateSubModuleTask("publish")

aggregateSubModuleTask("publishToMavenLocal")
