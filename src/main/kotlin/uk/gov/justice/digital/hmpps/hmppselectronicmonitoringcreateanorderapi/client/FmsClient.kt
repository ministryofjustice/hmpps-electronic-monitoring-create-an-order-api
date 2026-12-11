package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client

import FmsStateResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.InputStreamResource
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import org.springframework.web.reactive.function.client.bodyToMono
import reactor.core.publisher.Mono
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DependencyCallTelemetry.Dependency
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.CreateSercoEntityException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CaseState
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsErrorResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsRetrieveDWandMO
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsRetrieveDWandMOResponse
import java.util.*

@Service
class FmsClient(
  @Value("\${services.serco.url}") url: String,
  private val fmsAuthClient: FmsAuthClient,
  private val callTelemetry: DependencyCallTelemetry,
) {

  private val webClient: WebClient = WebClient.builder().baseUrl(url).build()

  private fun <T> observeCall(operation: String, call: DependencyCallTelemetry.Observation.(String) -> T): T {
    val token = fmsAuthClient.getClientToken()
    return callTelemetry.observe(Dependency.FMS, operation) { call(token) }
  }

  private fun resolvePath(orderSource: FmsOrderSource, cemoPath: String, commonPlatformPath: String): String =
    if (orderSource == FmsOrderSource.CEMO) cemoPath else commonPlatformPath

  private fun postFmsRequest(
    path: String,
    payload: String,
    orderId: UUID,
    operation: String,
    errorContext: String,
  ): FmsResponse = observeCall(operation) { token ->
    webClient.post().uri(path)
      .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue(payload)
      .retrieve()
      .onStatus(
        { t -> t.isError },
        {
          httpError(it.statusCode())
          it.bodyToMono<FmsErrorResponse>().flatMap { error ->
            Mono.error(
              CreateSercoEntityException(
                "Error $errorContext for order: $orderId with error: ${error?.error?.detail}",
              ),
            )
          }
        },
      )
      .bodyToMono(FmsResponse::class.java)
      .onErrorResume(WebClientResponseException::class.java) { Mono.empty() }
      .blockObserved()!!
      .also { if (it.result.isEmpty()) responseError() }
  }

  fun createDeviceWearer(deviceWearerPayload: String, orderId: UUID, orderSource: FmsOrderSource): FmsResponse {
    val path = resolvePath(
      orderSource,
      cemoPath = "/x_seem_cemo/device_wearer/createDW",
      commonPlatformPath = "/x_seem_cemo/device_wearer/createCPDW",
    )

    return postFmsRequest(
      path,
      deviceWearerPayload,
      orderId,
      operation = "create_device_wearer",
      errorContext = "creating FMS Device Wearer",
    )
  }

  fun createMonitoringOrder(orderPayload: String, orderId: UUID, orderSource: FmsOrderSource): FmsResponse {
    val path = resolvePath(
      orderSource,
      cemoPath = "/x_seem_cemo/monitoring_order/createMO",
      commonPlatformPath = "/x_seem_cemo/monitoring_order/createCPMO",
    )

    return postFmsRequest(
      path,
      orderPayload,
      orderId,
      operation = "create_monitoring_order",
      errorContext = "creating FMS Monitoring Order",
    )
  }

  fun updateDeviceWearer(deviceWearerPayload: String, orderId: UUID, orderSource: FmsOrderSource): FmsResponse {
    val path = resolvePath(
      orderSource,
      cemoPath = "/x_seem_cemo/device_wearer/updateDW",
      commonPlatformPath = "/x_seem_cemo/device_wearer/updateCPDW",
    )

    return postFmsRequest(
      path,
      deviceWearerPayload,
      orderId,
      operation = "update_device_wearer",
      errorContext = "updating FMS Device Wearer",
    )
  }

  fun updateMonitoringOrder(orderPayload: String, orderId: UUID, orderSource: FmsOrderSource): FmsResponse {
    val path = resolvePath(
      orderSource,
      cemoPath = "/x_seem_cemo/monitoring_order/updateMO",
      commonPlatformPath = "/x_seem_cemo/monitoring_order/updateCPMO",
    )

    return postFmsRequest(
      path,
      orderPayload,
      orderId,
      operation = "update_monitoring_order",
      errorContext = "updating FMS Monitoring Order",
    )
  }

  fun createAttachment(
    fileName: String,
    caseId: String,
    file: InputStreamResource,
    documentType: String,
    orderRequestType: RequestType,
  ): FmsAttachmentResponse = observeCall("create_attachment") { token ->
    var tableName = "x_serg2_ems_csm_sr_mo_new"
    if (orderRequestType === RequestType.VARIATION) {
      tableName = "x_serg2_ems_csm_sr_mo_existing"
    }

    webClient.post()
      .uri { uriBuilder ->
        uriBuilder
          .path("/now/v1/attachment_csm/file")
          .queryParam("table_name", tableName)
          .queryParam("table_sys_id", caseId)
          .queryParam("file_name", fileName)
          .build()
      }
      .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
      .contentType(MediaType.APPLICATION_OCTET_STREAM) // turns into binary
      .bodyValue(file)
      .retrieve()
      .onStatus(
        { t -> t.isError },
        {
          httpError(it.statusCode())
          it.bodyToMono(FmsErrorResponse::class.java).flatMap { error ->
            Mono.error(
              CreateSercoEntityException(
                "Error creating $documentType attachment for order: $caseId with error: ${error?.error?.detail}",
              ),
            )
          }
        },
      )
      .bodyToMono<FmsAttachmentResponse>()
      .onErrorResume(WebClientResponseException::class.java) { Mono.empty() }
      .blockObserved()!!
  }

  fun getState(caseId: String): CaseState = observeCall("get_case_state") { token ->
    webClient.get().uri("/now/table/x_serg2_ems_csm_case/$caseId?sysparm_fields=state")
      .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
      .exchangeToMono { response ->
        when {
          response.statusCode().isError -> {
            httpError(response.statusCode())
            Mono.just(CaseState.UNKNOWN)
          }

          else -> {
            response.bodyToMono<FmsStateResponse>()
              .map { res ->
                CaseState.fromStateString(res.result?.state)
              }
          }
        }
      }
      .blockObserved()!!
  }

  fun getLatestOrderDetails(caseId: String): FmsRetrieveDWandMO = observeCall("retrieve_order_details") { token ->
    webClient.get()
      .uri("/x_seem_cemo/monitoring_order/retrieveDWandMO?u_case_id=$caseId")
      .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
      .exchangeToMono { response ->
        if (response.statusCode().isError) httpError(response.statusCode())
        when (response.statusCode().value()) {
          400 -> {
            response.bodyToMono<String>()
              .defaultIfEmpty("Invalid request for caseId=$caseId")
              .flatMap { error ->
                Mono.error(
                  CreateSercoEntityException(
                    "Invalid request for caseId=$caseId: $error",
                  ),
                )
              }
          }

          404 -> {
            response.bodyToMono<String>()
              .defaultIfEmpty("Case not found for caseId=$caseId")
              .flatMap { error ->
                Mono.error(
                  CreateSercoEntityException(
                    "Case not found for caseId=$caseId: $error",
                  ),
                )
              }
          }

          500 -> {
            response.bodyToMono<String>()
              .defaultIfEmpty("Internal Server Error")
              .flatMap { errorBody ->
                Mono.error(
                  CreateSercoEntityException(
                    "FMS returned 500 for caseId=$caseId. Response: $errorBody",
                  ),
                )
              }
          }

          else -> {
            response.bodyToMono<FmsRetrieveDWandMOResponse>()
          }
        }
      }
      .blockObserved()!!.result.firstOrNull()?.payload ?: run {
      responseError()
      throw CreateSercoEntityException("No payload returned for caseId=$caseId")
    }
  }
}
