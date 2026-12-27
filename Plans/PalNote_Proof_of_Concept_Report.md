# पलNote: proof-of-concept report

**Plan:** `Plans/PalNote_Proof_of_Concept_Plan.md`
**Updated:** 27 December 2026

## Stage 1: AI handoff

**Result:** pass, with the fallback for Gemini. The photo reaches both ChatGPT and Gemini, and an answer can come back from both. Gemini does not take the question by itself. Answers are too long for a diary. The owner chose to test short answers in phase 6.

### Automatic tests

`CleanCopyTest`, run on an Android 11 (API 30) emulator: 4 of 4 passed.

| Test | Result |
| --- | --- |
| The copy has no location, camera model, date, Exif block or XMP block | Pass |
| The original photo is unchanged | Pass |
| A photo taken sideways is turned the right way up | Pass |
| The shared link gives the copy, is read-only and cannot reach another file | Pass |

### Tried by tapping the screen

Done on the same emulator. A small stand-in app supplied a photo with a location and played the part of the AI app. It is not part of the project.

| Step | Result |
| --- | --- |
| Choose a photo that has a location | The screen says the copy has no location data |
| Send without a question | Nothing is sent |
| Send with a question | The photo and the question both arrive. The received photo has no location |
| The receiver tries to change the photo | Refused by Android |
| Share an answer back, in Hindi and English | The answer appears. The photo and question are still there |
| Paste | The pasted text appears |

### Tried by the owner with real AI apps

Tried on 27 December 2026. Phone: Samsung Galaxy A52. Android 14

| Question | ChatGPT | Gemini |
| --- | --- | --- |
| Is the app offered in the share list? | Yes | Yes |
| Did the photo arrive? | Yes | Yes |
| Did the question arrive by itself? | Yes | No |
| Did the answer come back by Share? | No, only a web link to the chat | Yes, after selecting the answer text and sharing it |
| Did the answer come back by Copy and Paste? | Not reported | Not reported |
| Was the answer short? | No | No |

### Findings for the real app

- Always copy the question before sending, because Gemini receives only the photo.
- ChatGPT's Share creates a web link. [Anyone who has the link can open the chat](https://help.openai.com/en/articles/7925741-chatgpt-shared-links-faq). The app must guide the user to Copy and Paste instead.
- Answers are too long. The owner wants one or two lines (FR-170).
- If the user copies the question but forgets to copy the answer, "Paste" returns the question. Phase 6 must notice this and say so.

### Not tested

- Android 9, 10, 12, 13, 15 and 16.
- Copy and Paste of an answer from ChatGPT on a real phone.
- How the screen looks. The emulator used here cannot take screenshots, so positions and texts were read instead.
- HEIC photos and very large photos.

### Limits of the test app

- It runs on Android 9 and later. The real app is planned for Android 8 and later, which needs a second way to read photos.
- Its text is in English only, and it is not styled.

## Stage 2: Google Drive backup

**Result:** accepted by the owner on 27 December 2026 without the phone test. The test app works with a pretend Drive. Whether sign-in and the real Google Drive work is assumed, not proven. This must be tried before phase 8 starts.

### Automatic tests

`DriveBackupTest`, run on an Android 11 (API 30) emulator: 7 of 7 passed. The 4 tests of stage 1 passed again.

| Test | Result |
| --- | --- |
| A restored diary matches the original | Pass |
| A repeated backup uploads nothing | Pass |
| A backup stopped at any file continues without duplicates or losses | Pass |
| An unfinished backup is not offered for restore | Pass |
| A damaged download leaves the diary unchanged | Pass |
| A missing file leaves the diary unchanged | Pass |
| A file name in a backup cannot leave the diary folder | Pass |

The code that talks to Google was also run against a small imitation of the Google Drive server: 50 pages and 100 pictures were backed up and restored, and all matched. This was a separate check and is not part of the project.

### Tried by tapping the screen

On the same emulator, the test diary of 50 pages and 100 pictures (48 MB) was made and compared. Connecting to Google fails there with a clear message, because the emulator has no Google services.

### Tried by the owner with the real Google Drive

| Step | Result |
| --- | --- |
| Connect, back up, compare | Not tested |
| Flight mode during a backup, then retry | Not tested |
| Uninstall, reinstall, connect, restore | Not tested |
| Restore on a second phone | Not tested |
| Open again after 8 days: does Google ask for approval? | Not tested |

### Findings for the real app

- The new diary replaces the old one in two quick steps. If the phone stops between them, the old diary is still there under another name. The real app must finish or undo this when it opens again.
