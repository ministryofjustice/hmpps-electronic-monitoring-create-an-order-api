package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client

import org.springframework.core.io.InputStreamResource
import org.springframework.http.ResponseEntity
import reactor.core.publisher.Flux
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.Licence
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.LicenceSummary

interface CreateAndVaryALicenceApi {
  fun getLicenceByCrn(crn: String): LicenceSummary?
  fun getLicenceByPrisonNumber(prisonNumber: String): LicenceSummary?
  fun getLicenceConditions(licenceId: String): Licence?
  fun getImageUpload(licenceId: String, conditionId: String): ResponseEntity<Flux<InputStreamResource>>?
}
