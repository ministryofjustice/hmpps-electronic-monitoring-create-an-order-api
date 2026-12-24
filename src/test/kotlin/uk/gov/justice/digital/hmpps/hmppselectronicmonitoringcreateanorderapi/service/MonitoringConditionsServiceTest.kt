package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import jakarta.persistence.EntityNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.mock
import org.mockito.kotlin.whenever
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Address
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AlcoholMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewReleaseDateConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewTimeTable
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InstallationAppointment
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InstallationLocation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.MandatoryAttendanceConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.MonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.OrderVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.TrailMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.auth.Cohort
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.UpdateMonitoringConditionsDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AddressType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AlcoholMonitoringType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.EnforcementZoneType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.InstallationLocationType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Pilot
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.SentenceType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.OrderRepository
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.*

class MonitoringConditionsServiceTest : OrderSectionServiceTestBase() {
  lateinit var service: MonitoringConditionsService

  private val mockOrderId: UUID = UUID.randomUUID()
  private val mockUsername: String = "username"
  private val mockVersion = OrderVersion(
    versionId = 0,
    status = OrderStatus.IN_PROGRESS,
    orderId = mockOrderId,
    type = RequestType.REQUEST,
    username = mockUsername,
    dataDictionaryVersion = DataDictionaryVersion.DDV4,
  )
  private val mockOrder = Order(
    id = mockOrderId,
    versions = mutableListOf(
      mockVersion,
    ),
  )

  @BeforeEach
  fun setup() {
    repo = mock(OrderRepository::class.java)
    service = MonitoringConditionsService()
    service.orderRepo = repo
  }

  @Test
  fun `Should throw exception when order is not found`() {
    whenever(repo.findById(mockOrderId)).thenReturn(Optional.empty())

    assertThrows<EntityNotFoundException> {
      service.updateMonitoringConditions(
        mockOrderId,
        mockUsername,
        UpdateMonitoringConditionsDto(),
      )
    }
  }

