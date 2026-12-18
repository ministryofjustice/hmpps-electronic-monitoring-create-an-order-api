package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto

import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.Size
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.data.ValidationErrors
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RiskCategory
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown

data class UpdateDetailsOfInstallationDto(
  val riskCategory: Array<String>? = null,

  @field:Size(max = 500, message = ValidationErrors.InstallationAndRisk.RISK_DETAILS_TOO_LONG)
  val riskDetails: String? = "",
  val genderRiskDetails: String? = null,
  val riskCheck: YesNoUnknown? = null,
) {

  @AssertTrue(message = ValidationErrors.InstallationAndRisk.RISK_CATEGORY_VALID)
  fun isRiskCategory(): Boolean {
    if (riskCategory == null) {
      return true
    }

    return riskCategory.all {
      RiskCategory.entries.any { riskCategory -> riskCategory.name == it }
    }
  }
}
