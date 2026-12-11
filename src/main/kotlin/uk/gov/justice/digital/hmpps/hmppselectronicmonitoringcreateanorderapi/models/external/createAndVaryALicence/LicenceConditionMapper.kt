package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AlcoholMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.TrailMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AlcoholMonitoringType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.EnforcementZoneType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FileSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.interfaces.MonitoringCondition
import java.time.ZoneId
import java.util.*

/**
 * The below contains the mapping of the UUID from CVL to the type of monitoring condition.
 * This code is used as it gives a guaranteed mapping to a given monitoring condition (Rather than having to infer this value from the text.)
 *
 * These codes are extracted from: https://github.com/ministryofjustice/create-and-vary-a-licence-api/blob/f7f32a2888b03e52a88554ec6981521393e56487/src/test/resources/test_data/publicApi/licencePolicy/policyV4_1.json
 */
enum class CvlConditionCode(val code: String) {
  CURFEW("0a370862-5426-49c1-b6d4-3d074d78a81a"),
  TRAIL("524f2fd6-ad53-47dd-8edc-2161d3dd2ed4"),
  ALCOHOL_LEVEL("2F8A5418-C6E4-4F32-9E58-64B23550E504"),
  ALCOHOL_ABSTINENCE("d36a3b77-30ba-40ce-8953-83e761d3b487"),
  RESTRICTION("005d70e4-a247-4f82-b8b3-6d294a0f5051"),
  EXCLUSION_ATTACHMENT("0f9a20f4-35c7-4c77-8af8-f200f153fa11"),
  EXCLUSION_TEXT("42f71b40-84cd-446d-8647-f00bbb6c079c"),
  ;

  companion object {
    fun from(code: String?) = entries.firstOrNull { it.code.equals(code, true) }
  }
}

@Component
class LicenceConditionMapper {
  private companion object {
    const val ELECTRONIC_MONITORING_RESTRICTIONS_CODE = "fd129172-bdd3-4d97-a4a0-efd7b47a49d4"
    const val RESTRICTION_ZONE_TYPE = "RESTRICTION_ZONE"
    const val EXCLUSION_ZONE_TYPE = "EXCLUSION_ZONE"
  }

  fun map(licence: Licence, versionId: UUID, licenceId: String): List<MonitoringCondition> {
    val additionalConditions = licence.conditions.ap?.additional.orEmpty()
    val result = mutableListOf<MonitoringCondition>()
    val electronicMonitoringParentCondition = additionalConditions
      .firstOrNull { it.code.equals(ELECTRONIC_MONITORING_RESTRICTIONS_CODE, true) }
    val electronicMonitoringRestrictions = electronicMonitoringParentCondition?.restrictions
    val electronicMonitoringDefaultEndDate = electronicMonitoringParentCondition?.endDate?.toInstant()?.atZone(
      ZoneId.systemDefault(),
    )

    for (item in additionalConditions) {
      val startDate = licence.licenceStartDate.toInstant().atZone(ZoneId.systemDefault())
      val endDate = item.endDate?.toInstant()?.atZone(ZoneId.systemDefault())
      when (CvlConditionCode.from(item.code)) {
        CvlConditionCode.CURFEW -> result.add(
          CurfewConditions(
            versionId = versionId,
            startDate = startDate,
            endDate = electronicMonitoringDefaultEndDate,
            curfewDescription = item.text,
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
          if (electronicMonitoringRestrictions?.contains(RESTRICTION_ZONE_TYPE) ?: false) {
            result.add(
              EnforcementZoneConditions(
                versionId = versionId,
                startDate = startDate,
                endDate = electronicMonitoringDefaultEndDate,
                zoneType = EnforcementZoneType.RESTRICTION,
                description = item.text,
                duration = "At all times (24/7).",
                name = item.text,
                // Set the ZoneId to be the condition id in cvl
                // TODO: This might be a bad idea, I need to confirm this
                zoneId = item.id.toInt(),
                fileSource = if (item.hasImageUpload) FileSource.CVL else null,
                licenceId = licenceId,
                fileName = if (item.hasImageUpload) "filename-${item.id}" else null,
              ),
            )
          }
        }
        CvlConditionCode.EXCLUSION_ATTACHMENT, CvlConditionCode.EXCLUSION_TEXT -> {
          if (electronicMonitoringRestrictions?.contains(EXCLUSION_ZONE_TYPE) ?: false) {
            result.add(
              EnforcementZoneConditions(
                versionId = versionId,
                startDate = startDate,
                endDate = electronicMonitoringDefaultEndDate,
                zoneType = EnforcementZoneType.EXCLUSION,
                description = item.text,
                duration = "At all times (24/7).",
                name = item.text,
                // Set the ZoneId to be the condition id in cvl
                // TODO: This might be a bad idea, I need to confirm this
                zoneId = item.id.toInt(),
                fileSource = if (item.hasImageUpload) FileSource.CVL else null,
                licenceId = licenceId,
                fileName = if (item.hasImageUpload) "filename-${item.id}" else null,
              ),
            )
          }
        }
        null -> continue // For now just doing nothing if it cant be mapped
      }
    }
    return result
  }
}