  @Test
  fun `Should throw exception if order is already submitted`() {
    mockOrder.status = OrderStatus.SUBMITTED
    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))

    assertThrows<EntityNotFoundException> {
      service.updateMonitoringConditions(
        mockOrderId,
        mockUsername,
        UpdateMonitoringConditionsDto(),
      )
    }
  }

  @Test
  fun `Should be able to update the monitoring conditions pilot`() {
    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    val result =
      service.updateMonitoringConditions(
        mockOrderId,
        mockUsername,
        UpdateMonitoringConditionsDto(
          pilot = Pilot.DOMESTIC_ABUSE_PERPETRATOR_ON_LICENCE_HOME_DETENTION_CURFEW_DAPOL_HDC,
        ),
      )

    assertThat(mockOrder.monitoringConditions).isNotNull
    assertThat(
      mockOrder.monitoringConditions!!.pilot,
    ).isEqualTo(Pilot.DOMESTIC_ABUSE_PERPETRATOR_ON_LICENCE_HOME_DETENTION_CURFEW_DAPOL_HDC)
    assertThat(result.pilot).isEqualTo(Pilot.DOMESTIC_ABUSE_PERPETRATOR_ON_LICENCE_HOME_DETENTION_CURFEW_DAPOL_HDC)
  }

  @Test
  fun `Should retain tag at source details for non-alcohol order`() {
    mockVersion.installationLocation =
      InstallationLocation(versionId = mockVersion.id, location = InstallationLocationType.PRISON)
    mockVersion.installationAppointment = InstallationAppointment(
      versionId = mockVersion.id,
      placeName = "MockPlace",
      appointmentDate = ZonedDateTime.now(ZoneId.of("UTC")).plusMonths(2),
    )
    mockVersion.monitoringConditionsTrail = TrailMonitoringConditions(versionId = mockVersion.id)
    mockVersion.addresses = mutableListOf(
      Address(
        versionId = mockVersion.id,
        addressType = AddressType.INSTALLATION,
        addressLine1 = "Mock place",
        addressLine2 = "",
        addressLine3 = "Mock Town",
        postcode = "Mock postcode",
      ),
    )
    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.updateMonitoringConditions(mockOrderId, mockUsername, UpdateMonitoringConditionsDto(trail = true))

    assertThat(mockOrder.monitoringConditions).isNotNull
    assertThat(mockOrder.monitoringConditionsTrail).isNotNull
    assertThat(mockOrder.installationLocation).isNotNull
    assertThat(mockOrder.installationAppointment).isNotNull
    assertThat(mockOrder.addresses.firstOrNull { it.addressType == AddressType.INSTALLATION }).isNotNull
  }

  @Test
  fun `should clear alcohol monitoring details when alcohol is deselected`() {
    mockVersion.monitoringConditionsAlcohol = AlcoholMonitoringConditions(versionId = mockVersion.id)
    assertThat(mockOrder.monitoringConditionsAlcohol).isNotNull()

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.updateMonitoringConditions(
      mockOrderId,
      mockUsername,
      UpdateMonitoringConditionsDto(alcohol = false, trail = true),
    )

    assertThat(mockOrder.monitoringConditionsAlcohol).isNull()
  }

  @Test
  fun `should clear all curfew details when curfew is deselected`() {
    mockVersion.curfewConditions = CurfewConditions(versionId = mockVersion.id)
    mockVersion.curfewReleaseDateConditions = CurfewReleaseDateConditions(versionId = mockVersion.id)
    mockVersion.curfewTimeTable =
      mutableListOf(CurfewTimeTable(versionId = mockVersion.id, dayOfWeek = DayOfWeek.MONDAY))

    assertThat(mockOrder.curfewConditions).isNotNull()
    assertThat(mockOrder.curfewReleaseDateConditions).isNotNull()
    assertThat(mockOrder.curfewTimeTable).isNotEmpty()

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.updateMonitoringConditions(
      mockOrderId,
      mockUsername,
      UpdateMonitoringConditionsDto(curfew = false, trail = true),
    )

    assertThat(mockOrder.curfewConditions).isNull()
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()
    assertThat(mockOrder.curfewTimeTable).isEmpty()
  }

  @Test
  fun `should clear trail monitoring details when trail is deselected`() {
    mockVersion.monitoringConditionsTrail = TrailMonitoringConditions(versionId = mockVersion.id)
    assertThat(mockOrder.monitoringConditionsTrail).isNotNull()

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.updateMonitoringConditions(
      mockOrderId,
      mockUsername,
      UpdateMonitoringConditionsDto(trail = false, alcohol = true),
    )

    assertThat(mockOrder.monitoringConditionsTrail).isNull()
  }

  @Test
  fun `should clear enforcement zone conditions when exclusionZone is deselected`() {
    mockVersion.enforcementZoneConditions = mutableListOf(
      EnforcementZoneConditions(versionId = mockVersion.id, zoneType = EnforcementZoneType.EXCLUSION),
    )
    assertThat(mockOrder.enforcementZoneConditions).isNotEmpty()

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.updateMonitoringConditions(
      mockOrderId,
      mockUsername,
      UpdateMonitoringConditionsDto(exclusionZone = false, alcohol = true),
    )

    assertThat(mockOrder.enforcementZoneConditions).isEmpty()
  }

  @Test
  fun `should clear mandatory attendance conditions when mandatoryAttendance is deselected`() {
    mockVersion.mandatoryAttendanceConditions = mutableListOf(MandatoryAttendanceConditions(versionId = mockVersion.id))
    assertThat(mockOrder.mandatoryAttendanceConditions).isNotEmpty()

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.updateMonitoringConditions(
      mockOrderId,
      mockUsername,
      UpdateMonitoringConditionsDto(mandatoryAttendance = false, alcohol = true),
    )

    assertThat(mockOrder.mandatoryAttendanceConditions).isEmpty()
  }

  @Test
  fun `can delete curfew by referencing curfew conditions`() {
    val curfewId = UUID.randomUUID()
    mockOrder.curfewConditions = CurfewConditions(id = curfewId, versionId = UUID.randomUUID())
    mockOrder.curfewTimeTable =
      mutableListOf(CurfewTimeTable(versionId = UUID.randomUUID(), dayOfWeek = DayOfWeek.MONDAY))
    mockOrder.curfewReleaseDateConditions = CurfewReleaseDateConditions(versionId = UUID.randomUUID())
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), curfew = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = curfewId,
    )

    assertThat(mockOrder.curfewConditions).isNull()
    assertThat(mockOrder.curfewTimeTable.isEmpty()).isEqualTo(true)
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()
    assertThat(mockOrder.monitoringConditions?.curfew).isFalse()
  }

  @Test
  fun `can delete curfew by referencing curfew release date conditions`() {
    val curfewId = UUID.randomUUID()
    mockOrder.curfewConditions = CurfewConditions(versionId = UUID.randomUUID())
    mockOrder.curfewTimeTable =
      mutableListOf(CurfewTimeTable(versionId = UUID.randomUUID(), dayOfWeek = DayOfWeek.MONDAY))
    mockOrder.curfewReleaseDateConditions = CurfewReleaseDateConditions(id = curfewId, versionId = UUID.randomUUID())
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), curfew = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = curfewId,
    )

    assertThat(mockOrder.curfewConditions).isNull()
    assertThat(mockOrder.curfewTimeTable.isEmpty()).isEqualTo(true)
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()
    assertThat(mockOrder.monitoringConditions?.curfew).isFalse()
  }

  @Test
  fun `can delete curfew by referencing curfew any curfew timetable `() {
    val curfewId = UUID.randomUUID()
    mockOrder.curfewConditions = CurfewConditions(versionId = UUID.randomUUID())
    mockOrder.curfewTimeTable =
      mutableListOf(CurfewTimeTable(id = curfewId, versionId = UUID.randomUUID(), dayOfWeek = DayOfWeek.MONDAY))
    mockOrder.curfewReleaseDateConditions = CurfewReleaseDateConditions(versionId = UUID.randomUUID())
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), curfew = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = curfewId,
    )

    assertThat(mockOrder.curfewConditions).isNull()
    assertThat(mockOrder.curfewTimeTable.isEmpty()).isEqualTo(true)
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()
    assertThat(mockOrder.monitoringConditions?.curfew).isFalse()
  }

  @Test
  fun `can delete trail`() {
    val trailID = UUID.randomUUID()
    mockOrder.monitoringConditionsTrail = TrailMonitoringConditions(id = trailID, versionId = UUID.randomUUID())
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), trail = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = trailID,
    )

    assertThat(mockOrder.monitoringConditionsTrail).isNull()
    assertThat(mockOrder.monitoringConditions?.trail).isFalse()
  }

  @Test
  fun `can delete alcohol`() {
    val alcoholId = UUID.randomUUID()
    mockOrder.monitoringConditionsAlcohol = AlcoholMonitoringConditions(id = alcoholId, versionId = UUID.randomUUID())
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), alcohol = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = alcoholId,
    )

    assertThat(mockOrder.monitoringConditionsAlcohol).isNull()
    assertThat(mockOrder.monitoringConditions?.alcohol).isFalse()
  }

  @Test
  fun `can delete only exclusion zone`() {
    val exclusionZoneId = UUID.randomUUID()
    mockOrder.enforcementZoneConditions.add(
      EnforcementZoneConditions(
        id = exclusionZoneId,
        versionId = UUID.randomUUID(),
        zoneId = 0,
      ),
    )
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), exclusionZone = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = exclusionZoneId,
    )

    assertThat(mockOrder.enforcementZoneConditions.isEmpty()).isEqualTo(true)
    assertThat(mockOrder.monitoringConditions?.exclusionZone).isFalse()
  }

  @Test
  fun `can remove one exclusion zone form the list`() {
    val exclusionZoneId = UUID.randomUUID()
    mockOrder.enforcementZoneConditions.add(
      EnforcementZoneConditions(
        id = UUID.randomUUID(),
        versionId = UUID.randomUUID(),
        zoneId = 0,
      ),
    )
    mockOrder.enforcementZoneConditions.add(
      EnforcementZoneConditions(
        id = exclusionZoneId,
        versionId = UUID.randomUUID(),
        zoneId = 1,
      ),
    )
    mockOrder.enforcementZoneConditions.add(
      EnforcementZoneConditions(
        id = UUID.randomUUID(),
        versionId = UUID.randomUUID(),
        zoneId = 2,
      ),
    )
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), exclusionZone = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = exclusionZoneId,
    )

    assertThat(mockOrder.enforcementZoneConditions.size).isEqualTo(2)
    assertThat(mockOrder.enforcementZoneConditions.first().zoneId).isEqualTo(0)
    assertThat(mockOrder.enforcementZoneConditions.last().zoneId).isEqualTo(1)
    assertThat(mockOrder.monitoringConditions?.exclusionZone).isTrue()
  }

  @Test
  fun `can remove one mandatory attendance form the list`() {
    val mandatoryAttendanceId = UUID.randomUUID()
    mockOrder.mandatoryAttendanceConditions.add(
      MandatoryAttendanceConditions(
        id = UUID.randomUUID(),
        versionId = UUID.randomUUID(),
      ),
    )
    mockOrder.mandatoryAttendanceConditions.add(
      MandatoryAttendanceConditions(
        id = mandatoryAttendanceId,
        versionId = UUID.randomUUID(),
      ),
    )
    mockOrder.mandatoryAttendanceConditions.add(
      MandatoryAttendanceConditions(
        id = UUID.randomUUID(),
        versionId = UUID.randomUUID(),
      ),
    )
    mockOrder.monitoringConditions = MonitoringConditions(versionId = UUID.randomUUID(), mandatoryAttendance = true)

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeMonitoringType(
      mockOrderId,
      mockUsername,
      monitoringTypeId = mandatoryAttendanceId,
    )

    assertThat(mockOrder.mandatoryAttendanceConditions.size).isEqualTo(2)
    assertThat(mockOrder.monitoringConditions?.mandatoryAttendance).isTrue()
  }

  @Test
  fun `can delete tag at source data`() {
    mockOrder.installationLocation = InstallationLocation(versionId = UUID.randomUUID())
    mockOrder.installationAppointment = InstallationAppointment(versionId = UUID.randomUUID())
    mockOrder.addresses.add(
      Address(
        versionId = UUID.randomUUID(),
        addressType = AddressType.INSTALLATION,
        addressLine1 = "line1",
        addressLine2 = "",
        addressLine3 = "line3",
        postcode = "postcode",
      ),
    )

    whenever(repo.findById(mockOrderId)).thenReturn(Optional.of(mockOrder))
    whenever(repo.save(mockOrder)).thenReturn(mockOrder)

    service.removeTagAtSource(mockOrderId, mockUsername)
  }

  @Test
  fun `applyImportedConditions creates parent row, sets flags and recalculates dates`() {
    val start = ZonedDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneId.of("Europe/London"))
    val end = start.plusYears(1)

    service.applyImportedConditions(
      mockOrder,
      listOf(
        CurfewConditions(versionId = mockOrder.versionId, startDate = start, endDate = end),
        TrailMonitoringConditions(versionId = mockOrder.versionId, startDate = start, endDate = end.plusDays(5)),
      ),
    )

    assertThat(mockOrder.monitoringConditions?.curfew).isTrue()
    assertThat(mockOrder.monitoringConditions?.trail).isTrue()
    assertThat(mockOrder.monitoringConditions?.alcohol).isNull()
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.monitoringConditions?.startDate).isEqualTo(start)
    assertThat(mockOrder.monitoringConditions?.endDate).isEqualTo(end.plusDays(5))
  }

  @Test
  fun `applyImportedConditions keeps existing parent row but removes unmentioned types`() {
    mockOrder.monitoringConditions = MonitoringConditions(
      versionId = mockOrder.versionId,
      sentenceType = SentenceType.STANDARD_DETERMINATE_SENTENCE,
      trail = true,
    )
    mockOrder.monitoringConditionsTrail = TrailMonitoringConditions(versionId = mockOrder.versionId)
    val parentId = mockOrder.monitoringConditions!!.id

    service.applyImportedConditions(
      mockOrder,
      listOf(CurfewConditions(versionId = mockOrder.versionId)),
    )

    assertThat(mockOrder.monitoringConditions?.id).isEqualTo(parentId)
    assertThat(mockOrder.monitoringConditions?.sentenceType).isEqualTo(SentenceType.STANDARD_DETERMINATE_SENTENCE)
    assertThat(mockOrder.monitoringConditions?.trail).isFalse()
    assertThat(mockOrder.monitoringConditionsTrail).isNull()
    assertThat(mockOrder.monitoringConditions?.curfew).isTrue()
  }

  @Test
  fun `applyImportedConditions replaces an existing single condition with the imported one`() {
    mockOrder.curfewConditions = CurfewConditions(versionId = mockOrder.versionId, curfewAddress = "user entered")
    val end = ZonedDateTime.of(2027, 1, 1, 0, 0, 0, 0, ZoneId.of("Europe/London"))
    val imported = CurfewConditions(versionId = mockOrder.versionId, endDate = end, curfewDescription = "from cvl")

    service.applyImportedConditions(mockOrder, listOf(imported))

    assertThat(mockOrder.curfewConditions).isSameAs(imported)
    assertThat(mockOrder.curfewConditions?.curfewAddress).isNull()
    assertThat(mockOrder.curfewConditions?.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions?.curfewDescription).isEqualTo("from cvl")
  }

  @Test
  fun `applyImportedConditions stores just one empty alcohol monitoring condition when two are supplied`() {
    service.applyImportedConditions(
      mockOrder,
      listOf(
        AlcoholMonitoringConditions(
          versionId = mockOrder.versionId,
          monitoringType = AlcoholMonitoringType.ALCOHOL_LEVEL,
        ),
        AlcoholMonitoringConditions(
          versionId = mockOrder.versionId,
          monitoringType = AlcoholMonitoringType.ALCOHOL_ABSTINENCE,
        ),
      ),
    )

    assertThat(mockOrder.monitoringConditions?.alcohol).isTrue()
    assertThat(mockOrder.monitoringConditionsAlcohol?.monitoringType).isNull()
    assertThat(mockOrder.monitoringConditionsAlcohol?.startDate).isNull()
    assertThat(mockOrder.monitoringConditionsAlcohol?.endDate).isNull()
  }

  @Test
  fun `applyImportedConditions replaces enforcement zones and numbers them`() {
    mockOrder.enforcementZoneConditions.add(EnforcementZoneConditions(versionId = mockOrder.versionId, zoneId = 0))

    service.applyImportedConditions(
      mockOrder,
      listOf(
        EnforcementZoneConditions(
          versionId = mockOrder.versionId,
          zoneType = EnforcementZoneType.EXCLUSION,
          zoneId = 0,
        ),
        EnforcementZoneConditions(
          versionId = mockOrder.versionId,
          zoneType = EnforcementZoneType.RESTRICTION,
          zoneId = 1,
        ),
      ),
    )

    assertThat(mockOrder.enforcementZoneConditions).extracting<Int?> { it.zoneId }.containsExactly(0, 1)
    assertThat(mockOrder.monitoringConditions?.exclusionZone).isTrue()
  }

  @Test
  fun `applyImportedConditions removes all pre-existing monitoring conditions`() {
    val versionId = mockOrder.versionId
    mockOrder.monitoringConditions = MonitoringConditions(
      versionId = versionId,
      sentenceType = SentenceType.STANDARD_DETERMINATE_SENTENCE,
      curfew = true,
      exclusionZone = true,
      trail = true,
      mandatoryAttendance = true,
      alcohol = true,
    )
    mockOrder.curfewConditions = CurfewConditions(versionId = versionId)
    mockOrder.curfewReleaseDateConditions = CurfewReleaseDateConditions(versionId = versionId)
    mockOrder.curfewTimeTable.add(CurfewTimeTable(versionId = versionId, dayOfWeek = DayOfWeek.MONDAY))
    mockOrder.enforcementZoneConditions.add(EnforcementZoneConditions(versionId = versionId, zoneId = 0))
    mockOrder.monitoringConditionsTrail = TrailMonitoringConditions(versionId = versionId)
    mockOrder.mandatoryAttendanceConditions.add(MandatoryAttendanceConditions(versionId = versionId))
    mockOrder.monitoringConditionsAlcohol = AlcoholMonitoringConditions(versionId = versionId)

    service.applyImportedConditions(mockOrder, emptyList())

    assertThat(mockOrder.curfewConditions).isNull()
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()
    assertThat(mockOrder.curfewTimeTable).isEmpty()
    assertThat(mockOrder.enforcementZoneConditions).isEmpty()
    assertThat(mockOrder.monitoringConditionsTrail).isNull()
    assertThat(mockOrder.mandatoryAttendanceConditions).isEmpty()
    assertThat(mockOrder.monitoringConditionsAlcohol).isNull()
    assertThat(mockOrder.monitoringConditions?.curfew).isFalse()
    assertThat(mockOrder.monitoringConditions?.exclusionZone).isFalse()
    assertThat(mockOrder.monitoringConditions?.trail).isFalse()
    assertThat(mockOrder.monitoringConditions?.mandatoryAttendance).isFalse()
    assertThat(mockOrder.monitoringConditions?.alcohol).isFalse()
    assertThat(mockOrder.monitoringConditions?.sentenceType).isEqualTo(SentenceType.STANDARD_DETERMINATE_SENTENCE)
  }

  @Test
  fun `applyImportedConditions does nothing for an empty list`() {
    service.applyImportedConditions(mockOrder, emptyList())

    assertThat(mockOrder.monitoringConditions).isNull()
  }

  @Test
  fun `applyImportedConditions for a prison creates a curfew on day of release`() {
    val start = ZonedDateTime.now().plusDays(10)
    val end = start.plusDays(100)
    val importedCurfewCondition = CurfewConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      endDate = end,
      curfewDescription = "from cvl",
      curfewTimetable = generateCurfewTimetable("19:00", "5:00"),
    )

    mockOrder.ownerCohort = Cohort.PRISON.name
    service.applyImportedConditions(mockOrder, listOf(importedCurfewCondition))

    // Curfew Conditions
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.curfewConditions!!.startDate).isEqualTo(start)
    assertThat(mockOrder.curfewConditions!!.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions!!.curfewDescription).isEqualTo("from cvl")

    // Curfew Release Conditions
    assertThat(mockOrder.curfewReleaseDateConditions).isNotNull
    assertThat(mockOrder.curfewReleaseDateConditions!!.releaseDate).isEqualTo(start)
    assertThat(mockOrder.curfewReleaseDateConditions!!.startTime).isEqualTo("19:00:00")
    assertThat(mockOrder.curfewReleaseDateConditions!!.endTime).isEqualTo("07:00:00")

    // Curfew Timetable
    assertThat(mockOrder.curfewTimeTable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(mockOrder.curfewTimeTable).allSatisfy {
      assertThat(it.startTime).isEqualTo("19:00")
      assertThat(it.endTime).isEqualTo("5:00")
    }
  }

  @Test
  fun `applyImportedConditions for Probation does not create a curfew on day of release`() {
    val start = ZonedDateTime.now().plusDays(10)
    val end = start.plusDays(100)
    val importedCurfewCondition = CurfewConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      endDate = end,
      curfewDescription = "from cvl",
      curfewTimetable = generateCurfewTimetable("19:00", "5:00"),
    )

    mockOrder.ownerCohort = Cohort.PROBATION.name
    service.applyImportedConditions(mockOrder, listOf(importedCurfewCondition))

    // Curfew Conditions
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.curfewConditions!!.startDate).isEqualTo(start)
    assertThat(mockOrder.curfewConditions!!.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions!!.curfewDescription).isEqualTo("from cvl")

    // Curfew Release Conditions
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()

    // Curfew Timetable
    assertThat(mockOrder.curfewTimeTable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(mockOrder.curfewTimeTable).allSatisfy {
      assertThat(it.startTime).isEqualTo("19:00")
      assertThat(it.endTime).isEqualTo("5:00")
    }
  }

  @Test
  fun `applyImportedConditions for Home Office does not create a curfew on day of release`() {
    val start = ZonedDateTime.now().plusDays(10)
    val end = start.plusDays(100)
    val importedCurfewCondition = CurfewConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      endDate = end,
      curfewDescription = "from cvl",
      curfewTimetable = generateCurfewTimetable("19:00", "5:00"),
    )

    mockOrder.ownerCohort = Cohort.HOME_OFFICE.name
    service.applyImportedConditions(mockOrder, listOf(importedCurfewCondition))

    // Curfew Conditions
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.curfewConditions!!.startDate).isEqualTo(start)
    assertThat(mockOrder.curfewConditions!!.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions!!.curfewDescription).isEqualTo("from cvl")

    // Curfew Release Conditions
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()

    // Curfew Timetable
    assertThat(mockOrder.curfewTimeTable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(mockOrder.curfewTimeTable).allSatisfy {
      assertThat(it.startTime).isEqualTo("19:00")
      assertThat(it.endTime).isEqualTo("5:00")
    }
  }

  @Test
  fun `applyImportedConditions for Court does not create a curfew on day of release`() {
    val start = ZonedDateTime.now().plusDays(10)
    val end = start.plusDays(100)
    val importedCurfewCondition = CurfewConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      endDate = end,
      curfewDescription = "from cvl",
      curfewTimetable = generateCurfewTimetable("19:00", "5:00"),
    )

    mockOrder.ownerCohort = Cohort.COURT.name
    service.applyImportedConditions(mockOrder, listOf(importedCurfewCondition))

    // Curfew Conditions
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.curfewConditions!!.startDate).isEqualTo(start)
    assertThat(mockOrder.curfewConditions!!.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions!!.curfewDescription).isEqualTo("from cvl")

    // Curfew Release Conditions
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()

    // Curfew Timetable
    assertThat(mockOrder.curfewTimeTable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(mockOrder.curfewTimeTable).allSatisfy {
      assertThat(it.startTime).isEqualTo("19:00")
      assertThat(it.endTime).isEqualTo("5:00")
    }
  }

  @Test
  fun `applyImportedConditions for Other does not create a curfew on day of release`() {
    val start = ZonedDateTime.now().plusDays(10)
    val end = start.plusDays(100)
    val importedCurfewCondition = CurfewConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      endDate = end,
      curfewDescription = "from cvl",
      curfewTimetable = generateCurfewTimetable("19:00", "5:00"),
    )

    mockOrder.ownerCohort = Cohort.OTHER.name
    service.applyImportedConditions(mockOrder, listOf(importedCurfewCondition))

    // Curfew Conditions
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.curfewConditions!!.startDate).isEqualTo(start)
    assertThat(mockOrder.curfewConditions!!.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions!!.curfewDescription).isEqualTo("from cvl")

    // Curfew Release Conditions
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()

    // Curfew Timetable
    assertThat(mockOrder.curfewTimeTable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(mockOrder.curfewTimeTable).allSatisfy {
      assertThat(it.startTime).isEqualTo("19:00")
      assertThat(it.endTime).isEqualTo("5:00")
    }
  }

  @Test
  fun `applyImportedConditions creates a curfew on day of release but is missing curfew timetable`() {
    val start = ZonedDateTime.now().plusDays(10)
    val end = start.plusDays(100)
    val importedCurfewCondition = CurfewConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      endDate = end,
      curfewDescription = "from cvl",
    )

    mockOrder.ownerCohort = Cohort.PRISON.name
    service.applyImportedConditions(mockOrder, listOf(importedCurfewCondition))

    // Curfew Conditions
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.curfewConditions!!.startDate).isEqualTo(start)
    assertThat(mockOrder.curfewConditions!!.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions!!.curfewDescription).isEqualTo("from cvl")

    // Curfew Release Conditions
    assertThat(mockOrder.curfewReleaseDateConditions).isNotNull
    assertThat(mockOrder.curfewReleaseDateConditions!!.releaseDate).isEqualTo(start)
    assertThat(mockOrder.curfewReleaseDateConditions!!.startTime).isEqualTo("19:00:00")
    assertThat(mockOrder.curfewReleaseDateConditions!!.endTime).isEqualTo("07:00:00")

    // Curfew Timetable
    assertThat(mockOrder.curfewTimeTable)
      .hasSize(0)
  }

  @Test
  fun `applyImportedConditions creates a curfew but not on day of release as order date is in the past`() {
    val start = ZonedDateTime.now().minusDays(10)
    val end = start.plusDays(100)
    val importedCurfewCondition = CurfewConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      endDate = end,
      curfewDescription = "from cvl",
      curfewTimetable = generateCurfewTimetable("19:00:00", "05:00:00"),
    )

    mockOrder.recalculateMonitoringStartEndDate()
    service.applyImportedConditions(mockOrder, listOf(importedCurfewCondition))

    // Curfew Conditions
    assertThat(mockOrder.curfewConditions).isNotNull
    assertThat(mockOrder.curfewConditions!!.startDate).isEqualTo(start)
    assertThat(mockOrder.curfewConditions!!.endDate).isEqualTo(end)
    assertThat(mockOrder.curfewConditions!!.curfewDescription).isEqualTo("from cvl")

    // Curfew Release Conditions
    assertThat(mockOrder.curfewReleaseDateConditions).isNull()

    // Curfew Timetable
    assertThat(mockOrder.curfewTimeTable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(mockOrder.curfewTimeTable).allSatisfy {
      assertThat(it.startTime).isEqualTo("19:00:00")
      assertThat(it.endTime).isEqualTo("05:00:00")
    }
  }

  @Test
  fun `applyImportedConditions creates empty mandatory attendance conditcion`() {
    val start = ZonedDateTime.now().minusDays(10)
    val importedMandatoryAttendanceCondition = MandatoryAttendanceConditions(
      versionId = mockOrder.versionId,
      startDate = start,
      purpose = "",
      appointmentDay = "",
      startTime = "",
      endTime = "",
      addressLine1 = "",
      addressLine2 = "",
    )

    mockOrder.recalculateMonitoringStartEndDate()
    service.applyImportedConditions(mockOrder, listOf(importedMandatoryAttendanceCondition))

    assertThat(mockOrder.mandatoryAttendanceConditions).isNotNull
    val mandatoryAttendanceCondition = mockOrder.mandatoryAttendanceConditions[0]
    assertThat(mandatoryAttendanceCondition.startDate).isEqualTo(start)
    assertThat(mandatoryAttendanceCondition.endDate).isNull()
    assertThat(mandatoryAttendanceCondition.purpose).isEqualTo("")
    assertThat(mandatoryAttendanceCondition.appointmentDay).isEqualTo("")
    assertThat(mandatoryAttendanceCondition.startTime).isEqualTo("")
    assertThat(mandatoryAttendanceCondition.endTime).isEqualTo("")
    assertThat(mandatoryAttendanceCondition.addressLine1).isEqualTo("")
    assertThat(mandatoryAttendanceCondition.addressLine2).isEqualTo("")
  }

  private fun generateCurfewTimetable(startTime: String, endTime: String): MutableList<CurfewTimeTable> {
    val result = mutableListOf<CurfewTimeTable>()
    for (day in DayOfWeek.entries) {
      result.add(
        CurfewTimeTable(
          versionId = mockOrder.versionId,
          dayOfWeek = day,
          startTime = startTime,
          endTime = endTime,
        ),
      )
    }
    return result
  }
}
