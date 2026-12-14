package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.CorePersonRecordApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client.CreateAndVaryALicenceApi
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.exception.BadRequestException
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.CorePersonRecord
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.dto.GetCorePersonDetailsResponse
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.Gender
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.LicenceConditionMapper
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.external.createAndVaryALicence.LicenceSummary
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.interfaces.MonitoringCondition
import java.util.UUID

@Service
class DeviceWearerDetailsService(
  private val webClient: CorePersonRecordApi,
  private val createAndVaryALicenceApi: CreateAndVaryALicenceApi,
  private val licenceConditionMapper: LicenceConditionMapper,
  private val monitoringConditionsService: MonitoringConditionsService,
  private val featureFlags: FeatureFlags,
) : OrderSectionServiceBase() {
  fun storeDetails(organisationSearchId: String, orderId: UUID, username: String) {
    val normalisedOrganisationSearchId = normaliseOrganisationSearchId(organisationSearchId)

    val order = this.findEditableOrder(orderId, username)
    val identifierType = resolveIdentifierType(
      order.interestedParties?.notifyingOrganisation,
      normalisedOrganisationSearchId,
    )
    val record = fetchPersonRecord(identifierType, normalisedOrganisationSearchId, order.versionId)
    record.deviceWearer?.let { deviceWearer ->
      if (deviceWearer.gender.isNullOrBlank()) {
        deviceWearer.gender = Gender.NOT_ABLE_TO_PROVIDE_THIS_INFORMATION.name
      }
    }
    order.deviceWearer = record.deviceWearer
    order.addresses.addAll(record.addresses)
    order.contactDetails = record.contactDetails

    if (featureFlags.cvlIntegrationEnabled) {
      try {
        val licenceSummary = fetchCvlRecord(identifierType, normalisedOrganisationSearchId)
        val licence = licenceSummary?.let { createAndVaryALicenceApi.getLicenceConditions(it.id) }
        if (licence != null) {
          val monitoringConditions: List<MonitoringCondition> = licenceConditionMapper.map(licence, order.versionId)
          order.cvlLicenceApproval = licenceSummary.approvedDateTime
          monitoringConditionsService.applyImportedConditions(order, monitoringConditions)
        }
      } catch (e: BadRequestException) {
        log.debug("Failed to fetch licence conditions.", e)
      }
    }

    orderRepo.save(order)
  }

  fun getDetailsOverview(organisationSearchId: String, orderId: UUID, username: String): GetCorePersonDetailsResponse {
    val normalisedOrganisationSearchId = normaliseOrganisationSearchId(organisationSearchId)
    val order = this.findEditableOrder(orderId, username)
    val identifierType = resolveIdentifierType(
      order.interestedParties?.notifyingOrganisation,
      normalisedOrganisationSearchId,
    )
    val details = fetchPersonRecord(identifierType, normalisedOrganisationSearchId, order.versionId)

    return GetCorePersonDetailsResponse(
      firstName = details.deviceWearer?.firstName,
      lastName = details.deviceWearer?.lastName,
      dateOfBirth = details.deviceWearer?.dateOfBirth,
      organisationSearchId = normalisedOrganisationSearchId,
    )
  }

  private fun resolveIdentifierType(notifyingOrganisation: String?, organisationSearchId: String): IdentifierType =
    when (notifyingOrganisation) {
      NotifyingOrganisationDDv5.PRISON.name, NotifyingOrganisationDDv5.YOUTH_CUSTODY_SERVICE.name ->
        IdentifierType.PRISON_NUMBER

      NotifyingOrganisationDDv5.PROBATION.name -> if (PRISON_NUMBER_PATTERN.matches(organisationSearchId)) {
        IdentifierType.PRISON_NUMBER
      } else {
        IdentifierType.CRN
      }

      else -> throw BadRequestException(
        "Notifying organisation $notifyingOrganisation is unsupported for Core Person Record lookup",
      )
    }

  private fun fetchPersonRecord(
    identifierType: IdentifierType,
    organisationSearchId: String,
    versionId: UUID,
  ): CorePersonRecord = when (identifierType) {
    IdentifierType.PRISON_NUMBER -> webClient.getPersonByPrisonNumber(organisationSearchId, versionId)
    IdentifierType.CRN -> webClient.getPersonByCrn(organisationSearchId, versionId)
  }

  private fun fetchCvlRecord(identifierType: IdentifierType, organisationSearchId: String): LicenceSummary? =
    when (identifierType) {
      IdentifierType.PRISON_NUMBER ->
        createAndVaryALicenceApi.getLicenceByPrisonNumber(organisationSearchId.uppercase())
      IdentifierType.CRN -> createAndVaryALicenceApi.getLicenceByCrn(organisationSearchId)
    }

  private fun normaliseOrganisationSearchId(organisationSearchId: String): String {
    val trimmedOrganisationSearchId = organisationSearchId.trim()
    if (trimmedOrganisationSearchId.isBlank()) {
      throw BadRequestException("organisationSearchId must not be blank")
    }

    return trimmedOrganisationSearchId
  }

  private enum class IdentifierType {
    PRISON_NUMBER,
    CRN,
  }

  private companion object {
    val PRISON_NUMBER_PATTERN = Regex("[A-Z][0-9]{4}[A-Z]{2}", RegexOption.IGNORE_CASE)
    private val log = LoggerFactory.getLogger(this::class.java)
  }
}
