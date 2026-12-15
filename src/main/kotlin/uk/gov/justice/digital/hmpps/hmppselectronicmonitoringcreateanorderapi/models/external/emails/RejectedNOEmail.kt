package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.emails

import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CivilCountyCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.CrownCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FamilyCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MagistrateCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MilitaryCourtDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Prison
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YouthCourtDDv5
import java.util.UUID

data class RejectedNOEmail(
  override val emailAddress: String,
  override val dwFirstName: String?,
  override val dwLastName: String?,
  override val orderId: UUID,
  val notifyingOrgName: String?,
) : Email {
  override val type: EmailType = EmailType.NO

  override val personalisationFields: Map<String, String?>
    get() = mapOf(
      "dwFirstName" to dwFirstName,
      "dwLastName" to dwLastName,
      "orderId" to orderId.toString(),
      "notifyingOrgName" to notifyingOrgName,
    )

  companion object {
    fun fromOrder(order: Order): RejectedNOEmail? {
      val emailAddress =
        order.interestedParties?.notifyingOrganisationEmail.takeIf { it?.isNotBlank() == true } ?: return null

      return RejectedNOEmail(
        emailAddress = emailAddress,
        dwFirstName = order.deviceWearer?.firstName,
        dwLastName = order.deviceWearer?.lastName,
        orderId = order.id,
        notifyingOrgName = getNotifyingOrganisationDisableName(
          order.interestedParties?.notifyingOrganisation,
          order.interestedParties?.notifyingOrganisationName,
        ),
      )
    }

    fun getNotifyingOrganisationDisableName(
      notifyingOrganisation: String?,
      notifyingOrganisationName: String?,
    ): String? = when (notifyingOrganisation) {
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
}
