# ClairSanté — Security and Privacy Model

**Status:** Design principles; not a completed security assessment

## 1. Purpose

ClairSanté may process highly confidential health information. Controls must be designed before real patient data is introduced. This document states design requirements; it does not certify the software or establish legal compliance.

## 2. Development data boundary

- Use synthetic patients, encounters, audio and transcripts in development and public CI.
- Never commit real patient data, recordings, transcripts, screenshots, credentials, tokens, private keys or production configuration.
- Do not paste patient information into public GitHub issues, pull requests or consumer AI tools.
- Review test reports and logs to ensure they do not contain sensitive payloads.
- Treat accidental exposure as a security incident and follow the responsible organisation's containment and reporting process.

## 3. Data minimisation and purpose

Collect and process only information necessary for the enabled workflow. Define purpose, permitted users, retention and deletion for each data category.

Do not reuse recordings, transcripts or notes for model training, benchmarking or unrelated analytics by default. Such use requires separate legal, ethical and organisational assessment and appropriate authorisation.

## 4. Identity and access

Before a multi-user pilot, implement unique identities, least-privilege role-based permissions, separation of clinician/administrator/integration privileges, secure session handling, revocation, strong authentication appropriate to deployment and backend authorisation on every operation, and isolation at organisation and patient level.

A local single-user prototype may use simpler authentication, but is not thereby hospital-ready.

## 5. Data protection

Assess encryption in transit and at rest for databases, audio and backups; key/secret management; device loss and local-cache exposure; backup access and restoration; deletion and retention; secure export and temporary files; and network isolation/outbound connections.

Never hardcode secrets in source or commit them to Git.

## 6. Audio and recording

- Microphone use is deliberately initiated by the user.
- Display an unambiguous recording indicator.
- No background listening when recording has not been started.
- Handle app interruptions, storage exhaustion and failed uploads explicitly.
- Preserve recoverable local material until resolved by the user or approved policy.
- Define retention/deletion for original audio separately from transcripts and approved notes.
- Prevent accidental playback or export to unauthorised destinations.

## 7. AI data handling

- Send providers only the minimum content needed for a task.
- Prefer local providers for the initial deployment.
- Remote providers require explicit administrator configuration and assessment of processor terms, data location, retention, access and transfers.
- Provider adapters must not log raw clinical payloads by default.
- Model discovery must not execute untrusted packages or scripts.
- AI output is untrusted draft content and must be validated and reviewed.
- A model cannot approve its own upgrade or change production configuration.

## 8. Audit and provenance

Audit security-relevant events, including authentication, record access where appropriate, exports, administrative changes, integration activity, model changes, approval decisions and rollback.

Audit records should be access-controlled, protected against tampering within the deployment threat model and retained under an approved policy. Avoid placing full clinical content in audit messages.

## 9. Integrations

Hospital integrations are backend-only. Use dedicated least-privilege service identities, restrict network destinations and permissions, validate inbound/outbound data, document mappings and audit behaviour, and keep integration credentials outside the repository and Android application.

Never accept arbitrary SQL, URLs or executable extensions from untrusted users.

## 10. Threat assessment

Before a real-data pilot, assess lost/compromised Android devices, compromised accounts, unauthorised record access, malicious audio/document input, prompt injection, compromised model artefacts/provider endpoints, dependency supply-chain risks, leakage through logs/crash reports/backups/exports, insecure integrations, insider misuse and privilege escalation.

Use dependency updates, vulnerability scanning, code review, secret scanning and reproducible releases as implementation matures.

## 11. Incident response

Each deployment needs a named operational owner and a documented process for detection, containment, investigation and reporting. Define access suspension, credential rotation, evidence preservation, affected-data assessment and applicable notification responsibilities.

## 12. Release gate

Do not describe ClairSanté as production-ready for real patient data until the relevant security controls, privacy documentation, operational procedures and organisational approvals have been implemented and independently reviewed.
