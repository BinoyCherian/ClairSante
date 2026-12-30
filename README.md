# ClairSanté

A local-first, open-source healthcare documentation assistant designed for French healthcare workflows.

**Project status:** architecture and documentation phase. No application code has been implemented.

## Mission

Reduce the administrative burden of clinical documentation while keeping healthcare professionals in control of every clinical record.

## Principles

- AI-generated content is a draft. A healthcare professional must review and approve it before it becomes a clinical document.
- Local-first processing; no third-party AI service by default.
- Replaceable AI models, providers and inference runtimes.
- AI may recommend upgrades, but an authorised administrator must approve production activation.
- Synthetic data only during development.
- No invented clinical facts. Missing or uncertain information remains missing or explicitly uncertain.
- Hospital integrations are managed by the backend, never directly by the Android client.
- Build progressively; avoid unnecessary complexity.

## Initial workflow

1. A professional deliberately starts an audio recording.
2. The recording is safely closed and associated with an encounter.
3. A speech model creates a transcript.
4. The professional reviews and corrects the transcript.
5. A language model drafts a structured consultation note from the reviewed source.
6. The professional reviews, edits and explicitly approves the note.
7. Only the approved document can enter a configured finalisation or export workflow.

## High-level technology direction

- Android client: Kotlin and Jetpack Compose.
- Core backend: Java and Spring Boot, exposing documented APIs.
- AI service: Python, independently deployable.
- Local deployment: Windows and Linux are target environments.
- Storage: SQLite may suit a single-user prototype; PostgreSQL is a likely choice for shared deployments.

These are directions, not premature commitments to exact versions, models or runtimes.

## Documentation

- [System architecture](docs/architecture/SYSTEM_ARCHITECTURE.md)
- [AI provider architecture](docs/architecture/AI_PROVIDER_ARCHITECTURE.md)
- [Model evaluation, upgrades and versioning](docs/architecture/MODEL_LIFECYCLE_AND_VERSIONING.md)
- [Initial architecture decisions](docs/architecture/ADR-001-INITIAL-ARCHITECTURE-DECISIONS.md)
- [Security and privacy](docs/security/SECURITY_AND_PRIVACY.md)
- [French regulatory scope](docs/france-compliance/REGULATORY_SCOPE.md)

## Development safety

Never commit real patient data, recordings, transcripts, credentials, private keys or production configuration. Do not send patient information to public issues, pull requests, CI logs or consumer AI services. Use clearly synthetic fixtures.

## Initial scope and non-goals

The first product milestone is documentation assistance: recording, transcription, transcript review and consultation-note drafting. It is not initially intended to diagnose, recommend treatment, prescribe, triage patients or autonomously make clinical decisions.

Any expansion into clinical decision support requires a separate safety and regulatory assessment.
