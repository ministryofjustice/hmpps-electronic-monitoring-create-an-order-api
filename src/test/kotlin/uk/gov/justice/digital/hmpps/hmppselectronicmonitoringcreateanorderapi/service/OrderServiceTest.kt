package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import jakarta.persistence.EntityNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.Assertions.tuple
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.reset
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.boot.test.autoconfigure.json.JsonTest
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.SliceImpl
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.test.context.ActiveProfiles
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.ManageUserApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.AuthAwareAuthenticationToken
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.BadRequestException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.ForbiddenException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.OrderChangeException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.SubmitOrderException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AdditionalDocument
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.DetailsOfInstallation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.DeviceWearer
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InstallationAppointment
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InstallationLocation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InterestedParties
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.OrderVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.StatusUpdate
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.StatusUpdateReason
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.auth.Cohort
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.auth.UserCohort
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.CreateOrderDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderSearchResultDeviceWearerDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderSearchResultDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderSearchResultMonitoringConditionsDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CaseState
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DocumentType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.InstallationLocationType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderListView
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Prison
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ProcessingStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.SubmissionStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.EnforceableCondition
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDeviceWearerSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsMonitoringOrderSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionStrategyKind
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toCurfewConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.OrderRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.StatusUpdateRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.projections.OrderVersionListInformation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.utilities.TestUtilities
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.*

@ActiveProfiles("test")
@JsonTest
class OrderServiceTest {
  private lateinit var repo: OrderRepository
  private val statusUpdateRepo: StatusUpdateRepository = mock()
  private val statusUpdates = mutableListOf<StatusUpdate>()
  private lateinit var fmsService: FmsService
  private lateinit var service: OrderService
  private lateinit var userCohortService: UserCohortService
  private lateinit var manageUserApi: ManageUserApi
  val mockStartDate: ZonedDateTime = ZonedDateTime.now().plusMonths(1)
  val mockEndDate: ZonedDateTime = ZonedDateTime.now().plusMonths(2)
  private lateinit var authentication: JwtAuthenticationToken

