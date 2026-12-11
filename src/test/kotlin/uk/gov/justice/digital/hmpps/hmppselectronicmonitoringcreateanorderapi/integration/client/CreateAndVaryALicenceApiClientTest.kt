package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.client

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.microsoft.applicationinsights.TelemetryClient
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import tools.jackson.module.kotlin.jacksonObjectMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.CreateAndVaryALicenceApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.CreateAndVaryALicenceApiExtension.Companion.createAndVaryALicenceApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.LicenceSummary
import java.time.LocalDateTime

@ActiveProfiles("test")
class CreateAndVaryALicenceApiClientTest : IntegrationTestBase() {

  @Autowired
  lateinit var createAndVaryALicenceApiClient: CreateAndVaryALicenceApiClient

  @MockitoBean
  lateinit var telemetryClient: TelemetryClient

  val licences = listOf(LicenceSummary("999999", "APPROVED", LocalDateTime.of(2020, 1, 1, 1, 1)))

  private val licenceConditions =
    this::class.java.getResource("/fixtures/cvl/licenceConditionsWithEM.json")!!.readText()

  private val clientLogger = LoggerFactory.getLogger(CreateAndVaryALicenceApiClient::class.java) as Logger
  private val logAppender = ListAppender<ILoggingEvent>()

  @BeforeEach
  fun attachLogAppender() {
    logAppender.start()
    clientLogger.addAppender(logAppender)
  }

  @AfterEach
  fun detachLogAppender() {
    clientLogger.detachAppender(logAppender)
    logAppender.stop()
    logAppender.list.clear()
  }

  private fun warnings() = logAppender.list.filter { it.level == Level.WARN }

  private fun verifyFailure(operation: String, category: String, status: Int? = null) {
    verify(telemetryClient).trackEvent(
      eq("External_Dependency_Call"),
      eq(
        buildMap {
          put("dependency", "cvl")
          put("operation", operation)
          put("outcome", "failure")
          put("failureCategory", category)
          status?.let { put("httpStatusCode", it.toString()) }
        },
      ),
      argThat { (get("eventTimeMs") ?: -1.0) >= 0.0 },
    )
  }

