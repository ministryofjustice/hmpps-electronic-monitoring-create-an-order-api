package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FeatureFlagClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.FeatureFlagException

class FeatureFlagServiceTest {
  private val client: FeatureFlagClient = mock()
  private val service = FeatureFlagService(client)

  @Test
  fun `returns true when flag is enabled`() {
    whenever(client.isEnabled("get-api-enabled")).thenReturn(true)

    assertThat(service.isGetApiEnabled()).isTrue()
  }

  @Test
  fun `returns false when flag is disabled`() {
    whenever(client.isEnabled("get-api-enabled")).thenReturn(false)

    assertThat(service.isGetApiEnabled()).isFalse()
  }

  @Test
  fun `returns false when the client fails`() {
    whenever(client.isEnabled("get-api-enabled")).thenThrow(FeatureFlagException("unreachable"))

    assertThat(service.isGetApiEnabled()).isFalse()
  }
}
