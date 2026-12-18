package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client

import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.apache.tomcat.util.json.ParseException
import org.apache.tomcat.util.json.TokenMgrError
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.springframework.http.HttpStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoAuthMockServerExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoAuthMockServerExtension.Companion.sercoAuthApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoMockApiExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoMockApiExtension.Companion.sercoApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.EventService
import java.util.UUID

@ExtendWith(SercoAuthMockServerExtension::class, SercoMockApiExtension::class)
class FmsClientResponseTest {
  private val eventService = mock<EventService>()
  private val callTelemetry = DependencyCallTelemetry(eventService)

  @Test
  fun `truncated token JSON is recorded as a response error without replacing the exception`() {
    sercoAuthApi.stubFor(post(urlEqualTo("/")).willReturn(okJson("""{"access_token":""")))

    assertThrows<ParseException> { authClient().getClientToken() }
    verifyResponseError("get_client_token")
  }

  @Test
  fun `invalid token JSON is recorded as a response error without replacing the lexer error`() {
    sercoAuthApi.stubFor(post(urlEqualTo("/")).willReturn(okJson("""{"access_token":"unterminated}""")))

    assertThrows<TokenMgrError> { authClient().getClientToken() }
    verifyResponseError("get_client_token")
  }

  @Test
  fun `an empty write result is recorded as a response error without changing the response`() {
    sercoAuthApi.stubGrantToken()
    sercoApi.stubCreateDeviceWearer(HttpStatus.OK, FmsResponse())
    val client = FmsClient(sercoApi.baseUrl(), authClient(), callTelemetry)

    val response = client.createDeviceWearer("{}", UUID.randomUUID(), FmsOrderSource.CEMO)

    assertThat(response.result).isEmpty()
    verifyResponseError("create_device_wearer")
  }

  private fun authClient() =
    FmsAuthClient(sercoAuthApi.baseUrl(), "client", "secret", "user", "password", callTelemetry)

  private fun verifyResponseError(operation: String) {
    verify(eventService).recordDiagnosticEvent(
      eq("FMS_Dependency_Call"),
      eq(mapOf("operation" to operation, "outcome" to "failure", "failureCategory" to "response_error")),
      any(),
    )
  }
}
