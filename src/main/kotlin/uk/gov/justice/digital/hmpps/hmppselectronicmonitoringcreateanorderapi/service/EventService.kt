package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import com.microsoft.applicationinsights.TelemetryClient
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class EventService(private val telemetryClient: TelemetryClient) {

  private val log = LoggerFactory.getLogger(javaClass)

  fun recordEvent(eventTitle: String, eventProperties: Map<String, String>? = mapOf(), eventTimeMs: Long = 0) {
    telemetryClient.trackEvent(
      eventTitle,
      eventProperties,
      mapOf("eventTimeMs" to eventTimeMs.toDouble()),
    )
  }

  fun recordDiagnosticEvent(eventTitle: String, eventProperties: Map<String, String>, eventTimeMs: Long = 0) {
    try {
      recordEvent(eventTitle, eventProperties, eventTimeMs)
    } catch (_: RuntimeException) {
      log.warn("Could not publish diagnostic event {}", eventTitle)
    }
  }
}
