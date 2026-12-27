# पलNote: implementation plan, release 1

**Version:** 1.1\
**Status:** Approved by the owner on 27 December 2026. Only section 8 may be coded so far.\
**Date:** 27 December 2026\
**Based on:** Requirements 1.8, UI requirements 1.1

## 1. Goal

Build the first release of पलNote for Android: a private diary that works offline, looks like a real diary, and covers all 87 P0 requirements.

**Main rule: the app must be super easy to use.** If a feature works but is not easy, it is not finished.

Release 2 features, such as OCR, calendar, On this day and automatic backup, are not part of this plan.

## 2. How this fits with the proof-of-concept plan

The proof of concept comes first and is phase 0 here. It tests seven risky parts with a small throwaway project. Its results can change later phases, so the real app starts after stages 1 to 4 are done and the owner agrees to continue. Stages 5 and 7 must finish before the phase that needs them. The owner approved these changes on 27 December 2026: the checks of stage 6 are done in phases 1 and 2, reading text in images moves to release 2, and the Google Drive test on a phone must pass before phase 8.

`Plans/PalNote_Proof_of_Concept_Plan.md` stays the detailed plan for that part.

## 3. Easy to use: how it is measured

"Super easy" is checked with these limits in every phase. Each limit applies from the phase that builds the feature. Taps count from the open diary page, except on first use. The limits are proposals, and can be tightened after the first trial.

| Task | Limit |
| --- | --- |
| Write a memory with one photo | 5 taps, plus typing |
| Write a text-only memory | 3 taps, plus typing |
| Open a page from last month | 3 taps |
| Search and open a result | 3 taps, plus typing |
| Start using the app for the first time, skipping everything optional | 6 taps |
| Change to Hindi on the welcome screen | 1 tap |
| Turn on dark mode | 3 taps |
| Restore a deleted page | 3 taps |
| Back up now, once connected | 3 taps |

Every screen must also pass these questions:

1. Can a new user tell what to do within 5 seconds, without help?
2. Is there one clear main button?
3. Can it be used with one hand?
4. Are the words simple, with no technical terms, in both languages?
5. Can the user go back or undo without losing anything?
6. If something fails, does the message say what to do next?

This rule is NFR-017 in the requirement document.

## 4. What happens in every phase

| Step | What I do | Finished when |
| --- | --- | --- |
| 1. Plan | List the exact files and checks for the phase | The owner approves |
| 2. Build | Write the code and its automatic tests | The app builds without errors |
| 3. Code review | Review all changes again from the start, for faults, data loss, privacy, speed, and fit with the requirements and CLAUDE.md | No serious finding is open. Smaller ones are fixed or listed |
| 4. Test | Run the automatic tests and the phase check. Also test no internet, full storage, refused permission, and closing the app halfway | All pass. A failure is fixed and tested again |
| 5. Use it like a mobile user | Install the app and do real tasks by tapping the screen, without looking at the code. Count taps, take screenshots and note anything confusing | All limits in section 3 are met, and every screen passes the six questions |
| 6. Owner tries it | Give the owner the app, a list of 3 to 5 tasks and a short report | The owner accepts the phase |

If step 3, 4 or 5 finds a problem, the fix goes through the same steps again.

### Users I act as in step 5

| User | What I look for |
| --- | --- |
| First-time user | Finds the way without instructions |
| Hindi reader | Uses only the Hindi interface, from the welcome screen on |
| Older person | Largest text size, slower and less exact taps |
| Busy person | One hand, interrupted by a call, returns later |
| Careless user | Wrong taps, back button, deleting by mistake |
| User without internet | Everything except AI and backup still works |

### Limits of my testing

I plan to test on an Android emulator, or on a phone connected to the owner's computer. This needs Android Studio there and the owner's permission to run it. If neither works, I say so, and the owner does step 5 with my task list. I cannot judge how a page turn feels under a finger, or use a real fingerprint. The owner checks these on a real phone. Before release, at least 5 people who have never seen the app also try it.

## 5. Phases

Each phase follows the six steps in section 4 and ends with an app the owner can install and try.

| No. | Phase | What the owner can do at the end | Needs |
| --- | --- | --- | --- |
| 0 | Proof of concept | See which risky parts work on real phones | Approval of this plan |
| 1 | Foundation | Open an empty diary, and switch language and light or dark mode | Stages 1 to 4 |
| 2 | Pages and photos | Write, edit and delete pages with up to 2 photos | Phase 1 |
| 3 | Diary book | Turn pages like a real diary and use Contents | Phase 2, stage 7 |
| 4 | Search | Find pages by Hindi or English words, date, tag and category | Phase 2 |
| 5 | Cover, owner and lock | See their name on the cover and lock the diary | Phase 3 |
| 6 | Ask AI and sharing | Send a photo to an AI app and save the answer | Phase 5 |
| 7 | Export, import and restore | Move the whole diary with one file | Phase 5, stage 5 |
| 8 | Google Drive backup | Back up and restore through Google Drive | Phase 7, stage 2 on a real phone |
| 9 | Release | Install from Google Play | All |

