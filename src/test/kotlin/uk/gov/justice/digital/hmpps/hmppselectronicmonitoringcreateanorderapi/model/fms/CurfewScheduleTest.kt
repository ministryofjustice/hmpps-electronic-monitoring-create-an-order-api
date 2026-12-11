package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.model.fms

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.CALLS_REAL_METHODS
import org.mockito.Mockito.mockStatic
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.CurfewSchedule
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.Schedule
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.compareTo
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toCurfewTimeTable
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.UUID

@ExtendWith(OutputCaptureExtension::class)
class CurfewScheduleTest {
  private val objectMapper = jacksonObjectMapper()
  private val versionId = UUID.randomUUID()
  private val today = LocalDate.of(2026, 12, 1)
  private val monday = """{"day":"Mo","start":"19:00:00","end":"07:00:00"}"""

  @Test
  fun `imports active days from grouped GET schedules`() {
    val order = objectMapper.readValue<MonitoringOrder>(
      """
      {
        "curfew_duration": [{
          "location": "primary",
          "allday": "",
          "schedule": [
            {"repeat_until": "2000-01-01", "days": [{"day": "Mo", "start": "01:00:00", "end": "22:00:00"}]},
            {"repeat_until": "2100-01-01", "days": [{"day": "Mo", "start": "19:00:00", "end": "07:00:00"}]}
          ]
        }]
      }
      """.trimIndent(),
    )

    val timetable = order.toCurfewTimeTable(versionId, today)

    assertThat(timetable).hasSize(1)
    assertThat(timetable.single().dayOfWeek).isEqualTo(DayOfWeek.MONDAY)
    assertThat(timetable.single().startTime).isEqualTo("19:00:00")
    assertThat(timetable.single().endTime).isEqualTo("07:00:00")
    assertThat(timetable.single().curfewAddress).isEqualTo("PRIMARY_ADDRESS")
    assertThat(timetable.single().versionId).isEqualTo(versionId)
  }

  @ParameterizedTest
  @CsvSource("2026-11-30, 0", "2026-12-01, 0", "2026-12-02, 1")
  fun `only imports groups expiring after today`(repeatUntil: String, expectedRows: Int) {
    val order = readCurfew("""[{"repeat_until":"$repeatUntil","days":[$monday]}]""")

    assertThat(order.toCurfewTimeTable(versionId, today)).hasSize(expectedRows)
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = [" "])
  fun `retains open-ended groups`(repeatUntil: String?) {
    val repeatUntilJson = objectMapper.writeValueAsString(repeatUntil)
    val order = readCurfew("""[{"repeat_until":$repeatUntilJson,"days":[$monday]}]""")

    assertThat(order.toCurfewTimeTable(versionId, today)).hasSize(1)
  }

  @Test
  fun `retains groups with no repeat until field`() {
    val order = readCurfew("""[{"days":[$monday]}]""")

    assertThat(order.toCurfewTimeTable(versionId, today)).hasSize(1)
  }

  @ParameterizedTest
  @CsvSource("primary, PRIMARY_ADDRESS", "secondary, SECONDARY_ADDRESS", "tertiary, TERTIARY_ADDRESS")
  fun `retains legacy flat schedules and address mappings`(location: String, address: String) {
    val order = readCurfew("[$monday]", location)

    assertThat(order.toCurfewTimeTable(versionId, today).single().curfewAddress).isEqualTo(address)
  }

  @Test
  fun `supports the earlier location-level expiry field`() {
    val order = objectMapper.readValue<MonitoringOrder>(
      """{"curfew_duration":[{"location":"primary","repeat_until":"2026-12-01","schedule":[$monday]}]}""",
    )

    assertThat(order.toCurfewTimeTable(versionId, today)).isEmpty()
  }

  @ParameterizedTest
  @ValueSource(
    strings = [
      "{}",
      """{"curfew_duration":null}""",
      """{"curfew_duration":[]}""",
      """{"curfew_duration":[{"location":"primary"}]}""",
      """{"curfew_duration":[{"location":"primary","schedule":null}]}""",
      """{"curfew_duration":[{"location":"primary","schedule":[]}]}""",
      """{"curfew_duration":[{"location":"primary","schedule":[{"days":[]}]}]}""",
    ],
  )
  fun `handles missing and empty schedules`(json: String) {
    assertThat(objectMapper.readValue<MonitoringOrder>(json).toCurfewTimeTable(versionId, today)).isEmpty()
  }

