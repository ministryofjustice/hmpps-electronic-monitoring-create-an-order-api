package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client

import io.flipt.client.FliptClient
import io.flipt.client.FliptException
import io.flipt.client.models.BooleanEvaluationResponse
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlagProperties
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.FeatureFlagException

class FeatureFlagClientTest {
  private val fliptClient: FliptClient = mock()

  private fun clientWith(url: String = "http://flipt", factory: () -> FliptClient = { fliptClient }) =
    object : FeatureFlagClient(FeatureFlagProperties(url = url)) {
      override fun createClient(): FliptClient = factory()
    }

  private fun response(enabled: Boolean) = BooleanEvaluationResponse.builder().enabled(enabled).build()

  @Test
  fun `returns the evaluated flag value`() {
    whenever(fliptClient.evaluateBoolean(eq("flag"), any(), any())).thenReturn(response(true))

    assertThat(clientWith().isEnabled("flag")).isTrue()
  }

  @Test
  fun `wraps evaluation errors`() {
    whenever(fliptClient.evaluateBoolean(any(), any(), any()))
      .thenThrow(FliptException.EvaluationException("flag not found"))

    assertThatThrownBy { clientWith().isEnabled("flag") }.isInstanceOf(FeatureFlagException::class.java)
  }

  @Test
  fun `does not retry creating the client immediately after a failure`() {
    var attempts = 0
    val client = clientWith {
      attempts++
      throw FliptException.EvaluationException("unreachable")
    }

    repeat(2) { assertThatThrownBy { client.isEnabled("flag") }.isInstanceOf(FeatureFlagException::class.java) }
    assertThat(attempts).isEqualTo(1)
  }

  @Test
  fun `fails when no url is configured`() {
    assertThatThrownBy { clientWith(url = "").isEnabled("flag") }.isInstanceOf(FeatureFlagException::class.java)
  }

  @Test
  fun `closes the client on shutdown`() {
    whenever(fliptClient.evaluateBoolean(any(), any(), any())).thenReturn(response(true))
    val client = clientWith()
    client.isEnabled("flag")

    client.close()

    verify(fliptClient).close()
  }
}
