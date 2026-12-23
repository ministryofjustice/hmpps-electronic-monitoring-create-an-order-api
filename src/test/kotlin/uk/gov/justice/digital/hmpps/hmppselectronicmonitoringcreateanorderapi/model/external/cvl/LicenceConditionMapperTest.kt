package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.model.external.cvl

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.AlcoholMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.MandatoryAttendanceConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.TrailMonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AlcoholMonitoringType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.EnforcementZoneType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.Licence
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.LicenceConditionMapper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.*

class LicenceConditionMapperTest {
  private val licenceConditions =
    this::class.java.getResource("/fixtures/cvl/licenceConditionsWithEM.json")!!.readText()

  private val licenceConditionsMultipleCurfewTimes =
    this::class.java.getResource("/fixtures/cvl/licenceConditionsWithMultipleCurfewTimes.json")!!.readText()

  private val licenceConditionsWithoutEM =
    this::class.java.getResource("/fixtures/cvl/licenceConditionsWithoutEM.json")!!.readText()

  private val licenceConditionsMissing =
    this::class.java.getResource("/fixtures/cvl/licenceConditionsMissing.json")!!.readText()

  private val licenceConditionsInvalidCurfewTimetableTime =
    this::class.java.getResource("/fixtures/cvl/licenceConditionsInvalidCurfewTimetableTime.json")!!.readText()

  private val versionId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000")

