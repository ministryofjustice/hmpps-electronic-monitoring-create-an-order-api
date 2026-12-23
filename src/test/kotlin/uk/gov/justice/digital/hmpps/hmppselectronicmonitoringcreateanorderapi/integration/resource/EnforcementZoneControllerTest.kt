package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.resource

import com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlMatching
import org.assertj.core.api.Assertions
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus.BAD_REQUEST
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBodyList
import org.springframework.web.reactive.function.BodyInserters
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.UpdateOrderIntegrationTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.UriTestCase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.CreateAndVaryALicenceApiExtension.Companion.createAndVaryALicenceApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.HmppsDocumentManagementApiExtension.Companion.documentApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.EnforcementZoneConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.MonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.documentmanagement.DocumentUploadResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.EnforcementZoneType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FileSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.resource.validator.ValidationError
import uk.gov.justice.hmpps.kotlin.common.ErrorResponse
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

class EnforcementZoneControllerTest : UpdateOrderIntegrationTestBase() {

  private val mockStartDate = ZonedDateTime.of(
    LocalDate.now(ZoneId.of("UTC")),
    LocalTime.MIDNIGHT,
    ZoneId.of("UTC"),
  ).plusMonths(1)
  private val mockEndDate = ZonedDateTime.of(
    LocalDate.now(ZoneId.of("UTC")),
    LocalTime.NOON,
    ZoneId.of("UTC"),
  ).plusMonths(2)
  private val mockPastStartDate = ZonedDateTime.of(
    LocalDate.of(1970, 2, 1),
    LocalTime.MIDNIGHT,
    ZoneId.of("UTC"),
  )
  private val mockPastEndDate = mockPastStartDate.plusDays(1)
  private final val mockUser = "AUTH_ADM"
  override val testUris: List<UriTestCase> = listOf(
    UriTestCase(uri = "/api/orders/:orderId/enforcementZone", createValidBody = {
      mockRequestBody()
    }),
  )

  @BeforeEach
  fun setup() {
    repo.deleteAll()
  }

