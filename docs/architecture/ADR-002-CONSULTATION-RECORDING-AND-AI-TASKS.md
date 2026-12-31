# ADR-002: Consultation Recording and AI Task Ownership

- **Status:** Proposed
- **Date:** 2026-12-31

## Context

The system workflow did not state a transcript review gate or a patient agreement step. Orchestration and upgrade coordination were not clearly assigned to the backend or the AI service. The HAS-CNIL guide of November 2026 sets expectations for voice recording in care.

## Decisions

1. Recording requires a recorded patient agreement.
2. The note is drafted straight after transcription. The professional reviews note and source together, with one enforced approval gate.
3. The approver must have taken part in the encounter.
4. Raw audio is deleted after it is no longer needed for transcription and validation.
5. The backend owns AI task state, model registry, approval and activation. The AI service executes.
6. Draft sections link to the transcript segments they came from.

## Consequences

One review is quicker than two, but a transcription error or omission can pass unnoticed. Test this with clinicians, including omissions, and revisit the decision if they are missed.

The data model gains recording agreement, speaker labels and source links. Audio cannot later be replayed to settle a dispute or reproduce a transcript, and cannot be reused for evaluation under the care agreement.
