package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DocumentApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FmsClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.CreateSercoEntityException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.OrderVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CaseState
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsOrderDetails
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsOrderDetailsRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsSubmissionResultRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.StatusUpdateRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.strategy.FmsDummySubmissionStrategy
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.strategy.FmsOrderSubmissionStrategy
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.strategy.FmsSubmissionStrategy
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.strategy.FmsVariationSubmissionStrategy
import java.util.UUID

@Service
@Configuration
@EnableConfigurationProperties(
  FeatureFlags::class,
)
class FmsService(
  val fmsClient: FmsClient,
  val documentApiClient: DocumentApiClient,
  val enforcementZoneFileService: EnforcementZoneFileService,
  val objectMapper: ObjectMapper,
  val repo: FmsSubmissionResultRepository,
  @param:Value("\${toggle.common-platform.fms-integration.enabled:false}") val cpFmsIntegrationEnabled: Boolean,
  private val featureFlags: FeatureFlags,
  val eventService: EventService,
  val fmsOrderDetailsRepository: FmsOrderDetailsRepository,
  private val statusUpdateRepo: StatusUpdateRepository,
  private val featureFlagService: FeatureFlagService,
) {

  private val orderSubmissionStrategy = FmsOrderSubmissionStrategy(
    this.objectMapper,
    this.fmsClient,
    this.documentApiClient,
    this.enforcementZoneFileService,
    featureFlags,
  )

  private val variationSubmissionStrategy = FmsVariationSubmissionStrategy(
    this.objectMapper,
    this.fmsClient,
    this.documentApiClient,
    this.enforcementZoneFileService,
    featureFlags,
    repo,
    fmsOrderDetailsRepository,
    statusUpdateRepo,
    featureFlagService,
  )

  fun getLatestOrderVersion(order: Order): OrderVersion? {
    if (featureFlagService.isGetApiEnabled()) {
      val caseId = variationSubmissionStrategy.getOriginalNewOrderCaseId(order)
      if (!caseId.isNullOrBlank()) {
        try {
          val lastFmsDetail = fmsClient.getLatestOrderDetails(caseId)
          var monitoringOrder = lastFmsDetail.monitoringOrder

          val linkedDualTagCase = lastFmsDetail.linkedDualTagCase
          if (linkedDualTagCase.isNotBlank()) {
            try {
              val linkedMonitoringOrder = fmsClient.getLatestOrderDetails(linkedDualTagCase).monitoringOrder
              val linkedAlcohol = linkedMonitoringOrder.enforceableCondition.orEmpty().firstOrNull { it.isAlcohol() }
              if (linkedAlcohol != null) {
                monitoringOrder = monitoringOrder.copy(
                  enforceableCondition = (
                    monitoringOrder.enforceableCondition.orEmpty().filterNot { it.isAlcohol() } + linkedAlcohol
                    ).toMutableList(),
                  abstinence = linkedMonitoringOrder.abstinence,
                )
              }
            } catch (ex: CreateSercoEntityException) {
              eventService.recordEvent(
                "Failed to retrieve linked dual tag order from FMS: $linkedDualTagCase",
                mapOf(
                  "error" to (ex.message ?: ""),
                  "caseId" to caseId,
                  "linkedDualTagCase" to linkedDualTagCase,
                ),
              )
              return null
            }
          }

          val result = lastFmsDetail.copy(monitoringOrder = monitoringOrder).toOrderVersion(
            order.id,
            order.username,
            OrderStatus.IN_PROGRESS,
            type = order.type,
            dataDictionaryVersion = order.dataDictionaryVersion,
          )

          val orderDetails = FmsOrderDetails(
            caseId = lastFmsDetail.caseId,
            deviceWearerAsJson = objectMapper.writeValueAsString(lastFmsDetail.deviceWearer),
            monitoringOrderAsJson = objectMapper.writeValueAsString(monitoringOrder),
          )

          fmsOrderDetailsRepository.save(orderDetails)
          return result
        } catch (ex: CreateSercoEntityException) {
          val errorMessage = ex.message ?: ""
          eventService.recordEvent(
            "Failed to retrieve latest order from FMS: $caseId",
            mapOf(
              "error" to errorMessage,
              "caseId" to caseId,
            ),
          )
        }
      }
    }
    return null
  }

  fun getCaseState(order: Order): CaseState {
    val latestVersion = order.versions.maxByOrNull { it.versionId } ?: return CaseState.UNKNOWN
    if (latestVersion.status != OrderStatus.SUBMITTED) return CaseState.UNKNOWN
    val fmsResultId = latestVersion.fmsResultId ?: return CaseState.UNKNOWN

    return runCatching {
      val result = repo.findById(fmsResultId).orElse(null)
      val caseId = result?.caseId
      if (caseId.isNullOrBlank()) CaseState.UNKNOWN else fmsClient.getState(caseId)
    }.getOrDefault(CaseState.UNKNOWN)
  }

  private fun getSubmissionStrategy(order: Order, orderSource: FmsOrderSource): FmsSubmissionStrategy {
    if (orderSource === FmsOrderSource.CEMO ||
      (orderSource === FmsOrderSource.COMMON_PLATFORM && cpFmsIntegrationEnabled)
    ) {
      if (RequestType.VARIATION_TYPES.contains(order.type)) {
        return variationSubmissionStrategy
      }

      return orderSubmissionStrategy
    }
    return FmsDummySubmissionStrategy(this.objectMapper, featureFlags)
  }

  fun submitOrder(order: Order, orderSource: FmsOrderSource): FmsSubmissionResult {
    val strategy = this.getSubmissionStrategy(order, orderSource)
    val submissionResult = strategy.submitOrder(order, orderSource)

    repo.save(submissionResult)

    return submissionResult
  }

  fun getFmsDeviceWearerSubmissionResultById(resultId: UUID): String =
    repo.findById(resultId).orElseThrow().deviceWearerResult.payload

  fun getFmsMonitoringOrderSubmissionResultByOrderId(resultId: UUID): String =
    repo.findById(resultId).orElseThrow().monitoringOrderResult.payload
}
