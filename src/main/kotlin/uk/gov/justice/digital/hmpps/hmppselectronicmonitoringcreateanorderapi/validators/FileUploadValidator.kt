package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.validators

import jakarta.validation.ValidationException
import org.apache.commons.io.FilenameUtils
import org.apache.tika.Tika
import org.apache.tika.metadata.Metadata
import org.apache.tika.metadata.TikaCoreProperties
import org.springframework.core.io.InputStreamResource
import org.springframework.util.StringUtils
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.multipart.MultipartFile
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.data.ValidationErrors
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DocumentType

object FileUploadValidator {
  private val tika = Tika()
  fun validateFileExtensionAndSize(multipartFile: MultipartFile, documentType: DocumentType, tika: Tika = this.tika) {
    val config = documentType.config
    val maxSizeInBytes = config.maxSizeInMB * 1024 * 1024
    val extension = FilenameUtils.getExtension(multipartFile.originalFilename)?.lowercase()

    if (!StringUtils.hasLength(extension) || !config.allowedExtensions.contains(extension)
    ) {
      throw ValidationException(config.invalidExtensionMessage)
    }

    var detectedMimeType: String? = null
    try {
      val metadata = Metadata().apply {
        set(TikaCoreProperties.RESOURCE_NAME_KEY, multipartFile.originalFilename)
      }

      detectedMimeType = multipartFile.inputStream.use { tika.detect(it, metadata) }
    } catch (ex: Exception) {
      throw ValidationException(ValidationErrors.AdditionalDocuments.INVALID_FILE)
    }

    if (!matchesMimeType(extension!!, detectedMimeType)) {
      throw ValidationException(ValidationErrors.AdditionalDocuments.INVALID_FILE)
    }

    if (multipartFile.size > maxSizeInBytes) {
      throw MaxUploadSizeExceededException(config.maxSizeInMB)
    }
  }

  fun getFileExtension(multipartFile: InputStreamResource, originalFilename: String?, tika: Tika = this.tika): String {
    var detectedMimeType: String?
    try {
      val metadata = Metadata().apply {
        set(TikaCoreProperties.RESOURCE_NAME_KEY, originalFilename)
      }

      detectedMimeType = multipartFile.inputStream.use { tika.detect(it, metadata) }
    } catch (ex: Exception) {
      throw ValidationException(ValidationErrors.AdditionalDocuments.INVALID_FILE)
    }

    return detectedMimeType
  }

  private fun matchesMimeType(extension: String, mimeType: String): Boolean = when (extension) {
    "pdf" -> mimeType == "application/pdf"

    "png" -> mimeType == "image/png"

    "jpg", "jpeg" -> mimeType == "image/jpeg"

    "doc" -> mimeType == "application/msword"

    "docx" -> mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    else -> false
  }
}
