package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.fms

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AddressType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AlcoholMonitoringType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Disability
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MappaCategory
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MappaLevel
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MonitoringConditionType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderTypeDescription
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Pilot
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ResponsibleOrganisation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RiskCategory
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.FmsRetrieveDWandMO
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.Schedule
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toAddress
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toAlcoholMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toCourtCaseReferenceNumber
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toCurfewConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toCurfewReleaseDateConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toCurfewTimeTable
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toDapo
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toDeviceWearer
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toEnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toInstallationAppointment
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toInterestedParties
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toMappa
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toOffenceType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toOffences
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toOrderId
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toProbationDeliveryUnit
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toResponsibleAdult
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toSecondaryAddress
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toTertiaryAddress
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toTrailMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toVariationDetails
import java.nio.file.Files
import java.nio.file.Paths
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.UUID

class FmsReverseMappingIntegrationTest {

  private val objectMapper = jacksonObjectMapper()
  private val versionId: UUID = UUID.randomUUID()
  private val london: ZoneId = ZoneId.of("Europe/London")

  private val response: FmsRetrieveDWandMO = objectMapper.readValue(
    Files.readString(Paths.get("src/test/resources/json/up3/retrieveDWandMO_example.json")),
  )

  @Test
  fun `it should deserialize the example payload`() {
    assertThat(response.caseId).isEqualTo("16542c2e83714b10b2409870ceaad324")
    assertThat(response.linkedDualTagCase).isEmpty()
  }

  @Test
  fun `it should accept blank DOB and checkin schedule as text or list`() {
    val blankDateOfBirth = response.deviceWearer.copy(dateOfBirth = "")
    assertThat(blankDateOfBirth.toDeviceWearer(versionId).dateOfBirth).isNull()

    val emptySchedule = objectMapper.readValue<MonitoringOrder>("""{"checkin_schedule":""}""")
    assertThat(emptySchedule.checkinSchedule).isEmpty()

    val schedule = objectMapper.readValue<MonitoringOrder>(
      """{"checkin_schedule":[{"day":"Mo","start":"09:00","end":"10:00"}]}""",
    )
    assertThat(schedule.checkinSchedule).containsExactly(
      Schedule(
        day = "Mo",
        start = "09:00",
        end = "10:00",
      ),
    )
  }

  @Test
  fun `it should map the device wearer`() {
    val deviceWearer = response.deviceWearer.toDeviceWearer(versionId)

    assertThat(deviceWearer.firstName).isEqualTo("Bob")
    assertThat(deviceWearer.middleName).isEqualTo("Middleton")
    assertThat(deviceWearer.lastName).isEqualTo("Smith")
    assertThat(deviceWearer.alias).isEqualTo("Robert")
    assertThat(deviceWearer.dateOfBirth).isEqualTo(ZonedDateTime.of(2000, 7, 1, 0, 0, 0, 0, london))
    assertThat(deviceWearer.adultAtTimeOfInstallation).isTrue()
    assertThat(deviceWearer.sex).isEqualTo("MALE")
    assertThat(deviceWearer.gender).isEqualTo("MALE")
    assertThat(deviceWearer.language).isEqualTo("English")
    assertThat(deviceWearer.interpreterRequired).isFalse()
    assertThat(deviceWearer.pncId).isEqualTo("pnc123")
    assertThat(deviceWearer.nomisId).isEqualTo("nomis123")
    assertThat(deviceWearer.deliusId).isEqualTo("delius123")
    assertThat(deviceWearer.prisonNumber).isEqualTo("prison123")
    assertThat(deviceWearer.homeOfficeReferenceNumber).isEqualTo("hocrn123")
    assertThat(deviceWearer.complianceAndEnforcementPersonReference).isEqualTo("cepr123")
    assertThat(deviceWearer.disabilities).isEqualTo("${Disability.VISION.name},${Disability.HEARING.name}")
  }

  @Test
  fun `it should map primary, secondary and tertiary addresses`() {
    val primary = response.deviceWearer.toAddress(versionId)
    val secondary = response.deviceWearer.toSecondaryAddress(versionId)
    val tertiary = response.deviceWearer.toTertiaryAddress(versionId)

    assertThat(primary!!.addressType).isEqualTo(AddressType.PRIMARY)
    assertThat(primary.addressLine1).isEqualTo("1 Fake Street")
    assertThat(primary.postcode).isEqualTo("AB1 2CD")

    assertThat(secondary!!.addressType).isEqualTo(AddressType.SECONDARY)
    assertThat(secondary.addressLine1).isEqualTo("2 Fake Street")
    assertThat(secondary.postcode).isEqualTo("AB2 3CD")

    assertThat(tertiary).isNull()
  }

