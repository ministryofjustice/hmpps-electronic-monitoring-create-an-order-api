package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AlcoholMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewTimeTable
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.MandatoryAttendanceConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.TrailMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AlcoholMonitoringType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.EnforcementZoneType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FileSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.interfaces.MonitoringCondition
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.*

/**
 * The below contains the mapping of the UUID from CVL to the type of monitoring condition.
 * This code is used as it gives a guaranteed mapping to a given monitoring condition (Rather than having to infer this value from the text.)
 *
 * These codes are extracted from: https://github.com/ministryofjustice/create-and-vary-a-licence-api/blob/f7f32a2888b03e52a88554ec6981521393e56487/src/test/resources/test_data/publicApi/licencePolicy/policyV4_1.json
 */
enum class CvlConditionCode(val code: String, val restrictionCode: String) {
  CURFEW("0a370862-5426-49c1-b6d4-3d074d78a81a", "CURFEW"),
  TRAIL("524f2fd6-ad53-47dd-8edc-2161d3dd2ed4", "LOCATION_MONITORING"),
  ALCOHOL_LEVEL("2F8A5418-C6E4-4F32-9E58-64B23550E504", "ALCOHOL_MONITORING"),
  ALCOHOL_ABSTINENCE("d36a3b77-30ba-40ce-8953-83e761d3b487", "ALCOHOL_ABSTINENCE"),
  RESTRICTION("005d70e4-a247-4f82-b8b3-6d294a0f5051", "RESTRICTION_ZONE"),
  EXCLUSION_ATTACHMENT("0f9a20f4-35c7-4c77-8af8-f200f153fa11", "EXCLUSION_ZONE"),
  EXCLUSION_TEXT("42f71b40-84cd-446d-8647-f00bbb6c079c", "EXCLUSION_ZONE"),
  MANDATORY_ATTENDANCE("", "ATTENDANCE_AT_APPOINTMENTS"),
  ;

  companion object {
    fun from(code: String?) = entries.firstOrNull { it.code.equals(code, true) }
  }
}

@Component
class LicenceConditionMapper {
  private companion object {
    const val ELECTRONIC_MONITORING_RESTRICTIONS_CODE = "fd129172-bdd3-4d97-a4a0-efd7b47a49d4"
    private val log = LoggerFactory.getLogger(this::class.java)
  }

  fun map(licence: Licence, versionId: UUID, licenceId: String): List<MonitoringCondition> {
    val additionalConditions = licence.conditions.ap?.additional.orEmpty()
    val result = mutableListOf<MonitoringCondition>()
    val electronicMonitoringParentCondition = additionalConditions
      .firstOrNull { it.code.equals(ELECTRONIC_MONITORING_RESTRICTIONS_CODE, true) }
    val electronicMonitoringRestrictions = electronicMonitoringParentCondition?.restrictions ?: emptyList()
    val electronicMonitoringDefaultEndDate = electronicMonitoringParentCondition?.endDate?.toInstant()?.atZone(
      ZoneId.systemDefault(),
    )

    for (condition in additionalConditions) {
      val startDate = licence.licenceStartDate.toInstant().atZone(ZoneId.systemDefault())
      val endDate = condition.endDate?.toInstant()?.atZone(ZoneId.systemDefault())
      when (CvlConditionCode.from(condition.code)) {
        CvlConditionCode.CURFEW -> result.add(
          CurfewConditions(
            versionId = versionId,
            startDate = startDate,
            endDate = electronicMonitoringDefaultEndDate,
            curfewDescription = condition.text,
            curfewTimetable = generateCurfewTimetable(versionId, condition.curfewTimes),
          ),
        )
        CvlConditionCode.TRAIL -> result.add(
          TrailMonitoringConditions(
            versionId = versionId,
            startDate = startDate,
            endDate = endDate,
          ),
        )
        CvlConditionCode.ALCOHOL_LEVEL -> result.add(
          AlcoholMonitoringConditions(
            versionId = versionId,
            startDate = startDate,
            endDate = endDate,
            monitoringType = AlcoholMonitoringType.ALCOHOL_LEVEL,
          ),
        )
        CvlConditionCode.ALCOHOL_ABSTINENCE -> result.add(
          AlcoholMonitoringConditions(
            versionId = versionId,
            startDate = startDate,
            endDate = endDate,
            monitoringType = AlcoholMonitoringType.ALCOHOL_ABSTINENCE,
          ),
        )
        CvlConditionCode.RESTRICTION -> {
          if (electronicMonitoringRestrictions.contains(CvlConditionCode.RESTRICTION.restrictionCode)) {
            result.add(
              EnforcementZoneConditions(
                versionId = versionId,
                startDate = startDate,
                endDate = electronicMonitoringDefaultEndDate,
                zoneType = EnforcementZoneType.RESTRICTION,
                description = condition.text,
                duration = "At all times (24/7).",
                name = condition.text,
                // Set the ZoneId to be the condition id in cvl
                zoneId = condition.id.toInt(),
                fileSource = if (condition.hasImageUpload) FileSource.CVL else null,
                licenceId = licenceId,
                fileName = if (condition.hasImageUpload) "filename-${condition.id}" else null,
              ),
            )
          }
        }
        CvlConditionCode.EXCLUSION_ATTACHMENT, CvlConditionCode.EXCLUSION_TEXT -> {
          if (electronicMonitoringRestrictions.contains(CvlConditionCode.EXCLUSION_TEXT.restrictionCode)) {
            result.add(
              EnforcementZoneConditions(
                versionId = versionId,
                startDate = startDate,
                endDate = electronicMonitoringDefaultEndDate,
                zoneType = EnforcementZoneType.EXCLUSION,
                description = condition.text,
                duration = "At all times (24/7).",
                name = condition.text,
                // Set the ZoneId to be the condition id in cvl
                zoneId = condition.id.toInt(),
                fileSource = if (condition.hasImageUpload) FileSource.CVL else null,
                licenceId = licenceId,
                fileName = if (condition.hasImageUpload) "filename-${condition.id}" else null,
              ),
            )
          }
        }
        // Mandatory attendance is not added currently, if it is specified in 14a then it will be added as an empty restriction
        CvlConditionCode.MANDATORY_ATTENDANCE -> continue
        null -> continue // For now just doing nothing if it cant be mapped
      }
    }
    addEmptyConditionsForMissingRestrictions(
      electronicMonitoringRestrictions,
      result,
      versionId,
      licence.licenceStartDate.toInstant().atZone(ZoneId.systemDefault()),
    )
    return result
  }

