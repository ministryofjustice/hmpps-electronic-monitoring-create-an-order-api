package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import DeviceWearerPayloadVersion
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.boot.test.autoconfigure.json.JsonTest
import org.springframework.core.env.Environment
import org.springframework.test.context.ActiveProfiles
import tools.jackson.databind.MapperFeature
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.json.JsonMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DocumentApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.FmsClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.CreateSercoEntityException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.OrderVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AlcoholMonitoringType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CaseState
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.DeviceWearer
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.EnforceableCondition
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsDeviceWearerSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsMonitoringOrderSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsOrderDetails
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsRetrieveDWandMO
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionResult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsSubmissionStrategyKind
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.compareTo
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.fromOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsOrderDetailsRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.FmsSubmissionResultRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.utilities.TestUtilities
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.Optional
import java.util.UUID

@ActiveProfiles("test")
@JsonTest
class FmsServiceTest {

  private lateinit var service: FmsService
  private lateinit var mockClient: FmsClient
  private lateinit var mockDocumentApiClient: DocumentApiClient
  private lateinit var mockEnforcementZoneFileService: EnforcementZoneFileService
  private lateinit var objectMapper: ObjectMapper
  private lateinit var repo: FmsSubmissionResultRepository
  private lateinit var eventService: EventService
  private lateinit var fmsOrderDetailsRepository: FmsOrderDetailsRepository
  private val mockFeatureFlags =
    FeatureFlags(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      ddV6CourtMappings = false,
      deviceWearerPayloadVersion = DeviceWearerPayloadVersion.Prod,
    )
  private lateinit var env: Environment

  @BeforeEach
  fun setUp() {
    mockClient = mock(FmsClient::class.java)
    mockDocumentApiClient = mock(DocumentApiClient::class.java)
    mockEnforcementZoneFileService = mock(EnforcementZoneFileService::class.java)
    objectMapper = JsonMapper.builder()
      .configure(MapperFeature.DEFAULT_VIEW_INCLUSION, true)
      .build()
    repo = mock(FmsSubmissionResultRepository::class.java)
    env = mock(Environment::class.java)
    eventService = mock(EventService::class.java)
    fmsOrderDetailsRepository = mock(FmsOrderDetailsRepository::class.java)
    service =
      FmsService(
        mockClient,
        mockDocumentApiClient,
        mockEnforcementZoneFileService,
        objectMapper,
        repo,
        true,
        mockFeatureFlags,
        eventService,
        fmsOrderDetailsRepository,
        mock(),
        featureFlagService(true),
      )
  }

  @Test
  fun `Should return device wearer result payload`() {
    val mockId = UUID.randomUUID()
    val mockResult = FmsSubmissionResult(
      mockId,
      orderId = mockId,
      strategy = FmsSubmissionStrategyKind.DUMMY,
      submissionDate = OffsetDateTime.now(),
      deviceWearerResult = FmsDeviceWearerSubmissionResult(payload = "mockPayload"),
      orderSource = FmsOrderSource.CEMO,
    )
    whenever(repo.findById(mockId)).thenReturn(Optional.of(mockResult))

    val result = service.getFmsDeviceWearerSubmissionResultById(mockId)
    assertThat(result).isEqualTo("mockPayload")
  }

  @Test
  fun `Should return monitoring order result payload`() {
    val mockId = UUID.randomUUID()
    val mockResult = FmsSubmissionResult(
      mockId,
      orderId = mockId,
      strategy = FmsSubmissionStrategyKind.DUMMY,
      submissionDate = OffsetDateTime.now(),
      monitoringOrderResult = FmsMonitoringOrderSubmissionResult(payload = "mockPayload"),
      deviceWearerResult = FmsDeviceWearerSubmissionResult(payload = "mockDWPayload"),
      orderSource = FmsOrderSource.CEMO,
    )
    whenever(repo.findById(mockId)).thenReturn(Optional.of(mockResult))

    val result = service.getFmsMonitoringOrderSubmissionResultByOrderId(mockId)
    assertThat(result).isEqualTo("mockPayload")
  }