  @BeforeEach
  fun setup() {
    repo = mock(OrderRepository::class.java)
    fmsService = mock(FmsService::class.java)
    userCohortService = mock()
    manageUserApi = mock()
    val featureFlags = FeatureFlags(ddV6CourtMappings = true, dataDictionaryVersion = DataDictionaryVersion.DDV4)

    service = OrderService(fmsService, featureFlags, manageUserApi, statusUpdateRepo)
    service.orderRepo = repo
    val authAwareAuthentication = mock(AuthAwareAuthenticationToken::class.java)
    whenever(authAwareAuthentication.getUserFullName()).thenReturn("Mock User")
    authentication = authAwareAuthentication
    whenever(authentication.token).thenReturn(mock<Jwt>())
    whenever(authentication.name).thenReturn("mockUser")
    whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(Cohort.OTHER))
    whenever(fmsService.getCaseState(any())).thenReturn(CaseState.AWAITING_VALIDATION)
    val context = SecurityContextHolder.createEmptyContext()
    context.authentication = authAwareAuthentication
    SecurityContextHolder.setContext(context)
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    whenever(statusUpdateRepo.save(any<StatusUpdate>())).thenAnswer {
      it.getArgument<StatusUpdate>(0).also(statusUpdates::add)
    }
    whenever(statusUpdateRepo.findAllByOrderId(any())).thenAnswer {
      val orderId = it.getArgument<UUID>(0)
      statusUpdates.filter { update -> update.orderId == orderId }
    }
    service.userCohortService = userCohortService
  }

  @Nested
  @DisplayName("Current version status updates")
  inner class CurrentVersionStatusUpdates {
    @Test
    fun `only returns current-version terminal observations newest first with their reasons`() {
      val order = TestUtilities.createReadyToSubmitOrder()
      val time = ZonedDateTime.parse("2026-01-01T10:00:00Z")
      val accepted = StatusUpdate(
        orderId = order.id,
        orderVersionId = order.versionId,
        orderVersionType = order.type,
        status = ProcessingStatus.ACCEPTED,
        datetimeOfStatusChange = time,
      )
      val rejected = accepted.copy(
        id = UUID.randomUUID(),
        status = ProcessingStatus.REJECTED,
        datetimeOfStatusChange = time.plusHours(1),
        statusUpdateReasons = mutableListOf(),
      )
      rejected.statusUpdateReasons.add(
        StatusUpdateReason(statusUpdateId = rejected.id, section = "DEVICE_WEARER", details = "Wrong name"),
      )
      statusUpdates.addAll(
        listOf(
          accepted,
          rejected,
          accepted.copy(id = UUID.randomUUID(), orderVersionId = UUID.randomUUID()),
          accepted.copy(id = UUID.randomUUID(), orderId = UUID.randomUUID()),
          accepted.copy(id = UUID.randomUUID(), status = ProcessingStatus.SUBMITTED),
          accepted.copy(id = UUID.randomUUID(), status = ProcessingStatus.CREATED),
        ),
      )

      val result = service.getCurrentVersionStatusUpdates(order)

      assertThat(result.map { it.id }).containsExactly(rejected.id, accepted.id)
      assertThat(result).allMatch { it.versionId == order.versionId }
      assertThat(result.first().datetimeOfStatusChange).isEqualTo(rejected.datetimeOfStatusChange)
      assertThat(result.first().statusUpdateReasons.single().section).isEqualTo("DEVICE_WEARER")
      assertThat(result.first().statusUpdateReasons.single().details).isEqualTo("Wrong name")
      assertThat(result.last().statusUpdateReasons).isEmpty()
      verify(statusUpdateRepo, never()).save(any<StatusUpdate>())
    }

    @Test
    fun `returns an empty list when there are no terminal observations`() {
      val order = TestUtilities.createReadyToSubmitOrder()

      assertThat(service.getCurrentVersionStatusUpdates(order)).isEmpty()
    }
  }

  @Nested
  @DisplayName("Get order")
  inner class GetOrder {
    @Test
    fun `Get order returns order when status is not submitted and username matches`() {
      val orderId = UUID.randomUUID()
      val existingOrder = TestUtilities.createReadyToSubmitOrder(
        id = orderId,
        username = "mockUser",
        status = OrderStatus.IN_PROGRESS,
      )

      whenever(repo.findById(orderId)).thenReturn(Optional.of(existingOrder))

      val result = service.getOrder(orderId, authentication)

      assertThat(result).isNotNull
      assertThat(result.id).isEqualTo(orderId)
      assertThat(result.username).isEqualTo("mockUser")
      assertThat(result.status).isEqualTo(OrderStatus.IN_PROGRESS)

      verify(repo, times(1)).findById(orderId)
    }

    @Test
    fun `Get order returns order when status is submitted and user cohort tags match`() {
      val orderId = UUID.randomUUID()
      val existingOrder = TestUtilities.createReadyToSubmitOrder(
        id = orderId,
        username = "mockUser",
        status = OrderStatus.IN_PROGRESS,
      )
      existingOrder.tags = "Probation"

      whenever(repo.findById(orderId)).thenReturn(Optional.of(existingOrder))
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(Cohort.PROBATION))

      val result = service.getOrder(orderId, authentication)

      assertThat(result).isEqualTo(existingOrder)
    }

    @Test
    fun `Get order throws EntityNotFoundException when order does not exist`() {
      val orderId = UUID.randomUUID()
      whenever(repo.findById(orderId)).thenReturn(Optional.empty())

      val exception = assertThrows<EntityNotFoundException> {
        service.getOrder(orderId, authentication)
      }

      assertThat(exception.message).isEqualTo("Order with id $orderId does not exist")
    }

    @Test
    fun `Get order throws ForbiddenException when order is not submitted and username mismatches`() {
      val orderId = UUID.randomUUID()
      val existingOrder = TestUtilities.createReadyToSubmitOrder(
        id = orderId,
        username = "differentUser",
        status = OrderStatus.IN_PROGRESS,
      )

      whenever(repo.findById(orderId)).thenReturn(Optional.of(existingOrder))

      val exception = assertThrows<ForbiddenException> {
        service.getOrder(orderId, authentication)
      }

      assertThat(exception.message).isEqualTo("Order forbidden")
    }

    private fun orderWithCaseload(username: String, caseloadName: String?): Order {
      val order = Order()
      order.versions = mutableListOf(
        OrderVersion(
          orderId = order.id,
          username = username,
          status = OrderStatus.IN_PROGRESS,
          type = RequestType.REQUEST,
          dataDictionaryVersion = DataDictionaryVersion.DDV6,
          ownerCohort = caseloadName,
        ),
      )
      return order
    }

    @Test
    fun `same prison can access draft order`() {
      val order = orderWithCaseload("otherUser", Prison.BEDFORD_PRISON.name)
      whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(
        UserCohort(
          Cohort.PRISON,
          Prison.BEDFORD_PRISON.name,
          Prison.BEDFORD_PRISON.ids.first(),
        ),
      )

      val result = service.getOrder(order.id, authentication)

      assertThat(result).isEqualTo(order)
    }

    @Test
    fun `same cohort can access draft order`() {
      val order = orderWithCaseload("otherUser", Cohort.HOME_OFFICE.name)
      whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(
        UserCohort(
          Cohort.HOME_OFFICE,
        ),
      )

      val result = service.getOrder(order.id, authentication)

      assertThat(result).isEqualTo(order)
    }

    @Test
    fun `different cohort cannot access draft order`() {
      val order = orderWithCaseload("otherUser", Cohort.HOME_OFFICE.name)
      whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(
        UserCohort(
          Cohort.COURT,
        ),
      )

      assertThatThrownBy {
        service.getOrder(
          order.id,
          authentication,
        )
      }.isInstanceOf(ForbiddenException::class.java)
    }

    @Test
    fun `different prison cannot access draft order`() {
      val order = orderWithCaseload("otherUser", "MDI")
      whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(
        UserCohort(
          Cohort.PRISON,
          "HMP Leeds",
          "LEI",
        ),
      )

      assertThatThrownBy {
        service.getOrder(
          order.id,
          authentication,
        )
      }.isInstanceOf(ForbiddenException::class.java)
    }
  }

  @Test
  fun `Create a new order for user and save to database`() {
    val result = service.createOrder("mockUser", CreateOrderDto())

    assertThat(result.id).isNotNull()
    assertThat(UUID.fromString(result.id.toString())).isEqualTo(result.id)
    assertThat(result.username).isEqualTo("mockUser")
    assertThat(result.status).isEqualTo(OrderStatus.IN_PROGRESS)
    assertThat(result.dataDictionaryVersion).isEqualTo(DataDictionaryVersion.DDV4)
    assertThat(result.isSentencingAct).isNull()
    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue).isEqualTo(result)
    }
  }

  @Test
  fun `Creating an order records a CREATED status update by the user`() {
    val result = service.createOrder("mockUser", CreateOrderDto())

    assertSingleStatusUpdate(result, ProcessingStatus.CREATED)
  }

  @Test
  fun `Create a standalone variation with Sentencing Act unset`() {
    val result = service.createOrder("mockUser", CreateOrderDto(RequestType.VARIATION))

    assertThat(result.type).isEqualTo(RequestType.VARIATION)
    assertThat(result.isSentencingAct).isNull()
    argumentCaptor<Order>().apply {
      verify(repo).save(capture())
      assertThat(firstValue.isSentencingAct).isNull()
    }
  }

  @Test
  fun `Should save the name of the user who submitted the order`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
    )
    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(
      mockFmsResult,
    )
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.getCurrentVersion().submittedBy).isEqualTo("mockName")
    }
  }

  @Test
  fun `Submitting an order records a SUBMITTED status update by the user`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(username = "mockUser")
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(
      FmsSubmissionResult(
        orderId = mockOrder.getCurrentVersion().id,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(
          status = SubmissionStatus.SUCCESS,
          deviceWearerId = "mockDeviceWearerId",
        ),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
          status = SubmissionStatus.SUCCESS,
          monitoringOrderId = "mockMonitoringOrderId",
        ),
        orderSource = FmsOrderSource.CEMO,
        strategy = FmsSubmissionStrategyKind.ORDER,
      ),
    )
    whenever(repo.save(any<Order>())).thenReturn(mockOrder)

    service.submitOrder(mockOrder.id, authentication, "mockName")

    assertSingleStatusUpdate(mockOrder, ProcessingStatus.SUBMITTED)
  }

  @Test
  fun `A failed submission records a SUBMISSION_FAILED status update by the user`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(username = "mockUser")
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenThrow(RuntimeException("FMS down"))
    whenever(repo.save(any<Order>())).thenReturn(mockOrder)

    assertThrows<SubmitOrderException> { service.submitOrder(mockOrder.id, authentication, "mockName") }

    assertSingleStatusUpdate(mockOrder, ProcessingStatus.SUBMISSION_FAILED)
  }

  private fun assertSingleStatusUpdate(order: Order, status: ProcessingStatus) {
    val version = order.getCurrentVersion()
    val update = statusUpdates.filter { it.orderVersionId == version.id }.single()
    assertThat(update.orderId).isEqualTo(order.id)
    assertThat(update.orderVersionType).isEqualTo(version.type)
    assertThat(update.status).isEqualTo(status)
    assertThat(update.statusUpdatedBy).isEqualTo("Mock User")
    assertThat(update.statusUpdateReasons).isEmpty()
  }

  @Test
  fun `Should save the email address of the user who submitted the order`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
    )
    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(mockFmsResult)
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    whenever(manageUserApi.getUserEmail(any())).thenReturn("mock.user@justice.gov.uk")

    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.getCurrentVersion().submittedByEmail).isEqualTo("mock.user@justice.gov.uk")
    }
  }

  @Test
  fun `Should still submit the order when the submitting user's email cannot be retrieved`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
    )
    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(mockFmsResult)
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    whenever(manageUserApi.getUserEmail(any())).thenReturn(null)

    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.status).isEqualTo(OrderStatus.SUBMITTED)
      assertThat(firstValue.getCurrentVersion().submittedByEmail).isNull()
    }
  }

  @Test
  fun `Should update lastUpdatedBy, username to the new owner via updateOrderOwner`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.IN_PROGRESS, username = "mockUser")
    whenever(authentication.name).thenReturn("mockUser")
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(any<Order>())).thenAnswer { it.arguments[0] }

    service.updateOrderOwner(mockOrder.id, authentication, "mockNewOwner")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.username).isEqualTo("mockNewOwner")
    }
  }

  @Test
  fun `Should set lastUpdatedDateTime to roughly now via updateOrderOwner`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.IN_PROGRESS, username = "mockUser")
    whenever(authentication.name).thenReturn("mockUser")
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))

    val before = OffsetDateTime.now()
    service.updateOrderOwner(mockOrder.id, authentication, "mockNewOwner")
    val after = OffsetDateTime.now()

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.lastUpdatedDateTime)
        .isBetween(before, after)
    }
  }

  @Test
  fun `Should persist exactly once via updateOrderOwner`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.IN_PROGRESS, username = "mockUser")
    whenever(authentication.name).thenReturn("mockUser")
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))

    service.updateOrderOwner(mockOrder.id, authentication, "mockNewOwner")

    verify(repo, times(1)).save(any<Order>())
  }

  @Test
  fun `Should create fms device wearer and monitoring order and save both id to database`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
    )
    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(
      mockFmsResult,
    )
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.fmsResultId).isEqualTo(mockFmsResult.id)
    }
  }

  @Test
  fun `Should add prison and prison name to tags`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
      notifyingOrganisation = NotifyingOrganisation.PRISON.name,
      notifyingOrganisationName = Prison.BEDFORD_PRISON.name,
    )
    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(
      mockFmsResult,
    )
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.tags!!.split(',')).contains("PRISON")
      assertThat(firstValue.tags!!.split(',')).contains("BEDFORD_PRISON")
    }
  }

  @Test
  fun `Should add Youth YOI to tags when notifying org is Prison and responsible adult required`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
      notifyingOrganisation = NotifyingOrganisation.PRISON.name,
      notifyingOrganisationName = Prison.BEDFORD_PRISON.name,
    )

    mockOrder.deviceWearer!!.adultAtTimeOfInstallation = false

    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(
      mockFmsResult,
    )
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.tags!!.split(',')).contains("PRISON")
      assertThat(firstValue.tags!!.split(',')).contains("BEDFORD_PRISON")
      assertThat(firstValue.tags!!.split(',')).contains("Youth YOI")
    }
  }

  @Test
  fun `Should add Youth YCS to tags when notifying org is YCS and responsible adult required`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
      notifyingOrganisation = NotifyingOrganisationDDv5.YOUTH_CUSTODY_SERVICE.name,
    )

    mockOrder.deviceWearer!!.adultAtTimeOfInstallation = false

    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(
      mockFmsResult,
    )
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.tags!!.split(',')).contains("Youth YCS")
    }
  }

  @Test
  fun `Should add Adult YCS to tags when notifying org is YCS and responsible adult not required`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
      notifyingOrganisation = NotifyingOrganisationDDv5.YOUTH_CUSTODY_SERVICE.name,
    )

    mockOrder.deviceWearer!!.adultAtTimeOfInstallation = true

    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )
    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(
      mockFmsResult,
    )
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.tags!!.split(',')).contains("Adult YCS")
    }
  }

  @ParameterizedTest
  @MethodSource("tagScenarios")
  fun `Should add correct tag for notifying organisation`(notifyOrgName: String, expectedTag: String) {
    val mockOrder = TestUtilities.createReadyToSubmitOrder(
      startDate = mockStartDate,
      endDate = mockEndDate,
      username = "mockUser",
      notifyingOrganisation = notifyOrgName,
    )
    reset(repo)

    val mockFmsResult = FmsSubmissionResult(
      orderId = mockOrder.getCurrentVersion().id,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        deviceWearerId = "mockDeviceWearerId",
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        status = SubmissionStatus.SUCCESS,
        monitoringOrderId = "mockMonitoringOrderId",
      ),
      orderSource = FmsOrderSource.CEMO,
      strategy = FmsSubmissionStrategyKind.ORDER,
    )

    whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
    whenever(fmsService.submitOrder(any<Order>(), eq(FmsOrderSource.CEMO))).thenReturn(mockFmsResult)
    whenever(repo.save(any<Order>())).thenReturn(TestUtilities.createReadyToSubmitOrder())
    service.submitOrder(mockOrder.id, authentication, "mockName")

    argumentCaptor<Order>().apply {
      verify(repo, times(1)).save(capture())
      assertThat(firstValue.tags).isEqualTo(expectedTag)
    }
  }

  @Nested
  @DisplayName("List orders")
  inner class ListOrders {

    private fun mockOrderListInformation(mockOrder: Order) = object : OrderVersionListInformation {
      override fun getId() = mockOrder.id
      override fun getVersionId() = mockOrder.versions.last().id
      override fun getType() = mockOrder.type
      override fun getStatus() = mockOrder.status
      override fun getFirstName() = mockOrder.deviceWearer?.firstName
      override fun getLastName() = mockOrder.deviceWearer?.lastName
      override fun getNotifyingOrganisation() = mockOrder.interestedParties?.notifyingOrganisation
      override fun getStartDate() = mockOrder.monitoringConditions?.startDate
      override fun getLastUpdatedBy() = mockOrder.lastUpdatedBy
      override fun getLastUpdatedDateTime() = mockOrder.lastUpdatedDateTime
      override fun getIsSentencingAct() = mockOrder.isSentencingAct
    }

    private fun pageOf(mockInfo: OrderVersionListInformation) =
      SliceImpl(listOf(mockInfo), PageRequest.of(0, OrderService.DEFAULT_ORDER_LIST_PAGE_SIZE), false)

    @Test
    fun `MY_ORDERS returns in-progress orders for the current user`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(startDate = mockStartDate, endDate = mockEndDate)
      val mockInfo = mockOrderListInformation(mockOrder)
      whenever(repo.findMyOrders("mockUser", PageRequest.of(0, OrderService.DEFAULT_ORDER_LIST_PAGE_SIZE)))
        .thenReturn(pageOf(mockInfo))

      val results = service.listOrders(authentication, OrderListView.MY_ORDERS)

      assertThat(results.content.first().id).isEqualTo(mockOrder.id)
    }

    @Test
    fun `MY_ORDERS is the default view`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(startDate = mockStartDate, endDate = mockEndDate)
      val mockInfo = mockOrderListInformation(mockOrder)
      whenever(repo.findMyOrders("mockUser", PageRequest.of(0, OrderService.DEFAULT_ORDER_LIST_PAGE_SIZE)))
        .thenReturn(pageOf(mockInfo))

      val results = service.listOrders(authentication)

      assertThat(results.content.first().id).isEqualTo(mockOrder.id)
    }

    @Test
    fun `MY_ORDERS returns expected fields`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(startDate = mockStartDate, endDate = mockEndDate)
      val mockInfo = mockOrderListInformation(mockOrder)
      whenever(repo.findMyOrders("mockUser", PageRequest.of(0, OrderService.DEFAULT_ORDER_LIST_PAGE_SIZE)))
        .thenReturn(pageOf(mockInfo))

      val results = service.listOrders(authentication)

      assertThat(results.content.first().monitoringConditions?.startDate).isEqualTo(mockOrder.getMonitoringStartDate())
      assertThat(results.content.first().type).isEqualTo(mockOrder.type)
    }

    @Test
    fun `PRISON_ORDERS throws AccessDeniedException for non-prison users`() {
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(Cohort.PROBATION))

      assertThatThrownBy { service.listOrders(authentication, OrderListView.PRISON_ORDERS) }.isInstanceOf(
        AccessDeniedException::class.java,
      )
    }

    @Test
    fun `HOME_OFFICE_ORDERS throws AccessDeniedException for non-home-office users`() {
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(Cohort.PROBATION))

      assertThatThrownBy { service.listOrders(authentication, OrderListView.HOME_OFFICE_ORDERS) }
        .isInstanceOf(AccessDeniedException::class.java)
    }

    @Test
    fun `HOME_OFFICE_ORDERS returns paged orders for Home Office users`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(ownerCohort = Cohort.HOME_OFFICE.name)
      val mockInfo = mockOrderListInformation(mockOrder)
      val pageable = PageRequest.of(1, 10)
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(Cohort.HOME_OFFICE))
      whenever(repo.findHomeOfficeOrders(pageable)).thenReturn(
        SliceImpl(listOf(mockInfo), pageable, true),
      )

      val results = service.listOrders(authentication, OrderListView.HOME_OFFICE_ORDERS, page = 1, size = 10)

      assertThat(results.content.first().id).isEqualTo(mockOrder.id)
      assertThat(results.page).isEqualTo(1)
      assertThat(results.size).isEqualTo(10)
      assertThat(results.hasNext).isTrue()
      verify(repo).findHomeOfficeOrders(pageable)
    }

    @Test
    fun `listOrders rejects page sizes above the maximum`() {
      assertThatThrownBy { service.listOrders(authentication, size = OrderService.MAX_ORDER_LIST_PAGE_SIZE + 1) }
        .isInstanceOf(BadRequestException::class.java)
    }

    @Test
    fun `PRISON_ORDERS returns all in-progress orders the user's prison`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(
        startDate = mockStartDate,
        endDate = mockEndDate,
        ownerCohort = Prison.BEDFORD_PRISON.name,
      )
      val mockInfo = mockOrderListInformation(mockOrder)
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(
        UserCohort(
          Cohort.PRISON,
          activeCaseLoadId = Prison.BEDFORD_PRISON.ids.first(),
        ),
      )
      whenever(
        repo.findPrisonOrders(
          listOf(Prison.BEDFORD_PRISON.name),
          PageRequest.of(0, OrderService.DEFAULT_ORDER_LIST_PAGE_SIZE),
        ),
      )
        .thenReturn(pageOf(mockInfo))

      val results = service.listOrders(authentication, OrderListView.PRISON_ORDERS)

      assertThat(results.content.first().id).isEqualTo(mockOrder.id)
    }

    @Test
    fun `PRISON_ORDERS returns empty when the caseload maps to no prisons`() {
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(
        UserCohort(Cohort.PRISON, activeCaseLoadId = "UNKNOWN"),
      )

      val results = service.listOrders(authentication, OrderListView.PRISON_ORDERS)

      assertThat(results.content).isEmpty()
      verify(repo, never()).findPrisonOrders(any(), any())
    }

    @Test
    fun `listOrders maps lastUpdatedBy and lastUpdatedDateTime into the response`() {
      val fixedTime = OffsetDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneOffset.UTC)
      val mockOrder = TestUtilities.createReadyToSubmitOrder(startDate = mockStartDate, endDate = mockEndDate)
      mockOrder.lastUpdatedBy = "Bob Smith"
      mockOrder.lastUpdatedDateTime = fixedTime
      val mockInfo = mockOrderListInformation(mockOrder)
      whenever(repo.findMyOrders("mockUser", PageRequest.of(0, OrderService.DEFAULT_ORDER_LIST_PAGE_SIZE)))
        .thenReturn(pageOf(mockInfo))

      val results = service.listOrders(authentication, OrderListView.MY_ORDERS)

      assertThat(results.content.first().lastUpdatedBy).isEqualTo("Bob Smith")
      assertThat(results.content.first().lastUpdatedDateTime).isEqualTo(fixedTime)
    }
  }

  @Test
  fun `Should be able to search for orders`() {
    val mockResult = OrderSearchResultDto(
      id = UUID.randomUUID(),
      status = OrderStatus.IN_PROGRESS,
      type = RequestType.REQUEST,
      deviceWearer = OrderSearchResultDeviceWearerDto(firstName = "Bob", lastName = "Smith"),
      addresses = emptyList(),
      monitoringConditions = OrderSearchResultMonitoringConditionsDto(),
    )

    val authentication = mock(JwtAuthenticationToken::class.java)
    whenever(userCohortService.getUserCohort(authentication)).thenReturn(
      UserCohort(Cohort.PRISON),
    )
    whenever(repo.searchOrders(any())).thenReturn(listOf(mockResult))

    val result = service.searchOrders("Bob Smith", authentication)

    assertThat(result).isEqualTo(listOf(mockResult))
  }

  @ParameterizedTest(name = "createVersion with status {0}")
  @MethodSource("orderStatusesForCreateVersion")
  fun `createVersion with status`(status: OrderStatus, shouldThrow: Boolean) {
    val orderId = UUID.randomUUID()
    val versionId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      id = orderId,
      versionId = versionId,
      status = status,
    )
    whenever(repo.findById(orderId)).thenReturn(Optional.of(order))
    whenever(authentication.name).thenReturn(order.username)
    whenever(repo.save(any<Order>())).thenReturn(order)

    if (shouldThrow) {
      val exception = assertThrows<BadRequestException> {
        service.createVersion(orderId, authentication, RequestType.VARIATION)
      }
      assertThat(exception.message).isEqualTo("New order version is not allowed for order with status $status")
    } else {
      service.createVersion(orderId, authentication, RequestType.VARIATION)
      assertSingleStatusUpdate(order, ProcessingStatus.VERSION_CREATED)
      argumentCaptor<Order>().apply {
        verify(repo).save(capture())
        assertThat(firstValue.versions).hasSizeGreaterThanOrEqualTo(2)
        assertThat(firstValue.versions.last().status).isEqualTo(OrderStatus.IN_PROGRESS)
      }
    }
  }

  @Nested
  @DisplayName("Create Version")
  inner class CreateVersion {
    val originalVersionId: UUID = UUID.randomUUID()
    val mockLicenceDocumentId: UUID = UUID.randomUUID()
    val mockPhotoDocumentId: UUID = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      versionId = originalVersionId,
      startDate = mockStartDate,
      endDate = mockEndDate,
      status = OrderStatus.SUBMITTED,
      dataDictionaryVersion = DataDictionaryVersion.DDV4,
      installationLocation = InstallationLocation(
        versionId = originalVersionId,
        location = InstallationLocationType.PRISON,
      ),
      installationAppointment = InstallationAppointment(
        versionId = originalVersionId,
        appointmentDate = mockStartDate,
      ),
      documents = mutableListOf(
        AdditionalDocument(
          versionId = originalVersionId,
          fileName = "MockFile",
          fileType = DocumentType.LICENCE,
          documentId = mockLicenceDocumentId,
        ),
        AdditionalDocument(
          versionId = originalVersionId,
          fileName = "MockPhotoFile",
          fileType = DocumentType.PHOTO_ID,
          documentId = mockPhotoDocumentId,
        ),
      ),
    )
    val originalVersion = order.versions.find { it.id == originalVersionId }

    @BeforeEach
    fun setup() {
      val featureFlags = FeatureFlags(ddV6CourtMappings = true, dataDictionaryVersion = DataDictionaryVersion.DDV5)
      service = OrderService(fmsService, featureFlags, manageUserApi, statusUpdateRepo)
      service.userCohortService = userCohortService
      service.orderRepo = repo
      whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
      whenever(repo.save(order)).thenReturn(order)
    }

    @Test
    fun `A variation of a legacy order retains its missing Sentencing Act flag`() {
      order.isSentencingAct = null
      whenever(authentication.name).thenReturn(order.username)

      service.createVersion(order.id, authentication, RequestType.VARIATION)

      assertThat(order.versions.last().isSentencingAct).isNull()
    }

    @Test
    fun `An amendment inherits the original Sentencing Act flag`() {
      order.isSentencingAct = true
      whenever(authentication.name).thenReturn(order.username)

      service.createVersion(order.id, authentication, RequestType.AMEND_ORIGINAL_REQUEST)

      assertThat(order.versions.last().isSentencingAct).isTrue()
    }

    @Test
    fun `A new version inherits the CVL licence approval date`() {
      val approval = LocalDateTime.of(2026, 1, 1, 0, 0)
      order.cvlLicenceApproval = approval
      whenever(authentication.name).thenReturn(order.username)

      service.createVersion(order.id, authentication, RequestType.VARIATION)

      assertThat(order.versions.last().cvlLicenceApproval).isEqualTo(approval)
    }

    @Nested
    @DisplayName("Create Version as Variation")
    inner class CreateVersionAsVariation {
      @BeforeEach
      fun setup() {
        whenever(authentication.name).thenReturn(order.username)
        order.orderParameters!!.havePhoto = true
        order.detailsOfInstallation = DetailsOfInstallation(
          versionId = originalVersionId,
          riskCategory = arrayOf("THREATS_OF_VIOLENCE"),
          riskDetails = "some details",
          riskCheck = YesNoUnknown.YES,
        )
        service.createVersion(order.id, authentication, RequestType.VARIATION)
      }

      @Test
      fun `It should create an new order version with type VARIATION`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.id).isEqualTo(order.id)
          assertThat(firstValue.versions.count()).isEqualTo(2)
          assertThat(firstValue.versions.last().id).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().status).isEqualTo(OrderStatus.IN_PROGRESS)
          assertThat(firstValue.versions.last().type).isEqualTo(RequestType.VARIATION)
          assertThat(firstValue.versions.last().username).isEqualTo(order.username)
          assertThat(firstValue.versions.last().versionId).isEqualTo(1)
        }
      }

      @Test
      fun `It should create an new order version with current default data dictionary version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.id).isEqualTo(order.id)

          assertThat(firstValue.versions.last().dataDictionaryVersion).isEqualTo(DataDictionaryVersion.DDV5)
        }
      }

      @Test
      fun `It should create an new order version with type VARIATION and original version is not modified`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.first())
            .isEqualTo(originalVersion)
        }
      }

      @Test
      fun `It should create an new order version with empty variation details`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().variationDetails).isNull()
        }
      }

      @Test
      fun `It should clone orderParameters referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().orderParameters).isNotNull()
          assertThat(firstValue.versions.last().orderParameters?.versionId)
            .isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().orderParameters?.versionId)
            .isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().orderParameters?.havePhoto).isFalse()
          assertThat(originalVersion?.orderParameters?.havePhoto).isTrue()
        }
      }

      @Test
      fun `It should clone deviceWearer referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().deviceWearer).isNotNull()
          assertThat(firstValue.versions.last().deviceWearer?.versionId).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().deviceWearer?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().deviceWearer)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.deviceWearer)
        }
      }

      @Test
      fun `It should clone deviceWearerResponsibleAdult referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().deviceWearerResponsibleAdult).isNotNull()
          assertThat(
            firstValue.versions.last().deviceWearerResponsibleAdult?.versionId,
          ).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().deviceWearerResponsibleAdult?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().deviceWearerResponsibleAdult)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.deviceWearerResponsibleAdult)
        }
      }

      @Test
      fun `It should clone contactDetails referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().contactDetails).isNotNull()
          assertThat(firstValue.versions.last().contactDetails?.versionId)
            .isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().contactDetails?.versionId)
            .isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().contactDetails)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.contactDetails)
        }
      }

      @Test
      fun `It should clone curfewConditions referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().curfewConditions).isNotNull()
          assertThat(firstValue.versions.last().curfewConditions?.versionId).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().curfewConditions?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().curfewConditions)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.curfewConditions)
        }
      }

      @Test
      fun `It should clone curfewReleaseDateConditions referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().curfewReleaseDateConditions).isNotNull()
          assertThat(
            firstValue.versions.last().curfewReleaseDateConditions?.versionId,
          ).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().curfewReleaseDateConditions?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().curfewReleaseDateConditions)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.curfewReleaseDateConditions)
        }
      }

      @Test
      fun `It should clone installationAndRisk referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          val copiedRisk = firstValue.versions.last().installationAndRisk
          assertThat(copiedRisk).isNotNull()
          assertThat(copiedRisk?.id).isNotEqualTo(originalVersion?.installationAndRisk?.id)
          assertThat(copiedRisk?.versionId).isEqualTo(firstValue.versions.last().id)
          assertThat(copiedRisk)
            .usingRecursiveComparison()
            .ignoringFields("id", "versionId", "version")
            .isEqualTo(originalVersion?.installationAndRisk)
        }
      }

      @Test
      fun `It should clone detailsOfInstallation referencing new version and it clears riskCheck`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          val source = firstValue.versions.first().detailsOfInstallation
          val copied = firstValue.versions.last().detailsOfInstallation

          assertThat(copied).isNotNull()
          assertThat(copied?.id).isNotEqualTo(originalVersion?.detailsOfInstallation?.id)
          assertThat(copied?.versionId).isEqualTo(firstValue.versions.last().id)
          assertThat(copied?.riskCategory).containsExactly("THREATS_OF_VIOLENCE")
          assertThat(copied?.riskDetails).isEqualTo("some details")
          assertThat(copied?.riskCheck).isNull()
          assertThat(source?.riskCheck).isEqualTo(YesNoUnknown.YES)
        }
      }

      @Test
      fun `It should clone interestedParties referencing new version and clear notifying organisation data`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          val originalIP = firstValue.versions.last().interestedParties
          val newIP = firstValue.versions.last().interestedParties
          assertThat(firstValue.versions.last().interestedParties).isNotNull()
          assertThat(newIP?.versionId).isEqualTo(firstValue.versions.last().id)
          assertThat(newIP?.versionId).isNotEqualTo(originalVersionId)
          assertThat(newIP?.responsibleOrganisation).isEqualTo(originalIP?.responsibleOrganisation)
          assertThat(newIP?.responsibleOrganisationRegion).isEqualTo(originalIP?.responsibleOrganisationRegion)
          assertThat(newIP?.responsibleOrganisationEmail).isEqualTo(originalIP?.responsibleOrganisationEmail)
          assertThat(newIP?.responsibleOfficerName).isEqualTo(originalIP?.responsibleOfficerName)
          assertThat(newIP?.responsibleOfficerFirstName).isEqualTo(originalIP?.responsibleOfficerFirstName)
          assertThat(newIP?.responsibleOfficerLastName).isEqualTo(originalIP?.responsibleOfficerLastName)
          assertThat(newIP?.responsibleOfficerEmail).isEqualTo(originalIP?.responsibleOfficerEmail)
          assertThat(newIP?.responsibleOfficerPhoneNumber).isEqualTo(originalIP?.responsibleOfficerPhoneNumber)
          assertThat(newIP?.notifyingOrganisation).isNull()
          assertThat(newIP?.notifyingOrganisationName).isNull()
          assertThat(newIP?.notifyingOrganisationEmail).isNull()
          assertThat(firstValue.versions.last().interestedParties)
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
            .isEqualTo(originalVersion?.interestedParties)
        }
      }

      @Test
      fun `Should only clear notifying org is user type does not match`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().interestedParties?.notifyingOrganisation).isNull()
          assertThat(firstValue.versions.last().interestedParties?.notifyingOrganisationName).isNull()
          assertThat(firstValue.versions.last().interestedParties?.notifyingOrganisationEmail).isNull()
        }
      }

      @Test
      fun `It should clone probationDeliveryUnit referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().probationDeliveryUnit).isNotNull()
          assertThat(
            firstValue.versions.last().probationDeliveryUnit?.versionId,
          ).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().probationDeliveryUnit?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().probationDeliveryUnit)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.probationDeliveryUnit)
        }
      }

      @Test
      fun `It should clone monitoringConditions referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().monitoringConditions).isNotNull()
          assertThat(
            firstValue.versions.last().monitoringConditions?.versionId,
          ).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().monitoringConditions?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().monitoringConditions)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
              "startDate",
              "endDate",
            )
            .isEqualTo(originalVersion?.monitoringConditions)

          assertThat(
            firstValue.versions.last().monitoringConditions!!.startDate,
          ).isEqualTo(originalVersion?.monitoringConditions?.startDate)
          assertThat(
            firstValue.versions.last().monitoringConditions!!.endDate,
          ).isEqualTo(originalVersion?.monitoringConditions?.endDate)
        }
      }

      @Test
      fun `It should clone installationLocation referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(
            firstValue.versions.last().installationLocation?.versionId,
          ).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().installationLocation?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().installationLocation)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.installationLocation)
        }
      }

      @Test
      fun `It should clone installationAppointment referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(
            firstValue.versions.last().installationAppointment?.versionId,
          ).isEqualTo(firstValue.versions.last().id)
          assertThat(firstValue.versions.last().installationAppointment?.versionId).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().installationAppointment)
            .usingRecursiveComparison()
            .ignoringCollectionOrder()
            .ignoringFields(
              "id",
              "versionId",
              "version",
            )
            .isEqualTo(originalVersion?.installationAppointment)
        }
      }

      @Test
      fun `It should clone additionalDocuments except photos referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().additionalDocuments.map { it.fileType })
            .containsExactly(DocumentType.LICENCE)
          assertThat(originalVersion?.additionalDocuments?.map { it.fileType })
            .containsExactly(DocumentType.LICENCE, DocumentType.PHOTO_ID)

          firstValue.versions.last().additionalDocuments.forEach {
            assertThat(it.versionId).isEqualTo(firstValue.versions.last().id)
            assertThat(it.versionId).isNotEqualTo(originalVersionId)
            val originalFile = originalVersion?.additionalDocuments?.single { document ->
              document.documentId == it.documentId
            }
            assertThat(it.id).isNotEqualTo(originalFile?.id)
            assertThat(it)
              .usingRecursiveComparison()
              .ignoringCollectionOrder()
              .ignoringFields(
                "id",
                "versionId",
                "version",
              )
              .isEqualTo(originalFile)
          }
        }
      }

      @Test
      fun `It should clone addresses referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().addresses.count()).isEqualTo(3)

          firstValue.versions.last().addresses.forEach {
            assertThat(it.versionId).isEqualTo(firstValue.versions.last().id)
            assertThat(it.versionId).isNotEqualTo(originalVersionId)
          }
          for (i in firstValue.versions.last().addresses.indices) {
            val file = firstValue.versions.last().addresses[i]
            val originalFile = originalVersion?.addresses[i]
            assertThat(file)
              .usingRecursiveComparison()
              .ignoringCollectionOrder()
              .ignoringFields(
                "id",
                "versionId",
                "version",
              )
              .isEqualTo(originalFile)
          }
        }
      }

      @Test
      fun `It should clone curfewTimeTable referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(
            firstValue.versions.last().curfewTimeTable.count(),
          ).isEqualTo(originalVersion?.curfewTimeTable?.count())

          firstValue.versions.last().curfewTimeTable.forEach {
            assertThat(it.versionId).isEqualTo(firstValue.versions.last().id)
            assertThat(it.versionId).isNotEqualTo(originalVersionId)
          }
          for (i in firstValue.versions.last().curfewTimeTable.indices) {
            val file = firstValue.versions.last().curfewTimeTable[i]
            val originalFile = originalVersion?.curfewTimeTable[i]
            assertThat(file)
              .usingRecursiveComparison()
              .ignoringCollectionOrder()
              .ignoringFields(
                "id",
                "versionId",
                "version",
              )
              .isEqualTo(originalFile)
          }
        }
      }

      @Test
      fun `It should clone enforcementZoneConditions referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(
            firstValue.versions.last().enforcementZoneConditions.count(),
          ).isEqualTo(originalVersion?.enforcementZoneConditions?.count())

          firstValue.versions.last().enforcementZoneConditions.forEach {
            assertThat(it.versionId).isEqualTo(firstValue.versions.last().id)
            assertThat(it.versionId).isNotEqualTo(originalVersionId)
          }
          for (i in firstValue.versions.last().enforcementZoneConditions.indices) {
            val file = firstValue.versions.last().enforcementZoneConditions[i]
            val originalFile = originalVersion?.enforcementZoneConditions[i]
            assertThat(file)
              .usingRecursiveComparison()
              .ignoringCollectionOrder()
              .ignoringFields(
                "id",
                "versionId",
                "version",
              )
              .isEqualTo(originalFile)
          }
        }
      }

      @Test
      fun `It should clone mandatoryAttendanceConditions referencing new version`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(
            firstValue.versions.last().mandatoryAttendanceConditions.count(),
          ).isEqualTo(originalVersion?.mandatoryAttendanceConditions?.count())

          firstValue.versions.last().mandatoryAttendanceConditions.forEach {
            assertThat(it.versionId).isEqualTo(firstValue.versions.last().id)
            assertThat(it.versionId).isNotEqualTo(originalVersionId)
          }
          for (i in firstValue.versions.last().mandatoryAttendanceConditions.indices) {
            val file = firstValue.versions.last().mandatoryAttendanceConditions[i]
            val originalFile = originalVersion?.mandatoryAttendanceConditions[i]
            assertThat(file)
              .usingRecursiveComparison()
              .ignoringCollectionOrder()
              .ignoringFields(
                "id",
                "versionId",
                "version",
              )
              .isEqualTo(originalFile)
          }
        }
      }
    }

    @Nested
    @DisplayName("Create Version as Variation with same cohort")
    inner class CreateVersionAsVariationSameCohort {
      @BeforeEach
      fun setup() {
        val mockUserCohort = UserCohort(Cohort.PRISON)
        whenever(userCohortService.getUserCohort(authentication)).thenReturn(mockUserCohort)
        whenever(userCohortService.matchesNotifyingOrg(mockUserCohort.cohort, "PRISON")).thenReturn(true)
      }

      @Test
      fun `Should not clear notifying org when user type matches`() {
        service.createVersion(order.id, authentication, RequestType.VARIATION)
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.versions.last().interestedParties?.notifyingOrganisation).isNotNull()
          assertThat(firstValue.versions.last().interestedParties?.notifyingOrganisationName).isNotNull()
          assertThat(firstValue.versions.last().interestedParties?.notifyingOrganisationEmail).isNotNull()
        }
      }
    }

    @Nested
    @DisplayName("Create Version as Variation")
    inner class CreateVersionAsVariationInPast {
      val orderInPast = TestUtilities.createReadyToSubmitOrder(
        versionId = originalVersionId,
        startDate = mockStartDate,
        endDate = mockEndDate,
        status = OrderStatus.SUBMITTED,
        dataDictionaryVersion = DataDictionaryVersion.DDV4,
      ).apply {
        monitoringConditions?.startDate = ZonedDateTime.now().minusMonths(1)
      }

      @BeforeEach
      fun setup() {
        val featureFlags = FeatureFlags(ddV6CourtMappings = true, dataDictionaryVersion = DataDictionaryVersion.DDV5)
        service = OrderService(fmsService, featureFlags, manageUserApi, statusUpdateRepo)
        service.orderRepo = repo
        service.userCohortService = userCohortService
        whenever(repo.findById(orderInPast.id)).thenReturn(Optional.of(orderInPast))
        whenever(repo.save(orderInPast)).thenReturn(orderInPast)
      }

      @Test
      fun `Should clear notifying org when start date is in past`() {
        service.createVersion(orderInPast.id, authentication, RequestType.VARIATION)
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())

          val newIP = firstValue.versions.last().interestedParties
          assertThat(newIP?.responsibleOrganisation).isNull()
          assertThat(newIP?.responsibleOrganisationRegion).isNull()
          assertThat(newIP?.responsibleOrganisationEmail).isNull()
          assertThat(newIP?.responsibleOfficerName).isNull()
          assertThat(newIP?.responsibleOfficerFirstName).isNull()
          assertThat(newIP?.responsibleOfficerLastName).isNull()
          assertThat(newIP?.responsibleOfficerEmail).isNull()
          assertThat(newIP?.responsibleOfficerPhoneNumber).isNull()
        }
      }
    }

    @Nested
    @DisplayName("Create Version as amend original request")
    inner class CreateVersionAsRequest {
      @BeforeEach
      fun setup() {
        whenever(authentication.name).thenReturn(order.username)
        order.detailsOfInstallation = DetailsOfInstallation(
          versionId = originalVersionId,
          riskCategory = arrayOf("THREATS_OF_VIOLENCE"),
          riskDetails = "some details",
          riskCheck = YesNoUnknown.YES,
        )
        service.createVersion(order.id, authentication, RequestType.AMEND_ORIGINAL_REQUEST)
      }

      @Test
      fun `It should create an new order version with type Request`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.id).isEqualTo(order.id)
          assertThat(firstValue.versions.count()).isEqualTo(2)
          assertThat(firstValue.versions.last().id).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().status).isEqualTo(OrderStatus.IN_PROGRESS)
          assertThat(firstValue.versions.last().type).isEqualTo(RequestType.AMEND_ORIGINAL_REQUEST)
          assertThat(firstValue.versions.last().username).isEqualTo(order.username)
          assertThat(firstValue.versions.last().versionId).isEqualTo(1)
        }
      }

      @Test
      fun `It should preserve the previous version type`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.id).isEqualTo(order.id)
          assertThat(firstValue.versions.first().type).isEqualTo(RequestType.REQUEST)
        }
      }

      @Test
      fun `It should clone detailsOfInstallation referencing new version and it clears riskCheck`() {
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          val source = firstValue.versions.first().detailsOfInstallation
          val copied = firstValue.versions.last().detailsOfInstallation

          assertThat(copied).isNotNull()
          assertThat(copied?.id).isNotEqualTo(source?.id)
          assertThat(copied?.id).isNotEqualTo(originalVersion?.detailsOfInstallation?.id)
          assertThat(copied?.versionId).isEqualTo(firstValue.versions.last().id)
          assertThat(copied?.riskCategory).containsExactly("THREATS_OF_VIOLENCE")
          assertThat(copied?.riskDetails).isEqualTo("some details")
          assertThat(copied?.riskCheck).isNull()
          assertThat(source?.riskCheck).isEqualTo(YesNoUnknown.YES)
        }
      }
    }

    @Nested
    @DisplayName("Licence on a change")
    inner class LicenceOnAChange {
      private val inThePast = ZonedDateTime.now().minusMonths(1)
      private val inTheFuture = ZonedDateTime.now().plusMonths(1)
      private val allDocuments = listOf(DocumentType.LICENCE, DocumentType.COURT_ORDER, DocumentType.PHOTO_ID)
      private val variationDocuments = listOf(DocumentType.LICENCE, DocumentType.COURT_ORDER)

      private fun submittedOrder(
        startDate: ZonedDateTime,
        status: OrderStatus = OrderStatus.SUBMITTED,
        requestType: RequestType = RequestType.REQUEST,
      ): Order {
        val versionId = UUID.randomUUID()
        return TestUtilities.createReadyToSubmitOrder(
          versionId = versionId,
          status = status,
          username = authentication.name,
          startDate = startDate,
          endDate = ZonedDateTime.now().plusMonths(6),
          requestType = requestType,
          documents = allDocuments
            .map { AdditionalDocument(versionId = versionId, fileType = it, documentId = UUID.randomUUID()) }
            .toMutableList(),
        ).apply {
          orderParameters!!.haveCourtOrder = true
          orderParameters!!.haveLicence = true
        }
      }

      private fun changeAs(cohort: Cohort, order: Order, type: RequestType = RequestType.VARIATION): OrderVersion {
        whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(cohort))
        whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
        whenever(repo.save(order)).thenReturn(order)
        service.createVersion(order.id, authentication, type)
        return order.getCurrentVersion()
      }

      private fun OrderVersion.documentTypes() = additionalDocuments.map { it.fileType }

      @ParameterizedTest(name = "{0} - {1}")
      @MethodSource(
        "uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.OrderServiceTest#licenceReconfirmationScenarios",
      )
      fun `Prison and probation users changing a past-dated order do not keep the licence`(
        cohort: Cohort,
        type: RequestType,
      ) {
        val order = submittedOrder(startDate = inThePast)
        val sourceVersion = order.getCurrentVersion()

        val change = changeAs(cohort, order, type)

        assertThat(change.documentTypes()).containsExactly(DocumentType.COURT_ORDER)
        assertThat(change.orderParameters?.haveCourtOrder).isTrue()
        assertThat(sourceVersion.documentTypes()).containsExactlyInAnyOrderElementsOf(allDocuments)
      }

      @Test
      fun `The start date is calculated from the copied conditions`() {
        val order = submittedOrder(startDate = inThePast).apply { monitoringConditions!!.startDate = inTheFuture }

        val change = changeAs(Cohort.PROBATION, order)

        assertThat(change.documentTypes()).doesNotContain(DocumentType.LICENCE)
      }

      @ParameterizedTest
      @EnumSource(value = Cohort::class, names = ["PROBATION", "PRISON"])
      fun `Prison and probation users changing a future-dated order keep the licence`(cohort: Cohort) {
        val change = changeAs(cohort, submittedOrder(startDate = inTheFuture))

        assertThat(change.documentTypes()).containsExactlyInAnyOrderElementsOf(variationDocuments)
      }

      @ParameterizedTest(name = "{0}")
      @MethodSource(
        "uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.OrderServiceTest#cohortsRetainingLicence",
      )
      fun `Users outside prison and probation changing a past-dated order keep the licence`(cohort: Cohort) {
        val change = changeAs(cohort, submittedOrder(startDate = inThePast))

        assertThat(change.documentTypes()).containsExactlyInAnyOrderElementsOf(variationDocuments)
      }

      @Test
      fun `A probation user amending a rejected order keeps the licence`() {
        val order =
          submittedOrder(startDate = inThePast, status = OrderStatus.REJECTED, requestType = RequestType.VARIATION)

        val change = changeAs(Cohort.PROBATION, order, RequestType.AMEND_ORIGINAL_REQUEST)

        assertThat(change.documentTypes()).containsExactlyInAnyOrderElementsOf(allDocuments)
      }

      @Test
      fun `A probation user making a variation from a rejected order keeps the licence`() {
        val order =
          submittedOrder(startDate = inThePast, status = OrderStatus.REJECTED, requestType = RequestType.VARIATION)

        val change = changeAs(Cohort.PROBATION, order)

        assertThat(change.documentTypes()).containsExactlyInAnyOrderElementsOf(variationDocuments)
      }

      @ParameterizedTest(name = "{0}")
      @EnumSource(RequestType::class, names = ["VARIATION", "AMEND_ORIGINAL_REQUEST"])
      fun `Whether a new licence is needed is asked again on every new version`(type: RequestType) {
        val change = changeAs(Cohort.PRISON, submittedOrder(startDate = inTheFuture), type)

        assertThat(change.orderParameters?.haveLicence).isNull()
      }

      @Test
      fun `A second change does not keep the licence uploaded with the first change`() {
        val order = submittedOrder(startDate = inThePast)
        val firstChange = changeAs(Cohort.PROBATION, order)
        firstChange.additionalDocuments.add(
          AdditionalDocument(
            versionId = firstChange.id,
            fileType = DocumentType.LICENCE,
            documentId = UUID.randomUUID(),
          ),
        )
        firstChange.orderParameters!!.haveLicence = true
        firstChange.status = OrderStatus.SUBMITTED

        val secondChange = changeAs(Cohort.PROBATION, order)

        assertThat(secondChange.documentTypes()).doesNotContain(DocumentType.LICENCE)
      }
    }

    @Nested
    @DisplayName("Create version from fms latest order version")
    inner class CreateVersionFromFms {
      @BeforeEach
      fun setup() {
        order.monitoringConditions!!.startDate = ZonedDateTime.now().minusMonths(1)
        val mockVersionId = UUID.randomUUID()
        val mockVersion = OrderVersion(
          id = mockVersionId,
          versionId = 0,
          status = OrderStatus.SUBMITTED,
          type = RequestType.REQUEST,
          orderId = order.id,
          deviceWearer = DeviceWearer(versionId = mockVersionId, firstName = "FMS", lastName = "User"),
          dataDictionaryVersion = DataDictionaryVersion.DDV6,
          username = "fms-user",
        )
        whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
        whenever(repo.save(order)).thenReturn(order)
        val mockUserCohort = UserCohort(Cohort.PROBATION)
        whenever(userCohortService.getUserCohort(authentication)).thenReturn(mockUserCohort)
        whenever(userCohortService.matchesNotifyingOrg(mockUserCohort.cohort, "PRISON")).thenReturn(true)
        whenever(fmsService.getLatestOrderVersion(order)).thenReturn(mockVersion)
      }

      @ParameterizedTest
      @CsvSource("PRISON,PRISON", "PROBATION,PROBATION", "PROBATION,YCS", "OTHER,PRISON")
      fun `It does not retrieve FMS data unless a probation user changes a prison order`(
        cohort: Cohort,
        notifyingOrganisation: String,
      ) {
        order.interestedParties = order.interestedParties!!.copy(notifyingOrganisation = notifyingOrganisation)
        whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(cohort))

        service.createVersion(order.id, authentication, RequestType.VARIATION)

        verify(fmsService, never()).getLatestOrderVersion(order)
        assertThat(order.versions.last().deviceWearer?.firstName).isNotEqualTo("FMS")
      }

      @Test
      fun `It does not retrieve FMS data for an order without interested parties`() {
        order.interestedParties = null
        whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(Cohort.PROBATION))

        service.createVersion(order.id, authentication, RequestType.VARIATION)

        verify(fmsService, never()).getLatestOrderVersion(order)
      }

      @Test
      fun `It copies the imported curfew enforceable period without extending the new draft`() {
        val sourceEnd = order.getMonitoringEndDate()
        val importedId = UUID.randomUUID()
        val dto = MonitoringOrder(
          orderStart = "2026-11-30 00:00:00",
          orderEnd = "2027-05-30 22:59:00",
          curfewStart = "2026-11-30 19:00:00",
          curfewEnd = "2027-05-31 07:00:00",
          enforceableCondition = mutableListOf(
            EnforceableCondition("Curfew with EM", "2026-11-30 00:00:00", "2027-05-30 23:59:00"),
          ),
        )
        val importedCurfew = requireNotNull(dto.toCurfewConditions(importedId))
        val importedVersion = OrderVersion(
          id = importedId,
          orderId = order.id,
          username = "fms-user",
          status = OrderStatus.IN_PROGRESS,
          type = RequestType.VARIATION,
          dataDictionaryVersion = DataDictionaryVersion.DDV7,
          deviceWearer = DeviceWearer(versionId = importedId),
          monitoringConditions = dto.toMonitoringConditions(importedId),
          curfewConditions = importedCurfew,
        )
        whenever(fmsService.getLatestOrderVersion(order)).thenReturn(importedVersion)

        service.createVersion(order.id, authentication, RequestType.VARIATION)

        val draft = order.getCurrentVersion()
        val copiedCurfew = requireNotNull(draft.curfewConditions)
        assertThat(draft.getMonitoringEndDate()?.toInstant().toString()).isEqualTo("2027-05-30T22:59:00Z")
        assertThat(copiedCurfew.startDate).isEqualTo(importedCurfew.startDate)
        assertThat(copiedCurfew.endDate).isEqualTo(importedCurfew.endDate)
        assertThat(copiedCurfew.id).isNotEqualTo(importedCurfew.id)
        assertThat(copiedCurfew.versionId).isEqualTo(draft.id)
        assertThat(order.versions.first().getMonitoringEndDate()).isEqualTo(sourceEnd)
      }

      @Test
      fun `It inherits Sentencing Act from the order rather than FMS`() {
        order.isSentencingAct = true

        service.createVersion(order.id, authentication, RequestType.VARIATION)

        assertThat(order.versions.last().isSentencingAct).isTrue()
        verify(fmsService).getLatestOrderVersion(order)
      }

      @Test
      fun `It should create an new order version from fms version`() {
        service.createVersion(order.id, authentication, RequestType.VARIATION)
        verify(fmsService).getLatestOrderVersion(order)
        argumentCaptor<Order>().apply {
          verify(repo, times(1)).save(capture())
          assertThat(firstValue.id).isEqualTo(order.id)
          assertThat(firstValue.versions.count()).isEqualTo(2)
          assertThat(firstValue.versions.last().id).isNotEqualTo(originalVersionId)
          assertThat(firstValue.versions.last().status).isEqualTo(OrderStatus.IN_PROGRESS)
          assertThat(firstValue.versions.last().type).isEqualTo(RequestType.VARIATION)
          assertThat(firstValue.versions.last().username).isEqualTo("mockUser")
          assertThat(firstValue.versions.last().deviceWearer?.firstName).isEqualTo("FMS")
          assertThat(firstValue.versions.last().deviceWearer?.lastName).isEqualTo("User")
          assertThat(firstValue.versions.last().versionId).isEqualTo(1)
        }
      }

      @Test
      fun `It should keep the stored form for a future-dated order without retrieving FMS data`() {
        order.monitoringConditions!!.startDate = mockStartDate
        val sourceDeviceWearer = order.deviceWearer

        service.createVersion(order.id, authentication, RequestType.VARIATION)

        verify(fmsService, never()).getLatestOrderVersion(order)
        assertThat(order.deviceWearer)
          .usingRecursiveComparison()
          .ignoringFields("id", "versionId", "version")
          .isEqualTo(sourceDeviceWearer)
      }

      @Test
      fun `It retrieves the latest FMS version when creating a change to an approved community order`() {
        val approvedVariation = TestUtilities.createReadyToSubmitOrder(
          id = UUID.randomUUID(),
          status = OrderStatus.SUBMITTED,
          requestType = RequestType.VARIATION,
          versionNumber = 1,
          startDate = ZonedDateTime.now().minusMonths(1),
        )
        val fmsDob = ZonedDateTime.parse("1990-04-01T00:00+01:00[Europe/London]")
        val refreshedVersion = OrderVersion(
          orderId = approvedVariation.id,
          username = approvedVariation.username,
          status = OrderStatus.IN_PROGRESS,
          type = RequestType.VARIATION,
          dataDictionaryVersion = DataDictionaryVersion.DDV6,
          deviceWearer = approvedVariation.deviceWearer!!.copy(firstName = "Refreshed", dateOfBirth = fmsDob),
        )
        whenever(repo.findById(approvedVariation.id)).thenReturn(Optional.of(approvedVariation))
        whenever(repo.save(approvedVariation)).thenReturn(approvedVariation)
        whenever(authentication.name).thenReturn(approvedVariation.username)
        whenever(fmsService.getLatestOrderVersion(approvedVariation)).thenReturn(refreshedVersion)

        service.createVersion(approvedVariation.id, authentication, RequestType.VARIATION)

        verify(fmsService).getLatestOrderVersion(approvedVariation)
        assertThat(approvedVariation.versions.last().deviceWearer?.firstName).isEqualTo("Refreshed")
        assertThat(approvedVariation.versions.last().deviceWearer?.dateOfBirth)
          .isEqualTo(ZonedDateTime.parse("1990-04-01T00:00:00Z"))
      }

      @Test
      fun `It uses the submitted variation start date when refreshing an in-progress variation`() {
        val approvedVariation = TestUtilities.createReadyToSubmitOrder(
          id = UUID.randomUUID(),
          status = OrderStatus.SUBMITTED,
          requestType = RequestType.VARIATION,
          versionNumber = 1,
          startDate = ZonedDateTime.now().minusMonths(1),
        )
        val submittedVersion = approvedVariation.getCurrentVersion()
        val draftVersionId = UUID.randomUUID()
        val draftVersion = submittedVersion.copy(
          id = draftVersionId,
          versionId = submittedVersion.versionId + 1,
          status = OrderStatus.IN_PROGRESS,
          deviceWearer = approvedVariation.deviceWearer!!.copy(
            id = UUID.randomUUID(),
            versionId = draftVersionId,
            firstName = "Draft",
          ),
          monitoringConditions = approvedVariation.monitoringConditions!!.copy(
            versionId = draftVersionId,
            startDate = ZonedDateTime.now().plusMonths(1),
          ),
        )
        approvedVariation.versions.add(draftVersion)
        val fmsDateOfBirth = ZonedDateTime.parse("1990-04-01T00:00+01:00[Europe/London]")
        val refreshedVersion = OrderVersion(
          orderId = approvedVariation.id,
          username = approvedVariation.username,
          status = OrderStatus.IN_PROGRESS,
          type = RequestType.VARIATION,
          dataDictionaryVersion = DataDictionaryVersion.DDV6,
          deviceWearer = approvedVariation.deviceWearer!!.copy(dateOfBirth = fmsDateOfBirth),
        )
        whenever(repo.findById(approvedVariation.id)).thenReturn(Optional.of(approvedVariation))
        whenever(repo.save(approvedVariation)).thenReturn(approvedVariation)
        whenever(authentication.name).thenReturn(approvedVariation.username)
        whenever(fmsService.getLatestOrderVersion(approvedVariation)).thenReturn(refreshedVersion)

        service.createVersion(approvedVariation.id, authentication, RequestType.VARIATION)

        verify(fmsService).getLatestOrderVersion(approvedVariation)
        assertThat(approvedVariation.versions.last().deviceWearer?.firstName).isEqualTo("Draft")
        assertThat(approvedVariation.versions.last().deviceWearer?.dateOfBirth)
          .isEqualTo(ZonedDateTime.parse("1990-04-01T00:00:00Z"))
      }
    }
  }

  @Nested
  @DisplayName("Cancelled submission amendment")
  inner class CancelledSubmissionReplacement {
    @ParameterizedTest
    @EnumSource(value = OrderStatus::class, names = ["SUBMITTED", "REJECTED"])
    fun `automatic amendments retain stored CVL approval rather than retrieved metadata`(status: OrderStatus) {
      val source = TestUtilities.createReadyToSubmitOrder(
        status = status,
        username = "mockUser",
        startDate = ZonedDateTime.now().minusDays(1),
      )
      val approval = LocalDateTime.of(2026, 1, 1, 0, 0)
      source.cvlLicenceApproval = approval
      val sourceVersion = source.getCurrentVersion()
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(Cohort.PROBATION))
      whenever(fmsService.getLatestOrderVersion(source)).thenReturn(sourceVersion.copy(cvlLicenceApproval = null))

      val result = service.amendOrder(source.id, authentication)

      assertThat(result.order.cvlLicenceApproval).isEqualTo(approval)
      assertThat(sourceVersion.cvlLicenceApproval).isEqualTo(approval)
      if (status == OrderStatus.SUBMITTED) {
        verify(fmsService).getLatestOrderVersion(source)
      } else {
        verify(fmsService, never()).getLatestOrderVersion(source)
      }
    }

    @ParameterizedTest
    @CsvSource("PRISON,PRISON", "PROBATION,YCS", "OTHER,PRISON")
    fun `amendOrder keeps the stored version unless a probation user amends a prison order`(
      cohort: Cohort,
      notifyingOrganisation: String,
    ) {
      val source = TestUtilities.createReadyToSubmitOrder(
        status = OrderStatus.SUBMITTED,
        username = "mockUser",
        startDate = ZonedDateTime.now().minusDays(1),
        notifyingOrganisation = notifyingOrganisation,
      )
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(UserCohort(cohort))

      val result = service.amendOrder(source.id, authentication)

      verify(fmsService, never()).getLatestOrderVersion(source)
      assertThat(result.outcome).isEqualTo(ProcessingStatus.ACCEPTED)
      assertThat(result.order.versions).hasSize(2)
    }

    @Test
    fun `blocks variation creation when the submitted order FMS state is unknown`() {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(fmsService.getCaseState(source)).thenReturn(CaseState.UNKNOWN)
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }

      assertThatThrownBy { service.amendOrder(source.id, authentication) }
        .isInstanceOf(OrderChangeException::class.java)
        .extracting("errorCode").isEqualTo("ORDER_CASE_STILL_PROCESSING")
      assertThat(source.versions).hasSize(1)
      verify(repo, never()).save(source)
    }

    @Test
    fun `creates a variation version for a returned change order without fetching FMS state`() {
      val source = TestUtilities.createReadyToSubmitOrder(
        status = OrderStatus.REJECTED,
        username = "mockUser",
        requestType = RequestType.VARIATION,
      )
      val rejectedVersion = source.getCurrentVersion()
      rejectedVersion.fmsResultId = UUID.randomUUID()
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }

      val result = service.amendOrder(source.id, authentication)
      val replacement = result.order

      assertThat(replacement.id).isEqualTo(source.id)
      assertThat(replacement.versions).hasSize(2)
      assertThat(replacement.getCurrentVersion().id).isNotEqualTo(rejectedVersion.id)
      assertThat(replacement.getCurrentVersion().versionId).isEqualTo(rejectedVersion.versionId + 1)
      assertThat(replacement.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(replacement.type).isEqualTo(RequestType.VARIATION)
      assertThat(result.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(replacement.fmsResultId).isNull()
      assertSingleStatusUpdate(replacement, ProcessingStatus.VERSION_CREATED)
      assertThat(rejectedVersion.orderId).isEqualTo(source.id)
      assertThat(rejectedVersion.status).isEqualTo(OrderStatus.REJECTED)
      assertThat(rejectedVersion.type).isEqualTo(RequestType.VARIATION)
      verify(fmsService, never()).getCaseState(source)
      verify(repo).save(source)
    }

    @Test
    fun `creates a new-order version for a returned new order without fetching FMS state`() {
      val source = TestUtilities.createReadyToSubmitOrder(
        status = OrderStatus.REJECTED,
        username = "mockUser",
        requestType = RequestType.REQUEST,
      )
      val rejectedVersion = source.getCurrentVersion()
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }

      val result = service.amendOrder(source.id, authentication)
      val amendedOrder = result.order

      assertThat(amendedOrder.id).isEqualTo(source.id)
      assertThat(amendedOrder.versions).hasSize(2)
      assertThat(amendedOrder.getCurrentVersion().id).isNotEqualTo(rejectedVersion.id)
      assertThat(amendedOrder.getCurrentVersion().versionId).isEqualTo(rejectedVersion.versionId + 1)
      assertThat(amendedOrder.status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(amendedOrder.type).isEqualTo(RequestType.AMEND_ORIGINAL_REQUEST)
      assertThat(result.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertSingleStatusUpdate(amendedOrder, ProcessingStatus.VERSION_CREATED)
      assertThat(rejectedVersion.status).isEqualTo(OrderStatus.REJECTED)
      assertThat(rejectedVersion.type).isEqualTo(RequestType.REQUEST)
      verify(fmsService, never()).getCaseState(source)
      verify(repo).save(source)
    }

    @ParameterizedTest
    @EnumSource(
      value = CaseState::class,
      names = ["CANCELLED", "CLOSED", "RESOLVED", "AWAITING_VALIDATION"],
      mode = EnumSource.Mode.EXCLUDE,
    )
    fun `submitted orders require a terminal FMS outcome before amendment`(caseState: CaseState) {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(fmsService.getCaseState(source)).thenReturn(caseState)
      assertThatThrownBy { service.amendOrder(source.id, authentication) }
        .isInstanceOf(OrderChangeException::class.java)
        .extracting("errorCode")
        .isEqualTo("ORDER_CASE_STILL_PROCESSING")
      assertThat(source.versions).hasSize(1)
      verify(repo, never()).save(any<Order>())
    }

    @ParameterizedTest
    @EnumSource(value = CaseState::class, names = ["NEW", "OPEN"])
    fun `blocks cloning while FMS is processing`(caseState: CaseState) {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(fmsService.getCaseState(source)).thenReturn(caseState)

      assertThatThrownBy { service.createVersion(source.id, authentication, RequestType.VARIATION) }
        .isInstanceOf(OrderChangeException::class.java)
        .extracting("errorCode")
        .isEqualTo("ORDER_CASE_STILL_PROCESSING")
      verify(repo, never()).save(any<Order>())
    }

    @Test
    fun `allows variation creation for an accepted FMS case`() {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(fmsService.getCaseState(source)).thenReturn(CaseState.AWAITING_VALIDATION)
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }

      val result = service.amendOrder(source.id, authentication)
      val variation = result.order

      assertThat(variation.getCurrentVersion().type).isEqualTo(RequestType.VARIATION)
      assertThat(variation.getCurrentVersion().status).isEqualTo(OrderStatus.IN_PROGRESS)
      assertThat(result.outcome).isEqualTo(ProcessingStatus.ACCEPTED)
      verify(repo).save(source)
    }

    @ParameterizedTest
    @EnumSource(value = CaseState::class, names = ["CANCELLED", "CLOSED", "RESOLVED"])
    fun `blocks variation cloning for rejected cases so callers must use rejected-order operation`(
      caseState: CaseState,
    ) {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(fmsService.getCaseState(source)).thenReturn(caseState)

      assertThatThrownBy { service.createVersion(source.id, authentication, RequestType.VARIATION) }
        .isInstanceOf(OrderChangeException::class.java)
        .extracting("errorCode")
        .isEqualTo("ORDER_CASE_REJECTED")
      verify(repo, never()).save(any<Order>())
    }

    @Test
    fun `selects a rejected amendment for an internally rejected order`() {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.REJECTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }

      val result = service.amendOrder(source.id, authentication)

      assertThat(result.outcome).isEqualTo(ProcessingStatus.REJECTED)
      assertThat(result.order.type).isEqualTo(RequestType.AMEND_ORIGINAL_REQUEST)
      verify(fmsService, never()).getCaseState(source)
      verify(repo).save(source)
    }

    @Test
    fun `the separate service-request operation still refuses rejected orders`() {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.REJECTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))

      assertThatThrownBy { service.createVersion(source.id, authentication, RequestType.VARIATION) }
        .isInstanceOf(OrderChangeException::class.java)
        .extracting("errorCode")
        .isEqualTo("ORDER_CASE_REJECTED")

      verify(fmsService, never()).getCaseState(source)
      verify(repo, never()).save(any<Order>())
    }

    @Test
    fun `allows rejected-order replacement when no FMS case state was previously stored`() {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.REJECTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }

      val replacement = service.amendOrder(source.id, authentication).order

      assertThat(replacement.getCurrentVersion().status).isEqualTo(OrderStatus.IN_PROGRESS)
      verify(fmsService, never()).getCaseState(source)
      verify(repo).save(source)
    }

    @ParameterizedTest
    @EnumSource(value = CaseState::class, names = ["OPEN", "CANCELLED"])
    fun `does not create another replacement when the order already has an in-progress version`(caseState: CaseState) {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.REJECTED, username = "mockUser")
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(fmsService.getCaseState(source)).thenReturn(caseState)
      whenever(repo.save(any<Order>())).thenAnswer { it.getArgument<Order>(0) }

      service.amendOrder(source.id, authentication)

      assertThatThrownBy { service.amendOrder(source.id, authentication) }
        .isInstanceOf(OrderChangeException::class.java)
        .extracting("errorCode")
        .isEqualTo("ORDER_VERSION_NOT_AVAILABLE")
      verify(repo, times(1)).save(any<Order>())
    }
  }

  @Nested
  @DisplayName("Amendment eligibility")
  inner class AmendmentEligibility {
    @ParameterizedTest
    @EnumSource(OrderStatus::class)
    fun `only submitted orders query FMS`(status: OrderStatus) {
      val source = TestUtilities.createReadyToSubmitOrder(status = status, username = "mockUser")
      whenever(fmsService.getCaseState(source)).thenReturn(CaseState.UNKNOWN)

      assertThat(service.canAmend(source)).isEqualTo(status == OrderStatus.REJECTED)

      if (status == OrderStatus.SUBMITTED) {
        verify(fmsService).getCaseState(source)
      } else {
        verify(fmsService, never()).getCaseState(source)
      }
      assertThat(statusUpdates).isEmpty()
      verify(repo, never()).save(source)
    }

    @ParameterizedTest
    @MethodSource(
      "uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.OrderServiceTest#amendmentEligibilityScenarios",
    )
    fun `submitted eligibility records only completed outcomes once without changing audit fields`(
      sourceType: RequestType,
      state: CaseState,
    ) {
      val source = TestUtilities.createReadyToSubmitOrder(
        status = OrderStatus.SUBMITTED,
        username = "mockUser",
        requestType = sourceType,
      )
      val auditTime = source.lastUpdatedDateTime
      val auditUser = source.lastUpdatedBy
      whenever(fmsService.getCaseState(source)).thenReturn(state)
      val expected = if (sourceType in RequestType.VARIATION_TYPES) {
        when (state) {
          CaseState.OPEN, CaseState.AWAITING_VALIDATION, CaseState.RESOLVED -> ProcessingStatus.ACCEPTED
          CaseState.CANCELLED -> ProcessingStatus.REJECTED
          else -> null
        }
      } else {
        when (state) {
          CaseState.AWAITING_VALIDATION -> ProcessingStatus.ACCEPTED
          CaseState.CLOSED, CaseState.CANCELLED, CaseState.RESOLVED -> ProcessingStatus.REJECTED
          else -> null
        }
      }
      val before = ZonedDateTime.now()

      repeat(2) { assertThat(service.canAmend(source)).isEqualTo(expected != null) }

      assertThat(source.status).isEqualTo(OrderStatus.SUBMITTED)
      assertThat(source.lastUpdatedDateTime).isEqualTo(auditTime)
      assertThat(source.lastUpdatedBy).isEqualTo(auditUser)
      if (expected == null) {
        assertThat(statusUpdates).isEmpty()
        verify(statusUpdateRepo, never()).save(any<StatusUpdate>())
      } else {
        val update = statusUpdates.single()
        assertThat(update.status).isEqualTo(expected)
        assertThat(update.orderId).isEqualTo(source.id)
        assertThat(update.orderVersionId).isEqualTo(source.versionId)
        assertThat(update.orderVersionType).isEqualTo(source.type)
        assertThat(update.statusUpdatedBy).isEqualTo("The Electronic Monitoring Service (EMS)")
        assertThat(update.datetimeOfStatusChange).isBetween(before, ZonedDateTime.now())
        assertThat(update.statusUpdateReasons).isEmpty()
        verify(statusUpdateRepo).save(update)
      }
      verify(repo, never()).save(source)
    }

    @Test
    fun `an outcome on an older version does not suppress the current version outcome`() {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED, username = "mockUser")
      val original = source.getCurrentVersion()
      statusUpdates.add(
        StatusUpdate(
          orderId = source.id,
          orderVersionId = original.id,
          orderVersionType = original.type,
          status = ProcessingStatus.ACCEPTED,
          datetimeOfStatusChange = ZonedDateTime.now().minusDays(1),
        ),
      )
      source.versions.add(
        original.copy(id = UUID.randomUUID(), versionId = original.versionId + 1, type = RequestType.VARIATION),
      )

      repeat(2) { assertThat(service.canAmend(source)).isTrue() }

      assertThat(statusUpdates.map { it.orderVersionId }).containsExactly(original.id, source.versionId)
      assertThat(statusUpdates.map { it.status }).containsOnly(ProcessingStatus.ACCEPTED)
      verify(statusUpdateRepo).save(any<StatusUpdate>())
    }

    @ParameterizedTest
    @EnumSource(
      value = RequestType::class,
      names = [
        "REQUEST", "AMEND_ORIGINAL_REQUEST", "VARIATION", "REINSTALL_DEVICE",
        "REVOCATION", "END_MONITORING", "REINSTALL_AT_DIFFERENT_ADDRESS",
      ],
    )
    fun `rejected family determines copied type`(sourceType: RequestType) {
      val source = TestUtilities.createReadyToSubmitOrder(
        status = OrderStatus.SUBMITTED,
        username = "mockUser",
        requestType = sourceType,
      )
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(source)).thenReturn(source)
      whenever(fmsService.getCaseState(source)).thenReturn(CaseState.CANCELLED)
      val original = source.getCurrentVersion()

      val result = service.amendOrder(source.id, authentication)

      assertThat(result.order.type).isEqualTo(
        if (sourceType in RequestType.VARIATION_TYPES) RequestType.VARIATION else RequestType.AMEND_ORIGINAL_REQUEST,
      )
      assertThat(statusUpdates.filter { it.orderVersionId == original.id }.map { it.status })
        .containsExactly(ProcessingStatus.REJECTED)
      assertSingleStatusUpdate(result.order, ProcessingStatus.VERSION_CREATED)
      assertThat(result.outcome).isEqualTo(ProcessingStatus.REJECTED)
      verify(fmsService, never()).getLatestOrderVersion(source)
    }

    @Test
    fun `legacy rejected request types recover their original family`() {
      val source = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.REJECTED, username = "mockUser")
      val original = source.getCurrentVersion()
      source.versions.add(
        original.copy(
          id = UUID.randomUUID(),
          versionId = original.versionId + 1,
          type = RequestType.REJECTED,
        ),
      )
      whenever(repo.findById(source.id)).thenReturn(Optional.of(source))
      whenever(repo.save(source)).thenReturn(source)

      val result = service.amendOrder(source.id, authentication)

      assertThat(result.order.type).isEqualTo(RequestType.AMEND_ORIGINAL_REQUEST)
    }
  }

  @Nested
  @DisplayName("Get version information")
  inner class GetVersionInformation {

    @Test
    fun `Should return version information in the correct order`() {
      val fixedDate = OffsetDateTime.of(2024, 5, 5, 0, 0, 0, 0, ZoneOffset.UTC)
      val secondDate = OffsetDateTime.of(2025, 5, 5, 0, 0, 0, 0, ZoneOffset.UTC)

      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED).apply {
        versions[0].fmsResultDate = fixedDate
        versions.add(
          OrderVersion(
            id = UUID.randomUUID(),
            orderId = this.id,
            username = "mockUser",
            status = OrderStatus.SUBMITTED,
            dataDictionaryVersion = DataDictionaryVersion.DDV5,
            type = RequestType.VARIATION,
            fmsResultDate = secondDate,
            interestedParties = InterestedParties(
              versionId = UUID.randomUUID(),
              notifyingOrganisation = "PROBATION",
              notifyingOrganisationName = "Mock Probation",
            ),
          ),
        )
      }

      whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))

      val result = service.getVersionInformation(mockOrder.id)

      assertThat(
        result,
      ).hasSize(
        2,
      ).extracting("versionId", "fmsResultDate", "status", "notifyingOrganisation", "notifyingOrganisationName")
        .containsExactly(
          tuple(mockOrder.versions[1].id, secondDate, mockOrder.versions[1].status, "PROBATION", "Mock Probation"),
          tuple(mockOrder.versions[0].id, fixedDate, mockOrder.versions[0].status, "PRISON", "WAYLAND_PRISON"),
        )
    }
  }

  @Nested
  @DisplayName("Get specific order version")
  inner class GetSpecificVersion {

    @Test
    fun `Should return the specific version`() {
      val versionId2 = UUID.randomUUID()
      val version2 = OrderVersion(
        id = versionId2,
        orderId = UUID.randomUUID(),
        username = "mockUser",
        status = OrderStatus.SUBMITTED,
        dataDictionaryVersion = DataDictionaryVersion.DDV5,
        type = RequestType.VARIATION,
      )
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED).apply {
        versions.add(version2)
      }

      whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))

      val result = service.getSpecificVersion(mockOrder.id, versionId2)

      assertThat(result).isNotNull()
      assertThat(result.versionId).isEqualTo(versionId2)
      assertThat(result.versions).hasSize(1).containsExactly(version2)
    }

    @Test
    fun `Should throw exception when order ID is not found`() {
      val nonExistentOrderId = UUID.randomUUID()

      whenever(repo.findById(nonExistentOrderId)).thenReturn(Optional.empty())

      assertThatThrownBy {
        service.getSpecificVersion(nonExistentOrderId, UUID.randomUUID())
      }
        .isInstanceOf(EntityNotFoundException::class.java)
        .hasMessage("Order with id $nonExistentOrderId does not exist")
    }

    @Test
    fun `Should throw exception when version ID does not exist within the order`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      val nonExistentVersionId = UUID.randomUUID()

      whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))

      assertThatThrownBy {
        service.getSpecificVersion(mockOrder.id, nonExistentVersionId)
      }
        .isInstanceOf(EntityNotFoundException::class.java)
        .hasMessageContaining("Version does not exist for orderId ${mockOrder.id} and versionId $nonExistentVersionId")
    }
  }

  @Nested
  @DisplayName("Get fms request payload")
  inner class GetFmsRequest {

    @Test
    fun `Should throw exception when getting fms device wearer payload for a version is in progress`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.IN_PROGRESS)

      whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
      assertThatThrownBy {
        service.getFmsDeviceWearerPayload(mockOrder.id, mockOrder.versions.first().id)
      }
        .isInstanceOf(BadRequestException::class.java)
        .hasMessageContaining("This order is not submitted")
    }

    @Test
    fun `Should return fms device wearer payload by fms service`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      mockOrder.fmsResultId = UUID.randomUUID()

      whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
      whenever(fmsService.getFmsDeviceWearerSubmissionResultById(mockOrder.fmsResultId!!)).thenReturn("mockPayload")

      val result = service.getFmsDeviceWearerPayload(mockOrder.id, mockOrder.versions.first().id)

      assertThat(result).isEqualTo("mockPayload")
    }

    @Test
    fun `Should throw exception when getting fms monitoring order payload for a version is in progress`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.IN_PROGRESS)

      whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
      assertThatThrownBy {
        service.getFmsMonitoringOrderPayload(mockOrder.id, mockOrder.versions.first().id)
      }
        .isInstanceOf(BadRequestException::class.java)
        .hasMessageContaining("This order is not submitted")
    }

    @Test
    fun `Should return fms monitoring order payload by fms service`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      mockOrder.fmsResultId = UUID.randomUUID()

      whenever(repo.findById(mockOrder.id)).thenReturn(Optional.of(mockOrder))
      whenever(
        fmsService.getFmsMonitoringOrderSubmissionResultByOrderId(mockOrder.fmsResultId!!),
      ).thenReturn("mockPayload")

      val result = service.getFmsMonitoringOrderPayload(mockOrder.id, mockOrder.versions.first().id)

      assertThat(result).isEqualTo("mockPayload")
    }

    @Test
    fun `Should be able to search for orders`() {
      val mockResult = OrderSearchResultDto(
        id = UUID.randomUUID(),
        status = OrderStatus.IN_PROGRESS,
        type = RequestType.REQUEST,
        deviceWearer = OrderSearchResultDeviceWearerDto(firstName = "Bob", lastName = "Smith"),
        addresses = emptyList(),
        monitoringConditions = OrderSearchResultMonitoringConditionsDto(),
      )

      val authentication = mock(JwtAuthenticationToken::class.java)
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(
        UserCohort(Cohort.PRISON),
      )
      whenever(repo.searchOrders(any())).thenReturn(listOf(mockResult))

      val result = service.searchOrders("Bob Smith", authentication)

      assertThat(result).isEqualTo(listOf(mockResult))
    }
  }

  @Nested
  @DisplayName("updateIsSentencingAct")
  inner class PutIsSentencingAct {
    @BeforeEach
    fun setup() {
      val mockUserCohort = UserCohort(Cohort.PRISON)
      whenever(userCohortService.getUserCohort(authentication)).thenReturn(mockUserCohort)
      whenever(userCohortService.matchesNotifyingOrg(mockUserCohort.cohort, "PRISON")).thenReturn(true)
    }

    @Test
    fun `updateIsSentencingAct sets the flag on the current version and saves`() {
      val order = TestUtilities.createReadyToSubmitOrder(isSentencingAct = false, id = UUID.randomUUID())
      whenever(repo.findById(order.id)).thenReturn(Optional.of(order))
      whenever(authentication.name).thenReturn(order.username)
      service.updateIsSentencingAct(order.id, true, authentication)
      assertThat(order.isSentencingAct).isTrue()
      verify(repo).save(order)
    }
  }

  companion object {
    @JvmStatic
    fun licenceReconfirmationScenarios() = listOf(Cohort.PROBATION, Cohort.PRISON).flatMap { cohort ->
      RequestType.VARIATION_TYPES.map { Arguments.of(cohort, it) }
    }

    @JvmStatic
    fun cohortsRetainingLicence() = Cohort.entries.filter { it !in setOf(Cohort.PROBATION, Cohort.PRISON) }

    @JvmStatic
    fun amendmentEligibilityScenarios() = listOf(RequestType.REQUEST, RequestType.VARIATION).flatMap { type ->
      CaseState.entries.map { Arguments.of(type, it) }
    }

    @JvmStatic
    fun tagScenarios() = listOf(
      Arguments.of(NotifyingOrganisationDDv5.PROBATION.name, "Probation"),
      Arguments.of(NotifyingOrganisationDDv5.CIVIL_COUNTY_COURT.name, "Civil Court"),
      Arguments.of(NotifyingOrganisationDDv5.FAMILY_COURT.name, "Family Court"),
      Arguments.of(NotifyingOrganisationDDv5.HOME_OFFICE.name, "Home Office"),
    )

    @JvmStatic
    fun orderStatusesForCreateVersion() = listOf(
      Arguments.of(OrderStatus.IN_PROGRESS, false),
      Arguments.of(OrderStatus.ERROR, true),
      Arguments.of(OrderStatus.SUBMITTED, false),
    )
  }
}