  @Test
  fun `retains every active group at an address and ignores expired groups in comparisons`() {
    val retrieved = readCurfew(
      """
      [
        {"repeat_until":"2027-01-31","days":[$monday]},
        {"repeat_until":"2026-12-01","days":[{"day":"Mo","start":"01:00:00","end":"22:00:00"}]},
        {"repeat_until":"","days":[{"day":"Tu","start":"20:00:00","end":"08:00:00"}]}
      ]
      """.trimIndent(),
    )
    val current = readCurfew("""[$monday,{"day":"Tu","start":"20:00:00","end":"08:00:00"}]""")

    val rows = retrieved.toCurfewTimeTable(versionId, today)

    assertThat(rows.map { it.dayOfWeek }).containsExactly(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)
    assertThat(rows.map { it.startTime }).containsExactly("19:00:00", "20:00:00")
    assertThat(rows.map { it.id }).doesNotHaveDuplicates()
    assertThat(current.compareTo(retrieved, today).messages).isEmpty()
  }

  @Test
  fun `still detects changes to active curfew hours`() {
    val previous = readCurfew("""[{"repeat_until":"2027-01-31","days":[$monday]}]""")
    val current = readCurfew("""[{"day":"Mo","start":"20:00:00","end":"07:00:00"}]""")

    assertThat(current.compareTo(previous, today).messages)
      .containsExactly("Curfew timetable for primary address has been changed")
  }

  @Test
  fun `all-expired schedules do not create timetable rows or variation changes`() {
    val retrieved = readCurfew("""[{"repeat_until":"2026-12-01","days":[$monday]}]""")
    val current = readCurfew("[]")

    assertThat(retrieved.toCurfewTimeTable(versionId, today)).isEmpty()
    assertThat(current.compareTo(retrieved, today).messages).isEmpty()
  }

  @Test
  fun `preserves expiry metadata when stored snapshots are read back`() {
    val retrieved = readCurfew(
      """[{"repeat_until":"2026-12-01","days":[$monday]},{"repeat_until":"2027-01-31","days":[$monday]}]""",
    )

    val restored = objectMapper.readValue<MonitoringOrder>(objectMapper.writeValueAsString(retrieved))

    assertThat(restored.curfewDuration.orEmpty().map { it.repeatUntil })
      .containsExactly("2026-12-01", "2027-01-31")
    assertThat(restored.toCurfewTimeTable(versionId, today)).hasSize(1)
    assertThat(readCurfew("[$monday]").compareTo(restored, today).messages).isEmpty()
  }

  @Test
  fun `outbound curfew schedules retain the existing flat contract`() {
    val schedule = CurfewSchedule("primary", "", mutableListOf(Schedule("Mo", "19:00:00", "07:00:00")))

    assertThat(objectMapper.readTree(objectMapper.writeValueAsString(schedule)))
      .isEqualTo(objectMapper.readTree("""{"location":"primary","allday":"","schedule":[$monday]}"""))
  }

  @ParameterizedTest
  @ValueSource(strings = ["not-a-date", "2026-02-30", "01/12/2026", "2026-12-01 19:00:00"])
  fun `logs and rejects invalid expiry dates`(repeatUntil: String, output: CapturedOutput) {
    val order = readCurfew("""[{"repeat_until":"$repeatUntil","days":[$monday]}]""")

    assertThatThrownBy { order.toCurfewTimeTable(versionId, today) }
      .isInstanceOf(DateTimeParseException::class.java)
    assertThatThrownBy { MonitoringOrder().compareTo(order, today) }
      .isInstanceOf(DateTimeParseException::class.java)
    assertThat(output.out).contains("Invalid repeat_until date in FMS curfew schedule")
  }

  @Test
  fun `uses the London date when UTC is still on the previous day`() {
    val london = ZoneId.of("Europe/London")
    val clock = Clock.fixed(Instant.parse("2026-06-30T23:30:00Z"), london)
    val order = readCurfew("""[{"repeat_until":"2026-07-01","days":[$monday]}]""")

    mockStatic(Clock::class.java, CALLS_REAL_METHODS).use { clocks ->
      clocks.`when`<Clock> { Clock.system(london) }.thenReturn(clock)

      assertThat(order.toCurfewTimeTable(versionId)).isEmpty()
      assertThat(MonitoringOrder().compareTo(order).messages).isEmpty()
    }
  }

  private fun readCurfew(schedule: String, location: String = "primary"): MonitoringOrder = objectMapper.readValue(
    """{"curfew_duration":[{"location":"$location","allday":"","schedule":$schedule}]}""",
  )
}