  @Test
  fun `it should map mappa, installation and risk, and responsible adult`() {
    val mappa = response.deviceWearer.toMappa(versionId)
    val responsibleAdult = response.deviceWearer.toResponsibleAdult(versionId)

    assertThat(mappa.level).isEqualTo(MappaLevel.MAPPA_TWO)
    assertThat(mappa.category).isEqualTo(MappaCategory.CATEGORY_ONE)
    assertThat(mappa.isMappa).isEqualTo(YesNoUnknown.YES)

    assertThat(responsibleAdult!!.fullName).isEqualTo("Jane Smith")
    assertThat(responsibleAdult.relationship).isEqualTo("Parent")
    assertThat(responsibleAdult.contactNumber).isEqualTo("07000000000")
  }

  @Test
  fun `it should map curfew conditions, release conditions and timetable`() {
    val order = response.monitoringOrder

    val curfew = order.toCurfewConditions(versionId)
    assertThat(curfew!!.startDate).isEqualTo(ZonedDateTime.of(2000, 7, 1, 0, 0, 0, 0, london))
    assertThat(curfew.endDate).isEqualTo(ZonedDateTime.of(2001, 7, 1, 0, 0, 0, 0, london))
    assertThat(curfew.curfewAdditionalDetails).isEqualTo("wears a tag")

    val release = order.toCurfewReleaseDateConditions(versionId)
    assertThat(release!!.releaseDate).isEqualTo(ZonedDateTime.of(2000, 7, 1, 0, 0, 0, 0, london))
    assertThat(release.startTime).isEqualTo("08:00")
    assertThat(release.endTime).isEqualTo("09:00")

    val timetable = order.toCurfewTimeTable(versionId)
    assertThat(timetable).hasSize(2)
    assertThat(timetable[0].dayOfWeek).isEqualTo(DayOfWeek.MONDAY)
    assertThat(timetable[0].curfewAddress).isEqualTo("PRIMARY_ADDRESS")
    assertThat(timetable[1].dayOfWeek).isEqualTo(DayOfWeek.WEDNESDAY)
  }

  @Test
  fun `it should map trail and alcohol monitoring conditions`() {
    val order = response.monitoringOrder

    val trail = order.toTrailMonitoringConditions(versionId)
    assertThat(trail!!.deviceType?.name).isEqualTo("FITTED")

    val alcohol = order.toAlcoholMonitoringConditions(versionId)
    assertThat(alcohol!!.monitoringType).isEqualTo(AlcoholMonitoringType.ALCOHOL_ABSTINENCE)
  }

  @Test
  fun `it should map exclusion and inclusion zones with a contiguous zoneId`() {
    val zones = response.monitoringOrder.toEnforcementZoneConditions(versionId)

    assertThat(zones).hasSize(2)
    assertThat(zones[0].description).isEqualTo("no go area")
    assertThat(zones[0].zoneId).isEqualTo(0)
    assertThat(zones[1].description).isEqualTo("must stay here")
    assertThat(zones[1].zoneId).isEqualTo(1)
  }

  @Test
  fun `it should map variation details, order id, order version type and court case reference`() {
    val order = response.monitoringOrder

    val variation = order.toVariationDetails(versionId)
    assertThat(variation!!.variationDetails).isEqualTo("changed curfew hours")

    assertThat(order.toOrderId()).isEqualTo(UUID.fromString("b6e8c6c2-4f1a-4b5b-9f3e-1a2b3c4d5e6f"))
    assertThat(order.toCourtCaseReferenceNumber()).isEqualTo("CCRN123")
  }

  @Test
  fun `it should map probation delivery unit, offences and offence type`() {
    val order = response.monitoringOrder

    val pdu = order.toProbationDeliveryUnit(versionId)
    assertThat(pdu).isNotNull()

    val offences = order.toOffences(versionId)
    assertThat(offences).hasSize(1)
    assertThat(offences[0].offenceType).isEqualTo("ROBBERY")

    assertThat(order.toOffenceType()).isEqualTo("Robbery")
  }

  @Test
  fun `it should map monitoring conditions`() {
    val conditions = response.monitoringOrder.toMonitoringConditions(versionId)

    assertThat(conditions.conditionType).isEqualTo(MonitoringConditionType.BAIL_ORDER)
    assertThat(conditions.orderType).isEqualTo(OrderType.PRE_TRIAL)
    assertThat(conditions.orderTypeDescription).isEqualTo(OrderTypeDescription.DAPO)
    assertThat(conditions.pilot).isEqualTo(Pilot.DOMESTIC_ABUSE_PROTECTION_ORDER)
    assertThat(conditions.issp).isEqualTo(YesNoUnknown.YES)
    assertThat(conditions.hdc).isEqualTo(YesNoUnknown.NO)
    assertThat(conditions.prarr).isEqualTo(YesNoUnknown.YES)
    assertThat(conditions.dapolMissedInError).isEqualTo(YesNoUnknown.YES)
    assertThat(conditions.offenceType).isEqualTo("Robbery")
  }

