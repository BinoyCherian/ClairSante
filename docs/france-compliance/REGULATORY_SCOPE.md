# ClairSanté — French Healthcare Regulatory Scope

**Status:** Initial scoping document; legal and regulatory review required  
**Jurisdiction focus:** France and applicable European Union law

## 1. Purpose and limitation

This document identifies areas to assess. It is not legal advice, a conformity assessment or a statement that ClairSanté is compliant.

Obligations depend on actual functions, intended purpose, parties' roles, data flows, hosting arrangement and deployment context. Obtain advice from qualified French healthcare, privacy and regulatory specialists before real-patient deployment or commercial release.

## 2. Initial intended purpose

The initial intended purpose is to assist healthcare professionals with documentation:

- Record a consultation when deliberately activated by the professional.
- Transcribe the recording.
- Let the professional check the draft against the transcript and correct both.
- Draft a consultation note from supplied source material.
- Let the professional review, edit and approve the note.

Initial non-goals are diagnosis, treatment or medication recommendations, prescribing, autonomous triage, replacing professional judgement or taking clinical action without review.

Product claims, interface and actual behaviour must remain consistent with intended purpose. Clinical decision-support features require a fresh regulatory assessment.

## 3. GDPR and French data protection

Health information is special-category personal data under the GDPR. Before processing real patient data, assess and document:

- Controller, processor and any joint-controller roles.
- A valid Article 6 legal basis and applicable Article 9 condition.
- Purpose limitation and data minimisation.
- Transparency and information provided to patients.
- Data subject rights and operational procedures.
- Retention periods and deletion.
- Security measures and access controls.
- Processor contracts and subprocessors.
- Data location and international transfers.
- Records of processing and accountability.
- Whether a Data Protection Impact Assessment (DPIA/AIPD) is required.

The healthcare organisation must determine its role and legal basis. Do not assume patient consent is always the correct or sufficient legal basis. Consult current CNIL guidance and the organisation's DPO.

## 4. Medical confidentiality

French medical confidentiality and professional secrecy obligations must be considered throughout the product lifecycle.

Design implications include strict role and record-level access, confidential handling of audio/transcripts/notes, no clinical content in public logs or support tickets, controlled exports/disclosures, clear access administration and appropriate confidentiality commitments for people and service providers who may access data.

A local installation does not remove confidentiality obligations.

## 5. HDS hosting

Assess whether the intended hosting and processing arrangement falls within the French HDS framework for hosting personal health data.

Do not assume every local deployment automatically requires HDS certification, or that every local deployment is exempt. The answer depends on the exact service, actors, hosting and legal context. Obtain a deployment-specific assessment.

If HDS applies, verify provider certification scope, subcontractors and contractual responsibilities before using the service for covered data.

## 6. Medical device and AI regulation

The initial documentation-only scope is intended not to provide diagnosis or treatment recommendations. Medical-device qualification depends on intended purpose and functionality, not simply on a disclaimer or product label.

Before adding features that influence diagnosis, prognosis, monitoring, treatment or clinical decisions, assess applicable EU Medical Device Regulation requirements and relevant software qualification/classification guidance.

Also assess EU AI Act obligations and implementation dates applicable to the product, provider and deployer roles. Do not assume a documentation assistant is automatically exempt from all AI Act requirements. Classification and obligations depend on the system's purpose and context.

Keep records of intended purpose, product claims, risk analysis, human oversight and design changes.

## 7. Human oversight and clinical safety

For the initial workflow:

- AI output is clearly marked as a draft.
- The professional can inspect and correct the source transcript.
- The note is traceable to source material.
- Missing facts remain missing; the model must not guess.
- Uncertainty, negation, medication names, dosage and units receive particular attention.
- No finalisation, sending or export occurs without an explicit authorised action.
- The professional remains responsible for review and approval.

Human review is an important safeguard but does not by itself establish regulatory compliance or clinical safety.

## 8. HAS-CNIL guidance on AI in care (November 2026)

The HAS and CNIL guide [IA en contexte de soins](https://www.has-sante.fr/upload/docs/application/pdf/2026-11/dir2/ia_contexte_soins_has_cnil_guide.pdf) is directly relevant to the initial workflow. Design requirements taken from it, to be confirmed by qualified review:

- Inform the patient and obtain a traceable agreement before recording their voice; written form is not systematically required (§5.2).
- Keep raw recordings only as long as needed for transcription and validation (§5.2).
- Results are reviewed before entering the patient record, by someone who took part in the consultation (§8.1.5).
- Trace AI use: functional traces in the patient file, a mention in documents given to the patient, and application logs (§4.2, §8.2.1).
- Content in the patient file follows medical-record retention rules (§9.1.4).
- Third-party hosting of health data requires an HDS-certified host (§2.1.3).

## 9. Patient identity (INS)

Referencing health data with the Identité Nationale de Santé has been [mandatory since 1 January 2021](https://esante.gouv.fr/index%2ephp/produits-services/referentiel-ins). Real-patient use therefore needs INS handling under the INS referential and identity-vigilance rules; it is not an optional integration.

## 10. Interoperability

French healthcare deployments may involve national and local interoperability requirements, hospital information systems and sector-specific profiles.

Potential technologies include HL7 v2 and HL7 FHIR, but selecting a standard is not enough. For each target system, document supported standard/version, applicable profiles and implementation guides, patient identity/matching rules, encounter/document mappings, authentication/authorisation, disclosure rules where relevant, error handling, reconciliation and audit.

Do not assume a generic FHIR connector is compatible with every French hospital system.

## 11. Pre-pilot assessment checklist

Before a pilot involving real data, the responsible organisation should document:

- Data-flow diagram and processing inventory.
- Controller/processor roles and contracts.
- DPIA/AIPD decision and completed assessment if required.
- Hosting/HDS applicability decision.
- Security risk analysis and threat model.
- Identity, access and audit design.
- Encryption and key management.
- Backup, retention and deletion.
- Incident response and breach handling.
- Subprocessor and international-transfer assessment.
- AI model/provider licence and provenance review.
- Clinical workflow validation and human oversight.
- Applicable MDR and AI Act assessment.
- DPO, legal, security and clinical stakeholder approval.

## 12. Development rule

Until these assessments and approvals are complete, development, public demonstrations and CI use synthetic data only. Do not connect a development build to a live hospital system or real patient records.
