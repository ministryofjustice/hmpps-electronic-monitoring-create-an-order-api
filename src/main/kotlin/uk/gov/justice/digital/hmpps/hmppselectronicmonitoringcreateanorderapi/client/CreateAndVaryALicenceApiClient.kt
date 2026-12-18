package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client

import org.slf4j.LoggerFactory
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import reactor.core.publisher.Mono
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DependencyCallTelemetry.Dependency
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.Licence
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.LicenceSummary

@Component
class CreateAndVaryALicenceApiClient(
  private val createAndVaryALicenceApiWebClient: WebClient,
  private val callTelemetry: DependencyCallTelemetry,
) : CreateAndVaryALicenceApi {

  val crnSearch: String = "/public/licence-summaries/crn/"
  val prisonSearch: String = "/public/licence-summaries/prison-number/"
  val licenceConditionSearch: String = "/public/v2/licences/id/"
  val approvedLicenceStatusList: List<String> = listOf("APPROVED", "ACTIVE")

  override fun getLicenceByCrn(crn: String): LicenceSummary? = getLicenceSummary(crnSearch, crn)

  override fun getLicenceByPrisonNumber(prisonNumber: String): LicenceSummary? =
    getLicenceSummary(prisonSearch, prisonNumber)

  private fun getLicenceSummary(searchUrl: String, searchKey: String): LicenceSummary? {
    val licenceSummaryList: List<LicenceSummary> = createAndVaryALicenceApiWebClient.get()
      .uri("${searchUrl}$searchKey")
      .retrieve()
      .bodyToMono(object : ParameterizedTypeReference<List<LicenceSummary>>() {})
      .blockLicenceLookup("get_licence_summary")
      .orEmpty()

    return licenceSummaryList
      .filter { it.statusCode in approvedLicenceStatusList && it.approvedDateTime != null }
      .maxByOrNull { it.approvedDateTime!! }
  }

  override fun getLicenceConditions(licenceId: String): Licence? = createAndVaryALicenceApiWebClient.get()
    .uri("$licenceConditionSearch$licenceId")
    .retrieve()
    .bodyToMono(object : ParameterizedTypeReference<Licence>() {})
    .blockLicenceLookup("get_licence_conditions")

  private fun <T : Any> Mono<T>.blockLicenceLookup(operation: String): T? =
    callTelemetry.observe(Dependency.CVL, operation) {
      this@blockLicenceLookup
        .onErrorResume(WebClientResponseException.NotFound::class.java) { Mono.empty() }
        .onErrorResume { error ->
          recordFailure(error)
          val status = (error as? WebClientResponseException)?.statusCode
          log.warn("CVL call failed operation={} status={}", operation, status)
          Mono.empty()
        }
        .block()
    }

  private companion object {
    private val log = LoggerFactory.getLogger(this::class.java)
  }
}
