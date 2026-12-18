package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.resource

import FmsState
import FmsStateResponse
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.assertj.core.api.Assertions
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.util.JsonPathExpectationsHelper
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.test.web.reactive.server.expectBodyList
import org.springframework.web.reactive.function.BodyInserters
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.argumentsProvider.AmendOrderArgumentsProvider
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.HmppsDocumentManagementApiExtension.Companion.documentApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.ManageUserApiExtension.Companion.manageUserApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoAuthMockServerExtension.Companion.sercoAuthApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoMockApiExtension.Companion.sercoApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AdditionalDocument
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.DetailsOfInstallation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.DeviceWearer
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.OrderVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.RejectionReason
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderAmendmentDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderInformationDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderInformationPageDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderSearchResultDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.StatusUpdateDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.VersionInformationDTO
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CaseState
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DocumentType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Prison
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ProcessingStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ServiceRequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.SubmissionStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.hmpps.HmppsCaseload
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.hmpps.HmppsUserCaseloadResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.hmpps.HmppsUserEmailResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDeviceWearerSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsErrorResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionStrategyKind
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsSubmissionResultRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.StatusUpdateRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.resource.validator.ValidationError
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.RejectOrderService
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.utilities.TestUtilities
import uk.gov.justice.hmpps.kotlin.common.ErrorResponse
import java.nio.file.Files
import java.nio.file.Paths
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.*
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.DeviceWearer as FmsDeviceWearer
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.ErrorResponse as FmsErrorResponseDetails

class OrderControllerTest : IntegrationTestBase() {

  @Autowired
  lateinit var fmsResultRepository: FmsSubmissionResultRepository

  @Autowired
  lateinit var statusUpdateRepo: StatusUpdateRepository

  @Autowired
  lateinit var rejectOrderService: RejectOrderService

  private val objectMapper: ObjectMapper = jacksonObjectMapper()
  val mockStartDate = ZonedDateTime.parse("2040-02-07T10:00:00Z")
  val mockEndDate = ZonedDateTime.parse("2040-03-07T11:00:00Z")
  val mockDocumentId = UUID.randomUUID()
  val testUserFullName = "John Smith"
  private val formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
  private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
  val mockStartDateInBritishTime = mockStartDate.toInstant().atZone(
    ZoneId.of("Europe/London"),
  ).format(dateTimeFormatter)
  val mockEndDateInBritishTime = mockEndDate.toInstant().atZone(ZoneId.of("Europe/London")).format(dateTimeFormatter)

  @BeforeEach
  fun setup() {
    repo.deleteAll()
    fmsResultRepository.deleteAll()

    val mockUserCohort = HmppsUserCaseloadResponse(
      "mockUser",
      true,
      "mock account",
      HmppsCaseload("ACI", "ALTCOURSE_PRISON"),
      emptyList(),
    )
    manageUserApi.stubUserActiveCaseLoad(mockUserCohort)
  }

  @Nested
  @DisplayName("POST /api/orders")
  inner class PostOrders {
    @Test
    fun `It should should create an order with type REQUEST if no type provided`() {
      val order = webTestClient.post()
        .uri("/api/orders")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(order.id).isNotNull()
      assertThat(order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(order.type).isEqualTo(RequestType.REQUEST)
      assertThat(order.username).isEqualTo(testUser)
      assertThat(order.lastUpdatedBy).isEqualTo(testUserFullName)
      assertThat(order.isSentencingAct).isNull()
      assertThat(repo.findById(order.id).orElseThrow().isSentencingAct).isNull()

      val statusUpdate = statusUpdateRepo.findAllByOrderId(order.id).single()
      assertThat(statusUpdate.orderVersionId).isEqualTo(order.versionId)
      assertThat(statusUpdate.orderVersionType).isEqualTo(RequestType.REQUEST)
      assertThat(statusUpdate.status).isEqualTo(ProcessingStatus.CREATED)
      assertThat(statusUpdate.statusUpdatedBy).isEqualTo(testUserFullName)
    }

    @Test
    fun `It should create an order with type VARIATION`() {
      val order = webTestClient.post()
        .uri("/api/orders")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "type": "VARIATION"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(order.id).isNotNull()
      assertThat(order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(order.type).isEqualTo(RequestType.VARIATION)
      assertThat(order.username).isEqualTo(testUser)
      assertThat(order.lastUpdatedBy).isEqualTo(testUserFullName)
      assertThat(order.isSentencingAct).isNull()
      assertThat(repo.findById(order.id).orElseThrow().isSentencingAct).isNull()
    }
  }

  @Nested
  @DisplayName("POST /api/orders/{orderId}/amend - copy as variation")
  inner class PostVariation {
    @Test
    fun `accepted FMS state allows a variation`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      stubCaseState(order, CaseState.AWAITING_VALIDATION)

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderAmendmentDto>()
        .returnResult()
        .responseBody!!

      assertThat(result.outcome).isEqualTo(ProcessingStatus.ACCEPTED)
      assertThat(result.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(result.order.type).isEqualTo(RequestType.VARIATION)
    }

    @ParameterizedTest
    @EnumSource(value = CaseState::class, names = ["NEW", "OPEN"])
    fun `FMS processing states return conflict with a machine readable error code`(caseState: CaseState) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      stubCaseState(order, caseState)

      val error = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectBody<ErrorResponse>()
        .returnResult()
        .responseBody!!

      assertThat(error.errorCode).isEqualTo("ORDER_CASE_STILL_PROCESSING")
    }

    @ParameterizedTest
    @ValueSource(strings = ["REQUEST", "VARIATION"])
    fun `rejected orders automatically create a replacement version`(requestType: RequestType) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED, requestType = requestType)

      val replacement = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderAmendmentDto>()
        .returnResult().responseBody!!

      assertThat(replacement.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(replacement.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(replacement.order.type).isEqualTo(
        if (requestType == RequestType.REQUEST) RequestType.AMEND_ORIGINAL_REQUEST else RequestType.VARIATION,
      )
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(2)
    }

    @Test
    fun `UNKNOWN FMS state locks a submitted order`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      stubCaseState(order, CaseState.UNKNOWN)

      val error = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectBody(ErrorResponse::class.java)
        .returnResult()
        .responseBody!!

      assertThat(error.errorCode).isEqualTo("ORDER_CASE_STILL_PROCESSING")
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(1)
    }

    @Test
    fun `A variation of a legacy order retains its missing Sentencing Act flag`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      order.isSentencingAct = null
      repo.save(order)

      val variationOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(variationOrder.order.isSentencingAct).isNull()
      assertThat(repo.findById(order.id).orElseThrow().isSentencingAct).isNull()
    }

    @Test
    fun `It should should create an order version with type VARIATION`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      val variationOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation(username = "AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(variationOrder.order.id).isNotNull()
      assertThat(variationOrder.order.id).isEqualTo(order.id)
      assertThat(variationOrder.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(variationOrder.order.type).isEqualTo(RequestType.VARIATION)
      assertThat(variationOrder.order.username).isEqualTo(testUser)
      assertThat(variationOrder.order.lastUpdatedBy).isEqualTo(testUserFullName)
    }

    @Test
    fun `A new id and variationId should be assigned to the new variation order`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      val variationOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(variationOrder.order.deviceWearer!!.id).isNotEqualTo(order.deviceWearer!!.id)
      assertThat(variationOrder.order.deviceWearer.versionId).isNotEqualTo(order.deviceWearer!!.versionId)
    }

