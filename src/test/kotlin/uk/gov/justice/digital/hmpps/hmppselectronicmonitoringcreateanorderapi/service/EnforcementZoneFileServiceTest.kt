package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import jakarta.persistence.EntityNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.core.io.InputStreamResource
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import reactor.core.publisher.Flux
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.CreateAndVaryALicenceApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.DocumentApiClient
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FileSource
import java.time.ZonedDateTime
import java.util.UUID

class EnforcementZoneFileServiceTest {
  private val documentApiClient: DocumentApiClient = mock()
  private val cvlApi: CreateAndVaryALicenceApi = mock()
  private val service = EnforcementZoneFileService(documentApiClient, cvlApi)

  private fun zone(configure: EnforcementZoneConditions.() -> Unit = {}) = EnforcementZoneConditions(
    versionId = UUID.randomUUID(),
    startDate = ZonedDateTime.now(),
    zoneId = 7,
    fileName = "stored-name.jpeg",
  ).apply(configure)

  private fun response(contentDispositionFilename: String? = null): ResponseEntity<Flux<InputStreamResource>> {
    val headers = HttpHeaders()
    headers.contentType = MediaType.IMAGE_PNG
    headers.contentLength = 3
    contentDispositionFilename?.let {
      headers.contentDisposition = org.springframework.http.ContentDisposition.attachment().filename(it).build()
    }
    return ResponseEntity.ok().headers(headers).body(Flux.just(InputStreamResource("abc".byteInputStream())))
  }

  @Test
  fun `it fetches CVL files using the licence id and zone id as the condition id`() {
    whenever(cvlApi.getImageUpload("10", "7")).thenReturn(response("cvl.png"))

    val file = service.getFile(
      zone {
        fileSource = FileSource.CVL
        licenceId = "10"
      },
    )

    assertThat(file.fileName).isEqualTo("cvl.png")
    assertThat(file.contentType).isEqualTo(MediaType.IMAGE_PNG)
    assertThat(file.contentLength).isEqualTo(3)
    verify(documentApiClient, never()).getDocument(org.mockito.kotlin.any())
  }

  @Test
  fun `it falls back to the stored file name when the source does not supply one`() {
    whenever(cvlApi.getImageUpload("10", "7")).thenReturn(response())

    val file = service.getFile(
      zone {
        fileSource = FileSource.CVL
        licenceId = "10"
      },
    )

    assertThat(file.fileName).isEqualTo("stored-name.jpeg")
  }

  @Test
  fun `it fetches document api files for zones with an explicit source`() {
    val fileId = UUID.randomUUID()
    whenever(documentApiClient.getDocument(fileId.toString())).thenReturn(response())

    service.getFile(
      zone {
        fileSource = FileSource.DOCUMENT_API
        this.fileId = fileId
      },
    )

    verify(cvlApi, never()).getImageUpload(org.mockito.kotlin.any(), org.mockito.kotlin.any())
  }

  @Test
  fun `it treats zones with a file id but no source as document api files`() {
    val fileId = UUID.randomUUID()
    whenever(documentApiClient.getDocument(fileId.toString())).thenReturn(response())

    val zone = zone { this.fileId = fileId }

    assertThat(service.hasFile(zone)).isTrue()
    assertThat(service.getFile(zone).contentType).isEqualTo(MediaType.IMAGE_PNG)
  }

  @Test
  fun `it throws when the zone has no file`() {
    val zone = zone()

    assertThat(service.hasFile(zone)).isFalse()
    assertThrows<EntityNotFoundException> { service.getFile(zone) }
  }

  @Test
  fun `it throws when a CVL zone has no licence id`() {
    assertThrows<EntityNotFoundException> { service.getFile(zone { fileSource = FileSource.CVL }) }
  }

  @Test
  fun `it throws when the file cannot be retrieved`() {
    whenever(cvlApi.getImageUpload("10", "7")).thenReturn(null)

    assertThrows<EntityNotFoundException> {
      service.getFile(
        zone {
          fileSource = FileSource.CVL
          licenceId = "10"
        },
      )
    }
  }
}
