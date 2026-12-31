# ClairSanté — System Architecture

**Status:** Proposed architecture  
**Scope:** Extensible clinical documentation and patient-information platform; not a claim of clinical readiness.

## 1. Mission and goals

ClairSanté reduces administrative work so healthcare professionals can spend more time with patients. It should provide one coherent, searchable patient-care experience while integrating with existing hospital systems rather than requiring every hospital to replace them.

The architecture must support:
- Doctors, nurses and other authorised healthcare professionals.
- Patient and encounter-centred workflows.
- Recording, transcription, review and documentation.
- Structured medication, tests, results, imaging and document records as modules are implemented.
- Original document preservation and traceable versions.
- Local development and private deployment without mandatory cloud services.
- Replaceable AI models, providers, runtimes, databases and hospital integrations through documented boundaries.
- Complete access control, provenance and audit.
- A clutter-free interface over a comprehensive data foundation.

**Product principle: store comprehensively, display selectively.**

## 2. System actors

- Healthcare professional: captures, imports, reviews and approves information within their permissions.
- Organisation administrator: configures users, roles, departments, modules, integrations, AI providers and upgrade approvals.
- Hospital IT team: configures approved identity, network, database, storage and interoperability connections.
- Patient: may receive documents or use future patient-facing capabilities, subject to separate scope and governance.
- ClairSanté services: coordinate workflows, protect data, call AI capabilities and persist records.

The clinician/professional remains responsible for clinical content and approvals within their authorised scope.

## 3. Logical components

### 3.1 Android client

Responsibilities:
- Authentication and user interface.
- Patient and encounter selection.
- Deliberate microphone activation with a visible recording indicator.
- Safe handling of interrupted recordings and recoverable local drafts.
- Display and editing of transcripts and generated drafts.
- Access to relevant patient history, documents and results according to permissions.
- Explicit professional approval before finalisation or export.

Preferred direction: Kotlin, Jetpack Compose and a simple layered/MVVM-style structure.

The Android app must not contain hospital database credentials, AI provider secrets or direct database connectors. Local storage is a protected working cache, not the authoritative shared patient record.

### 3.2 Core application backend

Responsibilities:
- Authentication, authorisation and session management.
- Organisation, site, department and professional-role management.
- Patient identity, encounter and clinical workflow services.
- Medication, diagnostic, imaging metadata and document modules as implemented.
- Validation and business rules.
- Secure persistence, access control, provenance and audit.
- Coordination with AI services through versioned contracts.
- Hospital integration adapters.
- Administration APIs for provider configuration and model-upgrade approval.
- AI orchestration: task state, model registry, upgrade proposals, approval and activation. The AI service cannot change which configuration is active.

Preferred direction: Java with Spring Boot and REST APIs described using OpenAPI. Begin as a modular monolith with clear module boundaries; extract services only when a real scaling or deployment need justifies it.

### 3.3 AI service

Responsibilities:
- Speech-to-text.
- Controlled language-model tasks, including note drafting.
- Structured extraction, classification and summarisation when enabled.
- Model/provider health checks and capability reporting.
- Benchmark execution and regression evaluation, returning reports to the backend.
- Loading the exact model and configuration the backend specifies.

Preferred direction: Python, independently deployable and communicating through documented APIs. Local AI processing is the default for the initial deployment. Remote providers must never be enabled implicitly.

### 3.4 Data and storage layer

Use distinct logical storage responsibilities:
- PostgreSQL for shared relational and structured data.
- Room/SQLite for Android local drafts, queues and carefully scoped cached data.
- Encrypted object/file storage for PDFs, scans, original imports, generated documents, audio where retention is approved and other attachments.
- Existing approved PACS/VNA or DICOM service for large imaging payloads where available.
- Separate audit and operational telemetry access policies.

Do not store large audio/PDF/DICOM payloads in PostgreSQL by default. Keep document metadata and relationships in the relational store, with checksums and controlled object references. The detailed model is defined in DATABASE_ARCHITECTURE.md.

### 3.5 Clinical domain modules

The canonical domain model is independent of vendor-specific hospital schemas. Planned domains include:
- Organisation and professional identity.
- Patient identity and identifiers.
- Encounters and participants.
- Conditions, allergies and relevant history.
- Medication requests, medication statements, administrations and dispense information as distinct concepts.
- Diagnostic orders, observations/results and reports.
- Imaging studies, reports and archive references.
- Documents, immutable versions and binary objects.
- Care plans, referrals and follow-up.
- Recording, transcripts and AI provenance.

Do not implement every domain at once. The initial workflow should prove patient/encounter context, recording, transcription, review, note drafting, approval and traceable document storage.

### 3.6 Integration boundary

Hospital systems are connected through backend adapters, never directly from Android.

Potential mechanisms include REST APIs, approved database adapters, HL7 v2, HL7 FHIR, DICOM/DICOMweb and controlled file exchange. Select actual standards/profiles based on target systems and hospital IT requirements.

FHIR is an interoperability representation, not the internal database schema. DICOM/PACS integration is separate from ordinary document storage. Every integration needs explicit configuration, authentication, permissions, mapping, audit, error handling and source-of-truth rules.

## 4. Patient and encounter-centred workflow

