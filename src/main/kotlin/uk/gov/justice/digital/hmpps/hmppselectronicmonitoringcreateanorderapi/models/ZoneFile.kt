package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models

import org.springframework.core.io.InputStreamResource
import org.springframework.http.MediaType

data class ZoneFile(
  val content: InputStreamResource,
  val contentType: MediaType,
  val contentLength: Long,
  val fileName: String?,
)
