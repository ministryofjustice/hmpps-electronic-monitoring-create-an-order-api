package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms

import org.slf4j.LoggerFactory
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Address
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AlcoholMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewReleaseDateConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewTimeTable
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Dapo
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InstallationAppointment
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InterestedParties
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.MonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.ProbationDeliveryUnit
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.TrailMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.VariationDetails
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AddressType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AlcoholMonitoringType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CivilCountyCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CrownCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DeviceType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.EnforcementZoneType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FamilyCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MagistrateCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MilitaryCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MonitoringConditionType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Offence
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderTypeDescription
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Pilot
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.PoliceAreas
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Prison
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ProbationDeliveryUnits
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ProbationServiceRegion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ResponsibleOrganisation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.SentenceType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YouthCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YouthCustodyServiceRegionDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YouthJusticeServiceRegions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ddv6.PoliceAreasDDv6
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ddv6.ProbationDeliveryUnitsDDv6
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.ddv6.YouthCustodyServiceRegionDDv6
import java.time.LocalDate
import java.util.UUID
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Offence as OffenceEntity

private val log = LoggerFactory.getLogger(MonitoringOrder::class.java)

internal fun MonitoringOrder.getCurfewEnforceableCondition(): EnforceableCondition? {
  if (curfewStart.isNullOrBlank()) return null
  return enforceableCondition.orEmpty().singleOrNull { it.isCurfew() }
}

internal fun MonitoringOrder.withImportedCurfewDates(): MonitoringOrder {
  val curfew = getCurfewEnforceableCondition() ?: return this
  fun importedDate(date: String?, fallback: String?): String? = date?.takeIf { it.isNotBlank() }
    ?.let { FmsDates.getBritishDateAndTime(FmsDates.parseDateOrDateTime(it)) } ?: fallback

  return copy(
    curfewStart = importedDate(curfew.startDate, curfewStart),
    curfewEnd = importedDate(curfew.endDate, curfewEnd),
  )
}

fun MonitoringOrder.toCurfewConditions(versionId: UUID): CurfewConditions? {
  if (curfewStart.isNullOrBlank()) return null

  // Schedule boundaries can include the final overnight curfew beyond the enforceable period.
  val curfew = getCurfewEnforceableCondition()
  val startDate = curfew?.startDate?.takeIf { it.isNotBlank() } ?: curfewStart
  val endDate = curfew?.endDate?.takeIf { it.isNotBlank() } ?: curfewEnd

  return CurfewConditions(
    versionId = versionId,
    startDate = FmsDates.parseDateOrDateTime(startDate ?: ""),
    endDate = FmsDates.parseDateOrDateTimeOrNull(endDate ?: ""),
    curfewAdditionalDetails = curfewDescription,
  )
}

fun MonitoringOrder.toCurfewReleaseDateConditions(versionId: UUID): CurfewReleaseDateConditions? {
  if (conditionalReleaseDate.isNullOrBlank()) return null

  return CurfewReleaseDateConditions(
    versionId = versionId,
    releaseDate = FmsDates.parseDate(conditionalReleaseDate ?: ""),
    startTime = conditionalReleaseStartTime,
    endTime = conditionalReleaseEndTime,
  )
}

fun MonitoringOrder.toCurfewTimeTable(
  versionId: UUID,
  today: LocalDate = LocalDate.now(FmsDates.londonTimeZone),
): List<CurfewTimeTable> = curfewDuration.orEmpty().flatMap {
  it.toCurfewTimeTable(versionId, today)
}

fun MonitoringOrder.toTrailMonitoringConditions(versionId: UUID): TrailMonitoringConditions? {
  val trail = getTrailFromEnforceableCondition() ?: return null

  val deviceType = if (trail.condition?.contains("Non-Fitted") == true) DeviceType.NON_FITTED else DeviceType.FITTED

  return TrailMonitoringConditions(
    versionId = versionId,
    deviceType = deviceType,
    startDate = FmsDates.parseDateTime(trail.startDate ?: ""),
    endDate = FmsDates.parseDateTimeOrNull(trail.endDate ?: ""),
  )
}

fun MonitoringOrder.toAlcoholMonitoringConditions(versionId: UUID): AlcoholMonitoringConditions? {
  val alcohol = getAlcoholEnforceableCondition() ?: return null

  val alcoholType: AlcoholMonitoringType =
    if (abstinence == "Yes") AlcoholMonitoringType.ALCOHOL_ABSTINENCE else AlcoholMonitoringType.ALCOHOL_LEVEL

  return AlcoholMonitoringConditions(
    versionId = versionId,
    monitoringType = alcoholType,
    startDate = FmsDates.parseDateTime(alcohol.startDate ?: ""),
    endDate = FmsDates.parseDateTimeOrNull(alcohol.endDate ?: ""),
  )
}

