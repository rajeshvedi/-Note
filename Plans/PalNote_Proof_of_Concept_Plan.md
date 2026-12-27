# पलNote: proof-of-concept plan

**Status:** Approved on 27 December 2026 with `Plans/PalNote_Implementation_Plan.md`, where it is phase 0. Only stage 1 may be coded so far.
**Date:** 27 December 2026
**Requirements:** `Requirements/PalNote_Requirements_Document.md`, version 1.8

## 1. Goal

Find out whether the riskiest parts of पलNote work on real Android phones before building the app. The result is a short report with a pass, a fallback or a change to the requirements for each part.

The proof of concept is not the first version of the app. It has plain test screens, and its code is not reused without a separate approved plan.

## 2. Order of work

The first two stages come first because a failure there would change the product itself.

| Stage | Question to answer | Requirements |
| --- | --- | --- |
| 1. AI handoff | Can a photo and a question reach an AI app, and can the answer come back? | FR-042, FR-046, FR-121, FR-130, FR-131 |
| 2. Google Drive backup | Can a diary be restored after reinstalling and on a second phone, without a server? | FR-070, FR-072, FR-076, FR-077 |
| 3. Hindi search and OCR | Does search handle Hindi correctly, and can Hindi text in images be read on the phone? | FR-135, FR-136, FR-137 |
| 4. Encryption and app lock | Is the diary protected without making it slow? | FR-003, FR-004, FR-096, FR-126 |
| 5. Large files | Do big images and a 2 GB export work without failure? | FR-022, FR-026, FR-113, FR-114 |
| 6. Language and appearance | Can language and mode change while a note is being written? | FR-100 to FR-106, FR-110 |
| 7. Page turn | Do paper-like pages and soft shadows run smoothly on an older phone? | FR-012, FR-166 |

## 3. Stages, checks and fallbacks

### Stage 1: AI handoff

1. Share one photo and one question from a test screen to ChatGPT and Gemini.
2. Record whether the photo arrives and whether the question arrives.
3. Share or paste the answer back.
4. Inspect the shared copy for location data.

**Pass:** the photo arrives in at least one assistant, the answer can be returned by share or paste, and the copy has no location data.
**Fallback:** if the question does not arrive, copy it to the clipboard first. If no assistant accepts the photo, stop and review the AI feature with the owner.

#### Second round: short answers

Skipped by the owner on 27 December 2026. Short answers (FR-170) are first tested in phase 6 of the implementation plan. The changes below were not made.

**Goal:** get answers of one or two short lines, and fix the two problems found in the first round. Requirements: FR-046, FR-131, FR-170.

| File in `Source/poc/` | Change |
| --- | --- |
| `app/src/main/java/com/palnote/poc/MainActivity.kt` | 1. Add "Answer in one or two short lines, at most 160 characters, in the language of my question." to the question, and show it on the screen before sending |
| | 2. Always copy the question when sending, and remove the checkbox. A short message says to paste it if the AI app shows only the photo |
| | 3. If only a web link comes back, say "Only a link came back. Copy the answer in the AI app, then tap Paste the answer." |
| | 4. Show how long the answer is, and mark it when it is over 160 characters |

**Database:** none. **New libraries:** none.

**Risk:** an AI app may ignore the request and still answer at length. The real app then asks the user to shorten the answer before saving. Copying the question replaces what the user had copied before.

**Check:** the four existing tests pass, and each change is tried on an emulator. The owner then asks ChatGPT and Gemini three questions each, at least one in Hindi. The round passes if at least 5 of the 6 answers are within 160 characters.

### Stage 2: Google Drive backup

Detailed plan: `Plans/PalNote_Stage_2_Google_Drive_Plan.md`

1. Connect a test Google account with the `drive.file` permission only.
2. Back up a sample diary of 50 pages and 100 images.
3. Uninstall, reinstall and restore. Repeat on a second phone.
4. Interrupt an upload, then retry.
5. Leave the app unused for several days, then try an automatic backup.