### Phase 1: Foundation

- Create the Android project, theme, fonts, index tabs and app icon from the approved logo files.
- Create the encrypted SQLite database with the tables for release 1.
- Add English and Hindi text files, and a build check that fails when a Hindi text is missing.

**Requirements:** FR-096, FR-100, FR-101, FR-102, FR-103, FR-104, FR-105, FR-106

**Check:** on a phone set to Hindi and dark mode, the first start is English and light. Switching works at once. The database file cannot be read without its key.

**As a mobile user:** Open the app for the first time and change it to Hindi and dark mode.

### Phase 2: Pages and photos

- Page editor, camera, gallery, file picker, photo viewer, tags and category.
- Safe storage of originals, thumbnails, draft autosave, Torn-out pages.

**Requirements:** FR-010, FR-011, FR-013, FR-014, FR-015, FR-018, FR-020, FR-021, FR-022, FR-023, FR-024, FR-025, FR-026, FR-030, FR-092, FR-110, FR-111, FR-112, FR-120

FR-020 is finished in phase 6, when sharing into the app is added.

**Check:** a page with 2 photos survives closing the app by force. The original's hash is unchanged. A third photo shows the limit. A deleted page can be restored.

**As a mobile user:** Write a memory with a photo, stop halfway, come back and finish it. Delete it and bring it back.

### Phase 3: Diary book

- Paper page turn, slide fallback, opening on the latest page, Contents by month, Go to date.

**Requirements:** FR-012, FR-017, FR-166

**Check:** with 10,000 test pages, the Diary and Contents each open within 2 seconds on a mid-range phone. Long notes scroll without turning the page.

**As a mobile user:** Go back to a page from last month, once by turning pages and once from Contents.

### Phase 4: Search

- Hindi-aware search index, filters, highlighted results.

**Requirements:** FR-060, FR-061, FR-064, FR-135, FR-136

**Check:** all search tests in the `palnote-data-and-search` skill pass, and results appear within 500 ms with 10,000 pages.

**As a mobile user:** Find an old memory when only one word of it is remembered, in Hindi and in English.

### Phase 5: Cover, owner and lock

- Closed cover, welcome pages, owner's details, diary lock, hidden content in recent apps.

**Requirements:** FR-001, FR-002, FR-003, FR-004, FR-005, FR-007, FR-090, FR-091, FR-125, FR-126, FR-127, FR-128, FR-167, FR-168, FR-169

FR-128 is tested again in phase 6. The backup and export parts of FR-169 are finished in phases 7 and 8.

**Check:** with the lock on, only the cover and name can be seen. All four owner's details can be skipped. The lock cannot be turned off without unlocking.

**As a mobile user:** Start fresh and skip everything. Then add a name and turn on the lock from Settings.

### Phase 6: Ask AI and sharing

- Question screen, check screen, clean photo copy, handoff, paste or share back, answer review.
- Receive photos and text shared from other apps.

**Requirements:** FR-031, FR-032, FR-033, FR-034, FR-035, FR-040, FR-042, FR-043, FR-044, FR-046, FR-047, FR-048, FR-050, FR-051, FR-093, FR-121, FR-130, FR-131, FR-170

**Check:** the shared copy has no location data. Cancel sends nothing. A saved answer stays separate from the user's note.

**As a mobile user:** Ask an AI app about a photo and keep its answer. Share a photo from the gallery into the diary.

### Phase 7: Export, import and restore

- One backup format for both files and Google Drive.
- Export, import, merge or replace, version check, delete all diary data.

**Requirements:** FR-074, FR-075, FR-077, FR-095, FR-113, FR-114, FR-117, FR-140, FR-141

**Check:** a diary exported on one phone and imported on another has the same pages, order and photo hashes. An import stopped halfway leaves the existing diary unchanged.

**As a mobile user:** Move the diary to a second phone with one file, without help.

### Phase 8: Google Drive backup

- Connect, back up now, restore, status, retry, reminder, optional encrypted backup with a recovery key.

**Requirements:** FR-006, FR-070, FR-072, FR-076, FR-081, FR-082, FR-083, FR-115

**Check:** restore works after reinstalling and on a second phone. An interrupted backup can be retried without duplicates. An encrypted backup opens only with the recovery key.

**As a mobile user:** Connect Google Drive, back up, and tell from the screen whether the diary is safe.

### Phase 9: Release

- Privacy policy in both languages, accessibility check, Hindi review, tests on old and new phones, store page.

**Requirements:** FR-165, and a final check of every P0 and NFR item

**Check:** every acceptance criterion in the requirement document passes, and each result is recorded.

**As a mobile user:** Install from the store and use every main feature for one week. Five new users do the main tasks without help.

## 6. Technical choices

