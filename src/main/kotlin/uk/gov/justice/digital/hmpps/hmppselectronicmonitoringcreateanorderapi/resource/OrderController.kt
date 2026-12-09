package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.resource

import jakarta.validation.Valid
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.AuthAwareAuthenticationToken
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.CreateOrderDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderAmendmentDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderInformationPageDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderSearchResultDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.UpdateAmendOrderDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.UpdateIsSentencingAct
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.VersionInformationDTO
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderListView
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.OrderService
import java.util.UUID

@RestController
@PreAuthorize("hasRole('ROLE_EM_CEMO__CREATE_ORDER')")
@RequestMapping("/api/")
class OrderController(@Autowired val orderService: OrderService) {

  @PostMapping("/orders")
  fun createOrder(
    authentication: Authentication,
    @RequestBody @Valid createOrderRecord: CreateOrderDto = CreateOrderDto(),
  ): ResponseEntity<OrderDto> {
    val username = authentication.name
    val order = orderService.createOrder(username, createOrderRecord)

    return ResponseEntity(convertToDto(order), HttpStatus.OK)
  }

  @PostMapping("/orders/{orderId}/submit")
  fun submitOrder(@PathVariable orderId: UUID, authentication: AuthAwareAuthenticationToken): ResponseEntity<OrderDto> {
    val userFullName = authentication.getUserFullName()
    val order = orderService.submitOrder(orderId, authentication as JwtAuthenticationToken, userFullName)
    return ResponseEntity(convertToDto(order), HttpStatus.OK)
  }

  // TODO: Keep this endpoint for backwards compatibility with the front end, but remove it when the front end is updated to use the new endpoint below
  @PostMapping("/orders/{orderId}/copy-as-variation")
  fun createVariationFromExisting(
    @PathVariable orderId: UUID,
    authentication: Authentication,
  ): ResponseEntity<OrderDto> {
    val newVersion =
      orderService.createVersion(orderId, authentication as JwtAuthenticationToken, RequestType.VARIATION)
    return ResponseEntity(convertToDto(newVersion), HttpStatus.OK)
  }

  // TODO: Keep this endpoint for backwards compatibility with the front end, but remove it when the front end is updated to use the new endpoint below
  @PostMapping("/orders/{orderId}/amend-rejected-order")
  fun amendOriginalOrderVersion(
    @PathVariable orderId: UUID,
    authentication: Authentication,
  ): ResponseEntity<OrderDto> {
    val newVersion =
      orderService.createVersion(orderId, authentication as JwtAuthenticationToken, RequestType.AMEND_ORIGINAL_REQUEST)
    return ResponseEntity(convertToDto(newVersion), HttpStatus.OK)
  }

  @PostMapping("/orders/{orderId}/amend")
  fun createAmendment(@PathVariable orderId: UUID, authentication: Authentication): ResponseEntity<OrderAmendmentDto> {
    val result = orderService.amendOrder(orderId, authentication as JwtAuthenticationToken)
    return ResponseEntity(
      OrderAmendmentDto(order = convertToDto(result.order), outcome = result.outcome),
      HttpStatus.OK,
    )
  }

  @PostMapping("/orders/{orderId}/amend-order")
  fun amendOrder(
    @PathVariable orderId: UUID,
    @RequestBody @Valid updateRecord: UpdateAmendOrderDto,
    authentication: Authentication,
  ): ResponseEntity<OrderDto> {
    val newVersion = orderService.createVersion(
      orderId,
      authentication as JwtAuthenticationToken,
      RequestType.entries.first {
        it.name ==
          updateRecord.type!!.name
      },
    )
    return ResponseEntity(convertToDto(newVersion), HttpStatus.OK)
  }

  @PutMapping("/orders/{orderId}/update-order-owner")
  fun updateOrderOwner(
    @PathVariable orderId: UUID,
    authentication: AuthAwareAuthenticationToken,
  ): ResponseEntity<OrderDto> {
    val username = authentication.name
    val order = orderService.updateOrderOwner(orderId, authentication as JwtAuthenticationToken, username)
    return ResponseEntity(convertToDto(order), HttpStatus.OK)
  }

  @GetMapping("/orders/{orderId}")
  fun getOrder(@PathVariable orderId: UUID, authentication: Authentication): ResponseEntity<OrderDto> {
    val token = authentication as JwtAuthenticationToken
    val order = orderService.getOrder(orderId, token)

    return ResponseEntity(convertToDto(order, token), HttpStatus.OK)
  }

  @DeleteMapping("/orders/{orderId}")
  fun deleteOrder(@PathVariable orderId: UUID, authentication: Authentication): ResponseEntity<Void> {
    orderService.deleteCurrentVersionForOrder(orderId, authentication as JwtAuthenticationToken)

    return ResponseEntity(HttpStatus.NO_CONTENT)
  }

  @GetMapping("/orders")
  fun listOrders(
    authentication: Authentication,
    @RequestParam view: OrderListView = OrderListView.MY_ORDERS,
    @RequestParam(defaultValue = "0") page: Int = 0,
    @RequestParam(defaultValue = "50") size: Int = 50,
  ): ResponseEntity<OrderInformationPageDto> {
    val orderListInformation =
      orderService.listOrders(authentication as JwtAuthenticationToken, view, page, size)

    return ResponseEntity(orderListInformation, HttpStatus.OK)
  }