**Pass:** all pages and image hashes match, the retry creates no duplicates, and both phones find the backup.
**Fallback:** if the app cannot find its earlier backup, let the user select the backup folder. If access expires in the background, notify the user and back up when the app is next opened.

### Stage 3: Hindi search and OCR

1. Load at least 200 real notes in Hindi, English and mixed text.
2. Run the search tests listed in the `palnote-data-and-search` skill.
3. Read text from 30 images: Hindi screenshots, English screenshots and photos of printed text.
4. Measure the increase in app size.

**Pass:** every search test gives the expected result, and OCR reads at least 90% of words correctly in clear screenshots.
**Fallback:** adjust the spelling rules for search. If Hindi OCR is weak, release OCR for English first. OCR is P1, so this does not delay the first release.

### Stage 4: Encryption and app lock

1. Encrypt the database and originals with keys held in Android Keystore.
2. Compare timeline and search speed with and without encryption, using 10,000 test pages.
3. Unlock with fingerprint and with the device passcode.
4. Check the recent-apps view, and add a new fingerprint to see its effect on access.

**Pass:** the timeline opens within 2 seconds, search responds within 500 ms, and a changed fingerprint does not lose the diary.
**Fallback:** encrypt the database and load decrypted thumbnails from a protected cache. If it is still slow, review the limits with the owner.

### Stage 5: Large files

1. Import images up to 50 MB and compare their hashes.
2. Export and import a 2 GB diary.
3. Repeat with low storage, and with the app closed halfway.

**Pass:** hashes match, memory use stays stable, and a failed import leaves the existing diary unchanged.
**Fallback:** split the export into parts, or lower the image limit.

### Stage 6: Language and appearance

1. Open the app on a phone set to Hindi and dark mode.
2. Switch language and mode with an unsaved note open.
3. Check Hindi text at the largest text size.

**Pass:** the first launch is English and light, no text is lost, and nothing is cut off.
**Fallback:** save the draft before each switch and reopen it afterwards.

### Stage 7: Page turn and shadows

1. Open the book at the latest page in a diary of 500 test pages.
2. Turn matte paper pages that bend from the spine and follow the finger. Use pages with two large images and a long scrolling note.
3. Repeat on the older phone, in both light and dark mode.
4. Show the soft raised and pressed-in shadows from the UI requirements during turning and scrolling.
5. Check that scrolling a long note does not turn the page by mistake.

**Pass:** pages turn without visible stutter on both phones, and scrolling and turning do not interfere.
**Fallback:** slide pages on phones that cannot show the turn smoothly, as the approved UI requirements allow. If shadows are the cause, draw them once as images.

## 4. Changes to the project

| Item | Change |
| --- | --- |
| Code | A separate test project in `Source/poc/`. The main app folder stays empty |
| Database | A separate SQLite test database, created and changed directly. No `.sql` scripts |
| Report | `Plans/PalNote_Proof_of_Concept_Report.md`, filled after each stage |
| Existing files | Only `project_context.md` is updated |

## 5. What the owner needs to provide

- [ ] Two Android phones: one recent, one with Android 8 to 10 if available
- [ ] ChatGPT and Gemini installed and signed in on one phone
- [ ] A Google Cloud project with Drive access enabled, and a test Google account
- [ ] Sample Hindi and English notes and images that are not private
- [ ] A person who reads Hindi well, to review text and OCR results

Do not put passwords, tokens or signing keys in the project folder.

## 6. Risks

- AI apps can change how they accept shared content. Repeat stage 1 before release.
- Google may require its own review before other people can use the Drive connection. Check this during stage 2.
- Test phones may not represent slower phones. Record the model and Android version with every result.

## 7. Approval steps

1. The owner reviews this plan together with the implementation plan. Approval starts stage 1 only, with the files listed in section 8 of the implementation plan.
2. Each later stage begins with its own short implementation plan, listing exact files, and waits for approval.
3. After stages 1 and 2, the owner decides whether to continue, change the requirements or stop.

**Finished when** all seven stages have a recorded result, and any needed requirement changes are approved.
