# ClairSanté — User Experience and Accessibility Principles

**Status:** Proposed product-wide design requirements.

## 1. Objective

Reduce cognitive load and administrative time. Help professionals stay focused on patients rather than software. Support different professions, clinical environments, input methods and levels of technical confidence.

## 2. Non-negotiable principle

**Comprehensive information, focused presentation.**

Store complete, traceable information; reveal only what is relevant to the current user, role, patient, encounter and task. Important information must remain findable and must never be hidden merely to make a screen look simpler.

These rules apply to every module:

- Hide empty or irrelevant sections; missing data must not imply a negative finding.
- Use consistent names, statuses, dates and units.
- Avoid unnecessary confirmation steps and configuration options.
- Do not ask professionals to configure AI, storage or integrations during clinical work.
- Flag likely duplicates for review; never silently merge or delete clinical records.

## 3. Navigation

Prefer a small, stable navigation structure: Today, Patients and Administration (authorised users only). Encounters are reached from Today and from the patient record.

Do not create a permanent top-level menu item for every clinical data type. Medication, tests, imaging and documents should be accessible from patient and encounter context. Optional modules should not appear until enabled.

### First workflow, screen by screen

1. **Today:** encounters, plus notes being processed, failed or waiting for approval.
2. **Encounter:** confirmed patient identity and one main action, Record. The recording agreement is asked here.
3. **Recording:** visible indicator, timer, pause and stop. The professional can leave while processing runs.
4. **Review:** the draft note. Tapping a sentence shows its source and plays the audio while it is retained; the full transcript is one tap away. Uncertain passages are marked. One button: Approve.
5. **Done:** the approved note in the encounter, and a return to Today.

## 4. Patient overview

Prioritise confirmed identity, current encounter, relevant documented alerts (with source/status), concise configurable summary, recent/relevant events and access to the full timeline.

Do not show every historical item on the overview. Absence of a recorded allergy, diagnosis or medication is not proof of absence. Distinguish unknown, not recorded, confirmed absent and conflicting information.

## 5. Encounter workspace

Bring together current task, relevant history, notes, medication orders, test orders/results and documents. Keep patient identity and encounter status visible. Make the next action obvious. Avoid navigating away to create a related document. Keep drafts, approved items and imported source records distinct. Provide concise summaries with drill-down to full sources.

## 6. Recording and AI

Recording is deliberate, visible and user-controlled; no background microphone listening. Show recording, paused, upload, transcription and failure states. Recover interrupted work. Keep original audio/transcript distinct from corrections. Show generated content as a draft, make sources accessible, and highlight uncertainty without excessive warning noise. AI never silently signs, sends or finalises.

## 7. Medication

Distinguish prescribed, reported as taken, administered, dispensed and discontinued. Show current/relevant medication first; history remains accessible. Avoid re-entering the same medication details in multiple screens. Link structured medication requests to the exact patient-facing issued document and version.

## 8. Tests and imaging

Show recent/relevant results with date, status, unit, reference range and source as appropriate. Preserve original values and context. Show imaging study metadata and report with a direct authorised path to the original images in PACS/VNA. Do not expose raw storage paths or technical identifiers as routine UI.

Do not rely on colour alone for abnormality/status or compress significant context into an AI summary.

## 9. Documents

Organise by meaningful type, date, encounter and source. Group versions under one logical document. Distinguish draft, approved/signed, issued to patient, sent, imported source and superseded/cancelled. Provide preview and direct access to original.

## 10. Timeline and search

The timeline is a concise navigation view over structured records, not duplicate storage. Use filters/grouping. Technical AI retries and system health checks do not belong in the clinical timeline.

Search results show why an item matched, its date/type/source and whether current, historical, draft or final. Always respect permissions.

## 11. Forms and data entry

Ask only for information needed for the current task. Reuse verified information where permitted and show source/date. Never silently prefill clinical facts from uncertain extraction. Use sensible visible defaults, clear required fields, controlled terminology where appropriate and explicit uncertainty. Support keyboard, touch, voice and assistive technology. Save drafts safely and make pending/unsaved state clear.

## 12. Role adaptation

Adapt landing pages, templates, terminology and shortcuts to authorised role and department. Do not create separate applications or duplicate the patient record for each profession. A professional may have multiple roles; switching context must be clear and must not implicitly change permissions.

## 13. Accessibility and environment

Design for readable typography, adequate contrast, keyboard navigation, visible focus, screen readers, large touch targets, clear recoverable errors, low bandwidth and interrupted connectivity. Do not rely on colour, sound or animation alone. Validate with representative users; do not claim accessibility conformance without testing.

## 14. Notifications and dashboards

Show only actionable, relevant notifications. Group repeated failures and avoid alert fatigue. Critical clinical alerts require a separately validated safety policy. Dashboards must answer a real role-specific operational question; do not add charts merely because data exists. Avoid decorative counters and gamification.

## 15. Validation

Test representative tasks with doctors, nurses and at least one other professional group. Measure time to find patient information and complete notes, repeated data entry, context switches, errors/corrections, accessibility and ability to distinguish drafts, approved records and imported originals.

Proposed starting target, to be adjusted after measuring how long notes take today: a median of under 2 minutes of active review and approval for a 15-minute consultation. Speed only counts if errors and omissions in approved notes are also measured.

A visually minimal screen is not sufficient if it hides important information or makes common tasks slower.