  @Test
  fun `maps to curfew monitoring conditions`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditions)
    val result = LicenceConditionMapper().map(licence, versionId, "1")
    val monitoringConditions = result.filterIsInstance<CurfewConditions>()

    assertThat(monitoringConditions).hasSize(1)
    val monitoringCondition = monitoringConditions.single()

    assertThat(monitoringCondition.versionId.toString()).isEqualTo(versionId.toString())
    assertThat(
      monitoringCondition.startDate,
    ).isEqualTo(LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.endDate,
    ).isEqualTo(LocalDate.parse("2026-12-12").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.curfewDescription,
    ).isEqualTo(
      "You must stay at the address approved by your supervising officer between 05:00 pm and 07:00 am each day, unless your supervising officer gives permission for you to be elsewhere during those hours. This is called a curfew.",
    )

    assertThat(monitoringCondition.curfewTimetable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(monitoringCondition.curfewTimetable).allSatisfy {
      assertThat(it.startTime).isEqualTo("17:00:00")
      assertThat(it.endTime).isEqualTo("07:00:00")
    }
  }

  @Test
  fun `maps to curfew monitoring conditions when timetable contains multiple CurfewTimes`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditionsMultipleCurfewTimes)
    val result = LicenceConditionMapper().map(licence, versionId, "1")
    val monitoringConditions = result.filterIsInstance<CurfewConditions>()

    assertThat(monitoringConditions).hasSize(1)
    val monitoringCondition = monitoringConditions.single()

    assertThat(monitoringCondition.versionId.toString()).isEqualTo(versionId.toString())
    assertThat(
      monitoringCondition.startDate,
    ).isEqualTo(LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.endDate,
    ).isEqualTo(LocalDate.parse("2026-12-12").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.curfewDescription,
    ).isEqualTo(
      "You must stay at the address approved by your supervising officer between 05:00 pm and 07:00 am each day, unless your supervising officer gives permission for you to be elsewhere during those hours. This is called a curfew.",
    )

    val timetable = monitoringCondition.curfewTimetable

    assertThat(timetable).hasSize(14)

    val byDay = timetable!!.groupBy { it.dayOfWeek }
    assertThat(byDay.keys).containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    byDay.forEach { (day, entries) ->
      assertThat(entries)
        .describedAs("entries for %s", day)
        .extracting<Pair<String?, String?>> { it.startTime to it.endTime }
        .containsExactlyInAnyOrder(
          "17:00:00" to "07:00:00",
          "21:00:00" to "23:00:00",
        )
    }
  }

  @Test
  fun `Does not map curfew timetable when the time is invalid`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditionsInvalidCurfewTimetableTime)

    val result = LicenceConditionMapper().map(licence, versionId, "1")
    val monitoringConditions = result.filterIsInstance<CurfewConditions>()

    assertThat(monitoringConditions).hasSize(1)
    val monitoringCondition = monitoringConditions.single()

    assertThat(monitoringCondition.versionId.toString()).isEqualTo(versionId.toString())
    assertThat(
      monitoringCondition.startDate,
    ).isEqualTo(LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.endDate,
    ).isEqualTo(LocalDate.parse("2026-12-12").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.curfewDescription,
    ).isEqualTo(
      "You must stay at the address approved by your supervising officer between 05:00 pm and 07:00 am each day, unless your supervising officer gives permission for you to be elsewhere during those hours. This is called a curfew.",
    )

    assertThat(monitoringCondition.curfewTimetable)
      .hasSize(7)
      .extracting<DayOfWeek> { it.dayOfWeek }
      .containsExactlyInAnyOrderElementsOf(DayOfWeek.entries)

    assertThat(monitoringCondition.curfewTimetable).allSatisfy {
      assertThat(it.startTime).isEqualTo("17:00")
      assertThat(it.endTime).isEqualTo("07:00")
    }
  }

  @Test
  fun `maps to trail monitoring conditions`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditions)
    val result = LicenceConditionMapper().map(licence, versionId, "1")
    val monitoringConditions = result.filterIsInstance<TrailMonitoringConditions>()

    assertThat(monitoringConditions).hasSize(1)
    val monitoringCondition = monitoringConditions.single()

    assertThat(monitoringCondition.versionId.toString()).isEqualTo(versionId.toString())
    assertThat(
      monitoringCondition.startDate,
    ).isEqualTo(LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.endDate,
    ).isEqualTo(LocalDate.parse("2027-12-01").atStartOfDay(ZoneId.of("Europe/London")))
  }

  @Test
  fun `maps to alcohol level and abstinence monitoring conditions`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditions)
    val result = LicenceConditionMapper().map(licence, versionId, "1")
    val monitoringConditions = result.filterIsInstance<AlcoholMonitoringConditions>()

    assertThat(monitoringConditions).hasSize(2)

    val byType = monitoringConditions.associateBy { it.monitoringType }

    assertThat(byType.keys).containsExactlyInAnyOrder(
      AlcoholMonitoringType.ALCOHOL_LEVEL,
      AlcoholMonitoringType.ALCOHOL_ABSTINENCE,
    )
    assertThat(
      byType.getValue(AlcoholMonitoringType.ALCOHOL_LEVEL).versionId.toString(),
    ).isEqualTo(versionId.toString())
    assertThat(byType.getValue(AlcoholMonitoringType.ALCOHOL_LEVEL).startDate).isEqualTo(
      LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")),
    )
    assertThat(
      byType.getValue(AlcoholMonitoringType.ALCOHOL_LEVEL).endDate,
    ).isEqualTo(LocalDate.parse("2027-02-05").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      byType.getValue(AlcoholMonitoringType.ALCOHOL_ABSTINENCE).versionId.toString(),
    ).isEqualTo(versionId.toString())
    assertThat(
      byType.getValue(AlcoholMonitoringType.ALCOHOL_ABSTINENCE).startDate,
    ).isEqualTo(
      LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")),
    )
    assertThat(
      byType.getValue(AlcoholMonitoringType.ALCOHOL_ABSTINENCE).endDate,
    ).isEqualTo(
      LocalDate.parse("2027-01-01").atStartOfDay(ZoneId.of("Europe/London")),
    )
  }

  @Test
  fun `maps restriction to enforcement monitoring conditions`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditions)
    val result = LicenceConditionMapper().map(licence, versionId, "1")
    val monitoringConditions = result.filterIsInstance<EnforcementZoneConditions>()

    assertThat(monitoringConditions).hasSize(2)
    val monitoringCondition = monitoringConditions.single { it.zoneType == EnforcementZoneType.RESTRICTION }

    assertThat(monitoringCondition.versionId.toString() == versionId.toString())
    assertThat(monitoringCondition.startDate)
      .isEqualTo(LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(monitoringCondition.endDate)
      .isEqualTo(LocalDate.parse("2026-12-12").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(monitoringCondition.zoneType == EnforcementZoneType.RESTRICTION).isTrue()
    assertThat(monitoringCondition.description).isEqualTo(
      "Not to leave the area as defined by the attached map without the prior approval of your supervising officer.",
    )
    assertThat(monitoringCondition.duration).isEqualTo("At all times (24/7).")
    assertThat(monitoringCondition.description).isEqualTo(
      "Not to leave the area as defined by the attached map without the prior approval of your supervising officer.",
    )
    assertThat(monitoringCondition.zoneId).isEqualTo(0)
  }

  @Test
  fun `maps exclusion with text to enforcement monitoring conditions`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditions)
    val result = LicenceConditionMapper().map(licence, versionId, "1")
    val monitoringConditions = result.filterIsInstance<EnforcementZoneConditions>().filter {
      it.zoneType ==
        EnforcementZoneType.EXCLUSION
    }

    assertThat(monitoringConditions).hasSize(1)
    val monitoringCondition = monitoringConditions.single()

    assertThat(monitoringCondition.versionId.toString()).isEqualTo(versionId.toString())
    assertThat(
      monitoringCondition.startDate,
    ).isEqualTo(LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(
      monitoringCondition.endDate,
    ).isEqualTo(LocalDate.parse("2026-12-12").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(monitoringCondition.zoneType).isEqualTo(EnforcementZoneType.EXCLUSION)
    assertThat(
      monitoringCondition.description,
    ).isEqualTo("Not to enter test without the prior approval of your supervising officer.")
    assertThat(monitoringCondition.duration).isEqualTo("At all times (24/7).")
    assertThat(
      monitoringCondition.description,
    ).isEqualTo("Not to enter test without the prior approval of your supervising officer.")

    assertThat(monitoringCondition.zoneId).isEqualTo(231)
  }

  @Test
  fun `maps a licence which contains no electronic monitoring conditions`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditionsWithoutEM)
    val result = LicenceConditionMapper().map(licence, versionId, "1")

    assertThat(result).hasSize(0)
  }

  @Test
  fun `adds empty curfew condition when listed in restrictions but missing from licence`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditionsMissing)

    val result = LicenceConditionMapper().map(licence, versionId, "1")

    val curfewCondition = result.filterIsInstance<CurfewConditions>()

    assertThat(curfewCondition).hasSize(1)
    assertThat(result.filterIsInstance<TrailMonitoringConditions>()).hasSize(1)

    assertThat(curfewCondition[0].versionId.toString()).isEqualTo(versionId.toString())
    assertThat(curfewCondition[0].endDate).isNull()
  }

  @Test
  fun `adds empty mandatory attendance when listed in restrictions`() {
    val licence = jacksonObjectMapper().readValue<Licence>(licenceConditions)

    val result = LicenceConditionMapper().map(licence, versionId)

    val mandatoryAttendance = result.filterIsInstance<MandatoryAttendanceConditions>()

    assertThat(mandatoryAttendance).hasSize(1)
    assertThat(result.filterIsInstance<TrailMonitoringConditions>()).hasSize(1)

    assertThat(mandatoryAttendance[0].versionId.toString()).isEqualTo(versionId.toString())
    assertThat(
      mandatoryAttendance[0].startDate,
    ).isEqualTo(LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.of("Europe/London")))
    assertThat(mandatoryAttendance[0].endDate).isNull()
    assertThat(mandatoryAttendance[0].purpose).isEqualTo("")
    assertThat(mandatoryAttendance[0].appointmentDay).isEqualTo("")
    assertThat(mandatoryAttendance[0].startTime).isEqualTo("")
    assertThat(mandatoryAttendance[0].endTime).isEqualTo("")
    assertThat(mandatoryAttendance[0].addressLine1).isEqualTo("")
    assertThat(mandatoryAttendance[0].addressLine2).isEqualTo("")
  }
}
