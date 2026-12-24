package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.resource

import org.assertj.core.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.web.reactive.function.BodyInserters
import tools.jackson.databind.ObjectMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.UpdateOrderIntegrationTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.UriTestCase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.UpdateDetailsOfInstallationDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.resource.validator.ValidationError
import java.util.UUID

class DetailsOfInstallationControllerTest : UpdateOrderIntegrationTestBase() {

  @Autowired
  lateinit var objectMapper: ObjectMapper

  fun createValidBody(): String = mockValidRequestBody()
  override val testUris: List<UriTestCase> = listOf(
    UriTestCase(uri = "/api/orders/:orderId/details-of-installation", createValidBody = { createValidBody() }),
  )

  @BeforeEach
  fun setup() {
    repo.deleteAll()
  }

  @Test
  fun `should update details of installation`() {
    val order = createOrder()

    webTestClient.put()
      .uri("/api/orders/${order.id}/details-of-installation")
      .contentType(MediaType.APPLICATION_JSON)
      .body(
        BodyInserters.fromValue(
          mockValidRequestBody(
            riskCategory = arrayOf("THREATS_OF_VIOLENCE", "SEXUAL_OFFENCES"),
            riskDetails = "some details",
            genderRiskDetails = "some gender",
          ),
        ),
      )
      .headers(setAuthorisation())
      .exchange().expectStatus().isOk

    val updatedOrder = getOrder(order.id)

    Assertions.assertThat(updatedOrder.detailsOfInstallation).isNotNull
    Assertions.assertThat(updatedOrder.detailsOfInstallation?.riskCategory)
      .isEqualTo(arrayOf("THREATS_OF_VIOLENCE", "SEXUAL_OFFENCES"))
    Assertions.assertThat(updatedOrder.detailsOfInstallation?.riskDetails).isEqualTo("some details")
    Assertions.assertThat(updatedOrder.detailsOfInstallation?.genderRiskDetails).isEqualTo("some gender")
  }

  @Test
  fun `should accept and preserve if risk details is 500 chars`() {
    val order = createOrder()
    val riskDetails = "a".repeat(500)

    callDetailsOfInstallationEndpoint(
      order.id,
      mockValidRequestBody(riskDetails = riskDetails),
    )
      .expectStatus()
      .isOk

    val updatedOrder = getOrder(order.id)
    Assertions.assertThat(updatedOrder.detailsOfInstallation?.riskDetails).isEqualTo(riskDetails)
  }

  @Test
  fun `should return error if risk details is more than 500 chars`() {
    val order = createOrder()
    val result = callDetailsOfInstallationEndpoint(
      order.id,
      mockValidRequestBody(riskDetails = "a".repeat(501)),
    )
      .expectStatus()
      .isBadRequest
      .expectBodyList(ValidationError::class.java)
      .returnResult()

    Assertions.assertThat(result.responseBody!!).contains(
      ValidationError("riskDetails", "Risk details is too long"),
    )
  }

  @ParameterizedTest(name = "should accept and persist {0}")
  @ValueSource(strings = ["NO_RISK_AT_ADDRESS", "RISK_AT_ADDRESS_UNKNOWN"])
  fun `should accept address-only risk categories`(riskCategory: String) {
    val order = createOrder()

    webTestClient.put()
      .uri("/api/orders/${order.id}/details-of-installation")
      .contentType(MediaType.APPLICATION_JSON)
      .body(BodyInserters.fromValue(mockValidRequestBody(riskCategory = arrayOf(riskCategory))))
      .headers(setAuthorisation())
      .exchange().expectStatus().isOk

    val updatedOrder = getOrder(order.id)

    Assertions.assertThat(updatedOrder.detailsOfInstallation?.riskCategory).isEqualTo(arrayOf(riskCategory))
  }

  @Test
  fun `should throw error if risk category is invalid`() {
    val order = createOrder()

    val result = webTestClient.put()
      .uri("/api/orders/${order.id}/details-of-installation")
      .contentType(MediaType.APPLICATION_JSON)
      .body(
        BodyInserters.fromValue(
          mockValidRequestBody(
            riskCategory = arrayOf("some invalid category"),
            riskDetails = "",
            genderRiskDetails = "",
          ),
        ),
      )
      .headers(setAuthorisation())
      .exchange().expectStatus().isBadRequest().expectBodyList(ValidationError::class.java).returnResult()

    Assertions.assertThat(result.responseBody!!).contains(
      ValidationError("riskCategory", "Risk categories must be a valid risk category"),
    )
  }

  @Test
  fun `should save and return YES answer for riskCheck`() {
    val order = createOrder()

    callDetailsOfInstallationEndpoint(
      order.id,
      mockValidRequestBody(riskCheck = YesNoUnknown.YES),
    )
      .expectStatus()
      .isOk

    val updatedOrder = getOrder(order.id)
    Assertions.assertThat(updatedOrder.detailsOfInstallation?.riskCheck).isEqualTo(YesNoUnknown.YES)
  }

  @Test
  fun `should save and return NO answer for riskCheck`() {
    val order = createOrder()

    callDetailsOfInstallationEndpoint(
      order.id,
      mockValidRequestBody(riskCheck = YesNoUnknown.NO),
    )
      .expectStatus()
      .isOk

    val updatedOrder = getOrder(order.id)
    Assertions.assertThat(updatedOrder.detailsOfInstallation?.riskCheck).isEqualTo(YesNoUnknown.NO)
  }

  @Test
  fun `should leave riskCheck null when it is not sent`() {
    val order = createOrder()

    callDetailsOfInstallationEndpoint(order.id, mockValidRequestBody())
      .expectStatus()
      .isOk()

    val updatedOrder = getOrder(order.id)
    Assertions.assertThat(updatedOrder.detailsOfInstallation?.riskCheck).isNull()
  }

  private fun callDetailsOfInstallationEndpoint(
    orderId: UUID,
    body: String,
    username: String? = null,
  ): WebTestClient.ResponseSpec {
    val headers = if (username != null) setAuthorisation(username) else setAuthorisation()
    return webTestClient.put()
      .uri("/api/orders/$orderId/details-of-installation")
      .contentType(MediaType.APPLICATION_JSON)
      .body(BodyInserters.fromValue(body))
      .headers(headers)
      .exchange()
  }

  private fun mockValidRequestBody(
    riskCategory: Array<String>? = arrayOf(),
    riskDetails: String? = null,
    genderRiskDetails: String? = null,
    riskCheck: YesNoUnknown? = null,
  ): String {
    val dto =
      UpdateDetailsOfInstallationDto(
        riskCategory = riskCategory,
        riskCheck = riskCheck,
        riskDetails = riskDetails,
        genderRiskDetails = genderRiskDetails,
      )

    return objectMapper.writeValueAsString(dto)
  }
}
