package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.resource

import org.assertj.core.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.BodyInserters
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.UpdateOrderIntegrationTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.UriTestCase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.resource.validator.ValidationError

class ContactDetailsControllerTest : UpdateOrderIntegrationTestBase() {

  @BeforeEach
  fun setup() {
    repo.deleteAll()
  }

  override val testUris: List<UriTestCase> = listOf(
    UriTestCase(uri = "/api/orders/:orderId/contact-details", createValidBody = {
      """
            {     
              "phoneNumberAvailable": true,
              "contactNumber": "01234567890"
            }
          """
    }),
  )

  @Test
  fun `Contact details cannot be updated without phone number available flag been set`() {
    val order = createOrder()
    val result = webTestClient.put()
      .uri("/api/orders/${order.id}/contact-details")
      .contentType(MediaType.APPLICATION_JSON)
      .body(
        BodyInserters.fromValue(
          """
            {           
              "contactNumber": "01234567890"
            }
          """.trimIndent(),
        ),
      )
      .headers(setAuthorisation("AUTH_ADM"))
      .exchange()
      .expectStatus()
      .isBadRequest
      .expectBodyList(ValidationError::class.java)
      .returnResult()

    Assertions.assertThat(result.responseBody).isNotNull
    Assertions.assertThat(result.responseBody).hasSize(1)
    Assertions.assertThat(result.responseBody!!).contains(
      ValidationError("phoneNumberAvailable", "Select Yes if the device wearer has a contact telephone number"),
    )
  }

  @Test
  fun `Contact details can be updated with a null contact number`() {
    val order = createOrder()

    webTestClient.put()
      .uri("/api/orders/${order.id}/contact-details")
      .contentType(MediaType.APPLICATION_JSON)
      .body(
        BodyInserters.fromValue(
          """
            {
            "phoneNumberAvailable": false,
              "contactNumber": null
            }
          """.trimIndent(),
        ),
      )
      .headers(setAuthorisation("AUTH_ADM"))
      .exchange()
      .expectStatus()
      .isOk
  }

  @Test
  fun `String false and null contact number clear a previously saved number`() {
    val order = createOrder()

    webTestClient.put()
      .uri("/api/orders/${order.id}/contact-details")
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue("""{"phoneNumberAvailable":"true","contactNumber":"01234567890"}""")
      .headers(setAuthorisation("AUTH_ADM"))
      .exchange()
      .expectStatus()
      .isOk

    val initialDetails = getOrder(order.id).contactDetails
    Assertions.assertThat(initialDetails?.phoneNumberAvailable).isTrue()
    Assertions.assertThat(initialDetails?.contactNumber).isEqualTo("01234567890")

    webTestClient.put()
      .uri("/api/orders/${order.id}/contact-details")
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue("""{"phoneNumberAvailable":"false","contactNumber":null}""")
      .headers(setAuthorisation("AUTH_ADM"))
      .exchange()
      .expectStatus()
      .isOk

    val updatedDetails = getOrder(order.id).contactDetails
    Assertions.assertThat(updatedDetails).isNotNull
    Assertions.assertThat(updatedDetails?.phoneNumberAvailable).isFalse()
    Assertions.assertThat(updatedDetails?.contactNumber).isNull()
  }

  @Test
  fun `Contact details can be updated with a valid contact number`() {
    val order = createOrder()

    webTestClient.put()
      .uri("/api/orders/${order.id}/contact-details")
      .contentType(MediaType.APPLICATION_JSON)
      .body(
        BodyInserters.fromValue(
          """
            {
              "phoneNumberAvailable": true,
              "contactNumber": "01234567890"
            }
          """.trimIndent(),
        ),
      )
      .headers(setAuthorisation("AUTH_ADM"))
      .exchange()
      .expectStatus()
      .isOk
  }

  @Test
  fun `Contact details cannot be updated with an invalid contact number`() {
    val order = createOrder()
    val result = webTestClient.put()
      .uri("/api/orders/${order.id}/contact-details")
      .contentType(MediaType.APPLICATION_JSON)
      .body(
        BodyInserters.fromValue(
          """
            {
            "phoneNumberAvailable": true,
              "contactNumber": "abc"
            }
          """.trimIndent(),
        ),
      )
      .headers(setAuthorisation("AUTH_ADM"))
      .exchange()
      .expectStatus()
      .isBadRequest
      .expectBodyList(ValidationError::class.java)
      .returnResult()

    Assertions.assertThat(result.responseBody).isNotNull
    Assertions.assertThat(result.responseBody).hasSize(1)
    Assertions.assertThat(result.responseBody!!).contains(
      ValidationError("contactNumber", "Phone number is in an incorrect format"),
    )
  }
}