fun MonitoringOrder.toEnforcementZoneConditions(versionId: UUID): List<EnforcementZoneConditions> {
  val zones =
    exclusionZones.map { it to EnforcementZoneType.EXCLUSION } +
      inclusionZones.map { it to EnforcementZoneType.INCLUSION } +
      restrictionZones.map { it to EnforcementZoneType.RESTRICTION }

  return zones.mapIndexed { zoneId, (zone, type) -> zone.toZoneConditions(versionId, type, zoneId) }
}

fun MonitoringOrder.toVariationDetails(versionId: UUID): VariationDetails? {
  if (orderVariationDate.isNullOrBlank()) return null

  return VariationDetails(
    versionId = versionId,
    variationDate = FmsDates.parseDateTime(orderVariationDate ?: ""),
    variationDetails = orderVariationDetails ?: "",
  )
}

fun MonitoringOrder.toOrderId(): UUID = UUID.fromString(orderId)

fun MonitoringOrder.toOrderVersionType(): RequestType? {
  val matched = RequestType.from(orderRequestType)
  if (matched == null) {
    log.error("Unmatched order request type: {}", orderRequestType)
  }
  return matched
}

fun MonitoringOrder.toCourtCaseReferenceNumber(): String? = magistrateCourtCaseReferenceNumber?.ifBlank { null }

fun MonitoringOrder.toProbationDeliveryUnit(versionId: UUID): ProbationDeliveryUnit? {
  if (pduResponsible.isNullOrBlank()) return null

  val matched = ProbationDeliveryUnitsDDv6.fromValue(pduResponsible)?.name
    ?: ProbationDeliveryUnits.fromValue(pduResponsible)?.name
  if (matched == null) {
    log.error("Unmatched probation delivery unit: {}", pduResponsible)
  }

  return ProbationDeliveryUnit(versionId = versionId, unit = matched)
}

fun MonitoringOrder.toOffences(versionId: UUID): List<OffenceEntity> {
  val offenceData = offences?.takeIf { it.isNotEmpty() }
    ?: listOfNotNull(offence?.takeIf { it.isNotBlank() }?.let { OffenceData(it, offenceDate) })

  return offenceData.mapNotNull { entry ->
    val matched = Offence.fromValue(entry.offence)
    if (matched == null) {
      log.error("Unmatched offence value: {}", entry.offence)
      return@mapNotNull null
    }
    OffenceEntity(
      versionId = versionId,
      offenceType = matched.name,
      offenceDate = FmsDates.parseDateOrNull(entry.offenceDate ?: ""),
    )
  }
}

fun MonitoringOrder.toOffenceType(): String? = acEligibleOffences?.firstOrNull()?.offence

fun MonitoringOrder.toMonitoringConditions(versionId: UUID): MonitoringConditions = MonitoringConditions(
  versionId = versionId,
  conditionType = matchOrLog("condition type", conditionType) { MonitoringConditionType.from(it) },
  orderType = matchOrLog("order type", orderType) { OrderType.from(it) },
  orderTypeDescription = matchOrLog("order type description", orderTypeDescription) { OrderTypeDescription.from(it) },
  pilot = matchOrLog("pilot", pilot) { Pilot.from(it) },
  issp = yesNo(issp),
  hdc = yesNo(hdc),
  prarr = trueFalseToYesNo(releasedUnderPrarr),
  dapolMissedInError = if (dapolMissedInError == "true") YesNoUnknown.YES else null,
  offenceType = toOffenceType(),
  sentenceType = toSentenceType(),
)

private fun MonitoringOrder.toSentenceType(): SentenceType? = matchOrLog("sentence type", sentenceType) { value ->
  // DDv6 sends IPP with a different label to SentenceType.IPP.value.
  if (value == "IPP (Imprisonment for Public Protection)") {
    SentenceType.IPP
  } else {
    SentenceType.entries.firstOrNull { it.value == value }
  }
}

