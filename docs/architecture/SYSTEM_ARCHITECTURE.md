# ClairSanté — System Architecture

**Status:** Proposed architecture  
**Scope:** Initial documentation-assistance product

## 1. Goals

ClairSanté helps healthcare professionals create accurate clinical documentation with less manual administration. The architecture must support:

- A deliberate record → transcribe → review → draft note → clinician approval workflow.
- Local development and demonstration without mandatory cloud services.
- Clear separation between Android, application logic and AI execution.
- Hospital integration through backend adapters.
- Replaceable models, providers and runtimes.
- Source traceability, provenance and audit.
- Future multi-user deployment without forcing that complexity into the first prototype.

## 2. System actors

- **Healthcare professional:** records or imports permitted source material, reviews transcripts and edits drafts.
- **Administrator:** configures users, integrations, AI providers, model policies and upgrade approvals.
- **Hospital IT team:** configures approved identity, database and interoperability connections.
- **ClairSanté services:** coordinate workflows, protect data, call AI capabilities and persist records.

The clinician remains the final authority for clinical content.

## 3. Logical components

### 3.1 Android client

Responsibilities:

- Authentication and user interface.
- Patient and encounter selection.
- Deliberate microphone activation with a visible recording indicator.
- Safe handling of interrupted recordings and recoverable local drafts.
- Display and editing of transcripts and generated notes.
- Explicit clinician approval before finalisation or export.

Preferred direction: Kotlin, Jetpack Compose and a simple layered/MVVM-style structure.

The Android app must not contain hospital database credentials, AI provider secrets or direct database connectors.

### 3.2 Core application backend

Responsibilities:

- Authentication, authorisation and session management.
- Patient, encounter, recording, transcript, note and document workflows.
- Validation and business rules.
- Secure persistence, access control and audit.
- Coordination with AI services through versioned contracts.
- Hospital integration adapters.
- Administration APIs for provider configuration and model-upgrade approval.

Preferred direction: Java with Spring Boot and REST APIs described using OpenAPI. The backend depends on AI capability contracts, not concrete model libraries or runtimes.

### 3.3 AI service

Responsibilities:

- Speech-to-text.
- Controlled language-model tasks, including consultation-note drafting.
- Structured extraction and summarisation when enabled.
- Model/provider health checks and capability reporting.
- Benchmark execution and regression evaluation.
- Upgrade proposal generation and controlled deployment coordination.

Preferred direction: Python, independently deployable and communicating through documented APIs.

Local AI processing is the default for the initial deployment. Remote providers must never be enabled implicitly.

### 3.4 Persistence and files

Logical data categories:

- Identity and access-control records.
- Patients and encounters (synthetic during development).
- Audio and recording metadata.
- Original and corrected transcripts.
- Generated drafts and approved documents.
- Model registry, configuration and benchmark reports.
- Audit events and integration configuration.

SQLite may be sufficient for a single-user prototype. A shared multi-user deployment will likely need PostgreSQL and separately managed file/object storage. Audio files should not automatically be stored as database blobs.

Storage, encryption, backup, retention and deletion must be decided for each deployment profile.

## 4. Main workflow

1. The professional deliberately starts recording in Android.
2. The app shows a clear recording indicator and records locally.
3. On stop, the recording is safely closed and associated with an encounter.
4. The client transfers it to the authenticated backend.
5. The backend authorises the operation and requests transcription.
6. The AI service returns a transcript with model/task metadata.
7. The professional reviews and corrects the transcript.
8. The backend requests a note draft from the reviewed transcript and approved template.
9. The draft is stored with links to its source material and generation metadata.
10. The professional reviews, edits and explicitly approves the note.
11. Only the approved version can enter the configured finalisation/export workflow.

Original audio and original machine transcript must not be silently overwritten. Corrections should be versioned or traceable.

## 5. Hospital integration boundary

Hospital systems are connected through the backend, never directly from Android.

Possible integration mechanisms include REST APIs, approved database adapters, HL7 v2, HL7 FHIR and controlled file exchange. FHIR and HL7 are options, not prerequisites for the first prototype. The specific integration must be selected with the hospital IT team based on the actual target system and supported profiles.

Every integration needs explicit configuration, authentication, permissions, audit, data mapping and error handling. Avoid unrestricted SQL access or broad database credentials.

## 6. Deployment profiles

### Local development

- Synthetic data only.
- Local backend and AI service.
- No external AI calls by default.
- Simple storage and reproducible test fixtures.

### Local pilot

- Hospital-approved equipment or infrastructure.
- Hospital-controlled identity, storage and network policy.
- Appropriate organisational approval before any real-data use.
- Named operational owner and incident process.

### Shared hospital deployment

- Multi-user identity and role-based authorisation.
- Central backend and approved persistence.
- Site/tenant separation where required.
- Central audit, monitoring, backup and recovery.
- Hospital identity and system integrations.
- HDS applicability assessed for the exact hosting and processing arrangement.

These are target profiles, not a claim that the current project is ready for clinical deployment.

## 7. Reliability

- Failed uploads must not silently discard local recordings.
- Failed transcription must be visible and safely retryable.
- Generated notes retain source and model provenance.
- Provider failures must not produce fabricated results.
- Fallback is disabled by default; if later enabled, it is visible and audited.
- Failed upgrades leave the previous production model active.
- Long-running tasks need explicit states, timeouts, cancellation and retry rules.

## 8. Constraints

- No mandatory cloud dependency for initial local mode.
- No direct Android-to-hospital-database connections.
- No production model changes without administrator approval.
- No final AI-generated clinical document without clinician approval.
- No real patient data in development fixtures or public CI.
- Local execution alone does not establish regulatory compliance.
- No model selection until licensing, quality and hardware tests are complete.

## 9. Open decisions

Resolve with implementation evidence: minimum Android version; tested Java/Python versions; Windows/Linux packaging; audio formats and retention; local and hospital authentication; database and file storage; API versioning; specific FHIR/HL7 profiles; and model selection after reproducible French-language evaluation.
