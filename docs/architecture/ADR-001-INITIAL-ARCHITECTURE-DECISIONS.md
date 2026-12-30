# ADR-001: Initial Architecture Decisions

- **Status:** Accepted as direction; validate during implementation
- **Date:** 2026-12-30
- **Decision owners:** ClairSanté maintainers

## Context

ClairSanté is an open-source healthcare documentation assistant for French healthcare workflows. The initial workflow is audio recording, transcription, transcript review and consultation-note drafting.

The project should be affordable to develop and deploy, work locally, support Android users and let hospitals connect approved internal systems. AI models and runtimes evolve quickly, so vendor lock-in must be avoided.

## Decisions

1. **Local-first initial deployment.** The first development and demonstration path runs locally. External AI services are not required and are disabled by default. This is a technical default, not a claim of legal compliance.

2. **Android client.** Kotlin and Jetpack Compose are the preferred direction. The client handles interaction and recording; backend services own application workflows and integrations.

3. **Core backend.** Java and Spring Boot are preferred, reflecting maintainability and existing engineering skills. Exact versions will be pinned when a build is created and tested.

4. **Separate AI service.** Python is preferred for the speech and machine-learning ecosystem. It communicates through stable, versioned contracts.

5. **Replaceable AI.** Models, provider adapters and inference runtimes are independent concepts. Core application logic depends on capability contracts rather than vendor-specific APIs.

6. **Administrator-approved upgrades.** AI may discover candidates, run benchmarks and prepare proposals. Production activation requires explicit approval by an authorised administrator for the exact model and configuration. Previous versions remain available for rollback.

7. **Clinician approval.** Transcripts and AI-generated notes are drafts. The healthcare professional reviews and explicitly approves clinical content before finalisation.

8. **Synthetic data during development.** Public fixtures, tests and demonstrations use synthetic data only. Real patient information must not be placed in source control, public CI, issues or pull requests.

9. **Backend-only hospital integration.** Android never connects directly to hospital databases. The backend owns authentication, authorisation, audit and integration adapters. FHIR, HL7 and custom APIs are introduced when a real target-system requirement is known.

10. **Incremental implementation.** Architecture is modular, but implementation is progressive. Avoid empty modules, speculative abstractions and a generic plugin framework before concrete use cases exist.

11. **Permissive project licence direction.** Apache License 2.0 is the intended licence for ClairSanté's own code. Third-party dependencies, model weights, datasets and provider services retain their own licences and restrictions and must be reviewed independently.

## Consequences

Benefits include local experimentation without mandatory cloud spending, familiar application technology, model changes without Android rewrites, a defined hospital integration boundary, and clinician review/provenance as core requirements.

Trade-offs include multi-service deployment complexity, hardware-dependent local AI performance, system-specific hospital integration work, careful benchmark design and the need for qualified regulatory and security review.

## Revisit when

- A hospital pilot identifies concrete identity, interoperability or hosting requirements.
- Hardware benchmarks show local deployment is impractical.
- Product functions expand into diagnosis, treatment recommendations or clinical decision support.
- Security, privacy or regulatory assessment requires a different deployment boundary.
