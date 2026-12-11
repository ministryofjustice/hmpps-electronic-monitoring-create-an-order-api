package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client
import io.flipt.client.FliptClient
import jakarta.annotation.PreDestroy
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlagProperties
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.FeatureFlagException
import java.time.Duration
import java.time.Instant

@Component
@EnableConfigurationProperties(FeatureFlagProperties::class)
class FeatureFlagClient(private val properties: FeatureFlagProperties) {
  @Volatile
  private var client: FliptClient? = null

  @Volatile
  private var lastFailedAttempt: Instant? = null

  fun isEnabled(flagKey: String): Boolean = try {
    getClient().evaluateBoolean(flagKey, ENTITY_ID, emptyMap()).isEnabled
  } catch (e: FeatureFlagException) {
    throw e
  } catch (e: RuntimeException) {
    throw FeatureFlagException("Failed to evaluate feature flag '$flagKey'", e)
  }

  @PreDestroy
  fun close() {
    client?.close()
    client = null
  }

  fun createClient(): FliptClient = FliptClient.builder()
    .url(properties.url)
    .namespace(properties.namespace)
    .updateInterval(properties.updateInterval)
    .requestTimeout(properties.requestTimeout)
    .build()

  private fun getClient(): FliptClient {
    client?.let { return it }
    if (properties.url.isBlank()) throw FeatureFlagException("Feature flag url is not configured")
    return synchronized(this) {
      client ?: run {
        if (lastFailedAttempt?.plus(RETRY_BACKOFF)?.isAfter(Instant.now()) == true) {
          throw FeatureFlagException("Feature flag client unavailable, retrying later")
        }
        try {
          createClient().also { client = it }
        } catch (e: RuntimeException) {
          lastFailedAttempt = Instant.now()
          throw e
        }
      }
    }
  }

  companion object {
    private val RETRY_BACKOFF: Duration = Duration.ofSeconds(60)
    private const val ENTITY_ID = "hmpps-electronic-monitoring-create-an-order-api"
  }
}
