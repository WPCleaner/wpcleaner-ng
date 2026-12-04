package org.wpcleaner.buildlogic.plugin.quality

import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.process.CommandLineArgumentProvider

class JavaWarningArgumentProvider(
  @get:Input val enabled: Provider<Boolean>,
  @get:Input val arguments: List<String>,
) : CommandLineArgumentProvider {

  override fun asArguments(): Iterable<String> = if (enabled.get()) arguments else emptyList()
}
