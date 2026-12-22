package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "hmpps.feature-flags")
data class FeatureFlagProperties(
  val url: String = "",
  val namespace: String = "hmpps-electronic-monitoring-create-an-order",
  val updateInterval: Duration = Duration.ofSeconds(30),
  val requestTimeout: Duration = Duration.ofSeconds(5),
)
