package org.wpcleaner.buildlogic.plugin.quality

import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.SourceSet

interface QualityExtension : NamedDomainObjectContainer<QualityConfiguration> {

  companion object {

    private const val NAME = "quality"

    fun create(project: Project): QualityExtension {
      val extension: QualityExtension? = project.extensions.findByType(QualityExtension::class.java)
      return extension ?: init(project)
    }

    private fun init(project: Project): QualityExtension {
      val qualityExtension =
        project.extensions.create(
          QualityExtension::class.java,
          NAME,
          QualityExtensionImpl::class.java,
        )
      project.extensions.findByType(JavaPluginExtension::class.java)?.sourceSets?.configureEach {
        project.logger.info("Add quality configuration for {}:{}", project.name, name)
        qualityExtension.register(name)
      }

      return qualityExtension
    }
  }

  fun getDisabledSourceSet(project: Project): Iterable<SourceSet>

  fun isEnabled(project: Project, sourceSetName: String): Provider<Boolean>
}
