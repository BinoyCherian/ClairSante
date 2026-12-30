# ClairSanté — Product Requirements

**Status:** Proposed requirements for architecture review; not a claim of clinical readiness.

## 1. Vision

ClairSanté is a modular, extensible clinical information and documentation assistant. Its primary objective is to reduce administrative work so healthcare professionals can spend more time with patients.

It helps authorised professionals capture, organise, retrieve, review and produce patient-care information through one coherent experience. It is not intended to replace every hospital system.

**Core principle: store comprehensively, display selectively.**

## 2. Users

The platform must serve doctors, nurses, midwives, physiotherapists, psychologists, pharmacists and other authorised care professionals. Validate the first complete workflows with doctors and nurses, but do not make the data model doctor-centric.

Users may hold multiple roles. Roles, permissions, terminology, templates and available actions are configurable by an organisation administrator.

## 3. Product principles

1. Patient time first: reduce repetitive typing, searching and duplicate data entry.
2. Clutter-free by design: show information and actions relevant to the current task; keep secondary details accessible but unobtrusive.
3. One coherent patient record: connect encounters, medications, tests, imaging, documents and care events without duplicating source records.
4. Professional control: AI output remains a draft until reviewed and approved by an authorised professional.
5. No invented clinical facts: missing, ambiguous or conflicting information remains missing, uncertain or flagged for reconciliation.
6. Traceability: preserve source, author, timestamps, versions, approvals and AI provenance.
7. Interoperability: connect existing hospital systems through replaceable adapters.
8. Open and upgradeable: avoid hard dependencies on one database, AI model, runtime, hosting provider or hospital vendor.
9. Local-first: support private local processing; external processing must be explicitly configured and governed.
10. Progressive complexity: implement validated workflows incrementally.

## 4. Core capabilities

### Patient record and care timeline

Provide an authorised longitudinal record containing patient identity and identifiers, encounters, participating professionals, medical history, conditions, allergies, medication information, laboratory orders and results, imaging studies and reports, procedures, care plans, referrals, notes, letters, prescriptions and imported documents.

Support chronological navigation and focused filters. The timeline is a navigation view, not a replacement for structured clinical data.

### Encounter workflow

An encounter may include multiple professionals, events, notes, orders, results and documents. It is not restricted to a doctor consultation.

Support patient/encounter confirmation, voice/keyboard/structured input/import, draft preparation, professional review, prescriptions and orders, result association, approval and traceable amendments. Signed or approved content must not be silently overwritten.

### Medication and prescriptions

Keep distinct:
- Medication request/order (prescribed).
- Medication statement (reported or reconciled as being taken).
- Medication administration (administered by a professional).
- Dispense information, when received from an authorised source.
- Changes, discontinuations and cancellations.

Capture relevant product identity, ingredient, strength, form, dose, route, frequency, duration, dates, quantity, renewals, prescriber and status, subject to validated French terminology and workflows.

Preserve the exact patient-facing prescription or pharmacy document as an issued artefact linked to the structured medication request. Retain its version, issuer, issue time and status. A later change must not rewrite a historical prescription.

ClairSanté must not autonomously prescribe, select treatment or alter medication instructions. Any future prescribing workflow requires separate clinical, legal, security and regulatory validation.

### Tests, results and imaging

Support diagnostic orders, laboratory observations/results and reports. Preserve supplied units, reference ranges, interpretation, status, specimen/context and source.

Support imaging metadata and secure references to images held in an approved PACS/VNA or imaging archive. Retain DICOM study/series identifiers where available. Do not turn the first release into a full PACS replacement.

### Documents and imports

Support internal documents and received PDFs, scans, prescriptions, referrals, discharge letters, test reports and other approved material.

Preserve original imports. AI classification and extraction are derivatives with provenance; uncertain extracted facts must be reviewed before becoming trusted structured data.

### Search and retrieval

Provide permission-aware search across patient records, encounters, medications, results, imaging metadata and documents. Search results must link to authoritative records and show source, date and status. AI-assisted retrieval must return supporting records, not unsupported summaries.

## 5. Clutter-free requirements — every module

Apply these requirements to patient, encounter, medication, laboratory, imaging, document, AI, administration and integration modules:

- Show the next relevant action and information needed for the current task first.
- Use progressive disclosure; secondary detail is available on demand.
- Maintain one canonical record for each real-world entity; reference it rather than creating copies.
- Detect likely duplicates and request review; never silently merge or delete clinical records.
- Do not create a clinical note/document for every internal AI operation. Keep technical task history separate.
- Distinguish drafts, approved records, imported originals and technical logs.
- Use consistent names, statuses, dates, units and navigation.
- Hide empty or irrelevant sections by default; missing data must not imply a negative finding.
- Avoid unnecessary notifications, badges, dashboards, menus, confirmation steps and configuration options.
- Provide role- and department-appropriate defaults.
- Summarise with direct links to source records; do not hide uncertainty or critical alerts.
- Support keyboard, touch and voice workflows; minimise repeated data entry and context switching.
- Keep optional modules out of sight until enabled.
- Do not make professionals configure AI, storage or integrations during routine clinical work.

Clutter-free does not mean deleting or permanently hiding clinically important information. It means presenting the right information at the right moment while preserving complete, permission-controlled access.

## 6. AI oversight

AI may assist with transcription, structuring, summarisation, extraction, classification and draft generation. It must identify sources, preserve uncertainty, avoid filling absent facts, allow correction/rejection, retain model/provider/runtime/prompt/template provenance, and never silently sign, send, finalise or modify a clinical record. It must never autonomously deploy a production model.

## 7. Extensibility

The core domain model is independent of vendor-specific hospital schemas. Integrations use versioned adapters and mappings. Candidates include HL7 FHIR, HL7 v2, DICOM and documented hospital APIs, selected against real target-system requirements.

Support organisation-specific templates, terminology, identity providers, storage backends, AI providers and integrations through configuration or documented interfaces. Avoid arbitrary executable plugins in the first release.

## 8. Non-functional requirements

Strong authentication and least privilege; patient/organisation isolation; encryption in transit and at rest; audit; safe recording/upload/synchronisation recovery; lifecycle states and retries; backup/restore; retention/deletion; accessibility; responsive performance; documented APIs, schemas and migrations; synthetic data only in development and public CI.

## 9. Initial release boundary

Prove one end-to-end workflow: patient/encounter context, deliberate recording, transcription, review, note drafting, approval and traceable document storage.

Design the data architecture to accommodate medication, tests, imaging and imported documents, but implement these modules incrementally after their workflows and safety requirements are specified.

Do not claim production readiness, clinical validation, regulatory compliance or medical-device status from architecture alone.