  private fun generateCurfewTimetable(versionId: UUID, curfewTimes: List<CurfewTimes>): MutableList<CurfewTimeTable> {
    val result = mutableListOf<CurfewTimeTable>()
    for (day in DayOfWeek.entries) {
      for ((startTime, endTime) in curfewTimes) {
        val formattedStartTime = formatTime(startTime)
        val formattedEndTime = formatTime(endTime)
        // If the formatted start and end time are null, this means they were missing or invalid and so should not be added.
        if (formattedStartTime != null && formattedEndTime != null) {
          result.add(
            CurfewTimeTable(
              versionId = versionId,
              dayOfWeek = day,
              startTime = formattedStartTime,
              endTime = formattedEndTime,
              curfewAddress = "PRIMARY_ADDRESS",
            ),
          )
        }
      }
    }
    return result
  }

  private fun formatTime(timeStr: String?): String? {
    val time =
      try {
        LocalTime.parse(timeStr ?: "")
      } catch (e: DateTimeParseException) {
        log.debug("Unable to convert time format: {}", e.message)
        return null
      }
    return time.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
  }
  private fun addEmptyConditionsForMissingRestrictions(
    restrictions: List<String>,
    result: MutableList<MonitoringCondition>,
    versionId: UUID,
    licenceStartDate: ZonedDateTime,
  ) {
    fun listed(code: CvlConditionCode) = restrictions.any { it.equals(code.restrictionCode, true) }

    if (listed(CvlConditionCode.CURFEW) && result.none { it is CurfewConditions }) {
      result.add(CurfewConditions(versionId = versionId, startDate = licenceStartDate))
    }
    if (listed(CvlConditionCode.TRAIL) && result.none { it is TrailMonitoringConditions }) {
      result.add(TrailMonitoringConditions(versionId = versionId))
    }

    listOf(
      CvlConditionCode.ALCOHOL_LEVEL to AlcoholMonitoringType.ALCOHOL_LEVEL,
      CvlConditionCode.ALCOHOL_ABSTINENCE to AlcoholMonitoringType.ALCOHOL_ABSTINENCE,
    ).forEach { (code, type) ->
      if (listed(code) && result.none { it is AlcoholMonitoringConditions && it.monitoringType == type }) {
        result.add(AlcoholMonitoringConditions(versionId = versionId, monitoringType = type))
      }
    }

    listOf(
      CvlConditionCode.RESTRICTION to EnforcementZoneType.RESTRICTION,
      CvlConditionCode.EXCLUSION_TEXT to EnforcementZoneType.EXCLUSION,
    ).forEach { (code, type) ->
      if (listed(code) && result.none { it is EnforcementZoneConditions && it.zoneType == type }) {
        result.add(
          EnforcementZoneConditions(
            versionId = versionId,
            startDate = licenceStartDate,
            description = "Unknown",
            duration = "At all times (24/7).",
            zoneType = type,
          ),
        )
      }
    }

    if (listed(CvlConditionCode.MANDATORY_ATTENDANCE) && result.none { it is MandatoryAttendanceConditions }) {
      result.add(
        MandatoryAttendanceConditions(
          versionId = versionId,
          startDate = licenceStartDate,
          purpose = "",
          appointmentDay = "",
          startTime = "",
          endTime = "",
          addressLine1 = "",
          addressLine2 = "",
        ),
      )
    }
  }
}
