# पलNote: plan for phases 4 to 9

**Status:** Approved by the owner on 27 December 2026, with all recommendations in section 3
**Date:** 27 December 2026
**Based on:** `Plans/PalNote_Implementation_Plan.md`. Requirements 1.8. UI requirements 1.1.

The owner asked on 27 December 2026 for the code of all remaining phases, tested at once. Phase 3 has its own plan, `Plans/PalNote_Phase_3_Plan.md`.

## 1. How the work goes

- One phase after the other, each on its own branch with its own pull request, so a fault can be found and undone.
- Each phase gets a code review, automatic tests and pictures of every screen on my side before the next one starts.
- The Galaxy A52 is used once, at the end, for all phases together.
- I report at the end, or earlier if something needs the owner.

## 2. What is built

| Phase | The user can | Main requirements |
| --- | --- | --- |
| 4. Search | Find pages by whole words in Hindi or English, in any common spelling. Filter by date, tag and category. Found words are marked, and a tap opens the page | FR-060, FR-061, FR-064, FR-135, FR-136 |
| 5. Cover, owner and lock | See the closed cover and four short welcome pages, all of which can be skipped. Give a name, date of birth, gender and photo. Lock the diary with fingerprint, face or phone lock | FR-001 to FR-005, FR-007, FR-090, FR-091, FR-125 to FR-128, FR-167 to FR-169 |
| 6. Ask AI and sharing | Choose a photo and a question, see exactly what will be sent, send it to an AI app, and paste or share the answer back. Share photos and text into the diary | FR-031 to FR-035, FR-040 to FR-051, FR-093, FR-121, FR-130, FR-131, FR-170 |
| 7. Export, import, restore | Put the whole diary in one file, and bring it back by merge or replace. Delete all diary data | FR-074, FR-075, FR-077, FR-095, FR-113, FR-114, FR-117, FR-140, FR-141 |
| 8. Google Drive | Connect, back up now, see whether the diary is safe, restore, use a recovery key, get a reminder after 7 days | FR-006, FR-070, FR-072, FR-076, FR-081 to FR-083, FR-115 |
| 9. Release | Read the privacy policy in both languages. A release build and texts for the store page | FR-165, all P0 and NFR items |

## 3. Decisions for the owner

| Decision | Recommendation |
| --- | --- |
| New library for phase 5: AndroidX Biometric 1.4.0 | Yes. It opens the phone's own fingerprint, face or screen-lock check |
| New library for phase 8: Google `play-services-auth` 22.0.0 | Yes. It was used in the approved Drive test |
| Two diaries are merged and the owner's details differ | Ask the user, with the details on this phone already chosen |
| First AI apps | ChatGPT and Gemini. For Gemini the question is copied, because Gemini did not take it by itself in the test |

## 4. Files

All in `Source/PalNote/app/src/`. `MainActivity.kt`, `PalNoteApp.kt`, `AndroidManifest.xml`, the text files, icons, `build.gradle.kts` and `settings/SettingsScreen.kt` change in most phases. `data/` changes where a phase reads or writes something new.

| Phase | New files in `main/java/com/palnote/diary/` | Changed |
| --- | --- | --- |
| 4 | `search/SearchQuery.kt`, `search/SearchFilters.kt` | `search/SearchScreen.kt` |
| 5 | `owner/Cover.kt`, `owner/WelcomeScreen.kt`, `owner/OwnerScreen.kt`, `lock/DiaryLock.kt`, `lock/LockedScreen.kt`, `settings/LockScreen.kt` | |
| 6 | `ai/AskScreen.kt`, `ai/AiHandoff.kt`, `ai/CleanCopy.kt`, `ai/AnswerScreen.kt`, `ai/AnswerSlip.kt`, `ai/SharedItem.kt`, `ai/SharedScreen.kt` | `book/DiaryPage.kt`, `book/DiaryScreen.kt` |
| 7 | `backup/DiaryFile.kt`, `backup/DiaryExport.kt`, `backup/DiaryImport.kt`, `backup/ExportScreen.kt`, `settings/PrivacyScreen.kt` | |
| 8 | `backup/CloudStorage.kt`, `backup/GoogleDrive.kt`, `backup/DriveBackup.kt`, `backup/RecoveryKey.kt`, `backup/BackupScreen.kt` | `book/DiaryScreen.kt` (reminder) |
| 9 | `res/raw/` privacy policy in English and Hindi, `Requirements/PalNote_Store_Page.md` | |

Each phase also adds its test files in `androidTest/`. If a phase needs a file, library or permission that is not named here, I say so in the report, and ask first if it is a library or a permission.

**Permissions:** internet for Google Drive (phase 8). Biometric adds its own, which the user is not asked about.

## 5. Database

No table is added or changed: all tables for release 1 exist since phase 1. The search index is filled from the pages. If a change is needed after all, it is made with a migration that keeps the memories on the phone, and I ask first.

## 6. Checks

The checks are those named for each phase in the implementation plan. Data loss is tested hardest: an export, import, backup or restore that is stopped halfway must leave the diary unchanged.

## 7. What only the owner can do

| What | Needed for |
| --- | --- |
| Create a Google Cloud project "PalNote", turn on the Google Drive API, choose External, add a test account, and create a client of type Android with package `com.palnote.diary` and SHA-1 `9D:E3:27:64:31:B2:98:7C:64:3D:2A:02:37:14:A6:91:F6:E4:02:86`. These values are not secret | The real Google Drive test in phase 8. Without it, I can test with a pretend Drive only |
| Try fingerprint, sending to ChatGPT and Gemini, and Drive on the phone | Phases 5, 6 and 8 |
| Make and keep the signing key, open a Google Play developer account, find 12 testers for 14 days if Google asks for it | Phase 9 |
| Read the Hindi texts | Phase 9 |

Publishing on Google Play is not part of this plan. It needs a separate go-ahead.

## 8. Risks

| Risk | Plan |
| --- | --- |
| A fault found late touches several phases | One branch per phase, all earlier tests run again after each phase |
| Google Drive has never been tried for real | Said plainly in the report until it has passed |
| Memories are lost before backup exists | Made-up memories only until phases 7 and 8 have passed on the phone |
