package com.tasbi_master.app.core.policy

import androidx.annotation.StringRes
import com.tasbi_master.app.R

/**
 * One titled section of a legal document.
 *
 * Both fields point at string resources, so the text follows the app language
 * (English or Bengali) without duplicating copy in Kotlin.
 */
data class LegalSection(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int
)

/**
 * A localized legal document assembled from string resources.
 *
 * Documents are data only. No screen renders them yet; About and Settings stay
 * unchanged until the dedicated policy screens are scheduled.
 */
data class LegalDocument(
    @param:StringRes val titleRes: Int,
    @param:StringRes val summaryRes: Int,
    @param:StringRes val lastUpdatedRes: Int,
    val sections: List<LegalSection>
)

/**
 * Single source of truth for the app's legal copy.
 *
 * The text lives in `res/values/legal.xml` (English) and
 * `res/values-bn/legal.xml` (Bengali). Rendering is intentionally left to the
 * caller, so it can use `stringResource(section.titleRes)` and
 * `stringResource(section.bodyRes)` when the policy screens are added.
 *
 * Offline-first app summary: everything is local by default; the only network
 * access is the optional GitHub release check and the optional Google/Firebase
 * cloud backup, which runs only when the user explicitly requests it.
 */
object LegalDocuments {

    /** Contact and canonical project location used by the policy text. */
    const val REPOSITORY_URL = "https://github.com/faisalrahman19901026-lab/Tasbih-Master"

    /**
     * Authoritative legal documents in the repository. The Welcome-screen
     * consent links open these Markdown files; when no browser can open them
     * the app falls back to the built-in [privacyPolicy] / [termsOfUse]
     * screens so the text is always reachable.
     */
    const val PRIVACY_POLICY_URL =
        "$REPOSITORY_URL/blob/main/PRIVACY_POLICY.md"
    const val TERMS_AND_CONDITIONS_URL =
        "$REPOSITORY_URL/blob/main/TERMS_AND_CONDITIONS.md"

    val privacyPolicy: LegalDocument = LegalDocument(
        titleRes = R.string.legal_privacy_title,
        summaryRes = R.string.legal_privacy_summary,
        lastUpdatedRes = R.string.legal_last_updated,
        sections = listOf(
            LegalSection(
                R.string.legal_privacy_section_offline_title,
                R.string.legal_privacy_section_offline_body
            ),
            LegalSection(
                R.string.legal_privacy_section_no_tracking_title,
                R.string.legal_privacy_section_no_tracking_body
            ),
            LegalSection(
                R.string.legal_privacy_section_updates_title,
                R.string.legal_privacy_section_updates_body
            ),
            LegalSection(
                R.string.legal_privacy_section_backup_title,
                R.string.legal_privacy_section_backup_body
            ),
            LegalSection(
                R.string.legal_privacy_section_sharing_title,
                R.string.legal_privacy_section_sharing_body
            ),
            LegalSection(
                R.string.legal_privacy_section_retention_title,
                R.string.legal_privacy_section_retention_body
            ),
            LegalSection(
                R.string.legal_privacy_section_children_title,
                R.string.legal_privacy_section_children_body
            ),
            LegalSection(
                R.string.legal_privacy_section_changes_title,
                R.string.legal_privacy_section_changes_body
            ),
            LegalSection(
                R.string.legal_privacy_section_contact_title,
                R.string.legal_privacy_section_contact_body
            )
        )
    )

    val termsOfUse: LegalDocument = LegalDocument(
        titleRes = R.string.legal_terms_title,
        summaryRes = R.string.legal_terms_summary,
        lastUpdatedRes = R.string.legal_last_updated,
        sections = listOf(
            LegalSection(
                R.string.legal_terms_section_acceptance_title,
                R.string.legal_terms_section_acceptance_body
            ),
            LegalSection(
                R.string.legal_terms_section_license_title,
                R.string.legal_terms_section_license_body
            ),
            LegalSection(
                R.string.legal_terms_section_commercial_title,
                R.string.legal_terms_section_commercial_body
            ),
            LegalSection(
                R.string.legal_terms_section_branding_title,
                R.string.legal_terms_section_branding_body
            ),
            LegalSection(
                R.string.legal_terms_section_updates_title,
                R.string.legal_terms_section_updates_body
            ),
            LegalSection(
                R.string.legal_terms_section_warranty_title,
                R.string.legal_terms_section_warranty_body
            ),
            LegalSection(
                R.string.legal_terms_section_liability_title,
                R.string.legal_terms_section_liability_body
            ),
            LegalSection(
                R.string.legal_terms_section_acceptable_title,
                R.string.legal_terms_section_acceptable_body
            ),
            LegalSection(
                R.string.legal_terms_section_third_party_title,
                R.string.legal_terms_section_third_party_body
            ),
            LegalSection(
                R.string.legal_terms_section_changes_title,
                R.string.legal_terms_section_changes_body
            ),
            LegalSection(
                R.string.legal_terms_section_contact_title,
                R.string.legal_terms_section_contact_body
            )
        )
    )

    /**
     * Short, localized summary of the repository LICENSE. The authoritative
     * terms live in the root `LICENSE` file; this document is for in-app
     * reference only.
     */
    val license: LegalDocument = LegalDocument(
        titleRes = R.string.legal_license_title,
        summaryRes = R.string.legal_license_summary,
        lastUpdatedRes = R.string.legal_last_updated,
        sections = listOf(
            LegalSection(
                R.string.legal_license_section_personal_title,
                R.string.legal_license_section_personal_body
            ),
            LegalSection(
                R.string.legal_license_section_commercial_title,
                R.string.legal_license_section_commercial_body
            ),
            LegalSection(
                R.string.legal_license_section_branding_title,
                R.string.legal_license_section_branding_body
            ),
            LegalSection(
                R.string.legal_license_section_warranty_title,
                R.string.legal_license_section_warranty_body
            ),
            LegalSection(
                R.string.legal_license_section_full_title,
                R.string.legal_license_section_full_body
            )
        )
    )

    /** All documents, in the order they should be listed in the About screen. */
    val all: List<LegalDocument> = listOf(privacyPolicy, termsOfUse, license)
}
