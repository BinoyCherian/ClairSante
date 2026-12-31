# ClairSanté — AI Provider Architecture

**Status:** Proposed architecture

## 1. Purpose

AI capabilities must be replaceable without rewriting the Android client or core backend. ClairSanté must not be coupled to one model publisher, inference runtime, hosting provider or AI framework.

Distinguish three concepts:

- **Model:** learned weights and associated artefacts, such as a particular speech-recognition or language-model release.
- **Runtime:** software that loads and executes a model.
- **Provider adapter:** the ClairSanté integration exposing a runtime/model combination through a stable capability contract.

Changing one should not require changing the others unless a genuine compatibility constraint exists.

## 2. Capability contracts

Expose stable, versioned contracts for capabilities such as:

- Speech-to-text: audio → transcript, segments and timing where available.
- Language generation: controlled text generation for a defined task.
- Clinical note drafting: source material, such as a transcript → structured draft note.
- Structured extraction: source material → validated fields.
- Summarisation: source material → concise summary with source traceability.

Each contract defines request/response schemas, supported media and languages, error and timeout behaviour, provenance fields, uncertainty semantics where meaningful, and contract version.

Do not expose provider-specific SDK objects or runtime-specific data structures to the core backend.

## 3. Provider adapter responsibilities

Every adapter must:

1. Implement the relevant capability contract.
2. Declare supported tasks, languages, input limits and output formats.
3. Report model and runtime identity/version.
4. Validate requests and normalise responses.
5. Return explicit errors and distinguish unsupported/unavailable from low-confidence results.
6. Apply configured timeouts and resource limits.
7. Avoid logging sensitive payloads by default.
8. Expose health/readiness without disclosing patient data.
9. Support cancellation where possible.
10. Include adapter tests and compatibility information.

Adapters must not bypass authorisation, audit or clinician approval.

## 4. Orchestrator

The orchestrator is a module of the core backend and the coordination point for AI tasks. Provider adapters run in the AI service. It resolves a capability to an approved provider/model configuration, checks health and policy, selects the exact active version, records provenance, returns consistent responses, and coordinates evaluation and upgrade workflows.

It should not contain vendor-specific business logic. Model-specific task instructions belong in versioned prompts/templates; runtime-specific execution belongs in adapters.

## 5. Configuration and registry

Keep provider configuration, model metadata and runtime configuration separate.

### Provider configuration

Records adapter type, local endpoint/connection details, enabled capabilities, authentication reference and operational limits. Secrets belong in protected deployment configuration or a suitable secret store, never in Git.

### Model registry

Record, where available:

- Stable internal model identifier.
- Publisher and upstream identifier.
- Exact immutable revision.
- Tasks and supported languages.
- Artefact source and checksum.
- Licence identifier, source and permitted-use review status.
- Required runtime and compatible versions.
- Quantisation/precision and hardware requirements.
- Input/context limits and relevant configuration.
- Evaluation status and report references.
- Approval and deployment status.

A mutable tag alone is not sufficient to identify a production model. Pin exact revisions and verify artefact checksums.

### Runtime configuration

Record runtime name/version, execution mode, device selection, resource limits and compatible model formats. Runtime upgrades are separate changes and require their own tests.

## 6. Hospital and custom providers

Hospitals may operate private model endpoints or internally managed inference services. The extension point is a documented provider contract and adapter interface.

A custom provider must be registered, authenticated, health-checked, tested and explicitly enabled by an administrator. The first version should prefer a small number of well-tested adapters over a general plugin marketplace. Never load arbitrary executable provider plugins from untrusted sources.

## 7. Routing and fallback

Routing is configuration-driven and deterministic. It may consider capability, language, hardware, availability and administrator policy.

Fallback is disabled by default. If enabled, the fallback must be allowlisted, visible to operators and audited. Each task records the actual provider, model and runtime. A fallback must not silently lower a configured quality threshold.

A provider outage must never cause a fabricated result or mark an incomplete task successful.

## 8. Prompts and templates

Prompts, note templates and extraction schemas are versioned independently from model versions. Every generated result identifies the relevant prompt/template and schema versions.

Instructions should require the model to use only supplied source material, preserve uncertainty and leave absent facts absent. Prompts are not a substitute for application-level validation.

## 9. Provenance

For each AI task, retain capability/contract version, provider adapter/version, model identifier/revision, runtime/version, relevant inference configuration, prompt/template/schema versions, source identifiers/revisions, timestamp, status and error state.

Avoid copying full sensitive source text into operational logs. Provenance metadata should explain how a draft was produced while access to source content remains controlled.

## 10. Versioning and initial scope

Version capability contracts independently of adapters. Declare compatibility explicitly. Reject incompatible combinations before activation. Do not silently upgrade model weights, runtimes, prompts or schemas. Keep a known-good configuration for rollback.

The first prototype implements only capabilities needed for the recording-to-note workflow. Do not build a generic plugin framework or model marketplace before a real use case requires it.
