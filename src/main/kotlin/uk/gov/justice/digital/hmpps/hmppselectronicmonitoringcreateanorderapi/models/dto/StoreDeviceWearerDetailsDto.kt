package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank

data class StoreDeviceWearerDetailsDto(
  @field:Schema(description = "Prison number, or case reference number (CRN) for a probation order")
  @field:NotBlank(message = "organisationSearchId must not be blank")
  val organisationSearchId: String? = null,
)
