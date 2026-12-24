package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FeatureFlagClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.FeatureFlagException

@Service
class FeatureFlagService(private val featureFlagClient: FeatureFlagClient) {
  private val log = LoggerFactory.getLogger(javaClass)

  fun isGetApiEnabled(): Boolean = isEnabled(GET_API_ENABLED, false)
  fun cvlIntegrationEnabled(): Boolean = isEnabled(CVL_INTEGRATION_ENABLED, false)

  fun isEnabled(flagKey: String, default: Boolean): Boolean = try {
    featureFlagClient.isEnabled(flagKey)
  } catch (e: FeatureFlagException) {
    log.warn("Unable to evaluate feature flag '{}', defaulting to {}: {}", flagKey, default, e.message)
    default
  }

  companion object {
    const val GET_API_ENABLED = "get-api-enabled"
    const val CVL_INTEGRATION_ENABLED = "cvl-integration-enabled"
  }
}
