package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.model.fms

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.test.context.ActiveProfiles
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.config.FeatureFlags
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.model.OrderTestBase
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.ContactDetails
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.DetailsOfInstallation
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.Mappa
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.AddressType
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.DataDictionaryVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.FmsOrderSource
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MappaCategory
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.MappaLevel
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.NotifyingOrganisationDDv5
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.fromOrder
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.toDeviceWearer
import java.time.ZonedDateTime
import java.util.UUID
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.fms.DeviceWearer as FmsDeviceWearer

@ActiveProfiles("test")
class DeviceWearerTest : OrderTestBase() {
  private val featureFlags = FeatureFlags(ddV6CourtMappings = false, dataDictionaryVersion = DataDictionaryVersion.DDV6)
  private val dataSource = FmsOrderSource.CEMO

  @ParameterizedTest
  @CsvSource(
    "1970-05-02T23:00:00Z, 1970-05-02",
    "1990-07-01T23:30:00Z, 1990-07-01",
    "1990-07-01T00:00:00+01:00[Europe/London], 1990-07-01",
    "1990-01-01T00:00:00Z, 1990-01-01",
    "1990-07-01T00:00:00+10:00, 1990-07-01",
  )
  fun `It should send the stored DOB calendar date without converting to British time`(
    storedDateOfBirth: String,
    expectedDateOfBirth: String,
  ) {
    val order = createOrder(
      deviceWearer = createDeviceWearer(dateOfBirth = ZonedDateTime.parse(storedDateOfBirth)),
    )

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.dateOfBirth).isEqualTo(expectedDateOfBirth)
  }

  @ParameterizedTest
  @ValueSource(strings = ["1990-01-01", "1990-07-01", "1970-01-01", "1970-05-03"])
  fun `It should preserve date-only DOB on an in-memory FMS round trip`(dateOfBirth: String) {
    val deviceWearer = FmsDeviceWearer(dateOfBirth = dateOfBirth).toDeviceWearer(UUID.randomUUID())
    val order = createOrder(deviceWearer = deviceWearer)

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.dateOfBirth).isEqualTo(dateOfBirth)
  }

  @Test
  fun `It should send a blank DOB when none is stored`() {
    val order = createOrder()
    order.deviceWearer?.dateOfBirth = null

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.dateOfBirth).isEmpty()
  }

  @Test
  fun `It should map primary address to Serco`() {
    val mockAddress = createAddress(
      addressLine1 = "Primary Line 1",
      addressLine2 = "Primary Line 2",
      addressLine3 = "Primary Line 3",
      addressLine4 = "Primary Line 4",
      postcode = "Primary Post code",
      addressType = AddressType.PRIMARY,
    )
    val order = createOrder(
      addresses = mutableListOf(mockAddress),
    )

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.address1).isEqualTo(mockAddress.addressLine1)
    assertThat(fmsDeviceWearer.address2).isEqualTo(mockAddress.addressLine2)
    assertThat(fmsDeviceWearer.address3).isEqualTo(mockAddress.addressLine3)
    assertThat(fmsDeviceWearer.address4).isEqualTo(mockAddress.addressLine4)
    assertThat(fmsDeviceWearer.addressPostCode).isEqualTo(mockAddress.postcode)
  }

  @Test
  fun `It should map secondary address to Serco`() {
    val primaryAddress = createAddress(
      addressLine1 = "Primary Line 1",
      addressLine2 = "Primary Line 2",
      addressLine3 = "Primary Line 3",
      addressLine4 = "Primary Line 4",
      postcode = "Primary Post code",
      addressType = AddressType.PRIMARY,
    )
    val mockAddress = createAddress(
      addressLine1 = "Secondary Line 1",
      addressLine2 = "Secondary Line 2",
      addressLine3 = "Secondary Line 3",
      addressLine4 = "Secondary Line 4",
      postcode = "Secondary Post code",
      addressType = AddressType.SECONDARY,
    )
    val order = createOrder(
      addresses = mutableListOf(primaryAddress, mockAddress),
    )

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.secondaryAddress1).isEqualTo(mockAddress.addressLine1)
    assertThat(fmsDeviceWearer.secondaryAddress2).isEqualTo(mockAddress.addressLine2)
    assertThat(fmsDeviceWearer.secondaryAddress3).isEqualTo(mockAddress.addressLine3)
    assertThat(fmsDeviceWearer.secondaryAddress4).isEqualTo(mockAddress.addressLine4)
    assertThat(fmsDeviceWearer.secondaryAddressPostCode).isEqualTo(mockAddress.postcode)
  }

  @Test
  fun `It should map tertiary address to Serco`() {
    val primaryAddress = createAddress(
      addressLine1 = "Primary Line 1",
      addressLine2 = "Primary Line 2",
      addressLine3 = "Primary Line 3",
      addressLine4 = "Primary Line 4",
      postcode = "Primary Post code",
      addressType = AddressType.PRIMARY,
    )
    val mockAddress = createAddress(
      addressLine1 = "TERTIARY Line 1",
      addressLine2 = "TERTIARY Line 2",
      addressLine3 = "TERTIARY Line 3",
      addressLine4 = "TERTIARY Line 4",
      postcode = "TERTIARY Post code",
      addressType = AddressType.TERTIARY,
    )
    val order = createOrder(
      addresses = mutableListOf(primaryAddress, mockAddress),
    )

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.tertiaryAddress1).isEqualTo(mockAddress.addressLine1)
    assertThat(fmsDeviceWearer.tertiaryAddress2).isEqualTo(mockAddress.addressLine2)
    assertThat(fmsDeviceWearer.tertiaryAddress3).isEqualTo(mockAddress.addressLine3)
    assertThat(fmsDeviceWearer.tertiaryAddress4).isEqualTo(mockAddress.addressLine4)
    assertThat(fmsDeviceWearer.tertiaryAddressPostCode).isEqualTo(mockAddress.postcode)
  }

  @ParameterizedTest(name = "it should map saved sex values to Serco - {0} -> {1}")
  @MethodSource("sexValues")
  fun `It should map correctly map saved sex values to Serco`(savedValue: String, mappedValue: String) {
    val order = createOrder(
      deviceWearer = createDeviceWearer(sex = savedValue),
    )
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.sex).isEqualTo(mappedValue)
  }

  @ParameterizedTest(name = "it should map saved gender values to Serco - {0} -> {1}")
  @MethodSource("genderValues")
  fun `It should map correctly map saved gender values to Serco`(savedValue: String, mappedValue: String) {
    val order = createOrder(
      deviceWearer = createDeviceWearer(gender = savedValue),
    )
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.genderIdentity).isEqualTo(mappedValue)
  }

  @ParameterizedTest(name = "it should map saved risk category values to Serco - {0} -> {1}")
  @MethodSource("getRiskCategories")
  fun `It should map correctly map saved risk category values to Serco`(savedValue: String, mappedValue: String) {
    val order = createOrder(
      deviceWearer = createDeviceWearer(),
      installationAndRisk = createInstallationAndRisk(riskCategory = savedValue),
    )
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.riskCategory!!.first().category).isEqualTo(mappedValue)
  }

  @Test
  fun `It should not map risk category to serco when risk category is NO_RISK`() {
    val order = createOrder(
      deviceWearer = createDeviceWearer(),
      installationAndRisk = createInstallationAndRisk(riskCategory = "NO_RISK"),
    )
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.riskCategory!!.count()).isEqualTo(0)
  }

  @ParameterizedTest(name = "it should not map {0} to serco")
  @ValueSource(strings = ["NO_RISK_AT_ADDRESS", "RISK_AT_ADDRESS_UNKNOWN"])
  fun `It should not map address-only risk categories to serco`(riskCategory: String) {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )
    order.installationAndRisk = null
    order.detailsOfInstallation = DetailsOfInstallation(
      versionId = order.getCurrentVersion().id,
      riskCategory = arrayOf(riskCategory),
    )

    val ddv6Flags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, ddv6Flags, dataSource)

    assertThat(fmsDeviceWearer.riskCategory).isEmpty()
  }

  @ParameterizedTest(name = "it should only map real risks to serco when {0} is also selected")
  @ValueSource(strings = ["NO_RISK_AT_ADDRESS", "RISK_AT_ADDRESS_UNKNOWN"])
  fun `It should filter address-only risk categories from mixed selections`(riskCategory: String) {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )
    order.installationAndRisk = null
    order.detailsOfInstallation = DetailsOfInstallation(
      versionId = order.getCurrentVersion().id,
      riskCategory = arrayOf("THREATS_OF_VIOLENCE", riskCategory),
    )

    val ddv6Flags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, ddv6Flags, dataSource)

    assertThat(fmsDeviceWearer.riskCategory!!.map { it.category }).containsExactly("Threats of Violence")
  }

  @Test
  fun `It should not send NO_LISTED_CONDITION option to Serco`() {
    val order = createOrder(
      deviceWearer = createDeviceWearer(disabilities = "NO_LISTED_CONDITION"),
    )
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.disability!!.count()).isEqualTo(0)
  }

  @Test
  fun `It should map cepr correctly and not map it to home office reference number`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(
        homeOfficeReferenceNumber = "",
        complianceAndEnforcementPersonReference = "CC123",
      ),
      interestedParties = createInterestedParty(
        notifyingOrganisation = NotifyingOrganisationDDv5.HOME_OFFICE.name,
      ),
    )
    val ddv6EnabledFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, ddv6EnabledFlags, dataSource)

    assertThat(fmsDeviceWearer.homeOfficeReferenceNumber).isEqualTo("")
    assertThat(fmsDeviceWearer.complianceAndEnforcementPersonReference).isEqualTo("CC123")
  }

  @Test
  fun `It should map home office reference number as blank string and not map from cepr`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(
        homeOfficeReferenceNumber = "CC123",
        complianceAndEnforcementPersonReference = "DD123",
      ),
      interestedParties = createInterestedParty(
        notifyingOrganisation = NotifyingOrganisationDDv5.HOME_OFFICE.name,
      ),
    )
    val ddv6EnabledFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, ddv6EnabledFlags, dataSource)

    assertThat(fmsDeviceWearer.homeOfficeReferenceNumber).isEqualTo("")
  }

  @ParameterizedTest(name = "it should map saved disability values to Serco - {0} -> {1}")
  @MethodSource("disabilityValues")
  fun `It should map correctly map saved disability values to Serco`(savedValue: String, mappedValue: String) {
    val order = createOrder(
      deviceWearer = createDeviceWearer(disabilities = savedValue),
    )
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.disability!!.first().disability).isEqualTo(mappedValue)
  }

  @Test
  fun `It should map personal identity fields to Serco`() {
    val order = createOrder(
      deviceWearer = createDeviceWearer(
        nationalInsuranceNumber = "AB123456C",
        religion = "Christianity",
        nationality = "British",
        ethnicity = "White",
      ),
    )

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.nationalInsuranceNumber).isEqualTo("AB123456C")
    assertThat(fmsDeviceWearer.religion).isEqualTo("Christianity")
    assertThat(fmsDeviceWearer.nationality).isEqualTo("British")
    assertThat(fmsDeviceWearer.ethnicity).isEqualTo("White")
  }

  @Test
  fun `It should map risk data from detailsOfInstallation`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )

    order.installationAndRisk = null

    order.detailsOfInstallation =
      DetailsOfInstallation(
        versionId = order.getCurrentVersion().id,
        riskDetails = "History of violence",
        riskCategory = arrayOf("THREATS_OF_VIOLENCE"),
      )

    val featureFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.riskDetails).isEqualTo("History of violence")
    assertThat(fmsDeviceWearer.riskCategory).isNotNull
    assertThat(fmsDeviceWearer.riskCategory).hasSize(1)
    assertThat(fmsDeviceWearer.riskCategory!!.first().category).isEqualTo("Threats of Violence")
  }

  @Test
  fun `It should merge genderRiskDetails and riskDetails when both are present`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )

    order.installationAndRisk = null

    order.detailsOfInstallation =
      DetailsOfInstallation(
        versionId = order.getCurrentVersion().id,
        riskDetails = "some risk details",
        genderRiskDetails = "women",
      )

    val featureFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(
      fmsDeviceWearer.riskDetails,
    ).isEqualTo("Risk to gender: women Additional risk details: some risk details")
  }

  @Test
  fun `It should only send genderRiskDetails when riskDetails is blank`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )

    order.detailsOfInstallation =
      DetailsOfInstallation(
        versionId = order.getCurrentVersion().id,
        riskDetails = "",
        genderRiskDetails = "women",
      )

    val featureFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.riskDetails).isEqualTo("Risk to gender: women")
  }

  @Test
  fun `It should only send riskDetails as is when genderRiskDetails is blank`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )

    order.detailsOfInstallation =
      DetailsOfInstallation(
        versionId = order.getCurrentVersion().id,
        riskDetails = "some details",
        genderRiskDetails = "",
      )

    val featureFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.riskDetails).isEqualTo("some details")
  }

  @Test
  fun `It should send contact number when phone number available is true and contact number provided`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )

    order.contactDetails =
      ContactDetails(
        versionId = order.getCurrentVersion().id,
        phoneNumberAvailable = true,
        contactNumber = "01234567890",
      )

    val featureFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.phoneNumber).isEqualTo("00441234567890")
  }

  @Test
  fun `It should send contact number when phone number available is null`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )

    order.contactDetails =
      ContactDetails(
        versionId = order.getCurrentVersion().id,
        phoneNumberAvailable = null,
        contactNumber = "01234567890",
      )

    val featureFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.phoneNumber).isEqualTo("00441234567890")
  }

  @Test
  fun `It should not send stale contact number when phone number available is false even if contact number provided`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
      deviceWearer = createDeviceWearer(),
    )

    order.contactDetails =
      ContactDetails(
        versionId = order.getCurrentVersion().id,
        phoneNumberAvailable = false,
        contactNumber = "01234567890",
      )

    val featureFlags = FeatureFlags(dataDictionaryVersion = DataDictionaryVersion.DDV6, ddV6CourtMappings = true)
    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.phoneNumber).isNull()
  }

  @Test
  fun `It should map mappa category correctly for serco`() {
    val order = createOrder(
      dataDictionaryVersion = DataDictionaryVersion.DDV6,
    )

    order.mappa = Mappa(
      versionId = order.getCurrentVersion().id,
      level = MappaLevel.MAPPA_ONE,
      category = MappaCategory.CATEGORY_ONE,
      isMappa = YesNoUnknown.YES,
    )

    val fmsDeviceWearer = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(fmsDeviceWearer.mappaCaseType).isEqualTo("Category 1")
    assertThat(fmsDeviceWearer.mappa).isEqualTo("MAPPA 1")
  }

  @Test
  fun `It should map all names`() {
    val order =
      createOrder(deviceWearer = createDeviceWearer(firstName = "First", middleName = "Middle", lastName = "Last"))

    val result = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(result.firstName).isEqualTo("First")
    assertThat(result.middleName).isEqualTo("Middle")
    assertThat(result.lastName).isEqualTo("Last")
  }

  @Test
  fun `It should map defendant id`() {
    val order = createOrder(
      deviceWearer = createDeviceWearer(defendantId = "defendant-id"),
    )

    val result = FmsDeviceWearer.fromOrder(order, featureFlags, dataSource)

    assertThat(result.defendantId).isEqualTo("defendant-id")
  }

  companion object {
    @JvmStatic
    fun sexValues() = listOf(
      Arguments.of("MALE", "Male"),
      Arguments.of("FEMALE", "Female"),
      Arguments.of("PREFER_NOT_TO_SAY", "Prefer Not to Say"),
      Arguments.of("UNKNOWN", "Prefer Not to Say"),
    )

    @JvmStatic
    fun genderValues() = listOf(
      Arguments.of("MALE", "Male"),
      Arguments.of("FEMALE", "Female"),
      Arguments.of("NON_BINARY", "Non-Binary"),
      Arguments.of("PREFER_TO_SELF_DESCRIBE", "Prefer to self-describe"),
      Arguments.of("NOT_ABLE_TO_PROVIDE_THIS_INFORMATION", ""),
    )

    @JvmStatic
    fun getRiskCategories() = listOf(
      Arguments.of("THREATS_OF_VIOLENCE", "Threats of Violence"),
      Arguments.of("SEXUAL_OFFENCES", "Sexual Offences"),
      Arguments.of("RISK_TO_GENDER", "Risk to Specific Gender"),
      Arguments.of("RACIAL_ABUSE_OR_THREATS", "Racial Abuse or Threats"),
      Arguments.of("DIVERSITY_CONCERNS", "Diversity Concerns (mental health issues, learning difficulties etc.)"),
      Arguments.of("DANGEROUS_ANIMALS", "Dangerous Dogs/Pets at Premises"),
      Arguments.of("IOM", "Device Wearer managed through IOM?"),
      Arguments.of("SAFEGUARDING_ISSUE", "Safeguarding Issues"),
      Arguments.of("SAFEGUARDING_ADULT", "Safeguarding Adult"),
      Arguments.of("SAFEGUARDING_CHILD", "Safeguarding Child"),
      Arguments.of("SAFEGUARDING_DOMESTIC_ABUSE", "Safeguarding Domestic Abuse"),
      Arguments.of("OTHER_OCCUPANTS", "Other occupants who pose a risk to staff"),
      Arguments.of("OTHER_RISKS", "Other known Risks"),
      Arguments.of("HOMOPHOBIC_VIEWS", "Evidence known to the Device Wearer having homophobic views"),
      Arguments.of("UNDER_18", "Under 18 living at property"),
    )

    @JvmStatic
    fun disabilityValues() = listOf(
      Arguments.of("VISION", "Vision"),
      Arguments.of("HEARING", "Hearing"),
      Arguments.of("MOBILITY", "Mobility"),
      Arguments.of("DEXTERITY", "Dexterity"),
      Arguments.of("SKIN_CONDITION", "Skin Condition"),
      Arguments.of("LEARNING_UNDERSTANDING_CONCENTRATING", "Learning, understanding or concentrating"),
      Arguments.of("MEMORY", "Memory"),
      Arguments.of("MENTAL_HEALTH", "Mental health"),
      Arguments.of("STAMINA_BREATHING_FATIGUE", "Stamina or breathing or fatigue"),
      Arguments.of("SOCIAL_BEHAVIOURAL", "Socially or behaviourally"),
      Arguments.of("OTHER", "Other"),
      Arguments.of("NONE", "None of the above"),
      Arguments.of("PREFER_NOT_TO_SAY", "Prefer Not to Say"),
    )
  }
}