  @Nested
  @DisplayName("PUT /api/orders/{orderId}/enforcementZone")
  inner class UpdateEnforcementZone {

    @Test
    fun `it should return a validation error when request is not valid`() {
      val order = createOrder()

      val result = webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            """
            {
              "orderId": "${order.id}",
              "zoneType": null,
              "startDate": null,
              "endDate": null,
              "description": null,
              "duration": null,
              "zoneId": null
            }
            """.trimIndent(),

          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList(ValidationError::class.java)
        .returnResult()

      Assertions.assertThat(result.responseBody).isNotNull
      Assertions.assertThat(result.responseBody).hasSize(5)

      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("zoneType", "Enforcement zone type is required"),
      )
      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("startDate", "Enforcement zone start date is required"),
      )
      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("description", "Enforcement zone description is required"),
      )
      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("duration", "Enforcement zone duration is required"),
      )
      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("name", "Enter the name of the exclusion zone"),
      )
    }

    @Test
    fun `it should return a validation error when end date is in the past`() {
      val order = createOrder()

      val result = webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              startDate = mockPastStartDate,
              endDate = mockPastEndDate,
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList(ValidationError::class.java)
        .returnResult()

      Assertions.assertThat(result.responseBody).isNotNull
      Assertions.assertThat(result.responseBody).hasSize(1)

      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("endDate", "Enforcement zone end date must be in the future"),
      )
    }

    @Test
    fun `it should not return a validation error when start date is in the past`() {
      val order = createOrder()

      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              startDate = mockPastStartDate,
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk()
    }

    @Test
    fun `it should return a validation error when end date is before start date`() {
      val order = createOrder()

      val result = webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              startDate = mockStartDate,
              endDate = mockStartDate.minusDays(1),
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList(ValidationError::class.java)
        .returnResult()

      Assertions.assertThat(result.responseBody).isNotNull
      Assertions.assertThat(result.responseBody).hasSize(1)

      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("endDate", "End date must be after start date"),
      )
    }

    @Test
    fun `it should return a validation error when name is too long`() {
      val order = createOrder()

      val result = webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              name = "n".repeat(201),
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList<ValidationError>()
        .returnResult()

      Assertions.assertThat(result.responseBody).isNotNull
      Assertions.assertThat(result.responseBody).hasSize(1)

      Assertions.assertThat(result.responseBody!!).contains(
        ValidationError("name", "Name must be 200 characters or less"),
      )
    }

    @Test
    fun `it should create 2 enforcement zone conditions`() {
      val order = createOrder()

      // Create first enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              zoneId = 0,
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Create second enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              zoneId = 1,
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Get updated order
      val updatedOrder = getOrder(order.id)

      // Verify order state matches expected state
      Assertions.assertThat(updatedOrder.enforcementZoneConditions).hasSize(2)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions!![0].startDate).isEqualTo(mockStartDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].startDate).isEqualTo(mockStartDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].endDate).isEqualTo(mockEndDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].name).isEqualTo("MockName")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].description).isEqualTo("MockDescription")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].duration).isEqualTo("MockDuration")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].zoneId).isEqualTo(0)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[1].startDate).isEqualTo(mockStartDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[1].endDate).isEqualTo(mockEndDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[1].name).isEqualTo("MockName")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[1].description).isEqualTo("MockDescription")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[1].duration).isEqualTo("MockDuration")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[1].zoneId).isEqualTo(1)
    }

    @Test
    fun `it should create restriction zone conditions`() {
      val order = createOrder()

      // Create first enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              zoneId = 0,
              zoneType = EnforcementZoneType.RESTRICTION,
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Get updated order
      val updatedOrder = getOrder(order.id)

      // Verify order state matches expected state
      assertThat(updatedOrder.enforcementZoneConditions).hasSize(1)
      assertThat(updatedOrder.enforcementZoneConditions!![0].zoneType)
        .isEqualTo(EnforcementZoneType.RESTRICTION)
    }

    @Test
    fun `it should replace the enforcement zone condition`() {
      val order = createOrder()

      // Create first enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              duration = "ExistingDurationOld",
              description = "ExistingDescriptionOld",
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Update enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Get updated order
      val updatedOrder = getOrder(order.id)

      // Verify order state matches expected state
      Assertions.assertThat(updatedOrder.enforcementZoneConditions).hasSize(1)

      Assertions.assertThat(updatedOrder.enforcementZoneConditions!![0].name).isEqualTo("MockName")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].description).isEqualTo("MockDescription")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].duration).isEqualTo("MockDuration")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].zoneId).isEqualTo(0)

      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].startDate).isEqualTo(mockStartDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].endDate).isEqualTo(mockEndDate)
    }
  }

  @Nested
  @DisplayName("POST /api/orders/{orderId}/enforcementZone/{zoneId}/attachment")
  inner class UploadAttachment {
    @Suppress("ktlint:standard:max-line-length")
    @Test
    fun `it should return a validation error for an invalid file extension`() {
      val order = createOrder()
      val bodyBuilder = createMultiPartBodyBuilder(mockFile("filename1.txt"))

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/enforcementZone/0/attachment")
        .bodyValue(bodyBuilder.build())
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList(ErrorResponse::class.java)
        .returnResult()

      Assertions.assertThat(result.responseBody!!).contains(
        ErrorResponse(
          status = BAD_REQUEST,
          developerMessage = "Validation failure: Select a PDF, PNG, JPEG or JPG",
          userMessage = "Select a PDF, PNG, JPEG or JPG",
        ),
      )
    }

    @Test
    fun `it should return a validation error for a file that is too large`() {
      val order = createOrder()
      val bodyBuilder = createMultiPartBodyBuilder(mockFile("filename2.pdf", 11))

      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/enforcementZone/0/attachment")
        .bodyValue(bodyBuilder.build())
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList(ErrorResponse::class.java)
        .returnResult()

      Assertions.assertThat(result.responseBody!!).contains(
        ErrorResponse(
          status = BAD_REQUEST,
          developerMessage = "Maximum upload size of 10MB exceeded",
          userMessage = "File uploaded is larger than the max file size limit of 10MB",
        ),
      )
    }

    @Test
    fun `it should return an error if upload to document management api fails`() {
      val order = createOrder()
      val bodyBuilder = createMultiPartBodyBuilder(mockFile())

      // Return an error from the document api
      documentApi.stubUploadDocumentBadRequest(
        ErrorResponse(
          status = BAD_REQUEST,
          userMessage = "mock document api error",
          developerMessage = "",
        ),
      )

      // Create enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              duration = "ExistingDuration",
              description = "ExistingDescription",
              startDate = ZonedDateTime.now(ZoneId.of("UTC")).plusDays(1),
              endDate = ZonedDateTime.now(ZoneId.of("UTC")).plusDays(2),
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Upload attachment
      val result = webTestClient.post()
        .uri("/api/orders/${order.id}/enforcementZone/0/attachment")
        .bodyValue(bodyBuilder.build())
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBodyList(ErrorResponse::class.java)
        .returnResult()

      Assertions.assertThat(result.responseBody!!).contains(
        ErrorResponse(
          status = BAD_REQUEST,
          developerMessage = "",
          userMessage = "mock document api error",
        ),
      )
    }

    @Test
    fun `it should replace the enforcement zone condition and delete previous file and update last updated by`() {
      val order = createOrder()
      val bodyBuilder = createMultiPartBodyBuilder(mockFile())
      val bodyBuilder2 = createMultiPartBodyBuilder(mockFile("file-name-2.jpeg"))

      documentApi.stubDeleteDocument("(.*)")
      documentApi.stubUploadDocument(DocumentUploadResponse())

      // Create first enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              duration = "ExistingDuration",
              description = "ExistingDescription",
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Upload first attachment
      webTestClient.post()
        .uri("/api/orders/${order.id}/enforcementZone/0/attachment")
        .bodyValue(bodyBuilder.build())
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Update enforcement zone
      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      // Upload second attachment
      webTestClient.post()
        .uri("/api/orders/${order.id}/enforcementZone/0/attachment")
        .bodyValue(bodyBuilder2.build())
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      val beforeCall = OffsetDateTime.now()
      // Get updated order
      val updatedOrder = getOrder(order.id)

      // Verify order state matches expected state
      Assertions.assertThat(updatedOrder.enforcementZoneConditions).hasSize(1)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions!![0].startDate).isEqualTo(mockStartDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].endDate).isEqualTo(mockEndDate)
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].name).isEqualTo("MockName")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].description).isEqualTo("MockDescription")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].duration).isEqualTo("MockDuration")
      Assertions.assertThat(updatedOrder.enforcementZoneConditions[0].zoneId).isEqualTo(0)
      Assertions.assertThat(updatedOrder.lastUpdatedBy).isEqualTo("John Smith")
      Assertions.assertThat(updatedOrder.lastUpdatedDateTime).isNotNull
      Assertions.assertThat(updatedOrder.lastUpdatedDateTime!!.isAfter(beforeCall))

      // Verify 2 document were uploaded to the document api
      documentApi.verify(2, postRequestedFor(urlMatching("/documents/CEMO_ATTACHMENT/(.*)")))

      // Verify 1 document was deleted from the document api
      documentApi.verify(1, deleteRequestedFor(urlMatching("/documents/(.*)")))
    }

    @Test
    fun `Enforcement zone monitoring details can store monitoring start date`() {
      val order = storedOrderWithNoMonitoringConditionDateWindow()
      val earlierDate = ZonedDateTime.parse("2000-01-01T00:00:00Z")
      val laterDate = ZonedDateTime.parse("2030-01-01T00:00:00Z")

      order.monitoringConditions = MonitoringConditions(
        versionId = order.versions.first().id,
      )
      repo.save(order)

      webTestClient.put()
        .uri("/api/orders/${order.id}/enforcementZone")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
          BodyInserters.fromValue(
            mockRequestBody(
              duration = "ExistingDuration",
              description = "ExistingDescription",
              startDate = earlierDate,
              endDate = laterDate,
            ),
          ),
        )
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk

      val updatedOrder = getOrder(order.id)
      assertThat(
        updatedOrder.enforcementZoneConditions!!.first().startDate!!.toInstant(),
      ).isEqualTo(earlierDate.toInstant())
      assertThat(updatedOrder.enforcementZoneConditions.first().endDate!!.toInstant()).isEqualTo(laterDate.toInstant())
      assertThat(updatedOrder.monitoringConditions!!.startDate!!.toInstant()).isEqualTo(earlierDate.toInstant())
      assertThat(updatedOrder.monitoringConditions.endDate!!.toInstant()).isEqualTo(laterDate.toInstant())
    }
  }

  @Nested
  @DisplayName("GET /api/orders/{orderId}/enforcementZone/{zoneId}/raw")
  inner class DownloadEnforcementZoneFile {

    private fun storedOrderWithZone(configure: EnforcementZoneConditions.() -> Unit = {}): Order {
      val order = storedOrderWithNoMonitoringConditionDateWindow()
      order.enforcementZoneConditions.add(
        EnforcementZoneConditions(
          versionId = order.getCurrentVersion().id,
          zoneType = EnforcementZoneType.EXCLUSION,
          startDate = mockStartDate,
          zoneId = 5,
        ).apply(configure),
      )
      return repo.save(order)
    }

    @Test
    fun `it should return the image from CVL for a zone with a CVL file`() {
      val expected = this::class.java.getResourceAsStream("/__files/image.jpeg")!!.use { it.readBytes() }
      val order = storedOrderWithZone {
        fileSource = FileSource.CVL
        licenceId = "10"
      }
      createAndVaryALicenceApi.stubGetImageUpload("10", "5", "image.jpeg", "image/jpeg")

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}/enforcementZone/5/raw")
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk
        .expectHeader()
        .contentType(MediaType.IMAGE_JPEG)
        .expectBody(ByteArray::class.java)
        .returnResult()

      assertThat(result.responseBody).isEqualTo(expected)
    }

    @Test
    fun `it should return`() {
      val expected = this::class.java.getResourceAsStream("/__files/image.jpeg")!!.use { it.readBytes() }
      val order = storedOrderWithZone {
        fileSource = FileSource.CVL
        licenceId = "10"
      }
      createAndVaryALicenceApi.stubGetImageUpload("10", "5", "image.jpeg", "")

      val result = webTestClient.get()
        .uri("/api/orders/${order.id}/enforcementZone/5/raw")
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk
        .expectHeader()
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .expectBody(ByteArray::class.java)
        .returnResult()

      assertThat(result.responseBody).isEqualTo(expected)
    }

    @Test
    fun `it should return the file from the document api for a zone without a file source`() {
      val fileId = UUID.randomUUID()
      val order = storedOrderWithZone {
        this.fileId = fileId
        fileName = "map.jpeg"
      }
      documentApi.stubGetDocument(fileId.toString())

      webTestClient.get()
        .uri("/api/orders/${order.id}/enforcementZone/5/raw")
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isOk
        .expectHeader()
        .contentType(MediaType.IMAGE_JPEG)
        .expectHeader()
        .valueMatches("Content-Disposition", ".*map\\.jpeg.*")
    }

    @Test
    fun `it should return not found when the zone has no file`() {
      val order = storedOrderWithZone()

      webTestClient.get()
        .uri("/api/orders/${order.id}/enforcementZone/5/raw")
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isNotFound
    }

    @Test
    fun `it should return not found when the zone does not exist`() {
      val order = createOrder()

      webTestClient.get()
        .uri("/api/orders/${order.id}/enforcementZone/99/raw")
        .headers(setAuthorisation(mockUser))
        .exchange()
        .expectStatus()
        .isNotFound
    }
  }

  fun mockRequestBody(
    startDate: ZonedDateTime? = mockStartDate,
    endDate: ZonedDateTime? = mockEndDate,
    name: String? = "MockName",
    description: String? = "MockDescription",
    duration: String? = "MockDuration",
    zoneId: Int? = 0,
    zoneType: EnforcementZoneType? = EnforcementZoneType.EXCLUSION,
  ): String = """
      {
        "zoneType": "$zoneType",
        "startDate": "$startDate",
        "endDate": "$endDate",
        "name": "$name",
        "description": "$description",
        "duration": "$duration",
        "zoneId": $zoneId
      }
  """.trimIndent()
}