fun MonitoringOrder.toInterestedParties(versionId: UUID): InterestedParties {
  val matchedNotifyingOrg = NotifyingOrganisationDDv5.fromValue(notifyingOrganization)
    ?: NotifyingOrganisation.fromValue(notifyingOrganization)
  if (!notifyingOrganization.isNullOrBlank() && matchedNotifyingOrg == null) {
    log.error("Unmatched notifying organisation: {}", notifyingOrganization)
  }

  val region = if (matchedNotifyingOrg == NotifyingOrganisationDDv5.HOME_OFFICE) "UKBA" else matchRegion(roRegion)

  return InterestedParties(
    versionId = versionId,
    responsibleOrganisation = matchOrLog("responsible organisation", responsibleOrganization) {
      ResponsibleOrganisation.fromValue(it)
    }?.name,
    responsibleOfficerName = responsibleOfficerName?.ifBlank { null },
    responsibleOfficerEmail = responsibleOfficerEmail?.ifBlank { null },
    responsibleOfficerPhoneNumber =
    responsibleOfficerPhone?.takeUnless { it.isBlank() || it.equals("null", ignoreCase = true) },
    responsibleOrganisationEmail = roEmail?.ifBlank { null },
    responsibleOrganisationRegion = region,
    notifyingOrganisation = matchedNotifyingOrg?.name,
    notifyingOrganisationName = noName?.ifBlank { null }?.let { toNotifyingOrganisationName(it) },
    notifyingOrganisationEmail = noEmail?.ifBlank { null } ?: notifyingOfficerEmail?.ifBlank { null },
  )
}

// Reverses the forward mapper's getNotifyingOrganisationName, which sends the label rather than our name.
private fun toNotifyingOrganisationName(value: String): String =
  CivilCountyCourtDDv5.entries.firstOrNull { it.value == value }?.name
    ?: CrownCourtDDv5.entries.firstOrNull { it.value == value }?.name
    ?: FamilyCourtDDv5.entries.firstOrNull { it.value == value }?.name
    ?: MagistrateCourtDDv5.entries.firstOrNull { it.value == value }?.name
    ?: MilitaryCourtDDv5.entries.firstOrNull { it.value == value }?.name
    ?: Prison.entries.firstOrNull { it.value == value }?.name
    ?: YouthCourtDDv5.entries.firstOrNull { it.value == value }?.name
    ?: YouthCustodyServiceRegionDDv5.entries.firstOrNull { it.value == value }?.name
    ?: YouthCustodyServiceRegionDDv6.entries.firstOrNull { it.value == value }?.name
    ?: value

fun MonitoringOrder.toDapo(versionId: UUID): List<Dapo> = dapoOrderClauseNumbers.orEmpty().map {
  Dapo(
    versionId = versionId,
    clause = it.dapoOrderClauseNumber?.ifBlank { null },
    date = FmsDates.parseDateOrNull(it.date ?: ""),
  )
}

fun MonitoringOrder.toInstallationAppointment(versionId: UUID): InstallationAppointment? {
  if (dateAndTimeInstallationWillTakePlace.isNullOrBlank() && tagAtSourceDetails.isNullOrBlank()) return null

  return InstallationAppointment(
    versionId = versionId,
    placeName = tagAtSourceDetails?.ifBlank { null },
    appointmentDate = FmsDates.parseDateTimeOrNull(dateAndTimeInstallationWillTakePlace ?: ""),
  )
}

fun MonitoringOrder.toInstallationAddress(versionId: UUID): Address? {
  if (installationAddress1.isNullOrBlank()) return null

  return Address(
    versionId = versionId,
    addressType = AddressType.INSTALLATION,
    addressLine1 = installationAddress1 ?: "",
    addressLine2 = installationAddress2 ?: "",
    addressLine3 = installationAddress3 ?: "",
    addressLine4 = installationAddress4 ?: "",
    postcode = installationAddressPostcode ?: "",
  )
}

private fun <T> matchOrLog(fieldDescription: String, value: String?, matcher: (String) -> T?): T? {
  if (value.isNullOrBlank()) return null

  val matched = matcher(value)
  if (matched == null) {
    log.error("Unmatched {} value: {}", fieldDescription, value)
  }
  return matched
}

private fun yesNo(value: String?): YesNoUnknown? = when (value) {
  "Yes" -> YesNoUnknown.YES
  "No" -> YesNoUnknown.NO
  else -> null
}

private fun trueFalseToYesNo(value: String?): YesNoUnknown? = when (value) {
  "true" -> YesNoUnknown.YES
  "false" -> YesNoUnknown.NO
  else -> null
}

private fun matchRegion(value: String?): String? {
  if (value.isNullOrBlank()) return null

  val matched = ProbationServiceRegion.fromValue(value)?.name
    ?: YouthJusticeServiceRegions.fromValue(value)?.name
    ?: PoliceAreasDDv6.fromValue(value)?.name
    ?: PoliceAreas.fromValue(value)?.name
  if (matched == null) {
    log.error("Unmatched responsible organisation region: {}", value)
  }
  return matched
}

private fun MonitoringOrder.getTrailFromEnforceableCondition(): EnforceableCondition? =
  enforceableCondition.orEmpty().find { it.isTrail() }

private fun MonitoringOrder.getAlcoholEnforceableCondition(): EnforceableCondition? =
  enforceableCondition.orEmpty().find { it.isAlcohol() }
