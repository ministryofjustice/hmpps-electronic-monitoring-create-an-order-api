package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.strategy

import tools.jackson.databind.ObjectMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DocumentApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FmsClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AdditionalDocument
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Result
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CaseState
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DocumentType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.SubmissionStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.VariationType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.DeviceWearer
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDeviceWearerSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsMonitoringOrderSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionStrategyKind
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.compareTo
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsOrderDetailsRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsSubmissionResultRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.EnforcementZoneFileService
import java.util.*

class FmsVariationSubmissionStrategy(
  objectMapper: ObjectMapper,
  val fmsClient: FmsClient,
  val documentApiClient: DocumentApiClient,
  val enforcementZoneFileService: EnforcementZoneFileService,
  private val featureFlags: FeatureFlags,
  val repo: FmsSubmissionResultRepository,
  private val fmsOrderDetailsRepository: FmsOrderDetailsRepository,
) : FmsSubmissionStrategyBase(objectMapper, featureFlags) {

  private fun submitUpdateDeviceWearerRequest(
    deviceWearerPayload: String,
    orderId: UUID,
    orderSource: FmsOrderSource,
  ): Result<String> = try {
    Result(
      success = true,
      data = fmsClient.updateDeviceWearer(deviceWearerPayload, orderId, orderSource).result.first().id,
    )
  } catch (e: Exception) {
    Result(
      success = false,
      error = Exception("Failed to submit FMS Device Wearer", e),
    )
  }

  private fun submitUpdateMonitoringOrderRequest(
    monitoringOrderPayload: String,
    orderId: UUID,
    orderSource: FmsOrderSource,
  ): Result<String> = try {
    Result(
      success = true,
      data = fmsClient.updateMonitoringOrder(monitoringOrderPayload, orderId, orderSource).result.first().id,
    )
  } catch (e: Exception) {
    Result(
      success = false,
      error = Exception("Failed to submit FMS Monitoring Order", e),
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
        orderRequestType = RequestType.VARIATION,
      )

      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        sysId = result.result.sysId,
        fileType = fileType,
        attachmentId = fileId,
      )
    } catch (e: Exception) {
      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = Exception("Failed to submit FMS Attachment", e).toString(),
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
        orderRequestType = RequestType.VARIATION,
      )

      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        sysId = result.result.sysId,
        fileType = fileType,
        attachmentId = attachmentId,
      )
    } catch (e: Exception) {
      return FmsAttachmentSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = Exception("Failed to submit FMS Attachment", e).toString(),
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

  private fun updateDeviceWearer(order: Order, orderSource: FmsOrderSource): FmsDeviceWearerSubmissionResult {
    val deviceWearerResult = this.getDeviceWearer(order, orderSource)

    if (!deviceWearerResult.success) {
      return FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = deviceWearerResult.error.toString(),
      )
    }

    val deviceWearer = deviceWearerResult.data!!
    if (featureFlags.getApiEnabled) {
      deviceWearer.newOrderCaseId = getOriginalNewOrderCaseId(order) ?: ""
    }
    val serialiseResult = this.serialiseDeviceWearer(deviceWearer)

    if (!serialiseResult.success) {
      return FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = serialiseResult.error.toString(),
      )
    }

    val submissionResult = this.submitUpdateDeviceWearerRequest(serialiseResult.data!!, order.id, orderSource)

    if (!submissionResult.success) {
      return FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = submissionResult.error.toString(),
        payload = serialiseResult.data,
      )
    }

    return FmsDeviceWearerSubmissionResult(
      status = SubmissionStatus.SUCCESS,
      deviceWearerId = submissionResult.data!!,
      payload = serialiseResult.data,
    )
  }

  private fun updateMonitoringOrder(
    order: Order,
    deviceWearerId: String,
    submitDeviceWearerResult: FmsDeviceWearerSubmissionResult,
    lastSuccessfulSubmitResult: FmsSubmissionResult?,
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

    if (orderSource == FmsOrderSource.CEMO) {
      val orderChanges = calculateOrderChanges(monitoringOrder, submitDeviceWearerResult, lastSuccessfulSubmitResult)
      monitoringOrder.orderVariationDetails = orderChanges.variationDetails
      if (order.type == RequestType.VARIATION) {
        monitoringOrder.orderVariationType = orderChanges.variationType.value
      } else {
        monitoringOrder.orderVariationType = VariationType.OTHER.value
      }
    } else {
      monitoringOrder.orderVariationDetails = order.variationDetails?.variationDetails ?: ""
    }

    val serialiseResult = this.serialiseMonitoringOrder(monitoringOrder)

    if (!serialiseResult.success) {
      return FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = serialiseResult.error.toString(),
      )
    }

    val submissionResult = this.submitUpdateMonitoringOrderRequest(serialiseResult.data!!, order.id, orderSource)

    if (!submissionResult.success) {
      return FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.FAILURE,
        error = submissionResult.error.toString(),
        payload = serialiseResult.data,
      )
    }

    return FmsMonitoringOrderSubmissionResult(
      status = SubmissionStatus.SUCCESS,
      monitoringOrderId = submissionResult.data!!,
      payload = serialiseResult.data,
    )
  }

  private fun calculateOrderChanges(
    monitoringOrder: MonitoringOrder,
    submitDeviceWearerResult: FmsDeviceWearerSubmissionResult,
    lastSuccessfulSubmitResult: FmsSubmissionResult?,
  ): OrderChanges {
    if (lastSuccessfulSubmitResult == null) {
      val details = buildString {
        appendLine("User entered:")
        appendLine(monitoringOrder.orderVariationDetails)
      }
      return OrderChanges(details, VariationType.OTHER)
    }

    val latestFmsOrderDetails =
      if (featureFlags.getApiEnabled) {
        fmsOrderDetailsRepository.findById(
          lastSuccessfulSubmitResult.deviceWearerResult.deviceWearerId,
        ).orElse(null)
      } else {
        null
      }

    val deviceWearerJson =
      latestFmsOrderDetails?.deviceWearerAsJson ?: lastSuccessfulSubmitResult.deviceWearerResult.payload
    val monitoringOrderJson =
      latestFmsOrderDetails?.monitoringOrderAsJson ?: lastSuccessfulSubmitResult.monitoringOrderResult.payload

    val currentDeviceWearer = objectMapper.readValue(submitDeviceWearerResult.payload, DeviceWearer::class.java)
    val lastDeviceWearer = objectMapper.readValue(
      deviceWearerJson,
      DeviceWearer::class.java,
    )
    val lastMonitoringOrder = objectMapper.readValue(
      monitoringOrderJson,
      MonitoringOrder::class.java,
    )

    val deviceWearerChanges = currentDeviceWearer.compareTo(lastDeviceWearer)
    val monitoringOrderChanges = monitoringOrder.compareTo(lastMonitoringOrder)

    val changeDetails = buildString {
      appendLine("User entered:")
      appendLine(monitoringOrder.orderVariationDetails)

      if (deviceWearerChanges.messages.isNotEmpty() || monitoringOrderChanges.messages.isNotEmpty()) {
        appendLine("CEMO determined changes:")
        deviceWearerChanges.messages.forEach(this::appendLine)
        monitoringOrderChanges.messages.forEach(this::appendLine)
      }
    }

    val variationType =
      listOf(deviceWearerChanges.orderVariationType, monitoringOrderChanges.orderVariationType).minBy { it.priority }

    return OrderChanges(changeDetails, variationType)
  }

  private fun getLastSuccessfulSubmissionResult(order: Order): FmsSubmissionResult? {
    order.versions
      .filter { it.fmsResultId != null && it.status == OrderStatus.SUBMITTED }
      .sortedByDescending { it.versionId }
      .forEach { version ->
        val submissionResult = repo.getReferenceById(version.fmsResultId!!)
        val state = fmsClient.getState(submissionResult.deviceWearerResult.deviceWearerId)
        if (state != CaseState.CANCELLED && state != CaseState.UNKNOWN) {
          return submissionResult
        }
      }
    return null
  }

  fun getOriginalNewOrderCaseId(order: Order): String? = order.versions
    .filter {
      it.fmsResultId != null &&
        it.status == OrderStatus.SUBMITTED &&
        (it.type == RequestType.REQUEST || it.type == RequestType.AMEND_ORIGINAL_REQUEST)
    }
    .minByOrNull { it.versionId }
    ?.let { repo.getReferenceById(it.fmsResultId!!) }
    ?.caseId

  override fun submitOrder(order: Order, orderSource: FmsOrderSource): FmsSubmissionResult {
    val createDeviceWearerResult = this.updateDeviceWearer(order, orderSource)
    val deviceWearerId = createDeviceWearerResult.deviceWearerId

    if (createDeviceWearerResult.status === SubmissionStatus.FAILURE) {
      return FmsSubmissionResult(
        orderId = order.id,
        strategy = FmsSubmissionStrategyKind.VARIATION,
        deviceWearerResult = createDeviceWearerResult,
        orderSource = orderSource,
      )
    }
    val lastSubmissionResult = this.getLastSuccessfulSubmissionResult(order)
    val createMonitoringOrderResult = this.updateMonitoringOrder(
      order,
      deviceWearerId,
      createDeviceWearerResult,
      lastSubmissionResult,
      orderSource,
    )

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
      strategy = FmsSubmissionStrategyKind.VARIATION,
      deviceWearerResult = createDeviceWearerResult,
      monitoringOrderResult = createMonitoringOrderResult,
      attachmentResults = createAttachmentsResult.toMutableList(),
      orderSource = orderSource,
    )
  }
}

data class OrderChanges(val variationDetails: String, val variationType: VariationType)