  @Nested
  @DisplayName("GET licence details")
  inner class GetLicenceDetails {
    @Test
    fun `it calls the get by crn endpoint`() {
      createAndVaryALicenceApi.stubGetLicenceByCrn(
        crn = "X123456",
        jacksonObjectMapper().writeValueAsString(licences),
      )

      createAndVaryALicenceApiClient.getLicenceByCrn("X123456")

      createAndVaryALicenceApi.verify(1, getRequestedFor(urlPathEqualTo("/public/licence-summaries/crn/X123456")))
    }

    @Test
    fun `it calls the get by crn endpoint and returns the latest approved licence`() {
      val licencesList = listOf(
        LicenceSummary("999997", "APPROVED", LocalDateTime.of(2025, 1, 1, 1, 1)),
        LicenceSummary("999998", "IN_PROGRESS", LocalDateTime.of(2027, 1, 1, 1, 1)),
        LicenceSummary("999999", "APPROVED", LocalDateTime.of(2026, 1, 1, 1, 1)),
      )

      createAndVaryALicenceApi.stubGetLicenceByCrn(
        crn = "X123456",
        jacksonObjectMapper().writeValueAsString(licencesList),
      )

      val result: LicenceSummary? = createAndVaryALicenceApiClient.getLicenceByCrn("X123456")

      createAndVaryALicenceApi.verify(1, getRequestedFor(urlPathEqualTo("/public/licence-summaries/crn/X123456")))
      assertThat(result?.id).isEqualTo("999999")
    }

    @Test
    fun `it calls the get by prisonNumber endpoint`() {
      createAndVaryALicenceApi.stubGetLicenceByPrisonNumber(
        prisonNumber = "X123456",
        jacksonObjectMapper().writeValueAsString(licences),
      )

      createAndVaryALicenceApiClient.getLicenceByPrisonNumber("X123456")

      createAndVaryALicenceApi.verify(
        1,
        getRequestedFor(urlPathEqualTo("/public/licence-summaries/prison-number/X123456")),
      )
    }

    @Test
    fun `it calls the get by prisonNumber endpoint and returns the latest approved licence`() {
      val licencesList = listOf(
        LicenceSummary("999997", "APPROVED", LocalDateTime.of(2025, 1, 1, 1, 1)),
        LicenceSummary("999998", "IN_PROGRESS", LocalDateTime.of(2027, 1, 1, 1, 1)),
        LicenceSummary("999999", "APPROVED", LocalDateTime.of(2026, 1, 1, 1, 1)),
      )

      createAndVaryALicenceApi.stubGetLicenceByPrisonNumber(
        prisonNumber = "X123456",
        jacksonObjectMapper().writeValueAsString(licencesList),
      )

      val result: LicenceSummary? = createAndVaryALicenceApiClient.getLicenceByPrisonNumber("X123456")

      createAndVaryALicenceApi.verify(
        1,
        getRequestedFor(urlPathEqualTo("/public/licence-summaries/prison-number/X123456")),
      )
      assertThat(result?.id).isEqualTo("999999")
    }

    @Test
    fun `it calls the get licence conditions endpoint`() {
      val licenceId = "1"
      createAndVaryALicenceApi.stubGetLicenceConditions(
        licenceId = licenceId,
        licenceConditions,
      )

      val result = createAndVaryALicenceApiClient.getLicenceConditions(licenceId)

      createAndVaryALicenceApi.verify(1, getRequestedFor(urlPathEqualTo("/public/v2/licences/id/$licenceId")))
      assertNotNull(result)
    }

    @Test
    fun `it calls the get licence conditions endpoint but no licence exists`() {
      val licenceId = "1"
      createAndVaryALicenceApi.stubGetLicenceConditions(
        licenceId = licenceId,
        "",
      )

      val result = createAndVaryALicenceApiClient.getLicenceConditions(licenceId)

      createAndVaryALicenceApi.verify(1, getRequestedFor(urlPathEqualTo("/public/v2/licences/id/$licenceId")))
      assertNull(result)
    }

    @ParameterizedTest
    @ValueSource(ints = [404, 500, 503])
    fun `it returns no licence conditions when the api responds with an error status`(status: Int) {
      createAndVaryALicenceApi.stubGetLicenceConditionsError("1", status)

      assertNull(createAndVaryALicenceApiClient.getLicenceConditions("1"))
    }

    @ParameterizedTest
    @ValueSource(ints = [404, 500, 503])
    fun `it returns no licence summary when the api responds with an error status`(status: Int) {
      createAndVaryALicenceApi.stubGetLicenceByPrisonNumberError("X123456", status)

      assertNull(createAndVaryALicenceApiClient.getLicenceByPrisonNumber("X123456"))
    }

    @Test
    fun `it ignores licences that are not approved`() {
      createAndVaryALicenceApi.stubGetLicenceByCrn(
        crn = "X123456",
        jacksonObjectMapper().writeValueAsString(
          listOf(LicenceSummary("1", "IN_PROGRESS", LocalDateTime.of(2026, 1, 1, 1, 1))),
        ),
      )

      assertNull(createAndVaryALicenceApiClient.getLicenceByCrn("X123456"))
    }

    @ParameterizedTest
    @ValueSource(ints = [401, 500])
    fun `it returns no licence summary by crn and logs a warning when the api responds with an error status`(
      status: Int,
    ) {
      createAndVaryALicenceApi.stubGetLicenceByCrnError("X123456", status)

      assertNull(createAndVaryALicenceApiClient.getLicenceByCrn("X123456"))
      assertThat(warnings()).hasSize(1)
    }

    @Test
    fun `it does not report a failure when the licence is not found`() {
      createAndVaryALicenceApi.stubGetLicenceConditionsError("1", 404)
      createAndVaryALicenceApi.stubGetLicenceByCrnError("X123456", 404)

      assertNull(createAndVaryALicenceApiClient.getLicenceConditions("1"))
      assertNull(createAndVaryALicenceApiClient.getLicenceByCrn("X123456"))
      assertThat(warnings()).isEmpty()
      verify(telemetryClient, never())
        .trackEvent(eq("External_Dependency_Call"), any<Map<String, String>>(), any<Map<String, Double>>())
    }

    @Test
    fun `it logs a warning without the identifier when licence conditions fail`() {
      createAndVaryALicenceApi.stubGetLicenceConditionsError("987654", 500)

      assertNull(createAndVaryALicenceApiClient.getLicenceConditions("987654"))
      assertThat(warnings().single().formattedMessage).doesNotContain("987654")
      assertThat(warnings().single().throwableProxy).isNull()
      verifyFailure("get_licence_conditions", "http_error", 500)
    }

    @Test
    fun `it returns no licence conditions and logs a warning when the response is malformed`() {
      createAndVaryALicenceApi.stubGetLicenceConditions("1", "{not valid json")

      assertNull(createAndVaryALicenceApiClient.getLicenceConditions("1"))
      assertThat(warnings()).hasSize(1)
    }

    @Test
    fun `it returns no licence summary and logs a warning when the response is malformed`() {
      createAndVaryALicenceApi.stubGetLicenceByCrn("X123456", "{not valid json")

      assertNull(createAndVaryALicenceApiClient.getLicenceByCrn("X123456"))
      assertThat(warnings()).hasSize(1)
      verifyFailure("get_licence_summary", "response_error")
    }

    @Test
    fun `it returns no licence conditions and logs a warning when the connection fails`() {
      createAndVaryALicenceApi.stubGetLicenceConditionsFault("1")

      assertNull(createAndVaryALicenceApiClient.getLicenceConditions("1"))
      assertThat(warnings()).hasSize(1)
    }

    @Test
    fun `it returns no licence summary and logs a warning when the connection fails`() {
      createAndVaryALicenceApi.stubGetLicenceByCrnFault("X123456")

      assertNull(createAndVaryALicenceApiClient.getLicenceByCrn("X123456"))
      assertThat(warnings()).hasSize(1)
      verifyFailure("get_licence_summary", "transport_error")
    }
  }
}
