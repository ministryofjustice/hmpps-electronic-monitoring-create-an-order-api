package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.urlPathTemplate
import com.github.tomakehurst.wiremock.http.Fault
import org.junit.jupiter.api.extension.AfterAllCallback
import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext

class CreateAndVaryALicenceApiExtension :
  BeforeAllCallback,
  AfterAllCallback,
  BeforeEachCallback {
  companion object {
    @JvmField
    val createAndVaryALicenceApi = CreateAndVaryALicenceApiMockServer()
  }

  override fun beforeAll(context: ExtensionContext) {
    createAndVaryALicenceApi.start()
  }

  override fun beforeEach(context: ExtensionContext) {
    createAndVaryALicenceApi.resetRequests()
  }

  override fun afterAll(context: ExtensionContext) {
    createAndVaryALicenceApi.stop()
  }
}

class CreateAndVaryALicenceApiMockServer : WireMockServer(WIREMOCK_PORT) {
  companion object {
    private const val WIREMOCK_PORT = 8097
  }

  fun stubGetLicenceByCrn(crn: String, responseBody: String) {
    stubFor(
      get(urlPathTemplate("/public/licence-summaries/crn/$crn"))
        .willReturn(
          aResponse()
            .withHeader("Content-Type", "application/json")
            .withBody(responseBody)
            .withStatus(200),
        ),
    )
  }

  fun stubGetLicenceByPrisonNumber(prisonNumber: String, responseBody: String) {
    stubFor(
      get(urlPathTemplate("/public/licence-summaries/prison-number/$prisonNumber"))
        .willReturn(
          aResponse()
            .withHeader("Content-Type", "application/json")
            .withBody(responseBody)
            .withStatus(200),
        ),
    )
  }

  fun stubGetLicenceConditions(licenceId: String, responseBody: String) {
    stubFor(
      get(urlPathTemplate("/public/v2/licences/id/$licenceId"))
        .willReturn(
          aResponse()
            .withHeader("Content-Type", "application/json")
            .withBody(responseBody)
            .withStatus(200),
        ),
    )
  }

  fun stubGetImageUpload(licenceId: String, conditionId: String, filename: String, contentType: String) {
    stubFor(
      get(urlPathTemplate("/public/v2/licences/$licenceId/conditions/$conditionId/image-upload"))
        .willReturn(
          aResponse()
            .withHeader("Content-Type", contentType)
            .withHeader("content-disposition", "inline; filename=\"$filename\"; filename*=UTF-8''$filename")
            .withBodyFile(filename)
            .withStatus(200),
        ),
    )
  }

  fun stubGetLicenceConditionsError(licenceId: String, status: Int) {
    stubFor(
      get(urlPathTemplate("/public/v2/licences/id/$licenceId"))
        .willReturn(aResponse().withStatus(status)),
    )
  }

  fun stubGetLicenceByPrisonNumberError(prisonNumber: String, status: Int) {
    stubFor(
      get(urlPathTemplate("/public/licence-summaries/prison-number/$prisonNumber"))
        .willReturn(aResponse().withStatus(status)),
    )
  }

  fun stubGetLicenceByCrnError(crn: String, status: Int) {
    stubFor(
      get(urlPathTemplate("/public/licence-summaries/crn/$crn"))
        .willReturn(aResponse().withStatus(status)),
    )
  }

  fun stubGetLicenceConditionsFault(licenceId: String) {
    stubFor(
      get(urlPathTemplate("/public/v2/licences/id/$licenceId"))
        .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)),
    )
  }

  fun stubGetLicenceByCrnFault(crn: String) {
    stubFor(
      get(urlPathTemplate("/public/licence-summaries/crn/$crn"))
        .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)),
    )
  }
}
