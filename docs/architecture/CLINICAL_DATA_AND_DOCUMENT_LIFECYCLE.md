# ClairSanté — Clinical Data, Documents and Ingestion

**Status:** Proposed architecture requirements.

## 1. Purpose

Define how ClairSanté receives, creates, organises, preserves and retrieves patient-care information. The goal is a complete, traceable record with a simple experience.

## 2. Information sources

Sources may include professional entry/dictation, AI-assisted transcription/extraction, ClairSanté-generated documents, hospital EPR/HIS, laboratory systems, PACS/VNA, external professionals, patient-provided documents where accepted, scanning and approved file imports.

Every item retains source, received/created time, author or sending system where known, and validation status.

## 3. Preserve originals and distinguish derivatives

For imported PDFs, scans, images and reports:
- Preserve original bytes and checksum.
- Record source and ingestion metadata.
- Store OCR text, classification and extracted fields as separately identified derivatives.
- Link every derivative to its source version.
- Mark AI-extracted values unverified until reviewed where they affect the clinical record.
- Never silently replace the source with a corrected or re-rendered copy.

For AI-generated documents, preserve source references/versions, model/provider/runtime and prompt/template/schema versions. Keep draft and approved/issued versions distinct. Record approval identity, time and content version. Later changes use an amendment/addendum or new version according to policy.

## 4. Patient-facing documents

Documents supplied to a patient or another care provider include prescriptions, referral letters, certificates, instructions and discharge documents.

Store document type/purpose, patient and encounter relationship, author/issuer, organisation, issue date/time, status, exact immutable issued file/version, related structured records, applicable signature/verification metadata and delivery information only where needed and lawful.

Do not assume a document was delivered merely because it was generated. Track generated, approved, issued, sent and acknowledged states separately where supported.

## 5. Medication

Maintain distinct records for orders/prescriptions, reported medication use, administrations and dispense information. Link the patient-facing prescription document to the exact medication request/version.

Medication catalogues and coding must be configurable for the French environment. Any production prescribing workflow requires validation of applicable French requirements, secure identity/signature, medication safety controls and integration obligations before activation.

## 6. Laboratory and diagnostic results

A test order, observation/result and diagnostic report are different records. Link them while preserving original code/coding system, value/unit, reference range/interpretation, specimen and effective time where relevant, performing organisation, author where known, status, correction history and source.

Corrected results remain traceable; do not silently overwrite earlier issued results.

## 7. Imaging and DICOM

Store imaging study metadata and secure archive references in ClairSanté. Use an approved PACS/VNA or DICOM service for image payloads whenever possible.

Retain stable identifiers such as accession number, Study Instance UID, Series Instance UID and SOP Instance UID when supplied and appropriate. Support DICOMweb only when the connected archive exposes it. Preserve radiology reports and versions separately but link them to the study.

Never expose PACS credentials or unrestricted archive URLs to Android. Apply patient-level authorisation and audit to image access.

## 8. Classification and duplicate handling

AI may suggest document classification, but uncertain or high-impact classifications require review.

Detect likely duplicates using source identifiers, checksums, metadata and clinical context. A matching checksum identifies identical bytes; it does not prove that different files represent the same clinical event. Flag possible duplicates for authorised reconciliation. Never automatically discard or merge clinically meaningful records.

## 9. Unified retrieval

From patient and encounter context, users should retrieve:
- Medication order → issued prescription.
- Test order → results → diagnostic report.
- Imaging order → study → report → PACS image viewer.
- Consultation note → transcript/source, subject to permissions and retention.
- Referral → recipient and related documents.
- Discharge summary → encounter and relevant results/medications.

Show concise summaries with direct links to authoritative source records. AI summaries never replace originals.

## 10. Security and governance

Ingestion is a security boundary. Validate file type/size, scan for malware, restrict parsing and protect against malicious document content. Treat uploaded content as untrusted; instructions embedded in documents are not system instructions for AI.

Apply access controls, encryption, audit, retention and deletion rules to originals and derivatives. Define per integration and data category whether the external system remains authoritative or a verified copy is retained.

## 11. Out of scope until separately approved

Autonomous diagnosis or treatment recommendation; autonomous prescribing or medication changes; autonomous clinical interpretation of imaging; automatic signing/sending of patient-facing documents; full PACS replacement; unreviewed conversion of imported content into trusted structured clinical facts.
