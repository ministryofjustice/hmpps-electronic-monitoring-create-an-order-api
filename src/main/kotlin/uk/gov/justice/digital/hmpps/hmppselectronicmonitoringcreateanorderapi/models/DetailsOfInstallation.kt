package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.OrderVersion
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.converter.ArrayToStringConverter
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.models.enums.YesNoUnknown
import java.util.UUID

@Entity
@Table(name = "DETAILS_OF_INSTALLATION")
data class DetailsOfInstallation(
  @Id
  @Column(name = "ID", nullable = false, unique = true)
  val id: UUID = UUID.randomUUID(),

  @Column(name = "VERSION_ID", nullable = false, unique = true)
  val versionId: UUID,

  @Convert(converter = ArrayToStringConverter::class)
  @Column(name = "RISK_CATEGORY", nullable = true)
  var riskCategory: Array<String>? = null,

  @Column(name = "RISK_DETAILS", nullable = true, length = 500)
  var riskDetails: String? = "",

  @Column(name = "GENDER_RISK_DETAILS", nullable = true)
  var genderRiskDetails: String? = "",

  @Schema(hidden = true)
  @OneToOne
  @JoinColumn(name = "VERSION_ID", updatable = false, insertable = false)
  private val version: OrderVersion? = null,

  @Enumerated(EnumType.STRING)
  @Column(name = "RISK_CHECK", nullable = true)
  var riskCheck: YesNoUnknown? = null,
)
