package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client

import org.slf4j.LoggerFactory
import org.springframework.core.ParameterizedTypeReference
import org.springframework.core.io.InputStreamResource
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import org.springframework.web.reactive.function.client.bodyToMono
import org.springframework.web.reactive.function.client.toEntityFlux
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import reactor.util.retry.Retry
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.Licence
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.LicenceSummary
import java.time.Duration

@Component
class CreateAndVaryALicenceApiClient(private val createAndVaryALicenceApiWebClient: WebClient) :
  CreateAndVaryALicenceApi {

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
      .onErrorResume(WebClientResponseException.NotFound::class.java) { Mono.empty() }
      .onErrorResume { e ->
        log.warn(
          "CVL call failed to get licence summary: (status={})",
          (e as? WebClientResponseException)?.statusCode,
          e,
        )
        Mono.empty()
      }.block()
      ?: emptyList()

    return licenceSummaryList
      .filter { it.statusCode in approvedLicenceStatusList && it.approvedDateTime != null }
      .maxByOrNull { it.approvedDateTime!! }
  }

  override fun getLicenceConditions(licenceId: String): Licence? = createAndVaryALicenceApiWebClient.get()
    .uri("$licenceConditionSearch$licenceId")
    .retrieve()
    .bodyToMono(object : ParameterizedTypeReference<Licence>() {})
    .onErrorResume(WebClientResponseException.NotFound::class.java) { Mono.empty() }
    .onErrorResume { e ->
      log.warn(
        "CVL call failed to get licence conditions: (status={})",
        (e as? WebClientResponseException)?.statusCode,
        e,
      )
      Mono.empty()
    }.block()

  override fun getImageUpload(licenceId: String, conditionId: String): ResponseEntity<Flux<InputStreamResource>>? =
    createAndVaryALicenceApiWebClient.get()
      .uri("/public/licences/$licenceId/conditions/$conditionId/image-upload")
      .header("Content-Type", "image/jpeg")
      .retrieve()
//      .onStatus(
//        { status -> status === HttpStatus.BAD_REQUEST },
//        { clientResponse ->
//          clientResponse.bodyToMono<ErrorResponse>().map { error ->
//            DocumentApiBadRequestException(error)
//          }
//        },
//      )
      .toEntityFlux<InputStreamResource>()
      .retryWhen(Retry.fixedDelay(1, Duration.ofMillis(250)))
      .block()

  private companion object {
    private val log = LoggerFactory.getLogger(this::class.java)
  }
}
