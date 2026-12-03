package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.model.fms

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.EnforceableCondition
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.MonitoringOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.compareTo
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.withImportedCurfewDates

class CurfewConditionDatesComparisonTest {
  private val previous = MonitoringOrder(
    curfewStart = "2026-11-30 19:00:00",
    curfewEnd = "2027-05-31 07:00:00",
    enforceableCondition = mutableListOf(
      EnforceableCondition("Curfew with EM", "2026-11-30 00:00:00", "2027-05-30 23:59:00"),
    ),
  )

  @Test
  fun `normalising imported curfew dates does not produce user change messages`() {
    val current = previous.copy(curfewStart = "2026-11-30 00:00:00", curfewEnd = "2027-05-30 23:59:00")

    assertThat(current.compareTo(previous.withImportedCurfewDates()).messages).isEmpty()
    assertThat(previous.curfewStart).isEqualTo("2026-11-30 19:00:00")
    assertThat(previous.curfewEnd).isEqualTo("2027-05-31 07:00:00")
  }

  @ParameterizedTest
  @ValueSource(strings = ["2027-06-01 23:59:00", "2027-05-31 07:00:00"])
  fun `real end edits are detected even when condition metadata has been preserved`(newEnd: String) {
    val current = previous.copy(curfewStart = "2026-11-30 00:00:00", curfewEnd = newEnd)

    assertThat(current.compareTo(previous.withImportedCurfewDates()).messages)
      .containsExactly("Curfew end date has changed")
  }

  @Test
  fun `real start edits are detected`() {
    val current = previous.copy(curfewStart = "2026-12-01 00:00:00", curfewEnd = "2027-05-30 23:59:00")

    assertThat(current.compareTo(previous.withImportedCurfewDates()).messages)
      .containsExactly("Curfew start date has changed")
  }

  @Test
  fun `legacy dates remain the comparison baseline when there is no curfew condition`() {
    val legacy = previous.copy(enforceableCondition = null)

    assertThat(legacy.copy().compareTo(legacy.withImportedCurfewDates()).messages).isEmpty()
    assertThat(legacy.copy(curfewEnd = "2027-06-01 23:59:00").compareTo(legacy.withImportedCurfewDates()).messages)
      .containsExactly("Curfew end date has changed")
  }

  @Test
  fun `blank and ambiguous condition dates retain the legacy comparison baseline`() {
    val blank = previous.copy(enforceableCondition = mutableListOf(EnforceableCondition("Curfew with EM", "", null)))
    val ambiguous = previous.copy(
      enforceableCondition = (previous.enforceableCondition.orEmpty() + previous.enforceableCondition.orEmpty())
        .toMutableList(),
    )

    assertThat(blank.copy().compareTo(blank.withImportedCurfewDates()).messages).isEmpty()
    assertThat(ambiguous.copy().compareTo(ambiguous.withImportedCurfewDates()).messages).isEmpty()
  }

  @Test
  fun `an absent curfew is not restored for comparison by condition metadata`() {
    val absent = previous.copy(curfewStart = "", curfewEnd = "")

    assertThat(absent.copy().compareTo(absent.withImportedCurfewDates()).messages).isEmpty()
  }

  @Test
  fun `comparing two raw responses remains unchanged`() {
    assertThat(previous.copy().compareTo(previous).messages).isEmpty()
  }

  @Test
  fun `date-only authoritative fields are formatted consistently with outbound dates`() {
    val dateOnly = previous.copy(
      enforceableCondition = mutableListOf(EnforceableCondition("Curfew with EM", "2026-11-30", "2027-05-30")),
    )
    val normalized = dateOnly.withImportedCurfewDates()

    assertThat(normalized.curfewStart).isEqualTo("2026-11-30 00:00:00")
    assertThat(normalized.curfewEnd).isEqualTo("2027-05-30 00:00:00")
    assertThat(normalized.enforceableCondition).isEqualTo(dateOnly.enforceableCondition)
  }
}
