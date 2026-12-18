package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import jakarta.persistence.EntityNotFoundException
import org.springframework.core.io.InputStreamResource
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.CreateAndVaryALicenceApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DocumentApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.ZoneFile
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FileSource

@Service
class EnforcementZoneFileService(
  private val documentApiClient: DocumentApiClient,
  private val createAndVaryALicenceApi: CreateAndVaryALicenceApi,
) {

  fun getFile(zone: EnforcementZoneConditions): ZoneFile {
    val response = when (resolveSource(zone)) {
      FileSource.DOCUMENT_API -> documentApiClient.getDocument(zone.fileId.toString())
      FileSource.CVL -> getCvlImage(zone)
      null -> throw EntityNotFoundException("Enforcement zone ${zone.zoneId} does not have a file")
    }

    return toZoneFile(response, zone)
  }

  fun hasFile(zone: EnforcementZoneConditions): Boolean = resolveSource(zone) != null

  // fileSource for historic records will be nill. If there is a fileId then we can use the DOCUMENT_API type, else we assume there is not file upload
  private fun resolveSource(zone: EnforcementZoneConditions): FileSource? =
    zone.fileSource ?: if (zone.fileId != null) FileSource.DOCUMENT_API else null

  private fun getCvlImage(zone: EnforcementZoneConditions): ResponseEntity<Flux<InputStreamResource>>? {
    val licenceId = zone.licenceId
    val conditionId = zone.zoneId
    if (licenceId == null || conditionId == null) {
      throw EntityNotFoundException("Enforcement zone ${zone.zoneId} is missing its licence file reference")
    }
    return createAndVaryALicenceApi.getImageUpload(licenceId, conditionId.toString())
  }

  private fun toZoneFile(
    response: ResponseEntity<Flux<InputStreamResource>>?,
    zone: EnforcementZoneConditions,
  ): ZoneFile {
    val content = response?.body?.blockFirst()
      ?: throw EntityNotFoundException("File for enforcement zone ${zone.zoneId} could not be retrieved")

    val contentType = response.headers["content-type"] ?: emptyList()
    val mediaType = contentType.firstOrNull()
      ?.takeIf { it.isNotBlank() }
      ?.let { MediaType.valueOf(it) }
      ?: MediaType.APPLICATION_OCTET_STREAM

    return ZoneFile(
      content = content,
      contentType = mediaType,
      contentLength = response.headers.contentLength,
      fileName = response.headers.contentDisposition.filename ?: "${zone.fileName}",
    )
  }
}
