package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.fms

import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.io.ClassPathResource
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.ObjectMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FmsClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoAuthMockServerExtension.Companion.sercoAuthApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoMockApiExtension.Companion.sercoApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import java.time.DayOfWeek
import java.util.UUID

class CurfewRepeatUntilIntegrationTest : IntegrationTestBase() {
  @Autowired
  lateinit var fmsClient: FmsClient

  @Autowired
  lateinit var entityManager: EntityManager

  @Autowired
  lateinit var objectMapper: ObjectMapper

  @Test
  @Transactional
  fun `only active grouped curfews are persisted in the retrieved order version`() {
    val response = ClassPathResource("json/up3/retrieveDWandMO_curfew_repeat_until.json")
      .inputStream.bufferedReader().use { it.readText() }
    sercoAuthApi.stubGrantToken()
    sercoApi.stubFor(
      get(urlEqualTo("/x_seem_cemo/monitoring_order/retrieveDWandMO?u_case_id=CURFEW_CASE"))
        .willReturn(okJson(response)),
    )

    val retrieved = fmsClient.getLatestOrderDetails("CURFEW_CASE")
    val orderId = UUID.randomUUID()
    val version = retrieved.toOrderVersion(
      orderId = orderId,
      username = testUser,
      status = OrderStatus.IN_PROGRESS,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV7,
    )
    repo.saveAndFlush(Order(id = orderId, versions = mutableListOf(version)))
    entityManager.clear()

    val restored = repo.findById(orderId).orElseThrow().getCurrentVersion()
    val rows = restored.curfewTimeTable
    assertThat(restored.id).isEqualTo(version.id)
    assertThat(restored.username).isEqualTo(testUser)
    assertThat(restored.status).isEqualTo(OrderStatus.IN_PROGRESS)
    assertThat(rows).hasSize(4)
    assertThat(rows.map { it.versionId }).containsOnly(restored.id)
    assertThat(rows.map { it.id }).doesNotHaveDuplicates()
    val primaryRows = rows.filter { it.curfewAddress == "PRIMARY_ADDRESS" }
    assertThat(primaryRows.map { it.dayOfWeek }).containsExactlyInAnyOrder(
      DayOfWeek.MONDAY,
      DayOfWeek.TUESDAY,
      DayOfWeek.WEDNESDAY,
    )
    assertThat(primaryRows.map { it.startTime }).containsExactlyInAnyOrder("19:00:00", "19:00:00", "20:00:00")
    assertThat(rows.map { it.curfewAddress }).doesNotContain("SECONDARY_ADDRESS")
    assertThat(rows.single { it.curfewAddress == "TERTIARY_ADDRESS" }.dayOfWeek).isEqualTo(DayOfWeek.THURSDAY)
    assertThat(objectMapper.writeValueAsString(retrieved.monitoringOrder))
      .contains("\"repeat_until\":\"2000-01-01\"", "\"repeat_until\":\"2100-01-31\"")
  }
}
