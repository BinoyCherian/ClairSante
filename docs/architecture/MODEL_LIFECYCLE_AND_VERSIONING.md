# ClairSanté — Model Evaluation, Upgrade and Versioning

**Status:** Proposed architecture  
**Key rule:** AI may recommend an upgrade; only an authorised administrator may approve production activation.

## 1. Objectives

ClairSanté should detect quality problems, identify possible replacement models, evaluate candidates and prepare evidence-based upgrade proposals.

It must never silently replace a production model. A model must not evaluate and approve its own production deployment.

## 2. Lifecycle states

1. **Discovered:** metadata found in a trusted catalogue or entered by an administrator.
2. **Under review:** publisher, immutable revision, licence and provenance checked.
3. **Eligible:** licence and technical checks permit evaluation for the intended use.
4. **Staged:** artefact installed or endpoint configured in an isolated evaluation environment.
5. **Evaluated:** required benchmark and regression suites completed.
6. **Proposed:** comparison report available for administrator review.
7. **Approved:** an authorised administrator approves this exact revision and configuration.
8. **Active:** approved revision serves production tasks.
9. **Rejected / withdrawn / deprecated:** candidate is not approved or is no longer eligible.

Discovery, download or a high benchmark score never activates a candidate.

## 3. Candidate discovery and supply chain

Candidates may come from administrator-configured trusted catalogues, official publisher releases, hospital registries or manual registration.

Before execution, verify publisher, exact revision, artefact integrity, licence and runtime requirements. Discovery should collect metadata only. Do not automatically execute arbitrary model code, installation scripts or remote provider packages.

Licence review is specific to the exact release and intended use. Open-weight does not necessarily mean open source or permitted for every commercial, medical or deployment use.

## 4. Evaluation datasets

Use versioned, controlled datasets.

For development and public CI:

- Synthetic French consultations and synthetic recordings only.
- Representative accents, noise, abbreviations and medical vocabulary without copying identifiable patient records.
- A hidden holdout set to reduce benchmark overfitting.
- Dataset version, creation method, coverage and limitations recorded.
- No real patient data in public fixtures.

Hospital-specific evaluation using real or pseudonymised patient data requires prior organisational approval, a lawful basis, governance and technical safeguards. It is not automatically permissible because it improves testing.

## 5. Evaluation methodology

Run current and candidate models against the same dataset, task configuration and hardware conditions wherever practical. Repeat runs when outputs or performance are nondeterministic.

### Speech recognition

Measure Word Error Rate (WER), Character Error Rate (CER), medical-term error rate, medication/dosage/unit/negation errors, omissions and insertions, performance by accent/noise, latency and resource consumption.

WER is useful but does not measure clinical significance. A dosage or negation error can matter more than several punctuation errors.

### Structured extraction

Measure precision, recall and F1 by field, exact-match accuracy for critical fields, unsupported-field rate, missing-field handling and schema validity.

### Note generation and summarisation

Measure factual support against source material, clinically important omissions, unsupported assertions, preservation of uncertainty and negation, retention of medication/dosage/follow-up details, structure compliance and clinician review/edit burden where appropriately collected.

Automated similarity metrics or an LLM judge are not proof of clinical correctness. Use predefined checks and qualified human review for clinically significant evaluation.

## 6. Fair comparison and reporting

The comparison report shows:

- Current and candidate exact model revisions.
- Dataset and benchmark-suite versions.
- Sample counts and coverage.
- Per-metric results for each model.
- Absolute and relative differences, clearly distinguished.
- Confidence intervals or other uncertainty estimates where appropriate.
- Repeated-run variability.
- Critical error examples using synthetic or properly access-controlled data.
- Hardware, runtime and configuration.
- Latency, throughput, memory and storage costs.
- Failed tests and unsupported scenarios.

Do not reduce the decision to one overall accuracy percentage. A weighted aggregate can hide a serious regression. Critical metrics need independent pass/fail gates.

For example, “WER decreased by 18% relative” is not the same as “WER decreased by 18 percentage points”.

## 7. Acceptance policy

Each deployment defines thresholds based on its intended workflow and risk assessment. Project examples are not universal clinical safety standards.

A candidate can be proposed only when licence/provenance checks pass, hardware/runtime compatibility passes, mandatory benchmarks complete, critical regression gates pass, no disallowed data transfer/execution is detected and the report is complete.

A candidate with better average performance but a critical regression must fail the relevant gate or be clearly marked for further review.

## 8. Proposal and approval

The proposal identifies exact model revision, provider adapter, runtime, configuration, prompt/template versions and deployment target.

The administrator sees rationale, current-versus-candidate metrics, regressions, sample sizes, coverage, limitations, licence findings, hardware impact and rollout/rollback plan.

Approval is authenticated, authorised and audited. It is bound to the exact proposal fingerprint. If model revision, configuration, runtime or evaluation report changes, approval becomes invalid and a new review is required. Rejection is also recorded, with an optional reason.

## 9. Deployment and rollback

After approval:

1. Verify approved artefacts against recorded checksums.
2. Deploy to staging or canary where supported.
3. Run smoke tests and health checks.
4. Activate under the administrator's rollout policy.
5. Monitor quality and operational indicators.
6. Retain the previous known-good model and configuration.
7. Roll back if defined conditions are breached.

Do not delete the previous model immediately. Retention and storage limits must preserve the ability to reproduce or investigate prior outputs for the required period.

## 10. Monitoring and privacy

Monitor task failures, latency, resource use and quality indicators. Do not silently repurpose patient data for training or benchmarking.

Quality sampling of clinical content requires a separately approved governance process, access controls, retention limits and audit. Prefer clinician feedback and approved de-identified or synthetic evaluation material.

A decline in observed quality may trigger an evaluation or proposal, never automatic production replacement.

## 11. Audit and reproducibility

Record discovery source/time, publisher, exact revision/checksum, licence review, adapter/runtime versions, benchmark and dataset versions, metric results/report checksum, proposal creator/rationale, administrator decision/identity/time, deployment target/activation, monitoring outcome and rollback events.

For each generated draft, preserve the model, runtime, configuration, prompt/template and source provenance needed to explain its creation.

## 12. Failure handling

- Candidate unavailable: keep current model active.
- Licence unclear: do not execute or propose for production.
- Checksum mismatch: reject artefact.
- Benchmark incomplete: do not mark eligible.
- Critical regression: fail the relevant gate.
- Approval invalidated by a changed configuration: require new approval.
- Deployment health check fails: retain or restore previous version.
- Serious regression detected: disable or roll back under the approved operational policy and notify the administrator.

## 13. Initial implementation boundary

First build a reproducible offline benchmark and human-readable report. Automated discovery, downloads, continuous learning and a model marketplace are later capabilities. Establish trustworthy measurement and approval first.
