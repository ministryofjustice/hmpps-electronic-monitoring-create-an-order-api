package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms

import com.fasterxml.jackson.annotation.JsonProperty
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ValueDeserializer

// Normalize grouped GET schedules into dated blocks
class CurfewDurationDeserializer : ValueDeserializer<MutableList<CurfewSchedule>?>() {
  override fun deserialize(p: JsonParser, ctxt: DeserializationContext): MutableList<CurfewSchedule>? {
    if (p.currentToken() != JsonToken.START_ARRAY) {
      return ctxt.handleUnexpectedToken(MutableList::class.java, p) as MutableList<CurfewSchedule>?
    }

    return ctxt.readTree(p).flatMap { duration ->
      val schedule = duration["schedule"]
      if (schedule?.isArray == true && schedule.any { it.has("days") || it.has("repeat_until") }) {
        schedule.toList().map { entry ->
          val group = ctxt.readTreeAsValue(entry, CurfewScheduleGroup::class.java)
          CurfewSchedule(
            location = duration["location"]?.takeUnless { it.isNull }?.asString(),
            allday = duration["allday"]?.takeUnless { it.isNull }?.asString(),
            schedule = group.days,
            repeatUntil = group.repeatUntil,
          )
        }
      } else {
        listOf(ctxt.readTreeAsValue<CurfewSchedule>(duration, CurfewSchedule::class.java))
      }
    }.toMutableList()
  }

  override fun getNullValue(ctxt: DeserializationContext): MutableList<CurfewSchedule>? = null
}

private data class CurfewScheduleGroup(
  @JsonProperty("repeat_until")
  val repeatUntil: String? = null,
  val days: MutableList<Schedule>? = mutableListOf(),
)
