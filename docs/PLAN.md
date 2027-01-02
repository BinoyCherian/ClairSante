# Delivery plan

ClairSanté is one app for the whole hospital. Differences between jobs are settings, not separate code.

## Principles
- Configurable first: department profiles, screen language, speech language and AI engine.
- The professional confirms the patient and every structured item before it is saved.
- Made-up data only until the steps under "Before real patients" are complete.

## Done (demo)
- Record (dictate) or type, sort sentences under headings, review and confirm items.
- Patient records and history, stored encrypted on the phone.
- Departments: general medicine, dentistry, nursing, physiotherapy and paediatrics, with headings and key words editable on the phone.
- Screens in 15 languages; speech language chosen separately.
- Unfinished visits, a Today screen, three-step review and dark mode.
- Corrections that keep the original, patient editing and merging duplicates.
- Follow-ups, referral letters, patient instructions, quick phrases and photos.
- PDF visit report; shared documents kept exactly as sent, with date and author.
- Name and role on confirmed visits; activity log; app lock.
- Password-protected backup and restore, including the activity log.
- Conflicting allergies and possible duplicates pointed out; medicine status; hospital number marked unverified.
- Speech and note writing behind replaceable interfaces.
- A refused recording agreement is noted; the professional can dictate without the patient.
- The patient can be chosen as soon as their name is said.

## Where the demo differs from the design documents
The design documents describe the target. The demo does not yet do the following.
- No audio is kept: the phone turns speech into text directly, so a note cannot be checked against a recording or transcript.
- One user per phone: the name and role are typed, not verified.
- The activity log records changes and sharing, not who read a record.
- Local storage is SQLite with SQLCipher, not Room.
- Finding items and follow-ups works only for English and French. Sentences are sorted under headings in all 15 languages, by word lists that no native speaker has reviewed.
- No licence file yet, although ADR-001 intends Apache 2.0.

## Future: offline speech with Whisper
- Not built; to be revisited.
- The model would add roughly 75 to 500 MB. Proposed: about 140 MB inside the APK, so no internet is needed.
- Compare it with the phone's recognition on French medical sentences before keeping it.

## Step 3: AI engines
- One interface for speech-to-text and note writing, chosen in settings.
- Test French medical speech on the phone.
- A server model once a server exists.

## Step 4: server and access
- Server, shared database and sync.
- Login, roles and administrator-only profile editing.

## Before real patients
- A log of who reads a record, managed backups and a security review.
- INS identity, HDS hosting, data protection and regulatory review.
- Clinical testing and a signed release.

## Open points
- A server is not yet available.
- Speech accuracy on medical French is untested.
- Custom fields per profile are not built.
- Native review of translations, above all medical terms.
- Item extraction for the other languages, and native review of their heading words.
