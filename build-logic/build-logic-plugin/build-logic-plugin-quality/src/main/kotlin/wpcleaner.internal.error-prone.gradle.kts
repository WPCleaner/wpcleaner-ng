import org.wpcleaner.buildlogic.plugin.quality.QualityExtension
import net.ltgt.gradle.errorprone.errorprone

plugins {
    id("java")
    id("net.ltgt.errorprone")
}

val qualityExtension: QualityExtension = QualityExtension.create(project)

dependencies {
    errorprone("com.google.errorprone:error_prone_core:2.51.0")
    errorprone("com.uber.nullaway:nullaway:0.14.3")
    annotationProcessor("com.uber.nullaway:nullaway:0.14.3")
}

tasks.withType<JavaCompile>().configureEach {
    options.errorprone {
        options.errorprone {
            option("NullAway:AcknowledgeRestrictiveAnnotations", "true")
            // Predefined errorprone configuration to avoid failing in case of non-overloading
            option("NullAway:AnnotatedPackages", "")
        }
    }
}

sourceSets.configureEach {
    val qualityEnabled = qualityExtension.isEnabled(project, name)
    tasks.named<JavaCompile>(compileJavaTaskName) { options.errorprone.enabled.set(qualityEnabled) }
}
