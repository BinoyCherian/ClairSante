# ClairSanté — Database and Storage Architecture

**Status:** Proposed architecture for review.

## 1. Design decisions

1. Maintain a canonical ClairSanté domain model; do not make a vendor database or FHIR resource structure the internal schema.
2. Use PostgreSQL as the recommended shared-server relational database.
3. Use Room/SQLite for Android local drafts, queues and carefully scoped cached data.
4. Store large binary objects in controlled object/file storage, not ordinary PostgreSQL blobs.
5. Integrate with existing PACS/VNA systems for imaging where available; do not build a full PACS initially.
6. Separate clinical data, document metadata, binary storage, AI task telemetry and audit.
7. Give clinical records identity, source, status, timestamps, authorship and version/provenance as appropriate.
8. Use versioned migrations and compatibility contracts.
9. Enforce access control in backend and storage layers, not only in the UI.
10. Design single-hospital deployment first, while keeping organisation/site boundaries explicit.

## 2. Logical storage

- Android local store: Room/SQLite for recoverable drafts, local task state, encrypted/offline queue metadata and approved cached reference data. It is not the authoritative shared patient record.
- PostgreSQL: identities, organisation structure, patient/encounter metadata, structured clinical records, document metadata, relationships, approvals, integration state and audit references.
- Object storage: encrypted documents, original imports, audio where retention is approved, generated files and attachments. PostgreSQL stores object identifiers, checksums, media type, size, classification, retention and access metadata.
- Imaging archive: existing PACS/VNA or approved DICOM service for large imaging studies. ClairSanté stores study metadata and secure references, and may use a DICOMweb adapter.
- External systems: EPR/HIS, laboratory, pharmacy, identity, document and other approved systems through backend adapters.

Do not store raw DICOM pixel data or large audio/PDF payloads in PostgreSQL by default. Storage implementations must be replaceable and documented.

## 3. Domain entities

### Organisation and identity
Organisation, Site, Department, UserAccount, ProfessionalProfile, Role, Permission, RoleAssignment, CareTeam and CareTeamParticipant.

A person may hold multiple professional roles or work across departments. Do not encode profession as one hard-coded user type.

### Patient identity
Patient, PatientIdentifier (including assigning authority, type, validity and source), PatientContact, PatientAddress, PatientLink and MergeEvent.

The French Identité Nationale de Santé (INS) is a PatientIdentifier with its own qualification status; only an identity verified as the INS referential requires is treated as qualified.

Never merge patients automatically based only on approximate demographic matches. Matching and merging require defined rules, authorised review and an auditable process. External identifiers retain their assigning authority.

### Encounters and clinical events
Encounter, EncounterParticipant, ClinicalEvent, Condition, AllergyIntolerance, Procedure, Immunisation, CarePlan, ServiceRequest and Referral as required.

An encounter is not necessarily a doctor consultation. Do not force all clinical concepts into one untyped event table.

### Medication
Keep separate entities for:
- MedicationCatalogReference: approved/local catalogue reference.
- MedicationRequest: prescription/order, requester, intent, status, authored time, dosage instructions, route, timing, duration, quantity and renewals where applicable.
- MedicationStatement: reported or reconciled medication use.
- MedicationAdministration: actual administration event, performer, time, dose and route where recorded.
- MedicationDispense: authorised dispense information if integrated.
- MedicationChangeEvent: amendment, cancellation, discontinuation or reconciliation.

A prescription is not proof that a medicine was dispensed, taken or administered. A patient-facing prescription is a Document/DocumentVersion linked to the exact MedicationRequest version. Preserve the issued artefact; never silently regenerate historical prescriptions after an order changes.

### Diagnostics and observations
ServiceRequest, Specimen, Observation, DiagnosticReport and optional ResultComponent.

Preserve original code/coding system, value, unit, reference range, interpretation, effective/issued time, performer, status and source where supplied. Do not silently convert units or discard original values.

Corrected results remain traceable; never silently overwrite an issued result.

### Imaging
ImagingStudy, ImagingSeries, ImagingInstance metadata, ImagingReport and ImagingArchiveReference.

Retain study date, modality, body site, accession number, source facility and stable DICOM identifiers where supplied. Prefer approved PACS/VNA and DICOM/DICOMweb integration. Do not copy entire imaging studies into the core database by default. Authorise at patient level and audit image access. Never expose PACS credentials or unrestricted archive URLs to Android. Use DICOMweb only where the archive supports it, and keep radiology report versions linked to their study.

### Documents and binary objects
Document, DocumentVersion, BinaryObject and DocumentRelationship.

A Document is the logical identity; DocumentVersion is an immutable imported or issued version. Store checksum, media type, size, object reference, creation time and provenance. Relationships may express supports, replaces, refers-to, derived-from or issued-for.

Keep original imports. OCR text and AI-extracted metadata are derivatives linked to the source version. Draft and issued versions are distinct. Checksums help detect identical bytes but do not prove clinical duplication.

### Clinical notes and templates
A ClinicalNote is a Document of type note, linked to its patient and encounter. Each DocumentVersion holds ordered NoteSection entries. NoteTemplate is versioned and defines the sections for a role or department. The first release needs only one template.