  @Test
  fun `it should map interested parties`() {
    val parties = response.monitoringOrder.toInterestedParties(versionId)

    assertThat(parties.responsibleOrganisation).isEqualTo(ResponsibleOrganisation.PROBATION.name)
    assertThat(parties.responsibleOfficerName).isEqualTo("Jane Smith")
    assertThat(parties.responsibleOfficerEmail).isEqualTo("jane@example.com")
    assertThat(parties.responsibleOfficerPhoneNumber).isEqualTo("+441234567890")
    assertThat(parties.responsibleOrganisationEmail).isEqualTo("ro@example.com")
    assertThat(parties.responsibleOrganisationRegion).isEqualTo("LONDON")
    assertThat(parties.notifyingOrganisation).isEqualTo(NotifyingOrganisationDDv5.PRISON.name)
    assertThat(parties.notifyingOrganisationName).isEqualTo("HMP Example")
    assertThat(parties.notifyingOrganisationEmail).isEqualTo("no@example.com")
  }

  @Test
  fun `it should map dapo clauses and the installation appointment`() {
    val order = response.monitoringOrder

    val dapo = order.toDapo(versionId)
    assertThat(dapo).hasSize(1)
    assertThat(dapo[0].clause).isEqualTo("Clause 1")
    assertThat(dapo[0].date).isEqualTo(ZonedDateTime.of(2000, 7, 1, 0, 0, 0, 0, london))

    val appointment = order.toInstallationAppointment(versionId)
    assertThat(appointment!!.placeName).isEqualTo("HMP Example")
    assertThat(appointment.appointmentDate).isEqualTo(ZonedDateTime.of(2000, 7, 1, 8, 0, 0, 0, london))
  }

  @Test
  fun `it should use restriction zone dates for the monitoring period when assembling a retrieved variation`() {
    val monitoringOrder = objectMapper.readValue<MonitoringOrder>(
      """
      {
        "curfew_start": "",
        "curfew_end": "",
        "enforceable_condition": [
          {"condition": "Curfew with EM", "start_date": "2026-11-16 00:00:00", "end_date": "2027-05-16 23:59:00"}
        ],
        "restriction_zones": [{"description": "restriction", "start": "2026-11-16", "end": "2027-05-16"}]
      }
      """.trimIndent(),
    )
    val orderId = UUID.randomUUID()

    val version = response.copy(monitoringOrder = monitoringOrder).toOrderVersion(
      orderId = orderId,
      username = "a-probation-user",
      status = OrderStatus.IN_PROGRESS,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV7,
    )

    assertThat(monitoringOrder.enforceableCondition).hasSize(1)
    assertThat(monitoringOrder.restrictionZones).hasSize(1)
    assertThat(version.orderId).isEqualTo(orderId)
    assertThat(version.type).isEqualTo(RequestType.VARIATION)
    assertThat(version.status).isEqualTo(OrderStatus.IN_PROGRESS)
    assertThat(version.curfewConditions).isNull()
    assertThat(version.curfewTimeTable).isEmpty()
    assertThat(version.enforcementZoneConditions).hasSize(1)
    assertThat(version.enforcementZoneConditions.single().description).isEqualTo("restriction")
    assertThat(version.monitoringConditions?.startDate)
      .isEqualTo(ZonedDateTime.of(2026, 11, 16, 0, 0, 0, 0, london))
    assertThat(version.monitoringConditions?.endDate)
      .isEqualTo(ZonedDateTime.of(2027, 5, 16, 0, 0, 0, 0, london))
  }

  @ParameterizedTest
  @CsvSource(
    "2026-01-15 12:00:00, 2026-01-15T12:00:00Z",
    "2026-07-15 12:00:00, 2026-07-15T11:00:00Z",
    "2026-07-15 00:00:00, 2026-07-14T23:00:00Z",
  )
  fun `it should interpret retrieved timestamps as British clock times when assembling a version`(
    timestamp: String,
    expectedInstant: String,
  ) {
    val monitoringOrder = objectMapper.readValue<MonitoringOrder>(
      """
      {
        "date_and_time_installation_will_take_place": "$timestamp",
        "order_variation_date": "$timestamp",
        "enforceable_condition": [
          {"condition": "Location Monitoring (Fitted Device)", "start_date": "$timestamp", "end_date": "$timestamp"},
          {"condition": "AML", "start_date": "$timestamp", "end_date": "$timestamp"}
        ]
      }
      """.trimIndent(),
    )

    val version = response.copy(monitoringOrder = monitoringOrder).toOrderVersion(
      orderId = UUID.randomUUID(),
      username = "a-probation-user",
      status = OrderStatus.IN_PROGRESS,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV7,
    )

    val dates = listOf(
      version.installationAppointment?.appointmentDate,
      version.variationDetails?.variationDate,
      version.monitoringConditionsTrail?.startDate,
      version.monitoringConditionsTrail?.endDate,
      version.monitoringConditionsAlcohol?.startDate,
      version.monitoringConditionsAlcohol?.endDate,
      version.monitoringConditions?.startDate,
      version.monitoringConditions?.endDate,
    )
    assertThat(dates).doesNotContainNull()
    assertThat(dates.map { it?.toInstant() }).containsOnly(Instant.parse(expectedInstant))
    assertThat(dates.map { it?.offset }).containsOnly(ZoneOffset.UTC)
    assertThat(version.installationAppointment?.versionId).isEqualTo(version.id)
    assertThat(version.variationDetails?.versionId).isEqualTo(version.id)
    assertThat(version.monitoringConditionsTrail?.versionId).isEqualTo(version.id)
    assertThat(version.monitoringConditionsAlcohol?.versionId).isEqualTo(version.id)
  }

