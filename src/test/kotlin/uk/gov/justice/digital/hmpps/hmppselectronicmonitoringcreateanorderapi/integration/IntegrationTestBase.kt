package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.core.io.ByteArrayResource
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.client.MultipartBodyBuilder
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.web.reactive.function.BodyInserters
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.CorePersonRecordApiExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.CreateAndVaryALicenceApiExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.HmppsAuthApiExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.HmppsAuthApiExtension.Companion.hmppsAuth
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.HmppsDocumentManagementApiExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.ManageUserApiExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoAuthMockServerExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.integration.wiremock.SercoMockApiExtension
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.MonitoringConditions
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Order
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.OrderVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.OrderDto
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.OrderStatus
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.RequestType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.repository.OrderRepository
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.FeatureFlagService
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.utilities.JwtAuthorisationHelperWithUserFullName
import java.time.ZonedDateTime
import java.util.*
import kotlin.collections.listOf

@ExtendWith(
  HmppsAuthApiExtension::class,
  HmppsDocumentManagementApiExtension::class,
  SercoAuthMockServerExtension::class,
  SercoMockApiExtension::class,
  ManageUserApiExtension::class,
  CorePersonRecordApiExtension::class,
  CreateAndVaryALicenceApiExtension::class,
)
@SpringBootTest(
  webEnvironment = RANDOM_PORT,
  properties = ["hmpps.test.jwt-helper-enabled=false"],
)
@ActiveProfiles("test")
@AutoConfigureWebTestClient
abstract class IntegrationTestBase {
  @Autowired
  lateinit var repo: OrderRepository

  @Autowired
  protected lateinit var webTestClient: WebTestClient

  @Autowired
  protected lateinit var jwtAuthHelper: JwtAuthorisationHelperWithUserFullName

  @MockitoBean
  protected lateinit var featureFlagService: FeatureFlagService

  @BeforeEach
  fun enableGetApiFeatureFlag() {
    whenever(featureFlagService.isGetApiEnabled()).thenReturn(true)
  }

  protected val testUser = "AUTH_ADM"

  internal fun setAuthorisation(
    username: String? = testUser,
    roles: List<String> = listOf("ROLE_EM_CEMO__CREATE_ORDER"),
    scopes: List<String> = listOf("read"),
    userFullName: String? = "John Smith",
    clientId: String? = "test-client-id",
  ): (
    HttpHeaders,
  ) -> Unit = jwtAuthHelper.setAuthorisationHeader(
    username = username,
    scope = scopes,
    roles = roles,
    userFullName = userFullName,
    clientId = clientId,
  )

  internal fun setAuthorisationWithoutUsername(
    roles: List<String> = listOf("ROLE_EM_CEMO__CREATE_ORDER"),
    scopes: List<String> = listOf("read"),
  ): (HttpHeaders) -> Unit = jwtAuthHelper.setAuthorisationHeader(scope = scopes, roles = roles, clientId = null)

  protected fun stubPingWithResponse(status: Int) {
    hmppsAuth.stubHealthPing(status)
  }

  fun mockFile(fileName: String? = "file-name.jpeg", sizeInMB: Int? = 1): MockMultipartFile {
    val extension = fileName!!.split('.').last()
    val testFileContent: ByteArray = if (sizeInMB != null) {
      createFileContent(extension, sizeInMB)
    } else {
      "Test file content".toByteArray()
    }

    return MockMultipartFile(
      "file",
      fileName,
      MediaType.IMAGE_JPEG_VALUE,
      testFileContent,
    )
  }

