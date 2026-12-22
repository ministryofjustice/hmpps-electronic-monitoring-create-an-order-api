package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.strategy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.core.io.ClassPathResource
import org.springframework.test.context.ActiveProfiles
import tools.jackson.databind.MapperFeature
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.json.JsonMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DocumentApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FmsClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Offence
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.StatusUpdate
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CaseState
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ProcessingStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.CurfewSchedule
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.DeviceWearer
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.EnforceableCondition
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsAttachmentResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDates
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDeviceWearerSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsMonitoringOrderSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsOrderDetails
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsRetrieveDWandMOResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionStrategyKind
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.OffenceData
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.Schedule
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.Zone
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.fromOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toEnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsOrderDetailsRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsSubmissionResultRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.StatusUpdateRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.EnforcementZoneFileService
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.FeatureFlagService
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.utilities.TestUtilities
import java.time.ZonedDateTime
import java.util.Optional
import java.util.UUID

@ActiveProfiles("test")
class FmsVariationSubmissionStrategyTest {
  private lateinit var strategy: FmsVariationSubmissionStrategy
  private lateinit var mockClient: FmsClient
  private lateinit var mockDocumentApiClient: DocumentApiClient
  private lateinit var mockEnforcementZoneFileService: EnforcementZoneFileService
  private lateinit var objectMapper: ObjectMapper
  private lateinit var repo: FmsSubmissionResultRepository
  private lateinit var fmsOrderDetailsRepository: FmsOrderDetailsRepository
  private val statusUpdateRepo: StatusUpdateRepository = mock()
  private val mockFeatureFlags =
    FeatureFlags(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      ddV6CourtMappings = false,
      deviceWearerPayloadVersion = DeviceWearerPayloadVersion.Prod,
    )
  private val mockOrderId = UUID.randomUUID()
  private val mockOrderVersionId = UUID.randomUUID()

  @BeforeEach
  fun setUp() {
    mockClient = mock(FmsClient::class.java)
    mockDocumentApiClient = mock(DocumentApiClient::class.java)
    mockEnforcementZoneFileService = mock(EnforcementZoneFileService::class.java)
    objectMapper = JsonMapper.builder()
      .configure(MapperFeature.DEFAULT_VIEW_INCLUSION, true)
      .build()
    repo = mock(FmsSubmissionResultRepository::class.java)
    fmsOrderDetailsRepository = mock(FmsOrderDetailsRepository::class.java)
    whenever(mockClient.updateDeviceWearer(any(), any(), any())).thenReturn(
      FmsResponse(
        result = listOf(
          FmsResult(message = "mock response", id = "3"),
        ),
        status = "200",
      ),
    )
    whenever(mockClient.updateMonitoringOrder(any(), any(), any())).thenReturn(
      FmsResponse(
        result = listOf(
          FmsResult(message = "mock response", id = "1"),
        ),
        status = "200",
      ),
    )

    whenever(mockClient.createAttachment(any(), any(), any(), any(), any())).thenReturn(
      FmsAttachmentResponse(FmsAttachmentResult(), status = "200"),
    )
    strategy =
      FmsVariationSubmissionStrategy(
        objectMapper,
        mockClient,
        mockDocumentApiClient,
        mockEnforcementZoneFileService,
        mockFeatureFlags,
        repo,
        fmsOrderDetailsRepository,
        statusUpdateRepo,
        featureFlagService(true),
      )
  }