| Part | Choice | Reason |
| --- | --- | --- |
| Language and screens | Kotlin with Jetpack Compose | Approved |
| Android versions | Oldest 8.0 (API 26), target 16 (API 36) | Approved; target is a Google Play rule |
| Database | SQLite through Room 3, encrypted with SQLCipher | Room 3 supports FTS5 search, and SQLCipher provides a driver for Room 3 |
| Photos on disk | Encrypted files, key held in Android Keystore | FR-096 |
| Google Drive | Google sign-in on the phone, then direct calls to Drive | No server needed |
| Structure | One app module with a folder per feature | Simple; split later only if needed |
| Tests | Automatic tests for data, search, backup and images; checks on real phones for lock, sharing and page turn | These parts can lose data or fail only on real phones |

Confirmed in the proof of concept: SQLCipher 4.22.0 includes FTS5 and works with the Hindi settings.

Exact library versions are fixed at the start of phase 1. New libraries after that need approval.

## 7. Files to be created

Nothing outside this list is created without a new approval.

```
Source/
  Images/                     existing design files, not changed
  poc/                        phase 0, throwaway test project
  PalNote/                    the app, from phase 1
    app/src/main/
      java/com/palnote/diary/
        ui/                   theme, tabs, shared diary controls
        book/                 diary book, page turn, contents
        editor/               write and edit pages
        media/                photos, thumbnails, hashes
        search/               Hindi rules, index, filters
        owner/                welcome, cover, owner's details
        lock/                 diary lock, keys
        ai/                   Ask AI, sharing in and out
        backup/               export, import, Google Drive
        data/                 database tables and access
        settings/             settings, privacy
      res/values/             English text
      res/values-hi/          Hindi text
    app/src/test/             automatic tests
    app/src/androidTest/      tests that need a phone
.gitignore                    keeps keys, passwords and build files out of GitHub
```

`project_context.md` is updated after each phase.

## 8. First step after approval: AI handoff test

This is stage 1 of the proof of concept, and the only code that approval of this plan starts.

| File in `Source/poc/` | Purpose |
| --- | --- |
| Gradle project files | Build the test app |
| `app/src/main/AndroidManifest.xml` | Register the app to receive shared text, and a temporary read-only photo link |
| `app/src/main/java/com/palnote/poc/MainActivity.kt` | One plain screen: choose a photo, type a question, send, show what came back |
| `app/src/main/java/com/palnote/poc/CleanCopy.kt` | Make a photo copy without location data |
| `app/src/androidTest/java/com/palnote/poc/CleanCopyTest.kt` | Prove that the copy has no location data and the original is unchanged |

**Database:** none.

**Check:** the test passes, and a table records for ChatGPT and Gemini whether the photo arrived, the question arrived and the answer came back.

**Review and test:** code review and tests as in section 4. The screens of this test app are plain, so the ease-of-use limits do not apply to it. I do note how many steps each AI app needs.

**Then stop.** The owner sees the results before stage 2 begins.

## 9. How approval works

1. Approval of this plan starts section 8 only.
2. At the end of each stage or phase, the owner gets one report: what was built, review findings, test results, taps counted, screenshots, and known problems. The file plan for the next step is in the same report, so one answer covers both.
3. A change in scope, a new library or a failed check stops the work until the owner decides.

## 10. GitHub

The private repository `rajeshvedi/-Note` is empty. Proposed use:

- Put the whole project folder in it, except keys, passwords and build files.
- Use one branch and one pull request per phase. The owner merges.
- Make the first commit when section 8 starts.

## 11. What is needed from the owner

| Item | Needed for |
| --- | --- |
| Android Studio on the computer, because the app is built and tested there | Section 8 |
| An Android phone with ChatGPT and Gemini installed and signed in | Section 8 |
| A second phone, if possible with Android 8 to 10 | Stages 2 and 7 |
| A Google Cloud project and a test Google account | Stage 2 |
| A Hindi reader | Phases 1 and 9 |
| A Google Play developer account | Phase 9 |

## 12. Decisions to make later

| Decision | Recommendation | Needed by |
| --- | --- | --- |
| Permanent app ID; it cannot be changed after publishing | `com.palnote.diary` | Phase 1 |
| First AI apps to support | Decide from the section 8 results | Phase 6 |
| Which owner's details to keep when two diaries are merged | Ask the user | Phase 7 |
| Safe storage of the key that signs the app; losing it can block updates | Google Play App Signing, and a copy of the upload key outside the project folder | Phase 9 |

## 13. Risks

| Risk | Plan |
| --- | --- |
| AI apps do not accept the photo or the question | Tested first, before the app is built |
| Google Drive needs repeated approval without a server | Tested in stage 2; backup is started by hand in release 1 |
| Page turn or shadows are slow on older phones | Tested in stage 7; pages slide instead |
| A fault loses diary data | Encrypted storage, restore and import are tested with interrupted runs; no release while such a test fails |
| Store release is delayed | Personal Google Play accounts created after 13 November 2023 need a closed test with at least 12 testers for 14 days. Find testers during phase 8 |

## 14. Sources

- [Room 3 releases](https://developer.android.com/jetpack/androidx/releases/room3)
- [SQLCipher for Android](https://github.com/sqlcipher/sqlcipher-android)
- [Google Play target version](https://developer.android.com/google/play/requirements/target-sdk)
- [Google Play closed testing rule](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- [Google authorization on Android](https://developer.android.com/identity/authorization)
