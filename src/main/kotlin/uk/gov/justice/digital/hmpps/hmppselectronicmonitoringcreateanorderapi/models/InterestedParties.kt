package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CivilCountyCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CrownCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FamilyCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MagistrateCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MilitaryCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Prison
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YouthCourtDDv5
import java.util.*

@Entity
@Table(name = "INTERESTED_PARTIES")
data class InterestedParties(
  @Id
  @Column(name = "ID", nullable = false, unique = true)
  val id: UUID = UUID.randomUUID(),

  @Column(name = "VERSION_ID", nullable = false, unique = true)
  val versionId: UUID,

  @Column(name = "RESPONSIBLE_OFFICER_NAME", nullable = true)
  var responsibleOfficerName: String? = null,

  @Column(name = "RESPONSIBLE_OFFICER_PHONE_NUMBER", nullable = true)
  var responsibleOfficerPhoneNumber: String? = null,

  @Column(name = "RESPONSIBLE_ORGANISATION", nullable = true)
  var responsibleOrganisation: String? = null,

  @Column(name = "RESPONSIBLE_ORGANISATION_REGION", nullable = true)
  var responsibleOrganisationRegion: String? = null,

  @Column(name = "RESPONSIBLE_ORGANISATION_EMAIL", nullable = true)
  var responsibleOrganisationEmail: String? = null,

  @Column(name = "NOTIFYING_ORGANISATION", nullable = true)
  var notifyingOrganisation: String? = null,

  @Column(name = "NOTIFYING_ORGANISATION_NAME", nullable = true)
  var notifyingOrganisationName: String? = null,

  @Column(name = "NOTIFYING_ORGANISATION_EMAIL", nullable = true)
  var notifyingOrganisationEmail: String? = null,

  @Column(name = "RESPONSIBLE_OFFICER_FIRST_NAME", nullable = true)
  var responsibleOfficerFirstName: String? = null,

  @Column(name = "RESPONSIBLE_OFFICER_LAST_NAME", nullable = true)
  var responsibleOfficerLastName: String? = null,

  @Column(name = "RESPONSIBLE_OFFICER_EMAIL", nullable = true)
  var responsibleOfficerEmail: String? = null,

  @Schema(hidden = true)
  @OneToOne
  @JoinColumn(name = "VERSION_ID", updatable = false, insertable = false)
  private val version: OrderVersion? = null,
) {
  val isValid: Boolean
    get() = (
      !notifyingOrganisation.isNullOrBlank()
      )

  fun getResponsibleOfficerFullName(): String? {
    if (!responsibleOfficerFirstName.isNullOrBlank() && !responsibleOfficerLastName.isNullOrBlank()) {
      return "$responsibleOfficerFirstName $responsibleOfficerLastName"
    }
    if (notifyingOrganisation == NotifyingOrganisationDDv5.HOME_OFFICE.name) {
      return NotifyingOrganisationDDv5.HOME_OFFICE.value
    }
    return responsibleOfficerName
  }

  fun getNotifyingOrganisationDisplayName(): String? = when (notifyingOrganisation) {
    NotifyingOrganisationDDv5.PRISON.name ->
      Prison.from(
        notifyingOrganisationName,
      )?.value
    NotifyingOrganisationDDv5.CIVIL_COUNTY_COURT.name ->
      CivilCountyCourtDDv5.from(notifyingOrganisationName)?.value
    NotifyingOrganisationDDv5.CROWN_COURT.name -> CrownCourtDDv5.from(notifyingOrganisationName)?.value
    NotifyingOrganisationDDv5.FAMILY_COURT.name -> FamilyCourtDDv5.from(notifyingOrganisationName)?.value
    NotifyingOrganisationDDv5.MAGISTRATES_COURT.name -> MagistrateCourtDDv5.from(notifyingOrganisationName)?.value
    NotifyingOrganisationDDv5.MILITARY_COURT.name -> MilitaryCourtDDv5.from(notifyingOrganisationName)?.value
    NotifyingOrganisationDDv5.YOUTH_COURT.name -> YouthCourtDDv5.from(notifyingOrganisationName)?.value
    NotifyingOrganisationDDv5.YOUTH_CUSTODY_SERVICE.name ->
      "Youth Custody Service(YCS)"
    NotifyingOrganisationDDv5.PROBATION.name -> "Probation"
    NotifyingOrganisationDDv5.HOME_OFFICE.name -> NotifyingOrganisationDDv5.HOME_OFFICE.value
    else -> null
  } ?: notifyingOrganisationName
}
