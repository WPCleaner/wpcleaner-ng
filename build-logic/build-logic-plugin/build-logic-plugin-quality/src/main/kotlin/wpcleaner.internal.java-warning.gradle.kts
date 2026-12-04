import org.wpcleaner.buildlogic.plugin.quality.JavaWarningArgumentProvider
import org.wpcleaner.buildlogic.plugin.quality.QualityExtension

val qualityExtension: QualityExtension = QualityExtension.create(project)

val javaWarningArguments: List<String> = buildList {
  add(
    "-Xlint:all,-processing,-requires-transitive-automatic,-requires-automatic,-missing-explicit-ctor",
  )
  add("-Werror")
  if (JavaVersion.current().isCompatibleWith(JavaVersion.toVersion("25"))) {
    add("-Xlint:-classfile")
  }
}

the<SourceSetContainer>().configureEach {
  val qualityEnabled = qualityExtension.isEnabled(project, name)
  tasks.named<JavaCompile>(compileJavaTaskName) {
    options.compilerArgumentProviders.add(
      JavaWarningArgumentProvider(qualityEnabled, javaWarningArguments),
    )
  }
}
