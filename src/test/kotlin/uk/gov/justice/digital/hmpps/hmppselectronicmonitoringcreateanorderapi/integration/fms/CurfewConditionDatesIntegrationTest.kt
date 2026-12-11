package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.fms

import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.io.ClassPathResource
import org.springframework.http.MediaType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FmsClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoAuthMockServerExtension.Companion.sercoAuthApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoMockApiExtension.Companion.sercoApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.UpdateCurfewConditionsDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDates
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.fromOrder
import java.util.UUID

class CurfewConditionDatesIntegrationTest : IntegrationTestBase() {
  @Autowired
  lateinit var fmsClient: FmsClient

  @Autowired
  lateinit var entityManager: EntityManager

  @Autowired
  lateinit var featureFlags: FeatureFlags

  @Test
  fun `imported curfew condition dates persist and user edits still recalculate the order end`() {
    val response = ClassPathResource("json/up3/retrieveDWandMO_curfew_condition_dates.json")
      .inputStream.bufferedReader().use { it.readText() }
    sercoAuthApi.stubGrantToken()
    sercoApi.stubFor(
      get(urlEqualTo("/x_seem_cemo/monitoring_order/retrieveDWandMO?u_case_id=CURFEW_DATES_CASE"))
        .willReturn(okJson(response)),
    )
    val retrieved = fmsClient.getLatestOrderDetails("CURFEW_DATES_CASE")
    val orderId = UUID.randomUUID()
    val version = retrieved.toOrderVersion(
      orderId = orderId,
      username = testUser,
      status = OrderStatus.IN_PROGRESS,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV7,
    )
    val order = Order(id = orderId, versions = mutableListOf(version))
    order.recalculateMonitoringStartEndDate()
    repo.saveAndFlush(order)
    entityManager.clear()

    try {
      val restored = repo.findById(orderId).orElseThrow()
      val curfew = requireNotNull(restored.curfewConditions)
      assertThat(curfew.versionId).isEqualTo(version.id)
      assertThat(curfew.startDate?.toInstant().toString()).isEqualTo("2026-11-30T00:00:00Z")
      assertThat(curfew.endDate?.toInstant().toString()).isEqualTo("2027-05-30T22:59:00Z")
      assertThat(curfew.curfewAdditionalDetails).isEqualTo("Test curfew details")
      assertThat(restored.getMonitoringEndDate()?.toInstant().toString()).isEqualTo("2027-05-30T22:59:00Z")
      assertThat(restored.curfewTimeTable.single().versionId).isEqualTo(version.id)
      assertThat(restored.curfewTimeTable.single().startTime).isEqualTo("19:00:00")
      assertThat(restored.curfewTimeTable.single().endTime).isEqualTo("07:00:00")
      val outbound = MonitoringOrder.fromOrder(restored, retrieved.caseId, featureFlags, FmsOrderSource.CEMO)
      assertThat(outbound.curfewEnd).isEqualTo("2027-05-30 23:59:00")
      assertThat(outbound.orderEnd).isEqualTo("2027-05-30 23:59:00")

      webTestClient.put()
        .uri("/api/orders/$orderId/monitoring-conditions-curfew-conditions")
        .headers(setAuthorisation())
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(
          UpdateCurfewConditionsDto(
            startDate = curfew.startDate,
            endDate = FmsDates.parseDateTime("2027-06-01 23:59:00"),
            curfewAddress = "PRIMARY",
          ),
        )
        .exchange()
        .expectStatus().isOk

      entityManager.clear()
      val edited = repo.findById(orderId).orElseThrow()
      assertThat(edited.getCurrentVersion().id).isEqualTo(version.id)
      assertThat(edited.getMonitoringEndDate()?.toInstant().toString()).isEqualTo("2027-06-01T22:59:00Z")
      assertThat(edited.curfewConditions?.versionId).isEqualTo(version.id)
      assertThat(edited.lastUpdatedBy).isEqualTo("John Smith")
      assertThat(edited.lastUpdatedDateTime).isNotNull()
      val editedOutbound = MonitoringOrder.fromOrder(edited, retrieved.caseId, featureFlags, FmsOrderSource.CEMO)
      assertThat(editedOutbound.orderEnd).isEqualTo("2027-06-01 23:59:00")
      assertThat(editedOutbound.serviceEndDate).isEqualTo("2027-06-01")
    } finally {
      repo.deleteById(orderId)
    }
  }
}