    @Test
    fun `Only relevant details are copied`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      val variationOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(variationOrder.order.deviceWearer)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "dateOfBirth",
          "version",
        )
        .isEqualTo(order.deviceWearer)

      assertThat(variationOrder.order.contactDetails)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "version",
        )
        .isEqualTo(order.contactDetails)

      assertThat(variationOrder.order.interestedParties)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "version",
          "notifyingOrganisation",
          "notifyingOrganisationName",
          "notifyingOrganisationEmail",
        )
        .isEqualTo(order.interestedParties)

      assertThat(variationOrder.order.interestedParties?.notifyingOrganisation).isNull()
      assertThat(variationOrder.order.interestedParties?.notifyingOrganisationName).isNull()
      assertThat(variationOrder.order.interestedParties?.notifyingOrganisationEmail).isNull()

      assertThat(variationOrder.order.addresses)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "version",
        )
        .isEqualTo(order.addresses)

      assertThat(variationOrder.order.monitoringConditions)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "startDate",
          "endDate",
          "version",
        )
        .isEqualTo(order.monitoringConditions)

      val copiedRisk = variationOrder.order.installationAndRisk
      assertThat(copiedRisk).isNotNull()
      assertThat(copiedRisk?.id).isNotEqualTo(order.installationAndRisk?.id)
      assertThat(copiedRisk?.versionId).isEqualTo(variationOrder.order.versionId)
      assertThat(copiedRisk)
        .usingRecursiveComparison()
        .ignoringFields("id", "versionId", "version")
        .isEqualTo(order.installationAndRisk)
    }

    @Test
    fun `It refuses an amendment of an existing draft`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.IN_PROGRESS)
      val existingVersionCount = order.versions.size

      val error = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation(username = "AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectBody(ErrorResponse::class.java)
        .returnResult()
        .responseBody!!

      assertThat(error.errorCode).isEqualTo("ORDER_VERSION_NOT_AVAILABLE")
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(existingVersionCount)
    }

    @Test
    fun `Variation does not copy over the risk check answer`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      order.detailsOfInstallation = DetailsOfInstallation(
        versionId = order.getCurrentVersion().id,
        riskCategory = arrayOf("THREATS_OF_VIOLENCE"),
        riskCheck = YesNoUnknown.YES,
      )
      repo.save(order)

      val variationOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(variationOrder.order.detailsOfInstallation?.riskCategory).containsExactly("THREATS_OF_VIOLENCE")
      assertThat(variationOrder.order.detailsOfInstallation?.riskCheck).isNull()
    }
  }

  @Nested
  @DisplayName("Merged amendment contract")
  inner class AmendmentContract {
    @Test
    fun `bodyless POST automatically creates an amendment for a locally rejected order`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED)

      val response = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderAmendmentDto>()
        .returnResult().responseBody!!

      assertThat(response.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(response.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(2)
    }

    @Test
    fun `authentication and create-order role are required`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED)

      amendmentRequest(order.id)
        .exchange().expectStatus().isForbidden
      amendmentRequest(order.id)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange().expectStatus().isForbidden

      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(1)
    }

    @Test
    fun `missing orders return not found`() {
      amendmentRequest(UUID.randomUUID())
        .headers(setAuthorisation())
        .exchange().expectStatus().isNotFound
    }

    @Test
    fun `inaccessible orders remain forbidden`() {
      val order = createOrder("AUTH_ADM")

      amendmentRequest(order.id)
        .headers(setAuthorisation("AUTH_ADM_2"))
        .exchange().expectStatus().isForbidden

      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(1)
    }

    @Test
    fun `accepted orders automatically create variations and persist an accepted outcome`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      val response = amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
        .expectBody<OrderAmendmentDto>().returnResult().responseBody!!

      assertThat(response.outcome).isEqualTo(ProcessingStatus.ACCEPTED)
      assertThat(response.order.type).isEqualTo(RequestType.VARIATION)
      val persisted = repo.findById(order.id).orElseThrow()
      assertThat(persisted.versions).hasSize(2)
      assertThat(
        statusUpdateRepo.findAllByOrderId(order.id).filter { it.orderVersionId == order.versionId }.map { it.status },
      ).containsExactly(ProcessingStatus.ACCEPTED)
      val history = getStatusUpdates(order.id)
      val created = history.single { it.status == ProcessingStatus.VERSION_CREATED }
      assertThat(created.orderVersionId).isEqualTo(response.order.versionId)
      assertThat(created.orderVersionType).isEqualTo(RequestType.VARIATION)
      assertThat(created.statusUpdatedBy).isEqualTo(testUserFullName)
      assertThat(history.single { it.status == ProcessingStatus.ACCEPTED }.statusUpdatedBy)
        .isEqualTo("The Electronic Monitoring Service (EMS)")
    }

    @Test
    fun `submitted rejected outcomes automatically create rejected amendments`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      stubCaseState(order, CaseState.CLOSED)

      val response = amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
        .expectBody<OrderAmendmentDto>().returnResult().responseBody!!

      assertThat(response.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(response.order.type).isEqualTo(RequestType.AMEND_ORIGINAL_REQUEST)
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(2)
    }

    @Test
    fun `POST rechecks eligibility rather than trusting an earlier GET`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      webTestClient.get().uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
        .expectBody<OrderDto>().consumeWith { assertThat(it.responseBody?.canAmend).isTrue() }
      stubCaseState(order, CaseState.OPEN)

      amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT)

      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(1)
    }

    @Test
    fun `a repeated amendment cannot create a second draft`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED)

      amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
      amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT)

      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(2)
    }
  }

  @Nested
  @DisplayName("POST /api/orders/amend-order")
  inner class PostAmendOrder {
    @ParameterizedTest(name = "It should should create an order version with type - {0} -> {1}")
    @ArgumentsSource(AmendOrderArgumentsProvider::class)
    fun `It should should create an order version with type VARIATION`(
      dtoType: ServiceRequestType,
      saveType: RequestType,
    ) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      val variationOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend-order")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
            "type": "$dtoType"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation(username = "AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(variationOrder.id).isNotNull()
      assertThat(variationOrder.id).isEqualTo(order.id)
      assertThat(variationOrder.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(variationOrder.type).isEqualTo(saveType)
      assertThat(variationOrder.deviceWearer!!.id).isNotEqualTo(order.deviceWearer!!.id)
      assertThat(variationOrder.deviceWearer.versionId).isNotEqualTo(order.deviceWearer!!.versionId)
      assertThat(variationOrder.username).isEqualTo(testUser)
      assertThat(variationOrder.lastUpdatedBy).isEqualTo(testUserFullName)
    }

    @Test
    fun `Details about the device wearer and order should be copied from the original order`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      val variationOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend-order")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
            "type": "VARIATION"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(variationOrder.deviceWearer)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "dateOfBirth",
          "version",
        )
        .isEqualTo(order.deviceWearer)

      assertThat(variationOrder.contactDetails)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "version",
        )
        .isEqualTo(order.contactDetails)

      assertThat(variationOrder.interestedParties)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "version",
          "notifyingOrganisation",
          "notifyingOrganisationName",
          "notifyingOrganisationEmail",
        )
        .isEqualTo(order.interestedParties)
      assertThat(variationOrder.interestedParties?.notifyingOrganisation).isNull()
      assertThat(variationOrder.interestedParties?.notifyingOrganisationName).isNull()
      assertThat(variationOrder.interestedParties?.notifyingOrganisationEmail).isNull()

      assertThat(variationOrder.addresses)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "version",
        )
        .isEqualTo(order.addresses)

      assertThat(variationOrder.monitoringConditions)
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .ignoringFields(
          "id",
          "versionId",
          "startDate",
          "endDate",
          "version",
        )
        .isEqualTo(order.monitoringConditions)
    }

    @Test
    fun `It creates an amended draft from an existing draft`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.IN_PROGRESS)
      val existingVersion = order.getCurrentVersion()
      val existingVersionCount = order.versions.size

      val amendedOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend-order")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
            "type": "VARIATION"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation(username = "AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(amendedOrder.id).isEqualTo(order.id)
      assertThat(amendedOrder.versionId).isNotEqualTo(existingVersion.id)
      assertThat(amendedOrder.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(amendedOrder.type).isEqualTo(RequestType.VARIATION)
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(existingVersionCount + 1)
    }

    @Test
    fun `It creates a selected service-request version from a locally rejected variation`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED, requestType = RequestType.VARIATION)

      val amendedOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend-order")
        .contentType(MediaType.APPLICATION_JSON)
        .body(BodyInserters.fromValue("""{"type":"REINSTALL_DEVICE"}"""))
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderDto>()
        .returnResult().responseBody!!

      assertThat(amendedOrder.id).isEqualTo(order.id)
      assertThat(amendedOrder.versionId).isNotEqualTo(order.versionId)
      assertThat(amendedOrder.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(amendedOrder.type).isEqualTo(RequestType.REINSTALL_DEVICE)
      val persisted = repo.findById(order.id).orElseThrow()
      assertThat(persisted.versions).hasSize(2)
      assertThat(persisted.versions.first().status).isEqualTo(OrderStatus.REJECTED)
      assertThat(persisted.versions.first().type).isEqualTo(RequestType.VARIATION)
    }

    @Test
    fun `It creates a selected service-request version when FMS rejected a submitted variation`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED, requestType = RequestType.VARIATION)
      stubCaseState(order, CaseState.CANCELLED)

      val amendedOrder = webTestClient.post()
        .uri("/api/orders/${order.id}/amend-order")
        .contentType(MediaType.APPLICATION_JSON)
        .body(BodyInserters.fromValue("""{"type":"REINSTALL_DEVICE"}"""))
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderDto>()
        .returnResult().responseBody!!

      assertThat(amendedOrder.type).isEqualTo(RequestType.REINSTALL_DEVICE)
      assertThat(amendedOrder.status).isEqualTo(OrderStatus.IN_PROGRESS)
      val persisted = repo.findById(order.id).orElseThrow()
      assertThat(persisted.versions).hasSize(2)
      assertThat(persisted.versions.first().status).isEqualTo(OrderStatus.SUBMITTED)
      assertThat(
        statusUpdateRepo.findAllByOrderId(order.id).filter { it.orderVersionId == order.versionId }.map { it.status },
      ).containsExactly(ProcessingStatus.REJECTED)
    }

    @Test
    fun `It refuses service-request versions for a rejected original request`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED, requestType = RequestType.REQUEST)

      webTestClient.post()
        .uri("/api/orders/${order.id}/amend-order")
        .contentType(MediaType.APPLICATION_JSON)
        .body(BodyInserters.fromValue("""{"type":"REINSTALL_DEVICE"}"""))
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.CONFLICT)
        .expectBody<ErrorResponse>()
        .consumeWith { assertThat(it.responseBody?.errorCode).isEqualTo("ORDER_CASE_REJECTED") }

      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(1)
    }

    @Test
    fun `It return bad request when type is missing`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.IN_PROGRESS)

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/amend-order")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "type":null
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation(username = "AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList(ValidationError::class.java)
        .returnResult()

      val error = result.responseBody!!

      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("type", "Select why you are making changes to the form"),
      )
    }
  }

  @Nested
  @DisplayName("Changing a past-dated order as a probation user")
  inner class ChangePastDatedOrderAsProbationUser {
    private val probationUser = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PROBATION")

    private fun createSubmittedOrder(startDate: ZonedDateTime): Order {
      val versionId = UUID.randomUUID()
      val order = TestUtilities.createReadyToSubmitOrder(
        versionId = versionId,
        status = OrderStatus.SUBMITTED,
        startDate = startDate,
        endDate = ZonedDateTime.now().plusMonths(6),
        tags = "PRISON",
        documents = listOf(DocumentType.LICENCE, DocumentType.COURT_ORDER, DocumentType.PHOTO_ID)
          .map {
            AdditionalDocument(
              versionId = versionId,
              fileName = "$it.pdf",
              fileType = it,
              documentId = UUID.randomUUID(),
            )
          }
          .toMutableList(),
      )
      order.orderParameters!!.haveCourtOrder = true
      order.orderParameters!!.haveLicence = true
      val result = fmsResultRepository.save(
        FmsSubmissionResult(
          orderId = order.id,
          strategy = FmsSubmissionStrategyKind.ORDER,
          orderSource = FmsOrderSource.CEMO,
          deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = "case-${UUID.randomUUID()}"),
        ),
      )
      order.fmsResultId = result.id
      return repo.save(order)
    }

    @Test
    fun `The licence is not carried into the change and the user must say whether a new one is needed`() {
      val order = createSubmittedOrder(startDate = ZonedDateTime.now().minusMonths(1))
      stubCaseState(order, CaseState.AWAITING_VALIDATION)

      val change = webTestClient.post()
        .uri("/api/orders/${order.id}/amend")
        .headers(setAuthorisation(roles = probationUser))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!.order

      assertThat(change.additionalDocuments.map { it.fileType })
        .containsExactly(DocumentType.COURT_ORDER)
      assertThat(change.orderParameters?.haveCourtOrder).isTrue()
      assertThat(change.orderParameters?.haveLicence).isNull()
      assertThat(change.orderParameters?.havePhoto).isFalse()
      val persistedOrder = repo.findById(order.id).orElseThrow()
      assertThat(persistedOrder.additionalDocuments.map { it.fileType }).containsExactly(DocumentType.COURT_ORDER)
      assertThat(persistedOrder.versions.first().additionalDocuments.map { it.fileType })
        .containsExactlyInAnyOrder(DocumentType.LICENCE, DocumentType.COURT_ORDER, DocumentType.PHOTO_ID)
    }

    @Test
    fun `A change is complete without a licence when the user says a new one is not needed`() {
      val versionId = UUID.randomUUID()
      val change = TestUtilities.createReadyToSubmitOrder(
        versionId = versionId,
        requestType = RequestType.VARIATION,
        documents = mutableListOf(
          AdditionalDocument(versionId = versionId, fileType = DocumentType.PHOTO_ID, documentId = UUID.randomUUID()),
        ),
      )
      change.orderParameters!!.haveLicence = false
      repo.save(change)

      val result = webTestClient.get()
        .uri("/api/orders/${change.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(result.isValid).isTrue()
    }
  }

  @Nested
  @DisplayName("POST /api/orders/{orderId}/amend - rejected order")
  inner class AmendRejectedOrder {
    @ParameterizedTest
    @ValueSource(strings = ["REQUEST", "VARIATION"])
    fun `returned orders can create replacements regardless of FMS case state`(requestType: RequestType) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED, requestType = requestType)
      val rejectedVersion = order.getCurrentVersion()
      val rejectedVersionBefore = webTestClient.get()
        .uri("/api/orders/${order.id}/versions/${rejectedVersion.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderDto>()
        .returnResult().responseBody!!

      val replacement = amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderAmendmentDto>()
        .returnResult().responseBody!!

      assertThat(replacement.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(replacement.order.id).isEqualTo(order.id)
      assertThat(replacement.order.versionId).isNotEqualTo(rejectedVersion.id)
      assertThat(replacement.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(replacement.order.type).isEqualTo(
        if (requestType == RequestType.REQUEST) RequestType.AMEND_ORIGINAL_REQUEST else RequestType.VARIATION,
      )
      assertThat(replacement.order.username).isEqualTo(testUser)
      assertThat(replacement.order.lastUpdatedBy).isEqualTo(testUserFullName)
      val persistedOrder = repo.findById(order.id).orElseThrow()
      assertThat(persistedOrder.versions).hasSize(2)
      assertThat(persistedOrder.getCurrentVersion().id).isEqualTo(replacement.order.versionId)
      assertThat(persistedOrder.getCurrentVersion().versionId).isEqualTo(rejectedVersion.versionId + 1)
      val persistedRejectedVersion = persistedOrder.versions.single { it.id == rejectedVersion.id }
      assertThat(persistedRejectedVersion.status).isEqualTo(OrderStatus.REJECTED)
      assertThat(persistedRejectedVersion.type).isEqualTo(requestType)
      assertThat(persistedOrder.versions.count { it.status == OrderStatus.IN_PROGRESS }).isEqualTo(1)

      val rejectedVersionAfter = webTestClient.get()
        .uri("/api/orders/${order.id}/versions/${rejectedVersion.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderDto>()
        .returnResult().responseBody!!
      assertThat(rejectedVersionAfter)
        .usingRecursiveComparison()
        .isEqualTo(rejectedVersionBefore)
    }

    @ParameterizedTest
    @EnumSource(value = CaseState::class, names = ["NEW", "OPEN"])
    fun `submitted orders with processing FMS cases cannot create replacements`(caseState: CaseState) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      stubCaseState(order, caseState)

      val error = amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.CONFLICT)
        .expectBody<ErrorResponse>()
        .returnResult().responseBody!!

      assertThat(error.errorCode).isEqualTo("ORDER_CASE_STILL_PROCESSING")
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(1)
    }

    @Test
    fun `rejected orders can create replacements without a stored FMS case state`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED)

      val replacement = amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderAmendmentDto>()
        .returnResult().responseBody!!

      assertThat(replacement.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(replacement.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(2)
    }

    @Test
    fun `It should create a variation version for a rejected change order`() {
      val order = createAndPersistPopulatedOrder(
        status = OrderStatus.SUBMITTED,
        requestType = RequestType.VARIATION,
      )
      stubCaseState(order, CaseState.CANCELLED)

      val amendedOrder = amendmentRequest(order.id)
        .headers(setAuthorisation(username = "AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(amendedOrder.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(amendedOrder.order.id).isEqualTo(order.id)
      assertThat(amendedOrder.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(amendedOrder.order.type).isEqualTo(RequestType.VARIATION)
      assertThat(amendedOrder.order.username).isEqualTo(testUser)
      assertThat(amendedOrder.order.lastUpdatedBy).isEqualTo(testUserFullName)
      val updatedOrder = repo.findById(order.id).orElseThrow()
      assertThat(updatedOrder.versions).hasSize(2)
      assertThat(updatedOrder.versions.first().status).isEqualTo(OrderStatus.SUBMITTED)
      assertThat(updatedOrder.versions.first().type).isEqualTo(RequestType.VARIATION)
      assertThat(
        statusUpdateRepo.findAllByOrderId(order.id).filter { it.orderVersionId == order.versionId }.map { it.status },
      ).containsExactly(ProcessingStatus.REJECTED)
    }

    @ParameterizedTest
    @EnumSource(value = CaseState::class, names = ["OPEN", "AWAITING_VALIDATION", "RESOLVED"])
    fun `accepted change orders create a variation with an accepted outcome`(caseState: CaseState) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED, requestType = RequestType.VARIATION)
      stubCaseState(order, caseState)

      val amendedOrder = amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderAmendmentDto>()
        .returnResult().responseBody!!

      assertThat(amendedOrder.outcome).isEqualTo(ProcessingStatus.ACCEPTED)
      assertThat(amendedOrder.order.id).isEqualTo(order.id)
      assertThat(amendedOrder.order.type).isEqualTo(RequestType.VARIATION)
      assertThat(amendedOrder.order.status).isEqualTo(OrderStatus.IN_PROGRESS)
      val updatedOrder = repo.findById(order.id).orElseThrow()
      assertThat(updatedOrder.versions).hasSize(2)
      assertThat(updatedOrder.versions.first().status).isEqualTo(OrderStatus.SUBMITTED)
      assertThat(
        statusUpdateRepo.findAllByOrderId(order.id).filter { it.orderVersionId == order.versionId }.map { it.status },
      ).containsExactly(ProcessingStatus.ACCEPTED)
    }

    @Test
    fun `a closed FMS case does not allow amendment of a submitted variation`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED, requestType = RequestType.VARIATION)
      stubCaseState(order, CaseState.CLOSED)

      val error = amendmentRequest(order.id)
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.CONFLICT)
        .expectBody<ErrorResponse>()
        .returnResult().responseBody!!

      assertThat(error.errorCode).isEqualTo("ORDER_CASE_STILL_PROCESSING")
      val persistedOrder = repo.findById(order.id).orElseThrow()
      assertThat(persistedOrder.versions).hasSize(1)
      assertThat(statusUpdateRepo.findAllByOrderId(order.id)).isEmpty()
    }

    @ParameterizedTest
    @EnumSource(value = CaseState::class, names = ["CANCELLED", "CLOSED", "RESOLVED"])
    fun `It should create a new-order version for a rejected new order`(caseState: CaseState) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED, requestType = RequestType.REQUEST)
      stubCaseState(order, caseState)

      val amendedOrder = amendmentRequest(order.id)
        .headers(setAuthorisation(username = "AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderAmendmentDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(amendedOrder.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(amendedOrder.order.id).isEqualTo(order.id)
      assertThat(amendedOrder.order.type).isEqualTo(RequestType.AMEND_ORIGINAL_REQUEST)
      assertThat(repo.findById(order.id).orElseThrow().versions).hasSize(2)
    }
  }

  @Nested
  @DisplayName("GET /api/orders")
  inner class GetOrders {
    @Test
    fun `It should return orders when no searchTerm is provided`() {
      createOrder("AUTH_ADM")
      val benchMarkClient = webTestClient.mutate().responseTimeout(java.time.Duration.ofMillis(30000)).build()

      benchMarkClient.get()
        .uri("/api/orders")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).hasSize(1) }
    }

    @Test
    fun `It should return orders when an empty searchTerm is provided`() {
      createOrder("AUTH_ADM")

      webTestClient.get()
        .uri("/api/orders?searchTerm=")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderInformationPageDto::class.java)
        .consumeWith { assertThat(it.responseBody?.content).hasSize(1) }
    }

    @Test
    fun `It should return orders where the firstName matches the searchTerm`() {
      val order = createOrder("AUTH_ADM")

      // Create the device wearer
      webTestClient.put()
        .uri("/api/orders/${order.id}/device-wearer")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "firstName": "John",
              "lastName": "Smith",
              "alias": "",
              "adultAtTimeOfInstallation": "false",
              "sex": "MALE",
              "gender": "MALE",
              "dateOfBirth": "2024-01-01T00:00:00.000Z",
              "disabilities": "",
              "interpreterRequired": true,
              "language": "French"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk

      webTestClient.get()
        .uri("/api/orders?searchTerm=John")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).hasSize(1) }
    }

    @Test
    fun `It should return orders where the lastName matches the searchTerm`() {
      val order = createOrder("AUTH_ADM")

      // Create the device wearer
      webTestClient.put()
        .uri("/api/orders/${order.id}/device-wearer")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "firstName": "John",
              "lastName": "Smith",
              "alias": "",
              "adultAtTimeOfInstallation": "false",
              "sex": "MALE",
              "gender": "MALE",
              "dateOfBirth": "2024-01-01T00:00:00.000Z",
              "disabilities": "",
              "interpreterRequired": true,
              "language": "French"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk

      webTestClient.get()
        .uri("/api/orders?searchTerm=Smith")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).hasSize(1) }
    }

    @Test
    fun `It should return orders where the firstName matches the searchTerm with different casing`() {
      val order = createOrder("AUTH_ADM")

      // Create the device wearer
      webTestClient.put()
        .uri("/api/orders/${order.id}/device-wearer")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "firstName": "John",
              "lastName": "Smith",
              "alias": "",
              "adultAtTimeOfInstallation": "false",
              "sex": "MALE",
              "gender": "MALE",
              "dateOfBirth": "2024-01-01T00:00:00.000Z",
              "disabilities": "",
              "interpreterRequired": true,
              "language": "French"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk

      webTestClient.get()
        .uri("/api/orders?searchTerm=john")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).hasSize(1) }
    }

    @Test
    fun `It should return orders where the lastName matches the searchTerm with different casing`() {
      val order = createOrder("AUTH_ADM")

      // Create the device wearer
      webTestClient.put()
        .uri("/api/orders/${order.id}/device-wearer")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "firstName": "John",
              "lastName": "Smith",
              "alias": "",
              "adultAtTimeOfInstallation": "false",
              "sex": "MALE",
              "gender": "MALE",
              "dateOfBirth": "2024-01-01T00:00:00.000Z",
              "disabilities": "",
              "interpreterRequired": true,
              "language": "French"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk

      webTestClient.get()
        .uri("/api/orders?searchTerm=smith")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).hasSize(1) }
    }

    @Test
    fun `It should return orders where the first and last names match`() {
      val order = createOrder("AUTH_ADM")

      // Create the device wearer
      webTestClient.put()
        .uri("/api/orders/${order.id}/device-wearer")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "firstName": "John",
              "lastName": "Smith",
              "alias": "",
              "adultAtTimeOfInstallation": "false",
              "sex": "MALE",
              "gender": "MALE",
              "dateOfBirth": "2024-01-01T00:00:00.000Z",
              "disabilities": "",
              "interpreterRequired": true,
              "language": "French"
            }
            """.trimIndent(),
          ),
        )
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk

      webTestClient.get()
        .uri("/api/orders?searchTerm=john smith")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).hasSize(1) }
    }

    @Test
    fun `should return orders in cohort`() {
      val order = createStoredOrder()

      order.deviceWearer = DeviceWearer(
        versionId = order.versionId,
        firstName = "John",
        lastName = "Smith",
        adultAtTimeOfInstallation = false,
        sex = "MALE",
        gender = "MALE",
        dateOfBirth = ZonedDateTime.now(),
        interpreterRequired = true,
      )
      order.tags = "PRISON,ALTCOURSE_PRISON"
      order.status = OrderStatus.SUBMITTED
      repo.save(order)

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john")
        .headers(setAuthorisation("AUTH_ADM", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(1)
    }

    @Test
    fun `should not return orders not in cohort`() {
      val order = createStoredOrder()

      order.deviceWearer = DeviceWearer(
        versionId = order.versionId,
        firstName = "John",
        lastName = "Smith",
        adultAtTimeOfInstallation = false,
        sex = "MALE",
        gender = "MALE",
        dateOfBirth = ZonedDateTime.now(),
        interpreterRequired = true,
      )
      order.tags = "Probation"
      order.status = OrderStatus.SUBMITTED
      repo.save(order)

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john")
        .headers(setAuthorisation("AUTH_ADM", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList<OrderInformationDto>()
        .hasSize(0)
    }

    @Test
    fun `It should only return orders belonging to user`() {
      createOrder("AUTH_ADM")
      createOrder("AUTH_ADM")
      createOrder("AUTH_ADM_2")

      webTestClient.get()
        .uri("/api/orders")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).hasSize(2) }
    }
  }

  @Nested
  @DisplayName("GET /api/orders/search")
  inner class SearchOrders {
    @ParameterizedTest(name = "It should return order that matches {0}")
    @ValueSource(
      strings = [
        "John",
        "Smith",
        "john smith",
        "nomisId",
        "pncId",
        "deliusId",
        "prisonNumber",
        "homeOfficeReferenceNumber",
        "courtCaseReferenceNumber",
        "complianceAndEnforcementPersonReference",
        "john", "nomisId",
        "john", "prisonNumber", "smith",
      ],
    )
    fun `Can search for orders given a valid search term`(searchTerm: String) {
      createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED, tags = "PRISON,ALTCOURSE_PRISON")

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=$searchTerm")
        .headers(setAuthorisation("AUTH_ADM", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(1)
    }

    @Test
    fun `Should not return the order if only part of the keyword matches`() {
      createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john invalidNomisId")
        .headers(setAuthorisation("SOME_OTHER_USER"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(0)
    }

    @Test
    fun `It should return orders created by a different user`() {
      createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED, tags = "PRISON,ALTCOURSE_PRISON")

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john smith")
        .headers(setAuthorisation("SOME_OTHER_USER", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(1)
    }

    @Test
    fun `It should not return draft order created by a different user in a different prison`() {
      createAndPersistPopulatedOrder(status = OrderStatus.IN_PROGRESS, ownerCohort = "ALTCOURSE_PRISON")

      val mockUserCohort = HmppsUserCaseloadResponse(
        "mockUser",
        true,
        "mock account",
        HmppsCaseload("WLI", "WAYLAND_PRISON"),
        emptyList(),
      )
      manageUserApi.stubUserActiveCaseLoad(mockUserCohort)
      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john smith")
        .headers(setAuthorisation("SOME_OTHER_USER", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(0)
    }

    @Test
    fun `It should not return draft order created by a different user in a different cohort`() {
      createAndPersistPopulatedOrder(status = OrderStatus.IN_PROGRESS, ownerCohort = "PROBATION")

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john smith")
        .headers(setAuthorisation("SOME_OTHER_USER", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(0)
    }

    @Test
    fun `It should return draft order created by a different user in the same cohort`() {
      createAndPersistPopulatedOrder(status = OrderStatus.IN_PROGRESS, ownerCohort = "ALTCOURSE_PRISON")

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john smith")
        .headers(setAuthorisation("SOME_OTHER_USER", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(1)
    }

    @Test
    fun `It should not return order with error status`() {
      createAndPersistPopulatedOrder(status = OrderStatus.ERROR, ownerCohort = "ALTCOURSE_PRISON")

      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john smith")
        .headers(setAuthorisation("SOME_OTHER_USER", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(0)
    }

    @Test
    fun `It should only return submitted and draft orders`() {
      createAndPersistPopulatedOrder(status = OrderStatus.IN_PROGRESS, ownerCohort = "ALTCOURSE_PRISON")
      createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED, tags = "PRISON,ALTCOURSE_PRISON")
      createAndPersistPopulatedOrder(status = OrderStatus.ERROR, ownerCohort = "ALTCOURSE_PRISON")
      webTestClient.get()
        .uri("/api/orders/search?searchTerm=john smith")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList(OrderSearchResultDto::class.java)
        .hasSize(2)
    }
  }

  @Nested
  @DisplayName("GET /api/orders")
  inner class ListOrders {
    @Test
    fun `Should return the monitoring start date`() {
      val order = TestUtilities.createReadyToSubmitOrder(
        startDate = mockStartDate,
        endDate = mockEndDate,
      )
      repo.save(order)

      val result = webTestClient.get()
        .uri("/api/orders")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .returnResult().responseBody

      assertThat(result!!.content.first().monitoringConditions?.startDate).isEqualTo(mockStartDate)
    }

    @Test
    fun `Should only return the most recent order version`() {
      val order = TestUtilities.createReadyToSubmitOrder(
        startDate = mockStartDate,
        endDate = mockEndDate,
      )
      val versionId1 = UUID.randomUUID()
      val versionId2 = UUID.randomUUID()
      order.versions.add(
        OrderVersion(
          id = versionId1,
          username = "AUTH_ADM",
          status = OrderStatus.ERROR,
          type = RequestType.REQUEST,
          orderId = order.id,
          versionId = 2,
          deviceWearer = DeviceWearer(versionId = versionId1, firstName = "John", lastName = "Smith"),
          dataDictionaryVersion = DataDictionaryVersion.DDV4,
        ),
      )
      order.versions.add(
        OrderVersion(
          id = versionId2,
          username = "AUTH_ADM",
          status = OrderStatus.IN_PROGRESS,
          type = RequestType.REQUEST,
          orderId = order.id,
          versionId = 3,
          deviceWearer = DeviceWearer(versionId = versionId2, firstName = "John", lastName = "Smith"),
          dataDictionaryVersion = DataDictionaryVersion.DDV4,
        ),
      )

      repo.save(order)

      val result = webTestClient.get()
        .uri("/api/orders")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .returnResult().responseBody

      assertThat(result!!.content.first().versionId).isEqualTo(versionId2)
    }

    @Test
    fun `Should not return Submitted orders`() {
      createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      webTestClient.get()
        .uri("/api/orders")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderInformationPageDto>()
        .consumeWith { assertThat(it.responseBody?.content).isEmpty() }
    }

    @Test
    fun `Home Office users receive bounded Home Office orders with continuation metadata`() {
      val firstOrder = TestUtilities.createReadyToSubmitOrder(
        ownerCohort = "HOME_OFFICE",
        startDate = ZonedDateTime.parse("2030-01-01T00:00:00Z"),
      )
      val secondOrder = TestUtilities.createReadyToSubmitOrder(
        ownerCohort = "HOME_OFFICE",
        startDate = ZonedDateTime.parse("2030-02-01T00:00:00Z"),
      )
      firstOrder.lastUpdatedDateTime = OffsetDateTime.parse("2026-01-01T00:00:00Z")
      secondOrder.lastUpdatedDateTime = OffsetDateTime.parse("2026-01-02T00:00:00Z")
      repo.saveAll(listOf(firstOrder, secondOrder))

      val firstPage = webTestClient.get()
        .uri("/api/orders?view=HOME_OFFICE_ORDERS&page=0&size=1")
        .headers(setAuthorisation(roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_EM_CEMO_HOME_OFFICE")))
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderInformationPageDto>()
        .returnResult().responseBody!!

      assertThat(firstPage.content).hasSize(1)
      assertThat(firstPage.content.first().id).isEqualTo(firstOrder.id)
      assertThat(firstPage.page).isZero()
      assertThat(firstPage.size).isEqualTo(1)
      assertThat(firstPage.hasNext).isTrue()

      val secondPage = webTestClient.get()
        .uri("/api/orders?view=HOME_OFFICE_ORDERS&page=1&size=1")
        .headers(setAuthorisation(roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_EM_CEMO_HOME_OFFICE")))
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderInformationPageDto>()
        .returnResult().responseBody!!

      assertThat(secondPage.content).hasSize(1)
      assertThat(secondPage.content.first().id).isEqualTo(secondOrder.id)
      assertThat(secondPage.hasNext).isFalse()
    }

    @Test
    fun `Home Office view filters by owner cohort and latest eligible status`() {
      val inProgressOrder = TestUtilities.createReadyToSubmitOrder(ownerCohort = "HOME_OFFICE")
      val rejectedOrder = TestUtilities.createReadyToSubmitOrder(ownerCohort = "HOME_OFFICE")
        .apply { status = OrderStatus.REJECTED }
      val submittedOrder = TestUtilities.createReadyToSubmitOrder(ownerCohort = "HOME_OFFICE")
        .apply { status = OrderStatus.SUBMITTED }
      val otherCohortOrder = TestUtilities.createReadyToSubmitOrder(ownerCohort = "PROBATION")
      val orderWithIneligibleLatestVersion = TestUtilities.createReadyToSubmitOrder(ownerCohort = "HOME_OFFICE")
      val latestVersionId = UUID.randomUUID()
      orderWithIneligibleLatestVersion.versions.add(
        OrderVersion(
          id = latestVersionId,
          orderId = orderWithIneligibleLatestVersion.id,
          versionId = 1,
          username = "AUTH_ADM",
          status = OrderStatus.SUBMITTED,
          type = RequestType.REQUEST,
          dataDictionaryVersion = DataDictionaryVersion.DDV4,
          ownerCohort = "HOME_OFFICE",
        ),
      )
      repo.saveAll(
        listOf(inProgressOrder, rejectedOrder, submittedOrder, otherCohortOrder, orderWithIneligibleLatestVersion),
      )

      val page = webTestClient.get()
        .uri("/api/orders?view=HOME_OFFICE_ORDERS&size=10")
        .headers(setAuthorisation(roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_EM_CEMO_HOME_OFFICE")))
        .exchange()
        .expectStatus().isOk
        .expectBody<OrderInformationPageDto>()
        .returnResult().responseBody!!

      assertThat(page.content.map { it.id }).containsExactlyInAnyOrder(inProgressOrder.id, rejectedOrder.id)
      assertThat(page.hasNext).isFalse()
    }

    @Test
    fun `Order list repository queries prioritize rejected orders then earliest start date`() {
      val earliestStartDate = ZonedDateTime.parse("2030-01-01T00:00:00Z")
      val laterStartDate = ZonedDateTime.parse("2030-02-01T00:00:00Z")

      fun order(status: OrderStatus, startDate: ZonedDateTime?, ownerCohort: String, username: String = "AUTH_ADM") =
        TestUtilities.createReadyToSubmitOrder(
          username = username,
          startDate = startDate ?: mockStartDate,
          ownerCohort = ownerCohort,
        ).apply {
          this.status = status
          if (startDate == null) monitoringConditions?.startDate = null
        }

      val myRejectedLater = order(OrderStatus.REJECTED, laterStartDate, "CIVIL_COURT")
      val myInProgressEarliest = order(OrderStatus.IN_PROGRESS, earliestStartDate, "CIVIL_COURT")
      val myRejectedEarliest = order(OrderStatus.REJECTED, earliestStartDate, "CIVIL_COURT")
      val myRejectedWithoutStartDate = order(OrderStatus.REJECTED, null, "CIVIL_COURT")

      val failedLater = order(OrderStatus.ERROR, laterStartDate, "CIVIL_COURT")
      val failedEarliest = order(OrderStatus.ERROR, earliestStartDate, "CIVIL_COURT")

      val prisonRejectedLater = order(
        OrderStatus.REJECTED,
        laterStartDate,
        Prison.BEDFORD_PRISON.name,
        username = "PRISON_USER",
      )
      val prisonInProgressEarliest = order(
        OrderStatus.IN_PROGRESS,
        earliestStartDate,
        Prison.BEDFORD_PRISON.name,
        username = "PRISON_USER",
      )
      val prisonRejectedEarliest = order(
        OrderStatus.REJECTED,
        earliestStartDate,
        Prison.BEDFORD_PRISON.name,
        username = "PRISON_USER",
      )

      val homeOfficeRejectedLater = order(
        OrderStatus.REJECTED,
        laterStartDate,
        "HOME_OFFICE",
        username = "HOME_OFFICE_USER",
      )
      val homeOfficeInProgressEarliest = order(
        OrderStatus.IN_PROGRESS,
        earliestStartDate,
        "HOME_OFFICE",
        username = "HOME_OFFICE_USER",
      )
      val homeOfficeRejectedEarliest = order(
        OrderStatus.REJECTED,
        earliestStartDate,
        "HOME_OFFICE",
        username = "HOME_OFFICE_USER",
      )

      repo.saveAll(
        listOf(
          myRejectedLater,
          myInProgressEarliest,
          myRejectedEarliest,
          myRejectedWithoutStartDate,
          failedLater,
          failedEarliest,
          prisonRejectedLater,
          prisonInProgressEarliest,
          prisonRejectedEarliest,
          homeOfficeRejectedLater,
          homeOfficeInProgressEarliest,
          homeOfficeRejectedEarliest,
        ),
      )

      val pageable = PageRequest.of(0, 20)
      assertThat(repo.findMyOrders("AUTH_ADM", pageable).content.map { it.getId() })
        .containsExactly(
          myRejectedEarliest.id,
          myRejectedLater.id,
          myRejectedWithoutStartDate.id,
          myInProgressEarliest.id,
        )
      assertThat(repo.findFailedOrders("AUTH_ADM", pageable).content.map { it.getId() })
        .containsExactly(failedEarliest.id, failedLater.id)
      assertThat(repo.findPrisonOrders(listOf(Prison.BEDFORD_PRISON.name), pageable).content.map { it.getId() })
        .containsExactly(prisonRejectedEarliest.id, prisonRejectedLater.id, prisonInProgressEarliest.id)
      assertThat(repo.findHomeOfficeOrders(pageable).content.map { it.getId() })
        .containsExactly(homeOfficeRejectedEarliest.id, homeOfficeRejectedLater.id, homeOfficeInProgressEarliest.id)
    }

    @Test
    fun `Home Office list is forbidden to users from other cohorts`() {
      webTestClient.get()
        .uri("/api/orders?view=HOME_OFFICE_ORDERS")
        .headers(setAuthorisation(roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus().isForbidden
    }

    @Test
    fun `List rejects oversized page requests`() {
      webTestClient.get()
        .uri("/api/orders?size=101")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isBadRequest
    }
  }

  @Nested
  @DisplayName("GET /api/orders/{orderId}")
  inner class GetOrderVersion {
    @ParameterizedTest
    @EnumSource(CaseState::class)
    fun `submitted eligibility maps FMS states into persisted domain observations`(state: CaseState) {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      stubCaseState(order, state)
      val expected = when (state) {
        CaseState.AWAITING_VALIDATION -> ProcessingStatus.ACCEPTED
        CaseState.CLOSED, CaseState.CANCELLED, CaseState.RESOLVED -> ProcessingStatus.REJECTED
        else -> null
      }

      val response = webTestClient.get().uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
        .expectBody<OrderDto>().returnResult().responseBody!!

      assertThat(response.canAmend).isEqualTo(expected != null)
      assertThat(response.status).isEqualTo(OrderStatus.SUBMITTED)
      val expectedUpdates = listOfNotNull(expected)
      assertThat(getStatusUpdates(order.id).map { it.status }).containsExactlyElementsOf(expectedUpdates)
      assertThat(statusUpdateRepo.findAllByOrderId(order.id).map { it.status })
        .containsExactlyElementsOf(expectedUpdates)
    }

    @Test
    fun `local rejection is eligible without calling FMS`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.REJECTED)
      val caseId = fmsResultRepository.findById(order.fmsResultId!!).orElseThrow().caseId!!

      webTestClient.get().uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
        .expectBody<OrderDto>().consumeWith { assertThat(it.responseBody?.canAmend).isTrue() }

      sercoApi.verify(0, getRequestedFor(urlEqualTo("/now/table/x_serg2_ems_csm_case/$caseId?sysparm_fields=state")))
    }

    @Test
    fun `a later return event retains its timestamp and reasons after a rejection observation`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      stubCaseState(order, CaseState.CLOSED)
      webTestClient.get().uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
      val returned = repo.findById(order.id).orElseThrow()
      val eventTime = ZonedDateTime.parse("2026-10-01T10:00:00Z")
      val caseId = fmsResultRepository.findById(returned.fmsResultId!!).orElseThrow().caseId!!
      rejectOrderService.execute(caseId, eventTime, listOf(RejectionReason("DEVICE_WEARER", "Wrong name")))

      val response = webTestClient.get().uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange().expectStatus().isOk
        .expectBody<OrderDto>().returnResult().responseBody!!

      assertThat(response.canAmend).isTrue()
      val history = getStatusUpdates(order.id)
      assertThat(history).hasSize(2)
      val event = history.single { it.reasons.isNotEmpty() }
      assertThat(event.datetimeOfStatusChange.toInstant()).isEqualTo(eventTime.toInstant())
      assertThat(event.reasons.single().details).isEqualTo("Wrong name")
      assertThat(event.orderVersionId).isEqualTo(order.versionId)
      assertThat(event.statusUpdatedBy).isEqualTo("The Electronic Monitoring Service (EMS)")
    }

    @Test
    fun `It records a terminal outcome once across repeated reads without changing form audit fields`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      val caseId = fmsResultRepository.findById(order.fmsResultId!!).orElseThrow().caseId!!
      stubCaseState(order, CaseState.CLOSED)

      repeat(2) {
        webTestClient.get()
          .uri("/api/orders/${order.id}")
          .headers(setAuthorisation())
          .exchange()
          .expectStatus()
          .isOk
          .expectBody<OrderDto>()
          .consumeWith { response ->
            assertThat(response.responseBody?.canAmend).isTrue()
            assertThat(response.responseBody?.status).isEqualTo(OrderStatus.SUBMITTED)
          }
        assertThat(getStatusUpdates(order.id).map { it.status }).containsExactly(ProcessingStatus.REJECTED)
      }

      sercoApi.verify(
        2,
        getRequestedFor(urlEqualTo("/now/table/x_serg2_ems_csm_case/$caseId?sysparm_fields=state")),
      )
      val persisted = repo.findById(order.id).orElseThrow()
      assertThat(statusUpdateRepo.findAllByOrderId(order.id).map { it.status })
        .containsExactly(ProcessingStatus.REJECTED)
      assertThat(persisted.lastUpdatedBy).isEqualTo(order.lastUpdatedBy)
      assertThat(persisted.lastUpdatedDateTime).isEqualTo(order.lastUpdatedDateTime)
    }

    @Test
    fun `It should return the order if owned by the user`() {
      val order = createOrder()

      webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<OrderDto>()
    }

    @Test
    fun `It should return not found if order does not exist`() {
      webTestClient.get()
        .uri("/api/orders/${UUID.randomUUID()}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isNotFound()
    }

    @Test
    fun `It should return not found if order belongs to another user`() {
      val order = createOrder("AUTH_ADM")

      webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation("AUTH_ADM_2"))
        .exchange()
        .expectStatus()
        .isForbidden()
    }

    @Test
    fun `It should return if order belongs to another user but the order is submitted`() {
      val order = createSubmittedOrder()

      webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation("AUTH_ADM_2"))
        .exchange()
        .expectStatus()
        .isOk
    }

    @Test
    fun `It should not return if order is submitted but is not in cohort`() {
      val order = createSubmittedOrder()
      order.tags = "PRISON,PRISON A"
      repo.save(order)

      webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation("AUTH_ADM", roles = listOf("ROLE_EM_CEMO__CREATE_ORDER", "ROLE_PRISON")))
        .exchange()
        .expectStatus()
        .isForbidden
    }

    @Test
    fun `It should populate the monitoring start and end dates correctly in the order DTO`() {
      val order = TestUtilities.createReadyToSubmitOrder(
        status = OrderStatus.IN_PROGRESS,
        startDate = mockStartDate,
        endDate = mockEndDate,
      )
      order.monitoringConditions?.startDate = null
      order.monitoringConditions?.endDate = null
      repo.save(order)

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(result.monitoringConditions).isNotNull()
      assertThat(result.monitoringConditions?.startDate).isEqualTo(mockStartDate)
      assertThat(result.monitoringConditions?.endDate).isEqualTo(mockEndDate)
    }

    @Test
    fun `It should return the status updates of the current version`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)
      val caseId = fmsResultRepository.findById(order.fmsResultId!!).orElseThrow().caseId!!
      rejectOrderService.execute(
        caseId,
        ZonedDateTime.parse("2025-01-01T10:00:00Z"),
        listOf(RejectionReason("DEVICE_WEARER", "Wrong name")),
      )

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(result.statusUpdates).hasSize(1)
      assertThat(result.statusUpdates[0].versionId).isEqualTo(order.versionId)
      assertThat(result.statusUpdates[0].status).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(result.statusUpdates[0].statusUpdateReasons).hasSize(1)
      assertThat(result.statusUpdates[0].statusUpdateReasons[0].section).isEqualTo("DEVICE_WEARER")
      assertThat(result.statusUpdates[0].statusUpdateReasons[0].details).isEqualTo("Wrong name")
    }

    @Test
    fun `It should return an empty list of status updates when there are none`() {
      val order = createOrder()

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(result.statusUpdates).isEmpty()
    }

    @Test
    fun `It should return the cvl licence approval date when licences are imported`() {
      val order = createSubmittedOrder()
      order.cvlLicenceApproval = LocalDateTime.of(2026, 1, 1, 0, 0)
      repo.save(order)

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult()
        .responseBody!!

      assertThat(result.cvlLicenceApprovalDateTime).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0))
    }
  }

  @Nested
  @DisplayName("DELETE /api/orders/{orderId}")
  inner class DeleteOrderVersion {
    @Test
    fun `It should return an error if the order does not exist`() {
      val id = UUID.randomUUID()
      val result = webTestClient.delete()
        .uri("/api/orders/$id")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBodyList(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!.first()

      assertThat(
        error.developerMessage,
      ).isEqualTo("Order with id $id does not exist")
    }

    @Test
    fun `It should return an error if the order belongs to another user`() {
      val order = createOrder()
      val result = webTestClient.delete()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation("AUTH_ADM_2"))
        .exchange()
        .expectStatus()
        .isForbidden()
        .expectBodyList(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!.first()

      assertThat(
        error.developerMessage,
      ).isEqualTo("Order forbidden")
    }

    @Test
    fun `It should return an error if the order is in a submitted state`() {
      val order = createSubmittedOrder()

      val result = webTestClient.delete()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .is5xxServerError()
        .expectBodyList(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!.first()

      assertThat(
        error.developerMessage,
      ).isEqualTo("Order with id ${order.id} cannot be deleted because it has already been submitted")
    }

    @Test
    fun `It should delete an in progress order`() {
      val order = createOrder()

      // Delete the order
      webTestClient.delete()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isNoContent

      // Getting the order should return a not found
      webTestClient.get()
        .uri("/api/orders/${order.id}")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isNotFound
    }
  }

  @Nested
  @DisplayName("POST /api/orders/{orderId}/submit")
  inner class SubmitOrder {

    @Test
    fun `It should return not found if order does not exist when submitting order`() {
      webTestClient.post()
        .uri("/api/orders/${UUID.randomUUID()}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isNotFound()
    }

    @Test
    fun `It should throw an error if an attempt is made to re-submit a submitted order`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.SUBMITTED)

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.userMessage)
        .isEqualTo("Error submitting order: This order has already been submitted")
    }

    @Test
    fun `It should throw an error if an attempt is made to submit an order with error status`() {
      val order = createAndPersistPopulatedOrder(status = OrderStatus.ERROR)

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.userMessage)
        .isEqualTo("Error submitting order: This order has encountered an error and cannot be submitted")
    }

    @Test
    fun `It should throw an error if an incomplete order is submitted`() {
      val order = createOrder()

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.userMessage)
        .isEqualTo("Error submitting order: Please complete all mandatory fields before submitting this form")
    }

    @Test
    fun `It should throw an error if an incomplete variation is submitted`() {
      val order = createVariation()

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.userMessage)
        .isEqualTo("Error submitting order: Please complete all mandatory fields before submitting this form")
    }

    @Test
    fun `It should return an error if serco auth service returned error`() {
      val order = createAndPersistPopulatedOrder()

      sercoAuthApi.stubError()

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.userMessage)
        .isEqualTo("Error submitting order: The order could not be submitted to Serco")
    }

    @Test
    fun `It should return an error if serco create device wearer service returned error`() {
      val order = createAndPersistPopulatedOrder()

      sercoAuthApi.stubGrantToken()
      sercoApi.stubCreateDeviceWearer(
        HttpStatus.INTERNAL_SERVER_ERROR,
        FmsResponse(),
        FmsErrorResponse(error = FmsErrorResponseDetails("", "Mock Create DW Error")),
      )

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.userMessage)
        .isEqualTo("Error submitting order: The order could not be submitted to Serco")

      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull
      assertThat(
        submitResult!!.deviceWearerResult.error,
      ).isEqualTo("Error creating FMS Device Wearer for order: ${order.id} with error: Mock Create DW Error")
    }

    @Test
    fun `It should return an error if serco create monitoring order service returned error`() {
      val order = createAndPersistPopulatedOrder()
      sercoAuthApi.stubGrantToken()

      sercoApi.stubCreateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )
      sercoApi.stubCreateMonitoringOrder(
        HttpStatus.INTERNAL_SERVER_ERROR,
        FmsResponse(),
        FmsErrorResponse(error = FmsErrorResponseDetails("", "Mock Create MO Error")),
      )
      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.userMessage)
        .isEqualTo("Error submitting order: The order could not be submitted to Serco")

      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull
      assertThat(
        submitResult!!.monitoringOrderResult.error,
      ).isEqualTo("Error creating FMS Monitoring Order for order: ${order.id} with error: Mock Create MO Error")

      // Get updated order
      val updatedOrder = getOrder(order.id)

      assertThat(updatedOrder.fmsResultId).isEqualTo(submitResult.id)
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.ERROR)
    }

    @Test
    fun `It should return an error if submit attachment to serco returned error`() {
      val orderId = UUID.randomUUID()
      val versionId = UUID.randomUUID()
      val order = createAndPersistPopulatedOrder(
        id = orderId,
        versionId = versionId,
        documents = mutableListOf(
          AdditionalDocument(
            id = UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
            versionId = versionId,
            fileType = DocumentType.LICENCE,
            fileName = "mockLicense.jpg",
            documentId = mockDocumentId,
          ),
        ),
      )
      sercoAuthApi.stubGrantToken()
      sercoApi.stubCreateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )
      sercoApi.stubCreateMonitoringOrder(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockMonitoringOrderId"))),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.INTERNAL_SERVER_ERROR,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(),
        ),
        FmsErrorResponse(error = FmsErrorResponseDetails("", "Mock Create Attachment Error")),
      )

      documentApi.stubGetDocument(order.additionalDocuments[0].documentId.toString())
      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .is4xxClientError
        .expectBody(ErrorResponse::class.java)
        .returnResult()

      val error = result.responseBody!!
      assertThat(error.developerMessage)
        .isEqualTo("Error submit attachments to Serco")

      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull

      // Get updated order
      val updatedOrder = getOrder(order.id)

      assertThat(updatedOrder.fmsResultId).isEqualTo(submitResult!!.id)
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.ERROR)
    }

    fun String.removeWhitespaceAndNewlines(): String = this.replace("(\"[^\"]*\")|\\s".toRegex(), "\$1")

    private fun stubSuccessfulSercoSubmission(order: Order) {
      sercoAuthApi.stubGrantToken()
      sercoApi.stubCreateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )
      sercoApi.stubCreateMonitoringOrder(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockMonitoringOrderId"))),
      )

      val attachments = order.additionalDocuments.map { it.documentId to it.fileName!! } +
        order.enforcementZoneConditions
          .filter { it.fileId != null && it.fileName != null }
          .map { it.fileId!! to it.fileName!! }

      attachments.forEach { (fileId, fileName) ->
        documentApi.stubGetDocument(fileId.toString())
        sercoApi.stubSubmitAttachment(
          HttpStatus.OK,
          FmsAttachmentResponse(
            result = FmsAttachmentResult(
              fileName = fileName,
              tableName = "x_serg2_ems_csm_sr_mo_new",
              sysId = "MockSysId",
              tableSysId = "MockDeviceWearerId",
            ),
          ),
        )
      }
    }

    @Test
    fun `It stores the submitting user's email address against the submitted version`() {
      val order = createAndPersistPopulatedOrder()
      stubSuccessfulSercoSubmission(order)
      manageUserApi.stubGetUserEmail(
        HmppsUserEmailResponse(username = testUser, email = "test.user@justice.gov.uk", verified = true),
      )

      webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk

      val updatedOrder = repo.findById(order.id).orElseThrow()
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.SUBMITTED)
      assertThat(updatedOrder.submittedByEmail).isEqualTo("test.user@justice.gov.uk")
    }

    @Test
    fun `It still submits the order when the user's email cannot be retrieved`() {
      val order = createAndPersistPopulatedOrder()
      stubSuccessfulSercoSubmission(order)
      manageUserApi.stubGetUserEmailNotFound()

      webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk

      val updatedOrder = repo.findById(order.id).orElseThrow()
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.SUBMITTED)
      assertThat(updatedOrder.submittedByEmail).isNull()
    }

    @Test
    fun `It updates order with serco device wearer id, monitoring id, order status & attachments, and return 200`() {
      val orderId = UUID.randomUUID()
      val versionId = UUID.randomUUID()
      val order = createAndPersistPopulatedOrder(
        id = orderId,
        versionId = versionId,
        documents = mutableListOf(
          AdditionalDocument(
            id = UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
            versionId = versionId,
            fileType = DocumentType.LICENCE,
            fileName = "mockFile",
            documentId = mockDocumentId,
          ),
        ),
        dataDictionaryVersion = DataDictionaryVersion.DDV6,
      )

      sercoAuthApi.stubGrantToken()

      sercoApi.stubCreateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )

      sercoApi.stubCreateMonitoringOrder(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockMonitoringOrderId"))),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.additionalDocuments[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.enforcementZoneConditions[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      documentApi.stubGetDocument(order.additionalDocuments.first().documentId.toString())
      documentApi.stubGetDocument(order.enforcementZoneConditions[0].fileId.toString())

      webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk

      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull
      val rawExpectedDWJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/ExpectedDW.json"),
      ).trimIndent()

      val rawExpectedOrderJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/ExpectedMo.json"),
      ).trimIndent()

      val expectedOrderJson = rawExpectedOrderJson
        .replace("{mockStartDateInBritishTime}", mockStartDateInBritishTime)
        .replace("{mockEndDateInBritishTime}", mockEndDateInBritishTime)
        .replace("{orderId}", orderId.toString())
        .replace("{mockStartDate}", mockStartDate.format(formatter))
        .replace("{mockEndDate}", mockEndDate.format(formatter))

      val expectedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(rawExpectedDWJson)
      val storedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(submitResult!!.deviceWearerResult.payload)
      assertThat(storedDeviceWearer).isEqualTo(expectedDeviceWearer)

      val expectedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(expectedOrderJson)
      val storedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(submitResult.monitoringOrderResult.payload)
      assertThat(storedMonitoringOrder).isEqualTo(expectedMonitoringOrder)

      assertThat(submitResult.attachmentResults[0].sysId).isEqualTo("MockSysId")
      assertThat(
        submitResult.attachmentResults[0].fileType,
      ).isEqualTo(order.additionalDocuments.first().fileType.toString())
      assertThat(
        submitResult.attachmentResults[0].attachmentId,
      ).isEqualTo(order.additionalDocuments.first().documentId.toString())
      val updatedOrder = getOrder(order.id)
      assertThat(updatedOrder.fmsResultId).isEqualTo(submitResult.id)
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.SUBMITTED)
    }

    @Test
    fun `It should be possible to submit multiple attachments`() {
      val orderId = UUID.randomUUID()
      val versionId = UUID.randomUUID()
      val order = createAndPersistPopulatedOrder(
        id = orderId,
        versionId = versionId,
        documents = mutableListOf(
          AdditionalDocument(
            id = UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
            versionId = versionId,
            fileType = DocumentType.LICENCE,
            fileName = "mockLicense.jpg",

            documentId = mockDocumentId,
          ),
          AdditionalDocument(
            id = UUID.fromString("550e8400-e29b-41d4-a716-446655440001"),
            versionId = versionId,
            fileType = DocumentType.PHOTO_ID,
            fileName = "mockPhotoId.jpg",

            documentId = mockDocumentId,
          ),
        ),
        dataDictionaryVersion = DataDictionaryVersion.DDV6,
      )

      sercoAuthApi.stubGrantToken()

      sercoApi.stubCreateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )

      sercoApi.stubCreateMonitoringOrder(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockMonitoringOrderId"))),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.additionalDocuments[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.additionalDocuments[1].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.enforcementZoneConditions[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      documentApi.stubGetDocument(order.additionalDocuments[0].documentId.toString())
      documentApi.stubGetDocument(order.additionalDocuments[1].documentId.toString())
      documentApi.stubGetDocument(order.enforcementZoneConditions[0].fileId.toString())

      webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk

      val rawExpectedDWJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/ExpectedDW.json"),
      ).trimIndent()

      val rawExpectedOrderJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/ExpectedMo.json"),
      ).trimIndent()
      val expectedOrderJson = rawExpectedOrderJson
        .replace("{mockStartDateInBritishTime}", mockStartDateInBritishTime)
        .replace("{mockEndDateInBritishTime}", mockEndDateInBritishTime)
        .replace("{orderId}", orderId.toString())
        .replace("{mockStartDate}", mockStartDate.format(formatter))
        .replace("{mockEndDate}", mockEndDate.format(formatter))
      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull

      assertThat(submitResult!!.success).isEqualTo(true)
      assertThat(submitResult.error).isEqualTo("")

      val expectedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(rawExpectedDWJson)
      val storedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(submitResult.deviceWearerResult.payload)
      assertThat(storedDeviceWearer).isEqualTo(expectedDeviceWearer)

      val expectedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(expectedOrderJson)
      val storedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(submitResult.monitoringOrderResult.payload)
      assertThat(storedMonitoringOrder).isEqualTo(expectedMonitoringOrder)

      assertThat(submitResult.attachmentResults[0])
        .usingRecursiveComparison()
        .ignoringFields("id")
        .isEqualTo(
          FmsAttachmentSubmissionResult(
            status = SubmissionStatus.SUCCESS,
            sysId = "MockSysId",
            fileType = order.additionalDocuments[0].fileType.toString(),
            attachmentId = order.additionalDocuments[0].documentId.toString(),
          ),
        )

      assertThat(submitResult.attachmentResults[1])
        .usingRecursiveComparison()
        .ignoringFields("id")
        .isEqualTo(
          FmsAttachmentSubmissionResult(
            status = SubmissionStatus.SUCCESS,
            sysId = "MockSysId",
            fileType = order.additionalDocuments[1].fileType.toString(),
            attachmentId = order.additionalDocuments[1].documentId.toString(),
          ),
        )

      assertThat(submitResult.attachmentResults[2])
        .usingRecursiveComparison()
        .ignoringFields("id")
        .isEqualTo(
          FmsAttachmentSubmissionResult(
            status = SubmissionStatus.SUCCESS,
            sysId = "MockSysId",
            fileType = DocumentType.ENFORCEMENT_ZONE_MAP.toString(),
            attachmentId = order.enforcementZoneConditions[0].fileId.toString(),
          ),
        )

      val updatedOrder = getOrder(order.id)
      assertThat(updatedOrder.fmsResultId).isEqualTo(submitResult.id)
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.SUBMITTED)
    }

    @Test
    fun `It should update order with device wearer id, monitoring id & order status, and return 200 for a variation`() {
      val orderId = UUID.randomUUID()
      val versionId = UUID.randomUUID()
      val order = createAndPersistPopulatedOrder(
        id = orderId,
        versionId = versionId,
        noFixedAddress = false,
        requestType = RequestType.VARIATION,
        documents = mutableListOf(
          AdditionalDocument(
            id = UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
            versionId = versionId,
            fileType = DocumentType.LICENCE,
            fileName = "mockLicense.jpg",

            documentId = mockDocumentId,
          ),
        ),
        dataDictionaryVersion = DataDictionaryVersion.DDV6,
      )
      sercoAuthApi.stubGrantToken()

      sercoApi.stubUpdateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.additionalDocuments[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_existing",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )
      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.enforcementZoneConditions[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_existing",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )
      documentApi.stubGetDocument(order.additionalDocuments[0].documentId.toString())
      documentApi.stubGetDocument(order.enforcementZoneConditions[0].fileId.toString())
      sercoApi.stubUpdateMonitoringOrder(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockMonitoringOrderId"))),
      )
      webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk

      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull

      val rawExpectedDWJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/ExpectedDW.json"),
      ).trimIndent()
      val expectedOrderJson = Files
        .readString(
          Paths.get("src/test/resources/json/orderControllerTest/ExpectedVariationMo.json"),
        )
        .trimIndent()
        .replace("{mockStartDateInBritishTime}", mockStartDateInBritishTime)
        .replace("{mockEndDateInBritishTime}", mockEndDateInBritishTime)
        .replace("{mockVariationDate}", mockStartDate.format(dateTimeFormatter))
        .replace("{orderId}", orderId.toString())
        .replace("{mockStartDate}", mockStartDate.format(formatter))
        .replace("{mockEndDate}", mockEndDate.format(formatter))

      val expectedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(rawExpectedDWJson)
      val storedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(submitResult!!.deviceWearerResult.payload)
      expectedDeviceWearer.newOrderCaseId = ""
      assertThat(storedDeviceWearer).isEqualTo(expectedDeviceWearer)

      val expectedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(expectedOrderJson)
      val storedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(submitResult.monitoringOrderResult.payload)
      assertThat(storedMonitoringOrder).isEqualTo(expectedMonitoringOrder)
      val updatedOrder = getOrder(order.id)
      assertThat(updatedOrder.fmsResultId).isEqualTo(submitResult.id)
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.SUBMITTED)

      assertThat(updatedOrder.lastUpdatedBy).isEqualTo(testUserFullName)

      assertThat(submitResult.attachmentResults[0])
        .usingRecursiveComparison()
        .ignoringFields("id")
        .isEqualTo(
          FmsAttachmentSubmissionResult(
            status = SubmissionStatus.SUCCESS,
            sysId = "MockSysId",
            fileType = order.additionalDocuments[0].fileType.toString(),
            attachmentId = order.additionalDocuments[0].documentId.toString(),
          ),
        )
      assertThat(submitResult.attachmentResults[1])
        .usingRecursiveComparison()
        .ignoringFields("id")
        .isEqualTo(
          FmsAttachmentSubmissionResult(
            status = SubmissionStatus.SUCCESS,
            sysId = "MockSysId",
            fileType = DocumentType.ENFORCEMENT_ZONE_MAP.toString(),
            attachmentId = order.enforcementZoneConditions[0].fileId.toString(),
          ),
        )
    }

    @Test
    fun `It should map installation address if device wearer no fixed Abode is true`() {
      val order = createAndPersistPopulatedOrder(noFixedAddress = true)
      sercoAuthApi.stubGrantToken()

      sercoApi.stubCreateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )

      sercoApi.stubCreateMonitoringOrder(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockMonitoringOrderId"))),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.enforcementZoneConditions[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.additionalDocuments[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      documentApi.stubGetDocument(order.enforcementZoneConditions[0].fileId.toString())
      documentApi.stubGetDocument(order.additionalDocuments[0].documentId.toString())

      webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk

      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull
      val expectedDwJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/DwWithNoFixedAddress.json"),
      ).trimIndent()
      assertThat(submitResult!!.deviceWearerResult.payload).isEqualTo(expectedDwJson.removeWhitespaceAndNewlines())
      val fmsOrderRequest = submitResult.monitoringOrderResult.payload

      JsonPathExpectationsHelper("installation_address_1").assertValue(fmsOrderRequest, "24 Somewhere Street")
      JsonPathExpectationsHelper("installation_address_2").assertValue(fmsOrderRequest, "Nowhere City")
      JsonPathExpectationsHelper("installation_address_3").assertValue(fmsOrderRequest, "Random County")
      JsonPathExpectationsHelper("installation_address_4").assertValue(fmsOrderRequest, "United Kingdom")
      JsonPathExpectationsHelper("installation_address_post_code").assertValue(fmsOrderRequest, "SW11 1NC")

      assertThat(submitResult.attachmentResults[1])
        .usingRecursiveComparison()
        .ignoringFields("id")
        .isEqualTo(
          FmsAttachmentSubmissionResult(
            status = SubmissionStatus.SUCCESS,
            sysId = "MockSysId",
            fileType = DocumentType.ENFORCEMENT_ZONE_MAP.toString(),
            attachmentId = order.enforcementZoneConditions[0].fileId.toString(),
          ),
        )

      val updatedOrder = getOrder(order.id)
      assertThat(updatedOrder.fmsResultId).isEqualTo(submitResult.id)
    }

    @Test
    fun `It updates order and return 200 for a amend orginal request`() {
      val orderId = UUID.randomUUID()
      val versionId = UUID.randomUUID()
      val order = createAndPersistPopulatedOrder(
        id = orderId,
        versionId = versionId,
        requestType = RequestType.AMEND_ORIGINAL_REQUEST,
        documents = mutableListOf(
          AdditionalDocument(
            id = UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
            versionId = versionId,
            fileType = DocumentType.LICENCE,
            fileName = "mockFile",
            documentId = mockDocumentId,
          ),
        ),
        dataDictionaryVersion = DataDictionaryVersion.DDV6,
      )

      sercoAuthApi.stubGrantToken()

      sercoApi.stubCreateDeviceWearer(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockDeviceWearerId"))),
      )

      sercoApi.stubCreateMonitoringOrder(
        HttpStatus.OK,
        FmsResponse(result = listOf(FmsResult(message = "", id = "MockMonitoringOrderId"))),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.additionalDocuments[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      sercoApi.stubSubmitAttachment(
        HttpStatus.OK,
        FmsAttachmentResponse(
          result = FmsAttachmentResult(
            fileName = order.enforcementZoneConditions[0].fileName!!,
            tableName = "x_serg2_ems_csm_sr_mo_new",
            sysId = "MockSysId",
            tableSysId = "MockDeviceWearerId",
          ),
        ),
      )

      documentApi.stubGetDocument(order.additionalDocuments.first().documentId.toString())
      documentApi.stubGetDocument(order.enforcementZoneConditions[0].fileId.toString())

      webTestClient.post()
        .uri("/api/orders/${order.id}/submit")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isOk

      val submitResult = fmsResultRepository.findAll().firstOrNull()
      assertThat(submitResult).isNotNull
      val rawExpectedDWJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/ExpectedDW.json"),
      ).trimIndent()

      val rawExpectedOrderJson = Files.readString(
        Paths.get("src/test/resources/json/orderControllerTest/ExpectedMo.json"),
      ).trimIndent()

      val expectedOrderJson = rawExpectedOrderJson
        .replace("{mockStartDateInBritishTime}", mockStartDateInBritishTime)
        .replace("{mockEndDateInBritishTime}", mockEndDateInBritishTime)
        .replace("{orderId}", orderId.toString())
        .replace("{mockStartDate}", mockStartDate.format(formatter))
        .replace("{mockEndDate}", mockEndDate.format(formatter))

      val expectedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(rawExpectedDWJson)
      val storedDeviceWearer = objectMapper.readValue<FmsDeviceWearer>(submitResult!!.deviceWearerResult.payload)
      assertThat(storedDeviceWearer).isEqualTo(expectedDeviceWearer)

      val expectedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(expectedOrderJson)
      val storedMonitoringOrder = objectMapper.readValue<MonitoringOrder>(submitResult.monitoringOrderResult.payload)
      assertThat(storedMonitoringOrder).isEqualTo(expectedMonitoringOrder)

      assertThat(submitResult.attachmentResults[0].sysId).isEqualTo("MockSysId")
      assertThat(
        submitResult.attachmentResults[0].fileType,
      ).isEqualTo(order.additionalDocuments.first().fileType.toString())
      assertThat(
        submitResult.attachmentResults[0].attachmentId,
      ).isEqualTo(order.additionalDocuments.first().documentId.toString())
      val updatedOrder = getOrder(order.id)
      assertThat(updatedOrder.fmsResultId).isEqualTo(submitResult.id)
      assertThat(updatedOrder.status).isEqualTo(OrderStatus.SUBMITTED)
    }
  }

  @Nested
  @DisplayName("GET /api/orders/orderId/versions")
  inner class GetVersionInformation {
    @Test
    fun `Should return version history for all versions`() {
      val order = createSubmittedOrder()
      val versionId2 = UUID.randomUUID()
      order.versions.add(
        OrderVersion(
          id = versionId2,
          username = "AUTH_ADM",
          status = OrderStatus.SUBMITTED,
          type = RequestType.VARIATION,
          orderId = order.id,
          versionId = 2,
          dataDictionaryVersion = DataDictionaryVersion.DDV5,
        ),
      )

      repo.save(order)

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}/versions")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBodyList<VersionInformationDTO>()
        .hasSize(2)
        .returnResult().responseBody

      assertThat(result!!).isNotEmpty()
      assertThat(result[0].orderId).isEqualTo(order.versions[0].orderId)
      assertThat(result[1].orderId).isEqualTo(order.versions[1].orderId)
    }
  }

  @Nested
  @DisplayName("GET /api/orders/orderId/versions/versionId")
  inner class GetSpecificVersion {
    @Test
    fun `Should get the specified version`() {
      val order = createSubmittedOrder()
      val versionId2 = UUID.randomUUID()
      val version2 =
        OrderVersion(
          id = versionId2,
          username = "AUTH_ADM",
          status = OrderStatus.SUBMITTED,
          type = RequestType.VARIATION,
          orderId = order.id,
          versionId = 2,
          dataDictionaryVersion = DataDictionaryVersion.DDV5,
        )
      order.versions.add(version2)

      repo.save(order)

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}/versions/$versionId2")
        .headers(setAuthorisation("AUTH_ADM"))
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(OrderDto::class.java)
        .returnResult().responseBody

      assertThat(result).isNotNull()
      assertThat(result?.versionId).isEqualTo(versionId2)
    }
  }

  @Nested
  @DisplayName("PUT /api/orders/{orderId}/update-order-owner")
  inner class UpdateOrderOwner {

    @Test
    fun `It should set lastUpdatedBy to the authenticated user and return 200`() {
      val order = createOrder("AUTH_ADM")

      val before = OffsetDateTime.now()

      webTestClient.put()
        .uri("/api/orders/${order.id}/update-order-owner")
        .headers(setAuthorisation("AUTH_ADM", userFullName = "KRS-One"))
        .exchange()
        .expectStatus()
        .isOk

      val updatedOrder = getOrder(order.id)
      assertThat(updatedOrder.lastUpdatedBy).isEqualTo("KRS-One")
      assertThat(updatedOrder.username).isEqualTo("AUTH_ADM")
      assertThat(updatedOrder.lastUpdatedDateTime).isNotNull()
      assertThat(updatedOrder.lastUpdatedDateTime).isAfterOrEqualTo(before)
    }

    @Test
    fun `It should return not found if the order does not exist`() {
      webTestClient.put()
        .uri("/api/orders/${UUID.randomUUID()}/update-order-owner")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus()
        .isNotFound()
    }
  }

  @Nested
  @DisplayName("PUT /api/orders/{orderId}/sentencing-act")
  inner class UpdateSentencingAct {
    @Test
    fun `PUT sentencing-act persists flag`() {
      val order = createOrder("AUTH_ADM")

      webTestClient.put().uri("/api/orders/${order.id}/sentencing-act")
        .headers(setAuthorisation("AUTH_ADM"))
        .bodyValue(mapOf("isSentencingAct" to true))
        .exchange()
        .expectStatus().isOk
    }

    @Test
    fun `PUT sentencing-act with null flag returns 400`() {
      val order = createOrder("AUTH_ADM")
      webTestClient.put().uri("/api/orders/${order.id}/sentencing-act")
        .headers(setAuthorisation("AUTH_ADM"))
        .bodyValue(mapOf<String, Boolean?>("isSentencingAct" to null))
        .exchange()
        .expectStatus().isBadRequest
    }
  }

  fun createAndPersistPopulatedOrder(
    id: UUID = UUID.randomUUID(),
    versionId: UUID = UUID.randomUUID(),
    noFixedAddress: Boolean = false,
    requestType: RequestType = RequestType.REQUEST,
    status: OrderStatus = OrderStatus.IN_PROGRESS,
    documents: MutableList<AdditionalDocument> = mutableListOf(),
    dataDictionaryVersion: DataDictionaryVersion = DataDictionaryVersion.DDV4,
    ownerCohort: String = "",
    tags: String = "",
  ): Order {
    val order = TestUtilities.createReadyToSubmitOrder(
      id = id,
      versionId = versionId,
      noFixedAddress = noFixedAddress,
      requestType = requestType,
      status = status,
      documents = documents,
      mockStartDate,
      mockEndDate,
      dataDictionaryVersion = dataDictionaryVersion,
      ownerCohort = ownerCohort,
      tags = tags,
    )
    if (status == OrderStatus.SUBMITTED || status == OrderStatus.REJECTED) {
      val caseId = "case-${UUID.randomUUID()}"
      val result = FmsSubmissionResult(
        orderId = order.id,
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = caseId),
      )
      fmsResultRepository.save(result)
      order.fmsResultId = result.id
    }
    repo.save(order)
    if (status == OrderStatus.SUBMITTED || status == OrderStatus.REJECTED) {
      stubCaseState(order, CaseState.AWAITING_VALIDATION)
    }
    return order
  }

  private fun getStatusUpdates(orderId: UUID): List<StatusUpdateDto> = webTestClient.get()
    .uri("/api/orders/$orderId/status-updates")
    .headers(setAuthorisation())
    .exchange()
    .expectStatus().isOk
    .expectBodyList<StatusUpdateDto>()
    .returnResult().responseBody!!

  private fun amendmentRequest(orderId: UUID) = webTestClient.post()
    .uri("/api/orders/$orderId/amend")

  private fun stubCaseState(order: Order, state: CaseState) {
    val result = fmsResultRepository.findById(order.fmsResultId!!).orElseThrow()
    sercoAuthApi.stubGrantToken()
    sercoApi.stubGetState(
      result.caseId!!,
      HttpStatus.OK,
      FmsStateResponse(FmsState(state.value)),
    )
  }
}
