package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.strategy

import tools.jackson.databind.ObjectMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DocumentApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FmsClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AdditionalDocument
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Result
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DocumentType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.SubmissionStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDeviceWearerSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsMonitoringOrderSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionStrategyKind
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.EnforcementZoneFileService
import java.util.*

class FmsOrderSubmissionStrategy(
  objectMapper: ObjectMapper,
  val fmsClient: FmsClient,
  val documentApiClient: DocumentApiClient,
  val enforcementZoneFileService: EnforcementZoneFileService,
  private val featureFlags: FeatureFlags,
) : FmsSubmissionStrategyBase(objectMapper, featureFlags) {

  private fun submitCreateDeviceWearerRequest(
    deviceWearerPayload: String,
    orderId: UUID,
    orderSource: FmsOrderSource,
  ): Result<String> = try {
    Result(
      success = true,
      data = fmsClient.createDeviceWearer(deviceWearerPayload, orderId, orderSource).result.first().id,
    )
  } catch (e: Exception) {
    Result(
      success = false,
      error = e,
    )
  }

  private fun submitCreateMonitoringOrderRequest(
    monitoringOrderPayload: String,
    orderId: UUID,
    orderSource: FmsOrderSource,
  ): Result<String> = try {
    Result(
      success = true,
      data = fmsClient.createMonitoringOrder(monitoringOrderPayload, orderId, orderSource).result.first().id,
    )
  } catch (e: Exception) {
    Result(
      success = false,
      error = e,
    )
  }

  private fun createAttachment(document: AdditionalDocument, deviceWearerId: String): FmsAttachmentSubmissionResult {
    try {
      val fileId = document.documentId.toString()
      val fileName = document.fileName
      val fileType = document.fileType.toString()
      val fileStream = this.documentApiClient.getDocument(fileId)?.body?.blockFirst()
      val result = fmsClient.createAttachment(
        fileName = fileName!!,
        caseId = deviceWearerId,
        file = fileStream!!,
        documentType = fileType,
        orderRequestType = RequestType.REQUEST,
      )

      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        sysId = result.result.sysId,
        fileType = fileType,
        attachmentId = fileId,
      )
    } catch (e: Exception) {
      var error = e.message ?: ""
      if (error.length > 4950) {
        error = error.substring(0, 4950)
      }
      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.FAILURE,
        fileType = document.fileType.toString(),
        attachmentId = document.documentId.toString(),
        error = Exception("Failed to submit FMS Attachment: $error", e).toString(),
      )
    }
  }

  private fun createZoneAttachment(
    zone: EnforcementZoneConditions,
    deviceWearerId: String,
  ): FmsAttachmentSubmissionResult {
    val attachmentId = (zone.fileId ?: zone.id).toString()
    val fileType = DocumentType.ENFORCEMENT_ZONE_MAP.toString()
    try {
      val file = enforcementZoneFileService.getFile(zone)
      val result = fmsClient.createAttachment(
        fileName = file.fileName!!,
        caseId = deviceWearerId,
        file = file.content,
        documentType = fileType,
        orderRequestType = RequestType.REQUEST,
      )

      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        sysId = result.result.sysId,
        fileType = fileType,
        attachmentId = attachmentId,
      )
    } catch (e: Exception) {
      var error = e.message ?: ""
      if (error.length > 4950) {
        error = error.substring(0, 4950)
      }
      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.FAILURE,
        fileType = fileType,
        attachmentId = attachmentId,
        error = Exception("Failed to submit FMS Attachment: $error", e).toString(),
      )
    }
  }

  private fun createAttachments(order: Order, deviceWearerId: String): List<FmsAttachmentSubmissionResult> {
    val documentResults = order.additionalDocuments.map { this.createAttachment(it, deviceWearerId) }
    val zoneResults = order.enforcementZoneConditions
      .filter { enforcementZoneFileService.hasFile(it) }
      .map { this.createZoneAttachment(it, deviceWearerId) }

    return documentResults + zoneResults
  }

  private fun createDeviceWearer(order: Order, orderSource: FmsOrderSource): FmsDeviceWearerSubmissionResult {
    val deviceWearerResult = this.getDeviceWearer(order, orderSource)

    if (!deviceWearerResult.success) {
      return FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = deviceWearerResult.error.toString(),
      )
    }

    val deviceWearer = deviceWearerResult.data!!
    val serialiseResult = this.serialiseDeviceWearer(deviceWearer)

    if (!serialiseResult.success) {
      return FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = serialiseResult.error.toString(),
      )
    }

    val submissionResult = this.submitCreateDeviceWearerRequest(serialiseResult.data!!, order.id, orderSource)

    if (!submissionResult.success) {
      return FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = submissionResult.error?.message ?: "",
        payload = serialiseResult.data,
      )
    }

    return FmsDeviceWearerSubmissionResult(
      status = SubmissionStatus.SUCCESS,
      deviceWearerId = submissionResult.data!!,
      payload = serialiseResult.data,
    )
  }

  private fun createMonitoringOrder(
    order: Order,
    deviceWearerId: String,
    orderSource: FmsOrderSource,
  ): FmsMonitoringOrderSubmissionResult {
    val monitoringOrderResult = this.getMonitoringOrder(order, deviceWearerId, orderSource)

    if (!monitoringOrderResult.success) {
      return FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = monitoringOrderResult.error.toString(),
      )
    }

    val monitoringOrder = monitoringOrderResult.data!!
    val serialiseResult = this.serialiseMonitoringOrder(monitoringOrder)

    if (!serialiseResult.success) {
      return FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = serialiseResult.error.toString(),
      )
    }

    val submissionResult = this.submitCreateMonitoringOrderRequest(
      serialiseResult.data!!,
      order.id,
      orderSource,
    )

    if (!submissionResult.success) {
      return FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = submissionResult.error?.message ?: "",
        payload = serialiseResult.data,
      )
    }

    return FmsMonitoringOrderSubmissionResult(
      status = SubmissionStatus.SUCCESS,
      monitoringOrderId = submissionResult.data!!,
      payload = serialiseResult.data,
    )
  }

  override fun submitOrder(order: Order, orderSource: FmsOrderSource): FmsSubmissionResult {
    val createDeviceWearerResult = this.createDeviceWearer(order, orderSource)
    val deviceWearerId = createDeviceWearerResult.deviceWearerId

    if (createDeviceWearerResult.status == SubmissionStatus.FAILURE) {
      return FmsSubmissionResult(
        orderId = order.id,
        strategy = FmsSubmissionStrategyKind.ORDER,
        deviceWearerResult = createDeviceWearerResult,
        orderSource = orderSource,
      )
    }

    val createMonitoringOrderResult = this.createMonitoringOrder(order, deviceWearerId, orderSource)

    if (createMonitoringOrderResult.status == SubmissionStatus.FAILURE) {
      return FmsSubmissionResult(
        orderId = order.id,
        strategy = FmsSubmissionStrategyKind.ORDER,
        deviceWearerResult = createDeviceWearerResult,
        monitoringOrderResult = createMonitoringOrderResult,
        orderSource = orderSource,
      )
    }

    val createAttachmentsResult = this.createAttachments(order, deviceWearerId)

    return FmsSubmissionResult(
      orderId = order.id,
      strategy = FmsSubmissionStrategyKind.ORDER,
      deviceWearerResult = createDeviceWearerResult,
      monitoringOrderResult = createMonitoringOrderResult,
      attachmentResults = createAttachmentsResult.toMutableList(),
      orderSource = orderSource,
    )
  }
}
