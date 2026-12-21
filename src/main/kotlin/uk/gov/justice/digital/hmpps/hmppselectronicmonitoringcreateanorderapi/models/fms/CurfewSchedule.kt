package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import org.slf4j.LoggerFactory
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CurfewTimeTable
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

data class CurfewSchedule(
  val location: String? = "",
  val allday: String? = "",
  val schedule: MutableList<Schedule>? = mutableListOf(),
  @JsonInclude(JsonInclude.Include.NON_NULL)
  @JsonProperty("repeat_until")
  val repeatUntil: String? = null,
) {
  companion object {
    private val log = LoggerFactory.getLogger(CurfewSchedule::class.java)
  }

  fun isActive(today: LocalDate): Boolean {
    if (repeatUntil.isNullOrBlank()) return true

    val endDate = try {
      LocalDate.parse(repeatUntil)
    } catch (ex: DateTimeParseException) {
      log.error("Invalid repeat_until date in FMS curfew schedule")
      throw ex
    }
    return endDate.isAfter(today)
  }

  fun toCurfewTimeTable(
    versionId: UUID,
    today: LocalDate = LocalDate.now(FmsDates.londonTimeZone),
  ): List<CurfewTimeTable> {
    if (!isActive(today)) return emptyList()
    val address = addressType(location ?: "") ?: return emptyList()

    return schedule.orEmpty().mapNotNull { it.getTimeTable(versionId, address) }
  }

  private fun addressType(location: String): String? = when (location) {
    "primary" -> "PRIMARY_ADDRESS"
    "secondary" -> "SECONDARY_ADDRESS"
    "tertiary" -> "TERTIARY_ADDRESS"
    else -> {
      log.error("Invalid location string: {}", location)
      null
    }
  }
}