  @Test
  fun `should map dev device wearer fields in dev`() {
    val mockOrder = TestUtilities.createReadyToSubmitOrder()

    val mockFmsResponse = FmsResponse(result = listOf(FmsResult(id = mockOrder.id.toString())))
    whenever(
      mockClient.createDeviceWearer(
        any(),
        eq(mockOrder.id),
        eq(FmsOrderSource.CEMO),
      ),
    ).thenReturn(mockFmsResponse)
    whenever(mockClient.createMonitoringOrder(any(), eq(mockOrder.id), eq(FmsOrderSource.CEMO))).thenReturn(
      mockFmsResponse,
    )

    service = FmsService(
      mockClient,
      mockDocumentApiClient,
      mockEnforcementZoneFileService,
      objectMapper,
      repo,
      true,
      FeatureFlags(
        dataDictionaryVersion = DataDictionaryVersion.DDV6,
        ddV6CourtMappings = false,
        deviceWearerPayloadVersion = DeviceWearerPayloadVersion.Dev,
      ),
      eventService,
      fmsOrderDetailsRepository,
      mock(),
      featureFlagService(true),
    )

    service.submitOrder(mockOrder, FmsOrderSource.CEMO)

    val payloadCaptor = argumentCaptor<String>()
    val orderIdCaptor = argumentCaptor<UUID>()

    verify(mockClient).createDeviceWearer(payloadCaptor.capture(), orderIdCaptor.capture(), eq(FmsOrderSource.CEMO))

    assertThat(orderIdCaptor.firstValue).isEqualTo(mockOrder.id)

    val capturedJsonString = payloadCaptor.firstValue
    val jsonNode = objectMapper.readTree(capturedJsonString)

    print(jsonNode.toString())
    assertThat(jsonNode.has("mappa_case_type")).isTrue

    assertThat(jsonNode.has("mappa_category")).isTrue
  }

  @Nested
  @DisplayName("getLatestOrderVersion")
  inner class GetLatestOrderVersion {
    @Test
    fun `should return null when original case id is null`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder()
      val mockFmsResultId = UUID.randomUUID()
      mockOrder.fmsResultId = mockFmsResultId
      val mockFmsResponse = FmsSubmissionResult(
        id = mockFmsResultId,
        orderId = mockOrder.id,
        submissionDate = OffsetDateTime.now(),
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(),
      )
      whenever(repo.getReferenceById(mockFmsResultId)).thenReturn(mockFmsResponse)
      val result = service.getLatestOrderVersion(mockOrder)
      assertThat(result).isNull()
      verifyNoInteractions(mockClient)
      verify(eventService, never()).recordEvent(any(), any(), any())
      verify(fmsOrderDetailsRepository, never()).save(any())
    }

