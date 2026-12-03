package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import jakarta.persistence.EntityNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.StatusUpdate
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.StatusUpdateReason
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ProcessingStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.OrderRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.StatusUpdateRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.utilities.TestUtilities
import java.time.ZonedDateTime
import java.util.Optional
import java.util.UUID

class StatusUpdateServiceTest {
  private val orderRepo = mock<OrderRepository>()
  private val statusUpdateRepo = mock<StatusUpdateRepository>()
  private val service = StatusUpdateService(orderRepo, statusUpdateRepo)

  @Test
  fun `returns status updates for the order, newest first, with reasons`() {
    val orderId = UUID.randomUUID()
    val now = ZonedDateTime.now()
    val older = StatusUpdate(
      orderId = orderId,
      orderVersionId = UUID.randomUUID(),
      orderVersionType = RequestType.REQUEST,
      status = ProcessingStatus.CREATED,
      datetimeOfStatusChange = now.minusDays(1),
    )
    val newerId = UUID.randomUUID()
    val newer = StatusUpdate(
      id = newerId,
      orderId = orderId,
      orderVersionId = UUID.randomUUID(),
      orderVersionType = RequestType.REQUEST,
      status = ProcessingStatus.REJECTED,
      datetimeOfStatusChange = now,
      statusUpdateReasons = mutableListOf(
        StatusUpdateReason(statusUpdateId = newerId, section = "Section A", details = "details"),
      ),
    )
    val order = TestUtilities.createReadyToSubmitOrder(orderId, older.orderVersionId)
    order.versions.add(TestUtilities.createReadyToSubmitOrder(orderId, newer.orderVersionId).getCurrentVersion())
    whenever(orderRepo.findById(orderId)).thenReturn(Optional.of(order))
    whenever(statusUpdateRepo.findAllByOrderId(orderId)).thenReturn(listOf(older, newer))

    val result = service.getStatusUpdates(orderId)

    assertThat(result.map { it.status }).containsExactly(ProcessingStatus.REJECTED, ProcessingStatus.CREATED)
    assertThat(result[0].reasons.map { it.section }).containsExactly("Section A")
  }

  @Test
  fun `does not return status updates for a deleted draft version`() {
    val orderId = UUID.randomUUID()
    val versionId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(orderId, versionId)
    val existing = StatusUpdate(
      orderId = orderId,
      orderVersionId = versionId,
      orderVersionType = RequestType.REQUEST,
      status = ProcessingStatus.SUBMITTED,
      datetimeOfStatusChange = ZonedDateTime.now(),
    )
    val deleted = StatusUpdate(
      orderId = orderId,
      orderVersionId = UUID.randomUUID(),
      orderVersionType = RequestType.VARIATION,
      status = ProcessingStatus.VERSION_CREATED,
      datetimeOfStatusChange = ZonedDateTime.now(),
    )
    whenever(orderRepo.findById(orderId)).thenReturn(Optional.of(order))
    whenever(statusUpdateRepo.findAllByOrderId(orderId)).thenReturn(listOf(existing, deleted))

    val result = service.getStatusUpdates(orderId)

    assertThat(result.map { it.orderVersionId }).containsExactly(versionId)
  }

  @Test
  fun `throws when the order does not exist`() {
    val orderId = UUID.randomUUID()
    whenever(orderRepo.findById(orderId)).thenReturn(Optional.empty())

    assertThatThrownBy { service.getStatusUpdates(orderId) }.isInstanceOf(EntityNotFoundException::class.java)
    verifyNoInteractions(statusUpdateRepo)
  }
}