  fun createFileContent(extension: String, sizeInMB: Int): ByteArray = when (extension.lowercase()) {
    "pdf" -> byteArrayOf(
      0x25,
      0x50,
      0x44,
      0x46,
      0x2D,
    ) + ByteArray(sizeInMB * 1024 * 1024)

    "png" -> byteArrayOf(
      0x89.toByte(),
      0x50,
      0x4E,
      0x47,
      0x0D,
      0x0A,
      0x1A,
      0x0A,
    ) + ByteArray(sizeInMB * 1024 * 1024)

    "jpg", "jpeg" -> byteArrayOf(
      0xFF.toByte(),
      0xD8.toByte(),
      0xFF.toByte(),
    ) + ByteArray(sizeInMB * 1024 * 1024)

    "doc" -> byteArrayOf(
      0xD0.toByte(),
      0xCF.toByte(),
      0x11.toByte(),
      0xE0.toByte(),
    ) + ByteArray(sizeInMB * 1024 * 1024)

    "docx" -> byteArrayOf(
      0x50,
      0x4B,
      0x03,
      0x04,
    ) + ByteArray(sizeInMB * 1024 * 1024)

    else -> ByteArray(sizeInMB * 1024 * 1024)
  }

  fun createMultiPartBodyBuilder(multiPartFile: MockMultipartFile): MultipartBodyBuilder {
    val builder = MultipartBodyBuilder()

    builder.part("file", ByteArrayResource(multiPartFile.bytes))
      .header("Content-Disposition", "form-data; name=file; filename=${multiPartFile.originalFilename}")

    return builder
  }

  fun createOrder(username: String? = testUser): OrderDto = webTestClient.post()
    .uri("/api/orders")
    .headers(setAuthorisation(username))
    .exchange()
    .expectStatus()
    .isOk
    .returnResult(OrderDto::class.java)
    .responseBody.blockFirst()!!

  fun createVariation(username: String? = testUser): OrderDto = webTestClient.post()
    .uri("/api/orders")
    .contentType(MediaType.APPLICATION_JSON)
    .body(
      BodyInserters.fromValue(
        """
            {
              "type": "VARIATION"
            }
        """.trimIndent(),
      ),
    )
    .headers(setAuthorisation(username))
    .exchange()
    .expectStatus()
    .isOk
    .returnResult(OrderDto::class.java)
    .responseBody.blockFirst()!!

  fun createStoredOrder(
    orderId: UUID = UUID.randomUUID(),
    username: String = testUser,
    status: OrderStatus = OrderStatus.IN_PROGRESS,
    type: RequestType = RequestType.REQUEST,
    dataDictionaryVersion: DataDictionaryVersion = DataDictionaryVersion.DDV4,
    submittedBy: String? = null,
    submittedByEmail: String? = null,
  ): Order {
    val order = Order(
      id = orderId,
      versions = mutableListOf(
        OrderVersion(
          orderId = orderId,
          status = status,
          type = type,
          username = username,
          dataDictionaryVersion = dataDictionaryVersion,
          submittedBy = submittedBy,
          submittedByEmail = submittedByEmail,
        ),
      ),
    )
    return repo.save(order)
  }

  fun createSubmittedOrder(
    type: RequestType = RequestType.REQUEST,
    dataDictionaryVersion: DataDictionaryVersion = DataDictionaryVersion.DDV4,
    submittedByEmail: String? = null,
  ): Order = createStoredOrder(
    status = OrderStatus.SUBMITTED,
    dataDictionaryVersion = dataDictionaryVersion,
    submittedBy = "Test User",
    submittedByEmail = submittedByEmail,
  )

  fun createSubmittedVariation() = createSubmittedOrder(RequestType.VARIATION)

  fun getOrder(id: UUID) = webTestClient.get()
    .uri("/api/orders/$id")
    .headers(setAuthorisation(testUser))
    .exchange()
    .expectStatus()
    .isOk
    .expectBody(OrderDto::class.java)
    .returnResult()
    .responseBody!!

  fun storedOrderWithNoMonitoringConditionDateWindow(
    startDate: ZonedDateTime? = ZonedDateTime.now(),
    endDate: ZonedDateTime? = null,
  ): Order {
    val order = createStoredOrder()
    order.monitoringConditions = MonitoringConditions(id = order.id, versionId = order.versionId)
    order.monitoringConditions!!.startDate = startDate
    order.monitoringConditions!!.endDate = endDate
    return repo.save(order)
  }

  fun storedMonitoringOrderStartDate(orderId: UUID): ZonedDateTime? =
    repo.findById(orderId).orElseThrow().monitoringConditions!!.startDate
}