  @GetMapping("/orders/search")
  fun searchOrders(
    @RequestParam searchTerm: String = "",
    authentication: Authentication,
  ): ResponseEntity<List<OrderSearchResultDto>> {
    val orders = orderService.searchOrders(searchTerm, authentication as JwtAuthenticationToken)

    return ResponseEntity(orders, HttpStatus.OK)
  }

  @GetMapping("/orders/{orderId}/versions")
  fun getVersionInformation(
    @PathVariable orderId: UUID,
    authentication: Authentication,
  ): ResponseEntity<List<VersionInformationDTO>> {
    val versionInformation = orderService.getVersionInformation(orderId)
    return ResponseEntity(versionInformation, HttpStatus.OK)
  }

  @GetMapping("/orders/{orderId}/versions/{versionId}")
  fun getSpecificVersion(
    @PathVariable orderId: UUID,
    @PathVariable versionId: UUID,
    authentication: Authentication,
  ): ResponseEntity<Order> {
    val version = orderService.getSpecificVersion(orderId, versionId)
    return ResponseEntity(version, HttpStatus.OK)
  }

  @GetMapping("/orders/{orderId}/versions/{versionId}/fmsDeviceWearerRequest")
  fun getFmsDeviceWearerRequest(
    @PathVariable orderId: UUID,
    @PathVariable versionId: UUID,
    authentication: Authentication,
  ): ResponseEntity<String> {
    val deviceWearerRequest = orderService.getFmsDeviceWearerPayload(orderId, versionId)
    return ResponseEntity(deviceWearerRequest, HttpStatus.OK)
  }

  @GetMapping("/orders/{orderId}/versions/{versionId}/fmsMonitoringOrderRequest")
  fun getFmsMonitoringOrderRequest(
    @PathVariable orderId: UUID,
    @PathVariable versionId: UUID,
    authentication: Authentication,
  ): ResponseEntity<String> {
    val monitoringOrderRequest = orderService.getFmsMonitoringOrderPayload(orderId, versionId)
    return ResponseEntity(monitoringOrderRequest, HttpStatus.OK)
  }

  @PutMapping("/orders/{orderId}/sentencing-act")
  fun setSentencingAct(
    @PathVariable orderId: UUID,
    @RequestBody isSentencingAct: UpdateIsSentencingAct,
    authentication: Authentication,
  ): ResponseEntity<Void> {
    val value = isSentencingAct.isSentencingAct
      ?: return ResponseEntity(HttpStatus.BAD_REQUEST)
    orderService.updateIsSentencingAct(
      orderId,
      value,
      authentication as JwtAuthenticationToken,
    )
    return ResponseEntity(HttpStatus.OK)
  }

  private fun convertToDto(order: Order, authentication: JwtAuthenticationToken? = null): OrderDto {
    val isOwner = authentication == null || authentication.name == order.username
    val canAmend = orderService.canAmend(order)
    val dto = OrderDto(
      id = order.id,
      additionalDocuments = order.additionalDocuments,
      addresses = order.addresses,
      contactDetails = order.contactDetails,
      curfewConditions = order.curfewConditions,
      curfewReleaseDateConditions = order.curfewReleaseDateConditions,
      curfewTimeTable = order.curfewTimeTable,
      deviceWearer = order.deviceWearer,
      deviceWearerResponsibleAdult = order.deviceWearerResponsibleAdult,
      enforcementZoneConditions = order.enforcementZoneConditions,
      fmsResultId = order.fmsResultId,
      fmsResultDate = order.fmsResultDate,
      installationAndRisk = order.installationAndRisk,
      interestedParties = order.interestedParties,
      isValid = order.isValid,
      mandatoryAttendanceConditions = order.mandatoryAttendanceConditions,
      monitoringConditions = order.monitoringConditions,
      monitoringConditionsAlcohol = order.monitoringConditionsAlcohol,
      monitoringConditionsTrail = order.monitoringConditionsTrail,
      status = order.status,
      type = order.type,
      username = order.username,
      variationDetails = order.variationDetails,
      probationDeliveryUnit = order.probationDeliveryUnit,
      installationLocation = order.installationLocation,
      installationAppointment = order.installationAppointment,
      dataDictionaryVersion = order.dataDictionaryVersion,
      orderParameters = order.orderParameters,
      submittedBy = order.submittedBy,
      versionId = order.versionId,
      dapoClauses = order.dapoClauses,
      offences = order.offences,
      offenceAdditionalDetails = order.offenceAdditionalDetails,
      mappa = order.mappa,
      detailsOfInstallation = order.detailsOfInstallation,
      lastUpdatedBy = order.lastUpdatedBy,
      lastUpdatedDateTime = order.lastUpdatedDateTime,
      ownerCohort = order.ownerCohort,
      isOwner = isOwner,
      isSentencingAct = order.isSentencingAct,
      canAmend = canAmend,
      cvlLicenceApprovalDateTime = order.cvlLicenceApproval,
      statusUpdates = orderService.getCurrentVersionStatusUpdates(order),
    )
    dto.monitoringConditions?.startDate = order.getMonitoringStartDate()
    dto.monitoringConditions?.endDate = order.getMonitoringEndDate()

    return dto
  }
}
