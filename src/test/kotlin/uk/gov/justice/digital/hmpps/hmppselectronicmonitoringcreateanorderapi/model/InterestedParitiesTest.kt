package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.model

import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.InterestedParties
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import java.util.UUID

class InterestedParitiesTest {

  companion object {
    @JvmStatic
    fun matchedNameProvider(): List<Arguments> = listOf(
      Arguments.of(NotifyingOrganisationDDv5.PRISON.name, "ALTCOURSE_PRISON", "Altcourse Prison"),
      Arguments.of(
        NotifyingOrganisationDDv5.CIVIL_COUNTY_COURT.name,
        "ABERYSTWYTH_COUNTY_AND_CIVIL_COURT",
        "Aberystwyth County and Civil Court",
      ),
      Arguments.of(NotifyingOrganisationDDv5.CROWN_COURT.name, "AMERSHAM_CROWN_COURT", "Amersham Crown Court"),
      Arguments.of(NotifyingOrganisationDDv5.FAMILY_COURT.name, "KENT_SURREY_SUSSEX", "Kent, Surrey & Sussex"),
      Arguments.of(
        NotifyingOrganisationDDv5.MAGISTRATES_COURT.name,
        "ABERDARE_MAGISTRATES_COURT",
        "Aberdare Magistrates Court",
      ),
      Arguments.of(
        NotifyingOrganisationDDv5.MILITARY_COURT.name,
        "BULFORD_MILITARY_COURT_CENTRE",
        "Bulford Military Court Centre",
      ),
      Arguments.of(NotifyingOrganisationDDv5.YOUTH_COURT.name, "ABERYSTWYTH_YOUTH_COURT", "Aberystwyth Youth Court"),
    )

    @JvmStatic
    fun unmatchedNameProvider(): List<Arguments> = listOf(
      Arguments.of(NotifyingOrganisationDDv5.PRISON.name, "Some Unknown Prison"),
      Arguments.of(NotifyingOrganisationDDv5.CIVIL_COUNTY_COURT.name, "Some Unknown Civil County Court"),
      Arguments.of(NotifyingOrganisationDDv5.CROWN_COURT.name, "Some Unknown Crown Court"),
      Arguments.of(NotifyingOrganisationDDv5.FAMILY_COURT.name, "Some Unknown Family Court"),
      Arguments.of(NotifyingOrganisationDDv5.MAGISTRATES_COURT.name, "Some Unknown Magistrates Court"),
      Arguments.of(NotifyingOrganisationDDv5.MILITARY_COURT.name, "Some Unknown Military Court"),
      Arguments.of(NotifyingOrganisationDDv5.YOUTH_COURT.name, "Some Unknown Youth Court"),
    )

    @JvmStatic
    fun literalOutputProvider(): List<Arguments> = listOf(
      Arguments.of(NotifyingOrganisationDDv5.YOUTH_CUSTODY_SERVICE.name, "Youth Custody Service(YCS)"),
      Arguments.of(NotifyingOrganisationDDv5.PROBATION.name, "Probation"),
      Arguments.of(NotifyingOrganisationDDv5.HOME_OFFICE.name, NotifyingOrganisationDDv5.HOME_OFFICE.value),
    )
  }

  @ParameterizedTest
  @MethodSource("matchedNameProvider")
  fun `returns the matching enum name when the notifying organisation name is recognised`(
    notifyingOrganisation: String,
    notifyingOrganisationName: String,
    expected: String,
  ) {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = notifyingOrganisation,
      notifyingOrganisationName = notifyingOrganisationName,
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()

    Assertions.assertThat(result).isEqualTo(expected)
  }

  @ParameterizedTest
  @MethodSource("unmatchedNameProvider")
  fun `falls back to the original notifying organisation name when it is not recognised`(
    notifyingOrganisation: String,
    notifyingOrganisationName: String,
  ) {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = notifyingOrganisation,
      notifyingOrganisationName = notifyingOrganisationName,
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()
    Assertions.assertThat(result).isEqualTo(notifyingOrganisationName)
  }

  @ParameterizedTest
  @MethodSource("literalOutputProvider")
  fun `returns a fixed literal regardless of the supplied notifying organisation name`(
    notifyingOrganisation: String,
    expected: String,
  ) {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = notifyingOrganisation,
      notifyingOrganisationName = "Some Unknown Name",
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()
    Assertions.assertThat(result).isEqualTo(expected)
  }

  @ParameterizedTest
  @MethodSource("literalOutputProvider")
  fun `returns a fixed literal even when the supplied notifying organisation name is null`(
    notifyingOrganisation: String,
    expected: String,
  ) {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = notifyingOrganisation,
      notifyingOrganisationName = null,
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()
    Assertions.assertThat(result).isEqualTo(expected)
  }

  @Test
  fun `falls back to the notifying organisation name when the organisation is not handled explicitly`() {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = NotifyingOrganisationDDv5.SCOTTISH_COURT.name,
      notifyingOrganisationName = "Edinburgh Sheriff Court",
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()
    Assertions.assertThat(result).isEqualTo("Edinburgh Sheriff Court")
  }

  @Test
  fun `returns null when the organisation is not handled and no notifying organisation name is supplied`() {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = NotifyingOrganisationDDv5.SCOTTISH_COURT.name,
      notifyingOrganisationName = null,
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()

    Assertions.assertThat(result).isNull()
  }

  @Test
  fun `falls back to the notifying organisation name when the notifying organisation is null`() {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = null,
      notifyingOrganisationName = "Some Organisation",
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()
    Assertions.assertThat(result).isEqualTo("Some Organisation")
  }

  @Test
  fun `returns null when both the notifying organisation and name are null`() {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = null,
      notifyingOrganisationName = null,
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()
    Assertions.assertThat(result).isNull()
  }

  @Test
  fun `returns null when a recognised category receives a null notifying organisation name`() {
    val interestedParties = InterestedParties(
      versionId = UUID.randomUUID(),
      notifyingOrganisation = NotifyingOrganisationDDv5.PRISON.name,
      notifyingOrganisationName = null,
    )
    val result = interestedParties.getNotifyingOrganisationDisplayName()
    Assertions.assertThat(result).isNull()
  }
}
