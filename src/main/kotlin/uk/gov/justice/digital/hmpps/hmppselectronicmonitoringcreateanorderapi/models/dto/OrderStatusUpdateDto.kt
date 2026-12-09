package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto

import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.StatusUpdate
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ProcessingStatus
import java.time.ZonedDateTime
import java.util.UUID

data class OrderStatusUpdateDto(
  val id: UUID,
  val versionId: UUID,
  val status: ProcessingStatus,
  val datetimeOfStatusChange: ZonedDateTime,
  val statusUpdateReasons: List<StatusUpdateReasonDto>,
) {
  companion object {
    fun from(statusUpdate: StatusUpdate) = OrderStatusUpdateDto(
      id = statusUpdate.id,
      versionId = statusUpdate.orderVersionId,
      status = statusUpdate.status,
      datetimeOfStatusChange = statusUpdate.datetimeOfStatusChange,
      statusUpdateReasons = statusUpdate.statusUpdateReasons.map { StatusUpdateReasonDto(it.section, it.details) },
    )
  }
}