### Recording, transcript and AI provenance
RecordingAgreement (patient, encounter, agreed or refused, recorded by, time), Recording, Transcript, TranscriptSegment (timing, speaker label), NoteSourceLink (draft section to transcript segments), AITask, AIGeneration, EvaluationRun, ModelRelease and UpgradeProposal.

Keep operational telemetry separate from the clinical record. Do not create a clinical note for every internal AI step.

## 4. Relationships and invariants

- One patient may have many encounters.
- An encounter may involve multiple professionals and contain multiple events, notes, orders, results and documents.
- A medication request may have an issued prescription document version.
- A service request may lead to observations and a diagnostic report.
- An imaging study may link to an order, report and external archive references.
- Documents have explicit patient, encounter and clinical-event relationships.
- AI drafts identify the exact source versions used.
- Approval applies to a specific immutable content version.
- Corrections after approval create an amendment, addendum or new version according to policy.
- External identifiers are namespaced by system/assigning authority.
- Every record has an organisation/security context checked against user access.

## 5. File lifecycle and security

Define lifecycle states per data category. A document may be received, quarantined/pending validation, classified, draft, reviewed, approved/issued, superseded, archived or expired/deleted where lawful.

Validate file type and size; scan for malware; compute checksums; encrypt at rest; use authorised short-lived access or controlled streaming; avoid permanent object-store URLs in clients; preserve ingestion source; define retention and deletion for originals and derivatives. Backups and replicas must follow the same security policy.

Raw audio is kept only as long as needed for transcription and the professional's validation, then deleted, including from queues, temporary files and backups according to a documented rule. Using it for anything else, such as evaluation or training, is a separate matter and not covered by the agreement to record for care.

AI drafts and task logs follow their own retention rule. Keep generated results, including unused ones, and the professional's decision, with restricted access and outside the clinical timeline.

## 6. Clutter-free data architecture

- Use canonical entities and references; do not duplicate the same patient, medication, result or document across modules.
- Store a clinical fact once where possible; reference it from timelines, summaries and documents.
- Distinguish raw source, extracted data, corrected data and approved clinical data.
- Keep technical AI task records out of the ordinary clinical timeline unless clinically meaningful.
- Do not create empty placeholder records for every possible section.
- Use typed entities and controlled vocabularies for core clinical concepts; reserve flexible JSON for genuinely variable extension metadata.
- Avoid unbounded free-text duplication and uncontrolled attachment folders.
- Index common retrieval paths without unnecessarily indexing sensitive content.
- Keep immutable audit events separately permissioned; do not mix audit noise into normal clinical navigation.

## 7. Search and retrieval

Support patient identity, encounter, date range, document type, medication, test code/name, result status, imaging modality/body site and source organisation. Use relational indexes and controlled search projections first. Add full-text search only with explicit security filtering and indexing/retention policy.

Search results link to authoritative records and show source. AI-assisted search must identify retrieved record references and must not invent missing results.

## 8. Offline and synchronisation

Android local storage is a working cache and recovery mechanism, not the authoritative hospital record. Queue operations with unique IDs/idempotency keys; show pending/synchronised/failed/conflict states; preserve local work; never silently overwrite server changes. Clinical documents and signed records require explicit reconciliation. Encrypt sensitive local data, minimise cached patient information and define remote revocation/wipe according to deployment policy.

## 9. Migrations and portability

Use version-controlled migrations. Test upgrades from supported prior schemas with synthetic fixtures. Separate database schema version from API, FHIR profile, adapter and template versions. Document export/migration paths. Back up and test restore before schema upgrades. No destructive production migration without verified backup and approved plan.

## 10. Interoperability

FHIR is an interoperability representation, not the internal database schema. Map the canonical model through versioned adapters and declared profiles. Potential mappings include Patient, Encounter, MedicationRequest, MedicationStatement, MedicationAdministration, ServiceRequest, Observation, DiagnosticReport, ImagingStudy, DocumentReference, Procedure and CarePlan.

Validate French national/sector profiles, terminology, identifiers and actual hospital implementation guides before claiming conformance. Imaging also requires appropriate DICOM/DICOMweb support; FHIR is not a PACS replacement.

## 11. Implementation sequence

1. Patient, identifier, organisation and encounter foundations.
2. Document metadata, immutable versions and secure binary storage abstraction.
3. Recording, transcript and AI task provenance.
4. Note drafts, review, approval and audit.
5. Medication, diagnostic and imaging domain modules with synthetic fixtures.
6. Search, timeline projections and duplicate review.
7. Offline synchronisation and external adapters as required by a validated pilot.

The first release needs only what the recording-to-note workflow uses: user and role, patient and identifiers, encounter and participants, recording agreement, recording, transcript and segments, AI task and generation, note, sections, template, source links and audit.

Do not implement every table or FHIR resource in the first sprint. Refine schemas using representative workflows and interoperability examples.

## 12. Open decisions

French patient identity strategy; required French FHIR/HL7 profiles and terminology; PACS/VNA and DICOMweb support; object storage and key management; retention/lawful basis per category (especially audio); multi-site isolation; hosting and HDS applicability; offline cache/conflict rules; and whether prescribing is in scope at all.
