# Delivery plan

ClairSanté is one app for the whole hospital. Differences between jobs are settings, not separate code.

## Principles
- Configurable first: department profiles, screen language, speech language and AI engine.
- The professional confirms the patient and every structured item before it is saved.
- Made-up data only until the steps under "Before real patients" are complete.

## Done (demo)
- Record or type, sort sentences under headings, review and confirm items.
- Patient records and history, stored on the phone.

## Step 1: profiles, languages and unfinished visits (current)
- Department profiles in `app/src/main/assets/profiles.json`: general medicine and dentistry.
- Screens in 15 languages; speech language chosen separately. The translations have not been reviewed by native speakers.
- Sorting sentences and finding items works only for English and French; other sentences go to "To sort".
- Unfinished visits are kept and can be resumed; sentences can be edited.
- Settings screen.

## Step 2: daily use (current)
- Today screen, three-step review, dark mode.
- PDF visit report to share or save.
- Departments: nursing, physiotherapy and paediatrics added.
- App lock with the phone's screen lock; encrypted database.
- Headings and key words can be edited on the phone.

## Step 3: AI engines
- One interface for speech-to-text and note writing, chosen in settings.
- Test French medical speech, then compare phone recognition with Whisper.
- A server model once a server exists.

## Step 4: server and access
- Server, shared database and sync.
- Login, roles and administrator-only profile editing.

## Before real patients
- Backups, an access log and a security review.
- INS identity, HDS hosting, data protection and regulatory review.
- Clinical testing and a signed release.

## Open points
- A server is not yet available.
- Speech accuracy on medical French is untested.
- Custom fields per profile are not built.
- Native review of translations, above all medical terms.
- Sorting and item extraction for the other languages.
