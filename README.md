# ClairSanté

A local-first, open-source clinical documentation and patient-information assistant designed for French healthcare workflows.

**Project status:** early Android demo (`app/`): patient records, visit notes and confirmed entries stored on the phone. Dictation uses the phone's own speech recognition and no audio is kept; there is no AI note writing or backend yet. Use made-up data only.

## Mission

Reduce the administrative burden on healthcare professionals so they can spend more time with patients.

ClairSanté aims to provide one coherent, structured and searchable patient-care experience across encounters, medication, prescriptions, tests, imaging, documents and approved hospital integrations.

**Product principle: store comprehensively, display selectively.** The system should preserve complete, traceable information while keeping every screen and workflow focused and uncluttered.

## Principles

- AI-generated content is a draft. An authorised healthcare professional must review and approve it before it becomes a final clinical document.
- Local-first processing; no third-party AI service by default.
- Replaceable AI models, providers and inference runtimes.
- AI may recommend upgrades, but an authorised administrator must approve production activation.
- Synthetic data only during development.
- No invented clinical facts. Missing or uncertain information remains missing or explicitly uncertain.
- One canonical patient record with linked encounters, medication, results, imaging and documents; avoid unnecessary duplication.
- Preserve original documents and traceable versions of generated/approved documents.
- Clutter-free UX across every module: show what matters for the current task, keep secondary detail accessible, and avoid unnecessary menus, alerts, copies and data entry.
- Hospital integrations are managed by the backend, never directly by the Android client.
- Build progressively; avoid unnecessary complexity.

## Initial workflow

1. After the patient has been informed and has agreed, a professional deliberately starts an audio recording.
2. The recording is safely closed and associated with a patient and encounter.
3. A speech model creates a transcript.
4. A language model drafts a structured note from the transcript.
5. The professional checks the note against its source, corrects it and explicitly approves it.
6. The approved version is retained with source and generation provenance and may enter a configured finalisation/export workflow.

## High-level technology direction

- Android client: Kotlin and Jetpack Compose.
- Core backend: Java and Spring Boot, exposing documented APIs.
- AI service: Python, independently deployable.
- Shared relational database: PostgreSQL.
- Android local working storage: Room/SQLite.
- Binary documents and attachments: encrypted object/file storage.
- Medical imaging: integration with approved PACS/VNA/DICOM systems where available.
- Local deployment: Windows and Linux are target environments.

These are proposed directions, not premature commitments to exact versions, models or runtimes.

## Documentation

### Product and experience
- [Product requirements](docs/product/PRODUCT_REQUIREMENTS.md)
- [UX and accessibility principles](docs/architecture/UX_AND_ACCESSIBILITY.md)

### Architecture and data
- [System architecture](docs/architecture/SYSTEM_ARCHITECTURE.md)
- [Database and storage architecture](docs/architecture/DATABASE_ARCHITECTURE.md)
- [Clinical data, documents and ingestion lifecycle](docs/architecture/CLINICAL_DATA_AND_DOCUMENT_LIFECYCLE.md)
- [AI provider architecture](docs/architecture/AI_PROVIDER_ARCHITECTURE.md)
- [Model evaluation, upgrades and versioning](docs/architecture/MODEL_LIFECYCLE_AND_VERSIONING.md)
- [Initial architecture decisions](docs/architecture/ADR-001-INITIAL-ARCHITECTURE-DECISIONS.md)
- [Consultation recording and AI tasks](docs/architecture/ADR-002-CONSULTATION-RECORDING-AND-AI-TASKS.md)
- [Delivery plan](docs/PLAN.md)

### Security and France
- [Security and privacy](docs/security/SECURITY_AND_PRIVACY.md)
- [French regulatory scope](docs/france-compliance/REGULATORY_SCOPE.md)

## Development safety

Never commit real patient data, recordings, transcripts, credentials, private keys or production configuration. Do not send patient information to public issues, pull requests, CI logs or consumer AI services. Use clearly synthetic fixtures.

## Initial scope and non-goals

The first product milestone is documentation assistance: patient/encounter context, deliberate recording, transcription, note drafting, review against the source, professional approval and traceable document storage.

The data architecture is intended to accommodate medication, prescriptions, tests, imaging, patient-facing documents and external records. Those workflows must be specified and implemented incrementally.

ClairSanté is not initially intended to diagnose, recommend treatment, autonomously prescribe, triage patients or autonomously make clinical decisions. Any expansion requires a separate safety and regulatory assessment.