  @Test
  fun `it should map the full response onto an order version with every child entity wired`() {
    val orderId = UUID.randomUUID()

    val orderVersion = response.toOrderVersion(
      orderId = orderId,
      username = "a-probation-user",
      status = OrderStatus.IN_PROGRESS,
      type = RequestType.VARIATION,
      dataDictionaryVersion = DataDictionaryVersion.DDV7,
    )

    assertThat(orderVersion.orderId).isEqualTo(orderId)
    assertThat(orderVersion.username).isEqualTo("a-probation-user")
    assertThat(orderVersion.status).isEqualTo(OrderStatus.IN_PROGRESS)
    assertThat(orderVersion.type).isEqualTo(RequestType.VARIATION)
    assertThat(orderVersion.dataDictionaryVersion).isEqualTo(DataDictionaryVersion.DDV7)

    assertThat(orderVersion.deviceWearer!!.versionId).isEqualTo(orderVersion.id)
    assertThat(orderVersion.deviceWearer!!.firstName).isEqualTo("Bob")
    assertThat(orderVersion.deviceWearer!!.courtCaseReferenceNumber).isEqualTo("CCRN123")

    assertThat(orderVersion.deviceWearerResponsibleAdult!!.fullName).isEqualTo("Jane Smith")

    assertThat(orderVersion.addresses).hasSize(2)
    assertThat(orderVersion.addresses.map { it.addressType }).containsExactlyInAnyOrder(
      AddressType.PRIMARY,
      AddressType.SECONDARY,
    )

    assertThat(orderVersion.mappa!!.level).isEqualTo(MappaLevel.MAPPA_TWO)

    assertThat(orderVersion.detailsOfInstallation!!.riskDetails).isEqualTo("known to be aggressive")
    assertThat(orderVersion.detailsOfInstallation!!.riskCategory).containsExactlyInAnyOrder(
      RiskCategory.SEXUAL_OFFENCES.name,
      RiskCategory.RACIAL_ABUSE_OR_THREATS.name,
    )
    assertThat(orderVersion.interestedParties!!.responsibleOrganisation)
      .isEqualTo(ResponsibleOrganisation.PROBATION.name)
    assertThat(orderVersion.probationDeliveryUnit).isNotNull()
    assertThat(orderVersion.monitoringConditions!!.conditionType).isEqualTo(MonitoringConditionType.BAIL_ORDER)
    assertThat(orderVersion.monitoringConditions!!.startDate).isEqualTo(
      ZonedDateTime.of(
        2000,
        7,
        1,
        0,
        0,
        0,
        0,
        london,
      ),
    )
    assertThat(orderVersion.monitoringConditions!!.endDate).isEqualTo(ZonedDateTime.of(2001, 7, 1, 8, 0, 0, 0, london))
    assertThat(orderVersion.monitoringConditionsTrail!!.deviceType?.name).isEqualTo("FITTED")
    assertThat(orderVersion.monitoringConditionsAlcohol!!.monitoringType)
      .isEqualTo(AlcoholMonitoringType.ALCOHOL_ABSTINENCE)
    assertThat(orderVersion.offences).hasSize(1)
    assertThat(orderVersion.dapoClauses).hasSize(1)
    assertThat(orderVersion.enforcementZoneConditions).hasSize(2)
    assertThat(orderVersion.curfewConditions!!.curfewAdditionalDetails).isEqualTo("wears a tag")
    assertThat(orderVersion.curfewReleaseDateConditions!!.startTime).isEqualTo("08:00")
    assertThat(orderVersion.curfewTimeTable).hasSize(2)
    assertThat(orderVersion.variationDetails!!.variationDetails).isEqualTo("changed curfew hours")
    assertThat(orderVersion.installationAppointment!!.placeName).isEqualTo("HMP Example")
    assertThat(orderVersion.contactDetails!!.contactNumber).isEqualTo("01234567890")
  }
}
