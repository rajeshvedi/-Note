# पलNote: proof-of-concept report

**Plan:** `Plans/PalNote_Proof_of_Concept_Plan.md`
**Updated:** 27 December 2026

## Stage 1: AI handoff

**Result:** open. The test app works. ChatGPT and Gemini still have to be tried on a real phone.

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

Phone and Android version: not recorded yet

| Question | ChatGPT | Gemini |
| --- | --- | --- |
| Is the app offered in the share list? | | |
| Did the photo arrive? | | |
| Did the question arrive by itself? | | |
| Did the answer come back by Share? | | |
| Did the answer come back by Copy and Paste? | | |

### Findings for the real app

- If the user copies the question but forgets to copy the answer, "Paste" returns the question. Phase 6 must notice this and say so.

### Not tested

- Android 9, 10 and 12 to 16. The photo picker is a different one from Android 13 on.
- How the screen looks. The emulator used here cannot take screenshots, so positions and texts were read instead.
- HEIC photos and very large photos.

### Limits of the test app

- It runs on Android 9 and later. The real app is planned for Android 8 and later, which needs a second way to read photos.
- Its text is in English only, and it is not styled.