1. The professional authenticates, selects and confirms the patient, and opens or joins the encounter.
2. Before any recording, the professional informs the patient and records their agreement or refusal. Without a recorded agreement the client does not start the microphone; dictation by the professional without the patient, typing and structured entry remain available. How other people present agree is an open decision.
3. The professional starts recording. The client writes encrypted audio locally, so that interruption or loss of network does not lose it.
4. The client uploads the audio to the backend with an idempotency key. The local copy is deleted once the backend has verified the checksum.
5. The backend creates a transcription task. The AI service returns a transcript with timed segments and, where supported, speaker labels.
6. **Gate:** the professional reviews and corrects the transcript, including who said what. No note is drafted from an unreviewed transcript.
7. The backend creates a drafting task from the reviewed transcript version. Each draft section links to its source segments.
8. **Gate:** a professional who took part in the encounter reviews, edits and approves the draft. Approval applies to that exact version.
9. Raw audio is deleted once no longer needed for transcription and this validation, under a configured rule that also covers abandoned drafts.
10. Approved records may be exported or synchronised through configured integrations.

The machine transcript is not overwritten: corrections create a new version. AI may only use authorised source material.

Medication requests, administrations, laboratory results, imaging studies and patient-facing documents are separate clinical concepts linked to patient and encounter context. A prescription document is linked to its structured medication request; a test result is linked to its order; an imaging report is linked to its study. Do not collapse distinct events into a generic note.

### 4.1 AI task execution

Transcription and drafting are asynchronous. The backend owns the task record and its states: `queued`, `running`, `succeeded`, `failed`, `cancelled`. It passes the AI service only the input needed for that task, applies timeouts and bounded retries, and accepts a result once per task. The AI service holds no authoritative state and does not access the application database. A restart of either service must not lose a task. A database-backed queue is sufficient at first; a message broker is not needed initially.

## 5. Clutter-free interaction architecture

Clutter-free is a platform-wide requirement, not a cosmetic theme:
- Keep global navigation small and task-oriented.
- Do not create a permanent menu item for every data type.
- Show relevant information based on role, permissions, patient, encounter and current task.
- Use progressive disclosure for secondary detail.
- Keep one canonical record and link it from timelines, summaries and documents.
- Keep technical AI events out of the clinical timeline unless clinically meaningful.
- Distinguish drafts, approved records, imported originals and superseded documents.
- Avoid duplicate entry, empty placeholder records, unnecessary alerts and decorative dashboards.
- Provide direct access to source records and never hide uncertainty or critical alerts.
- Keep optional modules out of sight until enabled by the organisation.

See UX_AND_ACCESSIBILITY.md and PRODUCT_REQUIREMENTS.md.

## 6. AI provider architecture

The backend depends on stable capability contracts, not concrete models or runtimes. Distinguish model, runtime and provider adapter. Keep model registry, provider configuration, prompts/templates and evaluation records versioned independently.

No model, runtime, prompt or schema may silently change in production. Candidate upgrades require reproducible evaluation and explicit administrator approval. Every generated result retains provenance. See AI_PROVIDER_ARCHITECTURE.md and MODEL_LIFECYCLE_AND_VERSIONING.md.

## 7. Deployment profiles

### Local development
- Synthetic data only.
- Local backend and AI service.
- No external AI calls by default.
- Reproducible test fixtures and local storage.

### Local pilot
- Hospital-approved equipment or infrastructure.
- Hospital-controlled identity, storage and network policy.
- Organisational approval before real-data use.
- Named operational owner, backup and incident process.

### Private hospital deployment
- Multi-user identity and role-based authorisation.
- Central backend and approved persistence.
- Site/organisation separation where required.
- Central audit, monitoring, backup and recovery.
- Hospital identity and system integrations.
- HDS applicability assessed for the exact hosting and processing arrangement.

These are target profiles, not a claim that the current project is ready for clinical deployment.

## 8. Reliability and data integrity

- Failed uploads must not silently discard local work.
- Failed transcription/import must be visible and safely retryable.
- Use idempotent operations and explicit task states.
- Do not silently overwrite server-side changes or approved clinical records.
- Resolve clinical conflicts through explicit reconciliation.
- Generated content retains source and model provenance.
- Provider failures must not produce fabricated results.
- Fallback is disabled by default; if enabled, it is visible and audited.
- Failed upgrades leave the previous known-good configuration active.
- Backups and restores are tested; migrations are versioned and reversible where feasible.

## 9. Security, privacy and regulatory constraints

- No real patient data in development fixtures or public CI.
- No patient information in public issues, pull requests or logs.
- Least-privilege access and organisation/patient-level isolation.
- Encryption in transit and at rest, including local caches and file storage.
- Audit of access and clinically meaningful changes.
- Retention/deletion rules for records, originals, derivatives, audio, logs and backups.
- Local processing does not by itself establish compliance.
- GDPR, medical confidentiality, HDS applicability, DPIA and medical-device classification must be assessed for each intended deployment and functionality.
- Do not claim regulatory compliance or clinical validation from architecture documentation alone.

## 10. Constraints and non-goals

- No direct Android-to-hospital-database connections.
- No mandatory cloud dependency for initial local mode.
- No production model changes without administrator approval.
- No final AI-generated clinical document without professional approval.
- No autonomous prescribing, diagnosis or treatment recommendation in the initial scope.
- No full PACS replacement in the initial scope.
- No unrestricted SQL credentials or arbitrary executable plugins from untrusted sources.
- No assumption that every hospital uses the same patient identifiers, FHIR profiles or database.

## 11. Open decisions

Resolve with implementation evidence and hospital partners: how to qualify the INS through the INSi teleservice and handle unqualified identities; speaker separation for consultation audio; how the Android device discovers, pairs with and trusts a local backend (TLS certificates); agreement from accompanying persons, minors and patients unable to agree; whether reviewed transcripts belong to the patient file; exact FHIR/HL7 profiles and terminology; medication/prescribing scope; PACS/VNA and DICOMweb capabilities; object storage and key management; audio/document retention; offline conflict rules; authentication/identity federation; deployment packaging; and HDS applicability for each deployment.