    @Test
    fun `should return latest order version when FMS details are retrieved`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      val mockCaseId = "MockCaseId"
      val mockFmsResultId = UUID.randomUUID()
      mockOrder.fmsResultId = mockFmsResultId
      val mockFmsResponse = FmsSubmissionResult(
        id = mockFmsResultId,
        orderId = mockOrder.id,
        submissionDate = OffsetDateTime.now(),
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = mockCaseId),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(),
      )
      whenever(repo.getReferenceById(mockFmsResultId)).thenReturn(mockFmsResponse)
      val mockFmsDetails = FmsRetrieveDWandMO(
        caseId = mockCaseId,
        deviceWearer = DeviceWearer(firstName = "John", lastName = "Smith", dateOfBirth = "1991-01-01"),
        monitoringOrder = MonitoringOrder(),
      )
      whenever(mockClient.getLatestOrderDetails(mockCaseId)).thenReturn(
        mockFmsDetails,
      )
      val result = service.getLatestOrderVersion(mockOrder)
      assertThat(result?.deviceWearer?.firstName).isEqualTo("John")
      assertThat(result?.deviceWearer?.lastName).isEqualTo("Smith")
      verify(mockClient).getLatestOrderDetails(mockCaseId)
      verify(mockClient, never()).getLatestOrderDetails("")
      verify(eventService, never()).recordEvent(any(), any(), any())
      verify(fmsOrderDetailsRepository).save(
        eq(
          FmsOrderDetails(
            mockCaseId,
            objectMapper.writeValueAsString(mockFmsDetails.deviceWearer),
            objectMapper.writeValueAsString(mockFmsDetails.monitoringOrder),
          ),
        ),
      )
    }

    @Test
    fun `should retrieve alcohol monitoring conditions from the linked dual tag case`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      val mockCaseId = "MockCaseId"
      val linkedCaseId = "LinkedAlcoholCaseId"
      val mockFmsResultId = UUID.randomUUID()
      mockOrder.fmsResultId = mockFmsResultId
      val mockFmsResponse = FmsSubmissionResult(
        id = mockFmsResultId,
        orderId = mockOrder.id,
        submissionDate = OffsetDateTime.now(),
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = mockCaseId),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(),
      )
      whenever(repo.getReferenceById(mockFmsResultId)).thenReturn(mockFmsResponse)
      whenever(mockClient.getLatestOrderDetails(mockCaseId)).thenReturn(
        FmsRetrieveDWandMO(
          caseId = mockCaseId,
          deviceWearer = DeviceWearer(firstName = "John", lastName = "Smith"),
          monitoringOrder = MonitoringOrder(),
          linkedDualTagCase = linkedCaseId,
        ),
      )
      whenever(mockClient.getLatestOrderDetails(linkedCaseId)).thenReturn(
        FmsRetrieveDWandMO(
          caseId = linkedCaseId,
          deviceWearer = DeviceWearer(firstName = "Jane", lastName = "Jones"),
          monitoringOrder = MonitoringOrder(
            abstinence = "Yes",
            enforceableCondition = mutableListOf(
              EnforceableCondition(
                condition = "AAMR",
                startDate = "2025-01-01 00:00:00",
                endDate = "2025-12-31 00:00:00",
              ),
            ),
          ),
        ),
      )

      val result = service.getLatestOrderVersion(mockOrder)

      assertThat(result?.deviceWearer?.firstName).isEqualTo("John")
      assertThat(result?.monitoringConditionsAlcohol?.monitoringType)
        .isEqualTo(AlcoholMonitoringType.ALCOHOL_ABSTINENCE)
      assertThat(result?.monitoringConditionsAlcohol?.versionId).isEqualTo(result?.id)
      verify(mockClient).getLatestOrderDetails(mockCaseId)
      verify(mockClient).getLatestOrderDetails(linkedCaseId)
    }

    @Test
    fun `should retain the stored order without saving a partial snapshot when retrieving the linked case fails`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      val mockCaseId = "MockCaseId"
      val linkedCaseId = "LinkedAlcoholCaseId"
      val errorMessage = "Linked case unavailable"
      val mockFmsResultId = UUID.randomUUID()
      mockOrder.fmsResultId = mockFmsResultId
      val mockFmsResponse = FmsSubmissionResult(
        id = mockFmsResultId,
        orderId = mockOrder.id,
        submissionDate = OffsetDateTime.now(),
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = mockCaseId),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(),
      )
      whenever(repo.getReferenceById(mockFmsResultId)).thenReturn(mockFmsResponse)
      whenever(mockClient.getLatestOrderDetails(mockCaseId)).thenReturn(
        FmsRetrieveDWandMO(
          caseId = mockCaseId,
          deviceWearer = DeviceWearer(firstName = "John", lastName = "Smith"),
          monitoringOrder = MonitoringOrder(),
          linkedDualTagCase = linkedCaseId,
        ),
      )
      whenever(mockClient.getLatestOrderDetails(linkedCaseId))
        .thenThrow(CreateSercoEntityException(errorMessage))

      val result = service.getLatestOrderVersion(mockOrder)

      assertThat(result).isNull()
      assertThat((result ?: mockOrder.getCurrentVersion()).monitoringConditionsAlcohol).isNotNull()
      verify(fmsOrderDetailsRepository, never()).save(any())
      verify(eventService).recordEvent(
        eq("Failed to retrieve linked dual tag order from FMS: $linkedCaseId"),
        eq(
          mapOf(
            "error" to errorMessage,
            "caseId" to mockCaseId,
            "linkedDualTagCase" to linkedCaseId,
          ),
        ),
        any(),
      )
    }

    @Test
    fun `should compare unchanged and removed linked alcohol against the merged snapshot`() {
      val order = TestUtilities.createReadyToSubmitOrder(
        status = OrderStatus.SUBMITTED,
        startDate = ZonedDateTime.parse("2026-01-01T00:00:00Z"),
        endDate = ZonedDateTime.parse("2027-01-01T00:00:00Z"),
      )
      val primary = MonitoringOrder.fromOrder(order, "PRIMARY", mockFeatureFlags, FmsOrderSource.CEMO)
      val alcohol = primary.enforceableCondition.orEmpty().single { it.isAlcohol() }
      primary.enforceableCondition?.removeAll { it.isAlcohol() }
      primary.abstinence = ""
      stubDualTagLookup(
        order,
        primary,
        MonitoringOrder(abstinence = "Yes", enforceableCondition = mutableListOf(alcohol)),
      )

      val version = requireNotNull(service.getLatestOrderVersion(order))
      val snapshotCaptor = argumentCaptor<FmsOrderDetails>()
      verify(fmsOrderDetailsRepository).save(snapshotCaptor.capture())
      val baseline = objectMapper.readValue(
        snapshotCaptor.firstValue.monitoringOrderAsJson,
        MonitoringOrder::class.java,
      )
      val importedOrder = Order(id = order.id, versions = mutableListOf(version))
      val unchanged = MonitoringOrder.fromOrder(importedOrder, "PRIMARY", mockFeatureFlags, FmsOrderSource.CEMO)

      assertThat(unchanged.compareTo(baseline).messages)
        .doesNotContain("AAMR has been added", "Alcohol abstinence has been changed")
      assertThat(baseline.enforceableCondition.orEmpty().filter { it.isAlcohol() }).containsExactly(alcohol)
      assertThat(baseline.abstinence).isEqualTo("Yes")

      version.monitoringConditionsAlcohol = null
      val removed = MonitoringOrder.fromOrder(importedOrder, "PRIMARY", mockFeatureFlags, FmsOrderSource.CEMO)
      assertThat(removed.compareTo(baseline).messages).contains("AAMR has been deleted")
    }

    @Test
    fun `should preserve primary alcohol when the linked case only contains non-alcohol monitoring`() {
      val primaryAlcohol = EnforceableCondition("AML", "2026-01-01 00:00:00", "2027-01-01 00:00:00")
      val primary = MonitoringOrder(abstinence = "Yes", enforceableCondition = mutableListOf(primaryAlcohol))
      val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      stubDualTagLookup(
        order,
        primary,
        MonitoringOrder(
          enforceableCondition = mutableListOf(
            EnforceableCondition("Location Monitoring (Fitted Device)", "2026-01-01 00:00:00", "2027-01-01 00:00:00"),
          ),
        ),
      )

      val result = requireNotNull(service.getLatestOrderVersion(order))

      assertThat(result.monitoringConditionsAlcohol?.monitoringType)
        .isEqualTo(AlcoholMonitoringType.ALCOHOL_ABSTINENCE)
      assertThat(result.monitoringConditionsAlcohol?.versionId).isEqualTo(result.id)
      verify(fmsOrderDetailsRepository).save(
        FmsOrderDetails(
          "PRIMARY",
          objectMapper.writeValueAsString(DeviceWearer(firstName = "John")),
          objectMapper.writeValueAsString(primary),
        ),
      )
    }

    @Test
    fun `should replace primary alcohol with linked alcohol in both the version and snapshot`() {
      val curfew = EnforceableCondition("Curfew with EM", "2026-01-01 00:00:00", "2027-01-01 00:00:00")
      val linkedAlcohol = EnforceableCondition("AML", "2026-02-01 00:00:00", "2027-02-01 00:00:00")
      val primary = MonitoringOrder(
        abstinence = "Yes",
        noName = "Primary notifying organisation",
        curfewStart = "2026-01-01 00:00:00",
        curfewEnd = "2027-01-01 00:00:00",
        enforceableCondition = mutableListOf(
          curfew,
          EnforceableCondition("AAMR", "2025-01-01 00:00:00", "2025-12-31 00:00:00"),
        ),
      )
      val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      stubDualTagLookup(
        order,
        primary,
        MonitoringOrder(
          abstinence = "No",
          noName = "Linked notifying organisation",
          enforceableCondition = mutableListOf(linkedAlcohol),
        ),
      )

      val result = requireNotNull(service.getLatestOrderVersion(order))
      val snapshotCaptor = argumentCaptor<FmsOrderDetails>()
      verify(fmsOrderDetailsRepository).save(snapshotCaptor.capture())
      val snapshot = objectMapper.readValue(
        snapshotCaptor.firstValue.monitoringOrderAsJson,
        MonitoringOrder::class.java,
      )

      assertThat(result.monitoringConditionsAlcohol?.monitoringType).isEqualTo(AlcoholMonitoringType.ALCOHOL_LEVEL)
      assertThat(result.monitoringConditionsAlcohol?.versionId).isEqualTo(result.id)
      assertThat(snapshot.enforceableCondition).containsExactly(curfew, linkedAlcohol)
      assertThat(snapshot.abstinence).isEqualTo("No")
      assertThat(snapshot.noName).isEqualTo(primary.noName)
      assertThat(snapshot.curfewStart).isEqualTo(primary.curfewStart)
      assertThat(snapshot.curfewEnd).isEqualTo(primary.curfewEnd)
    }

    private fun stubDualTagLookup(order: Order, primary: MonitoringOrder, linked: MonitoringOrder) {
      val submissionId = UUID.randomUUID()
      order.fmsResultId = submissionId
      whenever(repo.getReferenceById(submissionId)).thenReturn(
        FmsSubmissionResult(
          id = submissionId,
          orderId = order.id,
          strategy = FmsSubmissionStrategyKind.ORDER,
          orderSource = FmsOrderSource.CEMO,
          deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = "PRIMARY"),
        ),
      )
      whenever(mockClient.getLatestOrderDetails("PRIMARY")).thenReturn(
        FmsRetrieveDWandMO("PRIMARY", DeviceWearer(firstName = "John"), primary, "LINKED"),
      )
      whenever(mockClient.getLatestOrderDetails("LINKED")).thenReturn(
        FmsRetrieveDWandMO("LINKED", DeviceWearer(firstName = "Jane"), linked),
      )
    }

    @Test
    fun `should return null if get api enabled is false`() {
      service = FmsService(
        mockClient,
        mockDocumentApiClient,
        mockEnforcementZoneFileService,
        objectMapper,
        repo,
        true,
        FeatureFlags(
          dataDictionaryVersion = DataDictionaryVersion.DDV6,
          ddV6CourtMappings = false,
          deviceWearerPayloadVersion = DeviceWearerPayloadVersion.Dev,
        ),
        eventService,
        fmsOrderDetailsRepository,
        mock(),
        featureFlagService(false),
      )

      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      val mockCaseId = "MockCaseId"
      val mockFmsResultId = UUID.randomUUID()
      mockOrder.fmsResultId = mockFmsResultId
      val mockFmsResponse = FmsSubmissionResult(
        id = mockFmsResultId,
        orderId = mockOrder.id,
        submissionDate = OffsetDateTime.now(),
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = mockCaseId),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(),
      )
      whenever(repo.getReferenceById(mockFmsResultId)).thenReturn(mockFmsResponse)
      val mockFmsDetails = FmsRetrieveDWandMO(
        caseId = mockCaseId,
        deviceWearer = DeviceWearer(firstName = "John", lastName = "Smith", dateOfBirth = "1991-01-01"),
        monitoringOrder = MonitoringOrder(),
      )
      whenever(mockClient.getLatestOrderDetails(mockCaseId)).thenReturn(
        mockFmsDetails,
      )
      val result = service.getLatestOrderVersion(mockOrder)
      assertThat(result).isNull()
      verify(eventService, never()).recordEvent(any(), any(), any())
      verify(fmsOrderDetailsRepository, never()).save(any())
    }

    @Test
    fun `should record event and return null when FMS retrieval fails`() {
      val mockOrder = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
      val mockCaseId = "MockCaseId"
      val errorMessage = "FMS unavailable"
      val mockFmsResultId = UUID.randomUUID()
      mockOrder.fmsResultId = mockFmsResultId
      val mockFmsResponse = FmsSubmissionResult(
        id = mockFmsResultId,
        orderId = mockOrder.id,
        submissionDate = OffsetDateTime.now(),
        strategy = FmsSubmissionStrategyKind.ORDER,
        orderSource = FmsOrderSource.CEMO,
        deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = mockCaseId),
        monitoringOrderResult = FmsMonitoringOrderSubmissionResult(),
      )
      whenever(repo.getReferenceById(mockFmsResultId)).thenReturn(mockFmsResponse)
      whenever(mockClient.getLatestOrderDetails(mockCaseId)).thenThrow(CreateSercoEntityException(errorMessage))
      service.getLatestOrderVersion(mockOrder)
      verify(fmsOrderDetailsRepository, never()).save(any())
      verify(eventService).recordEvent(
        eq("Failed to retrieve latest order from FMS: $mockCaseId"),
        eq(
          mapOf(
            "error" to errorMessage,
            "caseId" to mockCaseId,
          ),
        ),
        any(),
      )
    }
  }

  @Test
  fun `getCaseState returns UNKNOWN when the order has no versions`() {
    val order = Order()

    assertThat(service.getCaseState(order)).isEqualTo(CaseState.UNKNOWN)
    verifyNoInteractions(repo, mockClient)
  }

  @ParameterizedTest
  @CsvSource(
    "SUBMITTED,OPEN",
    "SUBMITTED,CANCELLED",
    "REJECTED,OPEN",
    "REJECTED,CANCELLED",
    "IN_PROGRESS,OPEN",
    "IN_PROGRESS,CANCELLED",
    "ERROR,OPEN",
    "ERROR,CANCELLED",
  )
  fun `getCaseState returns UNKNOWN when the latest version has no FMS result ID`(
    status: OrderStatus,
    olderCaseState: CaseState,
  ) {
    val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
    val previousSubmitted = order.getCurrentVersion()
    val previousResultId = UUID.randomUUID()
    previousSubmitted.fmsResultId = previousResultId
    val latestSubmitted = OrderVersion(
      orderId = order.id,
      versionId = previousSubmitted.versionId + 1,
      username = "user",
      status = status,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
    )
    order.versions.add(latestSubmitted)
    val caseId = "older-case"
    whenever(repo.findById(previousResultId)).thenReturn(
      Optional.of(
        FmsSubmissionResult(
          id = previousResultId,
          orderId = order.id,
          strategy = FmsSubmissionStrategyKind.ORDER,
          orderSource = FmsOrderSource.CEMO,
          deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = caseId),
        ),
      ),
    )
    whenever(mockClient.getState(caseId)).thenReturn(olderCaseState)

    assertThat(service.getCaseState(order)).isEqualTo(CaseState.UNKNOWN)
    verifyNoInteractions(repo, mockClient)
  }

  @ParameterizedTest
  @EnumSource(OrderStatus::class)
  fun `getCaseState only fetches FMS state for the latest submitted version`(status: OrderStatus) {
    val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
    val previousSubmitted = order.getCurrentVersion()
    val latestResultId = UUID.randomUUID()
    val previousResultId = UUID.randomUUID()
    previousSubmitted.fmsResultId = previousResultId
    val latestSubmitted = OrderVersion(
      orderId = order.id,
      versionId = previousSubmitted.versionId + 1,
      username = "user",
      status = status,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      fmsResultId = latestResultId,
    )
    order.versions.add(0, latestSubmitted)
    val caseId = "latest-case"
    whenever(repo.findById(latestResultId)).thenReturn(
      Optional.of(
        FmsSubmissionResult(
          id = latestResultId,
          orderId = order.id,
          strategy = FmsSubmissionStrategyKind.VARIATION,
          orderSource = FmsOrderSource.CEMO,
          deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = caseId),
        ),
      ),
    )
    whenever(mockClient.getState(caseId)).thenReturn(CaseState.OPEN)

    if (status == OrderStatus.SUBMITTED) {
      assertThat(service.getCaseState(order)).isEqualTo(CaseState.OPEN)
      verify(repo).findById(latestResultId)
      verify(repo, never()).findById(previousResultId)
      verify(mockClient).getState(caseId)
    } else {
      assertThat(service.getCaseState(order)).isEqualTo(CaseState.UNKNOWN)
      verifyNoInteractions(repo, mockClient)
    }
  }

  @ParameterizedTest
  @EnumSource(CaseState::class)
  fun `getCaseState reads the external state on every submitted lookup`(caseState: CaseState) {
    val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
    val version = order.getCurrentVersion().apply {
      fmsResultId = UUID.randomUUID()
    }
    val caseId = "submitted-case"
    whenever(repo.findById(version.fmsResultId!!)).thenReturn(
      Optional.of(
        FmsSubmissionResult(
          id = version.fmsResultId!!,
          orderId = order.id,
          strategy = FmsSubmissionStrategyKind.ORDER,
          orderSource = FmsOrderSource.CEMO,
          deviceWearerResult = FmsDeviceWearerSubmissionResult(deviceWearerId = caseId),
        ),
      ),
    )
    whenever(mockClient.getState(caseId)).thenReturn(caseState, CaseState.UNKNOWN)

    assertThat(service.getCaseState(order)).isEqualTo(caseState)
    assertThat(service.getCaseState(order)).isEqualTo(CaseState.UNKNOWN)
  }

  @Test
  fun `getCaseState returns UNKNOWN on lookup failure`() {
    val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.SUBMITTED)
    val version = order.getCurrentVersion().apply {
      fmsResultId = UUID.randomUUID()
    }
    whenever(repo.findById(version.fmsResultId!!)).thenThrow(RuntimeException("FMS unavailable"))

    assertThat(service.getCaseState(order)).isEqualTo(CaseState.UNKNOWN)
  }

  @Test
  fun `getCaseState does not query FMS for rejected orders`() {
    val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.REJECTED)

    assertThat(service.getCaseState(order)).isEqualTo(CaseState.UNKNOWN)
    verifyNoInteractions(repo, mockClient)
  }

  @Test
  fun `getCaseState returns UNKNOWN when no linked submission exists`() {
    val order = TestUtilities.createReadyToSubmitOrder(status = OrderStatus.IN_PROGRESS)

    assertThat(service.getCaseState(order)).isEqualTo(CaseState.UNKNOWN)
    verifyNoInteractions(mockClient)
  }
}

private fun featureFlagService(getApiEnabled: Boolean) = mock<FeatureFlagService> {
  on { isGetApiEnabled() } doReturn getApiEnabled
}