  @Test
  fun `Should not set CEMO determined changes when there is no previous submitted version`() {
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
    )
    order.additionalDocuments.clear()
    order.enforcementZoneConditions.clear()
    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)
    assertThat(result.success).isTrue
    assertThat(result.monitoringOrderResult.payload).contains("User entered:")
    assertThat(result.monitoringOrderResult.payload).contains("Change to address")
    assertThat(result.monitoringOrderResult.payload).doesNotContain("CEMO determined changes:")
  }

  @Test
  fun `Should find last submitted version and generate CEMO determined changes`() {
    strategy =
      FmsVariationSubmissionStrategy(
        objectMapper,
        mockClient,
        mockDocumentApiClient,
        mockEnforcementZoneFileService,
        FeatureFlags(
          dataDictionaryVersion = DataDictionaryVersion.DDV6,
          ddV6CourtMappings = false,
          deviceWearerPayloadVersion = DeviceWearerPayloadVersion.Prod,
        ),
        repo,
        fmsOrderDetailsRepository,
        statusUpdateRepo,
        featureFlagService(false),
      )
    val mockSubmissionResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = mockSubmissionResultId,
    )

    whenever(repo.getReferenceById(mockSubmissionResultId)).thenReturn(
      FmsSubmissionResult(
        id = mockSubmissionResultId,
        orderId = mockOrderId,
        strategy = FmsSubmissionStrategyKind.VARIATION,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(
          payload = objectMapper.writeValueAsString(
            DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO),
          ),
          deviceWearerId = "1",
        ),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
          payload = objectMapper.writeValueAsString(
            MonitoringOrder.fromOrder(
              order,
              "1",
              mockFeatureFlags,
              FmsOrderSource.CEMO,
            ),
          ),
        ),
      ),
    )
    val newOrder = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      versionNumber = 1,
    )
    newOrder.additionalDocuments.clear()
    newOrder.enforcementZoneConditions.clear()
    order.versions.add(newOrder.getCurrentVersion())
    newOrder.deviceWearer!!.firstName = order.deviceWearer!!.firstName + "Not"

    whenever(mockClient.getState("1")).thenReturn(CaseState.OPEN)

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue
    assertThat(result.monitoringOrderResult.payload).contains("User entered:")
    assertThat(result.monitoringOrderResult.payload).contains("Change to address")
    assertThat(result.monitoringOrderResult.payload).contains("CEMO determined changes:")
    assertThat(result.monitoringOrderResult.payload).contains("Device wearer's name has changed")
  }

  @Test
  fun `Should find last successful submitted version and generate CEMO determined changes`() {
    val mockSubmissionResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = mockSubmissionResultId,
    )
    whenever(repo.getReferenceById(mockSubmissionResultId)).thenReturn(
      FmsSubmissionResult(
        id = mockSubmissionResultId,
        orderId = mockOrderId,
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(
          payload = objectMapper.writeValueAsString(
            DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO),
          ),
          deviceWearerId = "1",
        ),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
          payload = objectMapper.writeValueAsString(
            MonitoringOrder.fromOrder(order, "1", mockFeatureFlags, FmsOrderSource.CEMO),
          ),
        ),
      ),
    )

    val mockCancelledSubmissionResultId = UUID.randomUUID()
    val cancelledVariation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      UUID.randomUUID(),
      requestType = RequestType.VARIATION,
      status = OrderStatus.SUBMITTED,
      fmsResultId = mockCancelledSubmissionResultId,
      versionNumber = 1,
    )
    whenever(statusUpdateRepo.findAllByOrderId(mockOrderId)).thenReturn(
      listOf(
        StatusUpdate(
          orderId = mockOrderId,
          orderVersionId = cancelledVariation.versionId,
          orderVersionType = cancelledVariation.type,
          status = ProcessingStatus.REJECTED,
          datetimeOfStatusChange = ZonedDateTime.now(),
        ),
      ),
    )
    cancelledVariation.deviceWearer!!.firstName = order.deviceWearer!!.firstName + "Not"
    order.versions.add(cancelledVariation.getCurrentVersion())

    whenever(repo.getReferenceById(mockCancelledSubmissionResultId)).thenReturn(
      FmsSubmissionResult(
        id = mockCancelledSubmissionResultId,
        orderId = mockOrderId,
        strategy = FmsSubmissionStrategyKind.VARIATION,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(
          deviceWearerId = "2",
        ),
      ),
    )

    val newOrder = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      UUID.randomUUID(),
      requestType = RequestType.VARIATION,
      versionNumber = 2,
    )
    newOrder.additionalDocuments.clear()
    newOrder.enforcementZoneConditions.clear()
    order.versions.add(newOrder.getCurrentVersion())
    newOrder.deviceWearer!!.firstName = order.deviceWearer!!.firstName + "Not" // should still identify as change

    whenever(mockClient.getState("1")).thenReturn(CaseState.OPEN)
    whenever(mockClient.getState("2")).thenReturn(CaseState.CANCELLED)

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue
    assertThat(result.monitoringOrderResult.payload).contains("User entered:")
    assertThat(result.monitoringOrderResult.payload).contains("Change to address")
    assertThat(result.monitoringOrderResult.payload).contains("CEMO determined changes:")
    assertThat(result.monitoringOrderResult.payload).contains("Device wearer's name has changed")
  }

  @Test
  fun `Should compare against submitted payload instead of latest fms order details`() {
    val mockSubmissionResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = mockSubmissionResultId,
    )

    whenever(repo.getReferenceById(mockSubmissionResultId)).thenReturn(
      FmsSubmissionResult(
        id = mockSubmissionResultId,
        orderId = mockOrderId,
        strategy = FmsSubmissionStrategyKind.VARIATION,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(
          payload = "",

          deviceWearerId = "1",
        ),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
          payload = "",
        ),
      ),
    )

    order.deviceWearer!!.firstName += "Not"
    whenever(fmsOrderDetailsRepository.findById("1")).thenReturn(
      Optional.of(
        FmsOrderDetails(
          "1",
          deviceWearerAsJson = objectMapper.writeValueAsString(
            DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO),
          ),
          monitoringOrderAsJson = objectMapper.writeValueAsString(
            MonitoringOrder.fromOrder(
              order,
              "1",
              mockFeatureFlags,
              FmsOrderSource.CEMO,
            ),
          ),
        ),
      ),
    )
    val newOrder = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      versionNumber = 1,
    )
    newOrder.additionalDocuments.clear()
    newOrder.enforcementZoneConditions.clear()
    order.versions.add(newOrder.getCurrentVersion())

    whenever(mockClient.getState("1")).thenReturn(CaseState.OPEN)

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue
    assertThat(result.monitoringOrderResult.payload).contains("User entered:")
    assertThat(result.monitoringOrderResult.payload).contains("Change to address")
    assertThat(result.monitoringOrderResult.payload).contains("CEMO determined changes:")
    assertThat(result.monitoringOrderResult.payload).contains("Device wearer's name has changed")
  }

  @Test
  fun `Should compare against fms order details from repository when available`() {
    val mockSubmissionResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = mockSubmissionResultId,
    )
    val submittedDeviceWearer = DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO)
    val submittedMonitoringOrder = MonitoringOrder.fromOrder(order, "1", mockFeatureFlags, FmsOrderSource.CEMO)

    whenever(repo.getReferenceById(mockSubmissionResultId)).thenReturn(
      FmsSubmissionResult(
        id = mockSubmissionResultId,
        orderId = mockOrderId,
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(
          payload = objectMapper.writeValueAsString(submittedDeviceWearer),
          deviceWearerId = "1",
        ),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
          payload = objectMapper.writeValueAsString(submittedMonitoringOrder),
        ),
      ),
    )

    whenever(fmsOrderDetailsRepository.findById("1")).thenReturn(
      Optional.of(
        FmsOrderDetails(
          "1",
          deviceWearerAsJson = objectMapper.writeValueAsString(
            submittedDeviceWearer.apply { firstName += "Not" },
          ),
          monitoringOrderAsJson = objectMapper.writeValueAsString(submittedMonitoringOrder),
        ),
      ),
    )
    val newOrder = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      versionNumber = 1,
    )
    newOrder.additionalDocuments.clear()
    newOrder.enforcementZoneConditions.clear()
    order.versions.add(newOrder.getCurrentVersion())

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue
    assertThat(result.monitoringOrderResult.payload).contains("CEMO determined changes:")
    assertThat(result.monitoringOrderResult.payload).contains("Device wearer's name has changed")
    verify(fmsOrderDetailsRepository).findById("1")
  }

  @Test
  fun `Should ignore historic curfew blocks without sending repeat until back to FMS`() {
    val submissionId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = submissionId,
    )
    val deviceWearer = DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO)
    val monitoringOrder = MonitoringOrder.fromOrder(order, "1", mockFeatureFlags, FmsOrderSource.CEMO)
    monitoringOrder.curfewDuration?.add(
      CurfewSchedule(
        location = "primary",
        schedule = mutableListOf(Schedule("Mo", "01:00:00", "22:00:00")),
        repeatUntil = "2000-01-01",
      ),
    )
    whenever(repo.getReferenceById(submissionId)).thenReturn(
      FmsSubmissionResult(
        id = submissionId,
        orderId = mockOrderId,
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = "1"),
      ),
    )
    whenever(fmsOrderDetailsRepository.findById("1")).thenReturn(
      Optional.of(
        FmsOrderDetails(
          "1",
          deviceWearerAsJson = objectMapper.writeValueAsString(deviceWearer),
          monitoringOrderAsJson = objectMapper.writeValueAsString(monitoringOrder),
        ),
      ),
    )
    val variation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      UUID.randomUUID(),
      requestType = RequestType.VARIATION,
      versionNumber = 1,
    )
    variation.additionalDocuments.clear()
    variation.enforcementZoneConditions.clear()
    order.versions.add(variation.getCurrentVersion())

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue()
    assertThat(result.monitoringOrderResult.payload)
      .doesNotContain("Curfew timetable", "repeat_until", "\"days\"", "01:00:00")
    val submitted = objectMapper.readValue(result.monitoringOrderResult.payload, MonitoringOrder::class.java)
    assertThat(submitted.curfewDuration.orEmpty().flatMap { it.schedule.orEmpty() }).isNotEmpty()
  }

  @Test
  fun `Should use imported curfew condition dates without extending the order on submission`() {
    val originalResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = originalResultId,
    )
    whenever(repo.getReferenceById(originalResultId)).thenReturn(
      submissionResult(originalResultId, order, FmsSubmissionStrategyKind.ORDER, "CURFEW_DATES_CASE"),
    )
    val response = ClassPathResource("json/up3/retrieveDWandMO_curfew_condition_dates.json")
      .inputStream.bufferedReader().use { it.readText() }
    val retrieved = requireNotNull(
      objectMapper.readValue(response, FmsRetrieveDWandMOResponse::class.java).result.single().payload,
    )
    whenever(fmsOrderDetailsRepository.findById(retrieved.caseId)).thenReturn(
      Optional.of(
        FmsOrderDetails(
          caseId = retrieved.caseId,
          deviceWearerAsJson = objectMapper.writeValueAsString(retrieved.deviceWearer),
          monitoringOrderAsJson = objectMapper.writeValueAsString(retrieved.monitoringOrder),
        ),
      ),
    )
    val importedVersion = retrieved.toOrderVersion(
      orderId = order.id,
      username = order.username,
      status = OrderStatus.IN_PROGRESS,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV7,
    ).copy(versionId = 1)
    order.versions.add(importedVersion)
    order.recalculateMonitoringStartEndDate()

    assertThat(order.getMonitoringEndDate()?.toInstant().toString()).isEqualTo("2027-05-30T22:59:00Z")
    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)
    assertThat(result.success)
      .withFailMessage(
        "Submission failed: %s / %s",
        result.deviceWearerResult.error,
        result.monitoringOrderResult.error,
      )
      .isTrue()
    val submitted = objectMapper.readValue(result.monitoringOrderResult.payload, MonitoringOrder::class.java)
    assertThat(submitted.orderEnd).isEqualTo("2027-05-30 22:59:00")
    assertThat(submitted.serviceEndDate).isEqualTo("2027-05-30")
    assertThat(submitted.curfewStart).isEqualTo("2026-11-30 00:00:00")
    assertThat(submitted.curfewEnd).isEqualTo("2027-05-30 23:59:00")
    assertThat(submitted.orderVariationDetails).doesNotContain(
      "End date of the order has changed",
      "Curfew start date has changed",
      "Curfew end date has changed",
    )
    assertThat(submitted.curfewDuration.orEmpty().flatMap { it.schedule.orEmpty() })
      .containsExactly(Schedule("Mo", "19:00:00", "07:00:00"))

    requireNotNull(order.curfewConditions).endDate = FmsDates.parseDateTime("2027-06-01 23:59:00")
    order.recalculateMonitoringStartEndDate()
    val editedResult = strategy.submitOrder(order, FmsOrderSource.CEMO)
    assertThat(editedResult.success).isTrue()
    val edited = objectMapper.readValue(editedResult.monitoringOrderResult.payload, MonitoringOrder::class.java)
    assertThat(edited.orderEnd).isEqualTo("2027-06-01 23:59:00")
    assertThat(edited.serviceEndDate).isEqualTo("2027-06-01")
    assertThat(edited.curfewEnd).isEqualTo("2027-06-01 23:59:00")
    assertThat(edited.enforceableCondition?.single { it.condition == "Curfew with EM" }?.endDate)
      .isEqualTo("2027-06-01 23:59:00")
    assertThat(edited.orderVariationDetails).contains(
      "End date of the order has changed",
      "Curfew end date has changed",
    )

    requireNotNull(order.curfewConditions).startDate = FmsDates.parseDateTime("2026-12-01 19:00:00")
    val startEditedResult = strategy.submitOrder(order, FmsOrderSource.CEMO)
    assertThat(startEditedResult.success).isTrue()
    val startEdited = objectMapper.readValue(
      startEditedResult.monitoringOrderResult.payload,
      MonitoringOrder::class.java,
    )
    assertThat(startEdited.enforceableCondition?.single { it.condition == "Curfew with EM" }?.startDate)
      .isEqualTo(startEdited.curfewStart)
  }

  @Test
  fun `Should preserve separate zone condition times from the latest FMS details`() {
    val originalResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = originalResultId,
    )
    val submittedDeviceWearer = DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO)
    val submittedMonitoringOrder = MonitoringOrder.fromOrder(order, "1", mockFeatureFlags, FmsOrderSource.CEMO)
    whenever(repo.getReferenceById(originalResultId)).thenReturn(
      FmsSubmissionResult(
        id = originalResultId,
        orderId = mockOrderId,
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(
          payload = objectMapper.writeValueAsString(submittedDeviceWearer),
          deviceWearerId = "1",
        ),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
          payload = objectMapper.writeValueAsString(submittedMonitoringOrder),
        ),
      ),
    )

    val exclusionEnd = "2027-05-16 23:59:00"
    val restrictionEnd = "2027-06-20 22:30:00"
    val curfewStart = "2026-11-16 19:00:00"
    val curfewEnd = "2100-07-12 07:00:00"
    val curfewConditionStart = "2026-11-16 00:00:00"
    val curfewConditionEnd = "2027-05-16 23:59:00"
    val retrievedMonitoringOrder = submittedMonitoringOrder.copy(
      enforceableCondition = mutableListOf(
        EnforceableCondition("Curfew with EM", curfewConditionStart, curfewConditionEnd),
        EnforceableCondition("EM Exclusion / Inclusion Zone", "2026-11-16 00:00:00", exclusionEnd),
        EnforceableCondition("Restriction Zones", "2026-11-16 00:00:00", restrictionEnd),
      ),
      curfewStart = curfewStart,
      curfewEnd = curfewEnd,
      exclusionZones = mutableListOf(Zone(start = "2026-11-16", end = "2027-05-16")),
      restrictionZones = mutableListOf(Zone(start = "2026-11-16", end = "2027-06-20")),
    )
    whenever(fmsOrderDetailsRepository.findById("1")).thenReturn(
      Optional.of(
        FmsOrderDetails(
          caseId = "1",
          deviceWearerAsJson = objectMapper.writeValueAsString(submittedDeviceWearer),
          monitoringOrderAsJson = objectMapper.writeValueAsString(retrievedMonitoringOrder),
        ),
      ),
    )

    val variation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      versionNumber = 1,
    )
    variation.additionalDocuments.clear()
    variation.enforcementZoneConditions.clear()
    variation.curfewConditions!!.startDate = FmsDates.parseDateTime(curfewStart)
    variation.curfewConditions!!.endDate = FmsDates.parseDateTime(curfewEnd)
    variation.enforcementZoneConditions.addAll(
      retrievedMonitoringOrder.copy(
        restrictionZones = mutableListOf(Zone(start = "2026-11-16", end = "2027-06-21")),
      ).toEnforcementZoneConditions(variation.getCurrentVersion().id),
    )
    order.versions.add(variation.getCurrentVersion())

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)
    val submittedMonitoringOrderPayload = objectMapper.readValue(
      result.monitoringOrderResult.payload,
      MonitoringOrder::class.java,
    )

    assertThat(result.success).isTrue
    assertThat(submittedMonitoringOrderPayload.curfewStart).isEqualTo(curfewStart)
    assertThat(submittedMonitoringOrderPayload.curfewEnd).isEqualTo(curfewEnd)
    assertThat(
      submittedMonitoringOrderPayload.enforceableCondition
        ?.single { it.condition == "Curfew with EM" }?.startDate,
    ).isEqualTo(curfewConditionStart)
    assertThat(
      submittedMonitoringOrderPayload.enforceableCondition
        ?.single { it.condition == "Curfew with EM" }?.endDate,
    ).isEqualTo(curfewConditionEnd)
    assertThat(
      submittedMonitoringOrderPayload.enforceableCondition
        ?.single { it.condition == "EM Exclusion / Inclusion Zone" }?.endDate,
    ).isEqualTo(exclusionEnd)
    assertThat(
      submittedMonitoringOrderPayload.enforceableCondition
        ?.single { it.condition == "Restriction Zones" }?.endDate,
    ).isEqualTo("2027-06-21 22:30:00")
    assertThat(submittedMonitoringOrderPayload.exclusionZones.single().end).isEqualTo("2027-05-16")
    assertThat(submittedMonitoringOrderPayload.restrictionZones.single().end).isEqualTo("2027-06-21")
  }

  @Test
  fun `Should preserve retrieved order end flags and offence casing on an unchanged variation`() {
    val originalResultId = UUID.randomUUID()
    val orderEndDate = FmsDates.parseDateTime("2027-11-27 00:00:00")
    val orderStartDate = FmsDates.parseDateTime("2026-11-16 00:00:00")
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = originalResultId,
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      startDate = orderStartDate,
      endDate = orderEndDate,
    )
    order.offences.clear()
    order.offences.addAll(
      listOf(
        Offence(versionId = mockOrderVersionId, offenceType = "SUMMARY_NON_MOTORING", offenceDate = null),
        Offence(versionId = mockOrderVersionId, offenceType = "FRAUD_OFFENCES", offenceDate = null),
      ),
    )

    whenever(repo.getReferenceById(originalResultId)).thenReturn(
      submissionResult(originalResultId, order, FmsSubmissionStrategyKind.ORDER, "original-case-id"),
    )

    val latestFmsDeviceWearer = DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO)
    val latestFmsMonitoringOrder = MonitoringOrder(
      orderEnd = "2027-11-27 23:59:00",
      tagAtSource = "false",
      installAtSourcePilot = "false",
      offences = mutableListOf(
        OffenceData(offence = "Summary non-motoring", offenceDate = null),
        OffenceData(offence = "Fraud offences", offenceDate = null),
      ),
    )
    whenever(fmsOrderDetailsRepository.findById("original-case-id")).thenReturn(
      Optional.of(
        FmsOrderDetails(
          caseId = "original-case-id",
          deviceWearerAsJson = objectMapper.writeValueAsString(latestFmsDeviceWearer),
          monitoringOrderAsJson = objectMapper.writeValueAsString(latestFmsMonitoringOrder),
        ),
      ),
    )

    val variation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      UUID.randomUUID(),
      requestType = RequestType.VARIATION,
      versionNumber = 1,
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      startDate = orderStartDate,
      endDate = orderEndDate,
    )
    variation.additionalDocuments.clear()
    variation.enforcementZoneConditions.clear()
    variation.installationLocation = null
    variation.offences.clear()
    variation.offences.addAll(
      listOf(
        Offence(versionId = variation.getCurrentVersion().id, offenceType = "SUMMARY_NON_MOTORING", offenceDate = null),
        Offence(versionId = variation.getCurrentVersion().id, offenceType = "FRAUD_OFFENCES", offenceDate = null),
      ),
    )
    order.versions.add(variation.getCurrentVersion())
    strategy = FmsVariationSubmissionStrategy(
      objectMapper,
      mockClient,
      mockDocumentApiClient,
      mockEnforcementZoneFileService,
      FeatureFlags(
        dataDictionaryVersion = DataDictionaryVersion.DDV6,
        ddV6CourtMappings = true,
        deviceWearerPayloadVersion = mockFeatureFlags.deviceWearerPayloadVersion,
      ),
      repo,
      fmsOrderDetailsRepository,
      statusUpdateRepo,
      featureFlagService(true),
    )

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)
    val submittedMonitoringOrder = objectMapper.readValue(
      result.monitoringOrderResult.payload,
      MonitoringOrder::class.java,
    )

    assertThat(result.success).isTrue
    assertThat(submittedMonitoringOrder.orderEnd).isEqualTo("2027-11-27 23:59:00")
    assertThat(submittedMonitoringOrder.tagAtSource).isEqualTo("false")
    assertThat(submittedMonitoringOrder.installAtSourcePilot).isEqualTo("false")
    assertThat(submittedMonitoringOrder.offences?.map { it.offence })
      .containsExactly("Summary non-motoring", "Fraud offences")

    order.monitoringConditions!!.endDate = FmsDates.parseDateTime("2027-11-28 00:00:00")
    val changedEndDateResult = strategy.submitOrder(order, FmsOrderSource.CEMO)
    val changedEndDatePayload = objectMapper.readValue(
      changedEndDateResult.monitoringOrderResult.payload,
      MonitoringOrder::class.java,
    )
    assertThat(changedEndDatePayload.orderEnd).isEqualTo("2027-11-28 00:00:00")
  }

  @Test
  fun `Should send the original new order case id on a variation`() {
    val originalResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = originalResultId,
    )

    whenever(repo.getReferenceById(originalResultId))
      .thenReturn(submissionResult(originalResultId, order, FmsSubmissionStrategyKind.ORDER, "original-case-id"))

    val variation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      versionNumber = 1,
    )
    variation.additionalDocuments.clear()
    variation.enforcementZoneConditions.clear()
    order.versions.add(variation.getCurrentVersion())

    whenever(mockClient.getState("original-case-id")).thenReturn(CaseState.OPEN)

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue
    assertThat(result.deviceWearerResult.payload).contains("\"new_order_case_id\":\"original-case-id\"")
  }

  @Test
  fun `Should send the original new order case id on a second variation`() {
    val originalResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.REQUEST,
      status = OrderStatus.SUBMITTED,
      fmsResultId = originalResultId,
    )

    whenever(repo.getReferenceById(originalResultId))
      .thenReturn(submissionResult(originalResultId, order, FmsSubmissionStrategyKind.ORDER, "original-case-id"))

    val firstVariationResultId = UUID.randomUUID()
    val firstVariation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      status = OrderStatus.SUBMITTED,
      fmsResultId = firstVariationResultId,
      versionNumber = 1,
    )
    order.versions.add(firstVariation.getCurrentVersion())

    whenever(repo.getReferenceById(firstVariationResultId)).thenReturn(
      submissionResult(firstVariationResultId, order, FmsSubmissionStrategyKind.VARIATION, "first-variation-case-id"),
    )

    val secondVariation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      versionNumber = 2,
    )
    secondVariation.additionalDocuments.clear()
    secondVariation.enforcementZoneConditions.clear()
    order.versions.add(secondVariation.getCurrentVersion())

    whenever(mockClient.getState("original-case-id")).thenReturn(CaseState.OPEN)
    whenever(mockClient.getState("first-variation-case-id")).thenReturn(CaseState.OPEN)

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue
    assertThat(result.deviceWearerResult.payload).contains("\"new_order_case_id\":\"original-case-id\"")
    assertThat(result.deviceWearerResult.payload).doesNotContain("first-variation-case-id")
  }

  @Test
  fun `Should blank new order case id when there is no original new order submission`() {
    val variationResultId = UUID.randomUUID()
    val order = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      status = OrderStatus.SUBMITTED,
      fmsResultId = variationResultId,
    )

    whenever(repo.getReferenceById(variationResultId))
      .thenReturn(submissionResult(variationResultId, order, FmsSubmissionStrategyKind.VARIATION, "device-wearer-id"))

    val nextVariation = TestUtilities.createReadyToSubmitOrder(
      mockOrderId,
      mockOrderVersionId,
      requestType = RequestType.VARIATION,
      versionNumber = 1,
    )
    nextVariation.additionalDocuments.clear()
    nextVariation.enforcementZoneConditions.clear()
    order.versions.add(nextVariation.getCurrentVersion())

    whenever(mockClient.getState("device-wearer-id")).thenReturn(CaseState.OPEN)

    val result = strategy.submitOrder(order, FmsOrderSource.CEMO)

    assertThat(result.success).isTrue
    assertThat(result.deviceWearerResult.payload).contains("\"new_order_case_id\":\"\"")
  }

  private fun submissionResult(id: UUID, order: Order, kind: FmsSubmissionStrategyKind, deviceWearerId: String) =
    FmsSubmissionResult(
      id = id,
      orderId = mockOrderId,
      strategy = kind,
      orderSource = FmsOrderSource.CEMO,
      deviceWearerResult = FmsDeviceWearerSubmissionResult(
        payload = objectMapper.writeValueAsString(
          DeviceWearer.fromOrder(order, mockFeatureFlags, FmsOrderSource.CEMO),
        ),
        deviceWearerId = deviceWearerId,
      ),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(
        payload = objectMapper.writeValueAsString(
          MonitoringOrder.fromOrder(order, deviceWearerId, mockFeatureFlags, FmsOrderSource.CEMO),
        ),
      ),
    )
}

private fun featureFlagService(getApiEnabled: Boolean) = mock<FeatureFlagService> {
  on { isGetApiEnabled() } doReturn getApiEnabled
}
