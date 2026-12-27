# पलNote: project context

Last updated: 27 December 2026

This file records where the project stands. Requirements are in `Requirements/PalNote_Requirements_Document.md`, and working rules are in `CLAUDE.md`.

## 1. Current status

The implementation plan for release 1 is approved. The requirement document is version 1.11 and the UI requirements are version 1.7.

Phase 0, stage 1 (AI handoff) is finished and passed, with a fallback for Gemini. Stage 2 (Google Drive) passes with a pretend Drive. The owner skipped the phone test, so the real Google Drive is unproven and must be tried before phase 8. The test app in `Source/poc/` is written and its automatic tests pass on an Android 11 emulator. The owner tried it on a phone: the photo reaches ChatGPT and Gemini, and answers can come back. Gemini does not take the question by itself, ChatGPT shares only a web link, and answers are too long. Stages 3 and 4 (Hindi search, encryption and lock) pass their automatic tests; the lock and speed have not been tried on a phone.

Phase 1, the foundation of the real app in `Source/PalNote/`, is built. All 13 automatic tests passed on the owner's Galaxy A52 (Android 14): encrypted database with Hindi search (7), first start (1), settings (4), and every screen in both languages and modes at normal and 200% text size (1). The owner has not accepted the app yet. The start time was 1.4 seconds in one measurement of the first test build.

Phase 2, pages and photos, is written: write, read, change, delete and restore a memory with up to 2 photos. All 45 automatic tests passed on the owner's Galaxy A52. One settings test failed the first time and passed the second: it did not wait for the diary to load, and it is corrected but not yet run again on the phone. The check by hand passed too: a draft and a page survive closing by force, the text stays when the phone is turned, camera, gallery and file open, and a deleted page comes back. The owner replied "ok" to the phase 2 report on 27 December 2026.

Phases 3 to 9 are written: page turning and Contents, search, cover with owner's details and lock, Ask AI, export and import, Google Drive backup, privacy policy and store page text. On 27 December 2026 all 122 automatic tests ran on the owner's Galaxy A52: 119 passed, 2 failed, 1 was skipped. `backReturnsToTheDiary` failed twice because the test looked for one "Search" text and found two; it is corrected but not yet run again. `filtersCanBeClearedWhenNothingIsFound` found no screen the first time and passed the second time; the cause is unknown. The skipped test needs a plain connection, which the phone refuses; it passes on the build machine. With 10,000 pages the Diary took 1.1 s, Contents 0.8 s and search 0.3 s, within NFR-009. The app started in 2.0 s. The pictures from the phone have not been looked at, the release build has not run on a phone, and the real Google Drive and sending to ChatGPT and Gemini from the app have not been tried.

Version 1.1, the owner's observations of round 1, was installed on the owner's Galaxy A52 on 27 December 2026 over version 1.0. Of 138 automatic tests 133 passed, 4 failed and 1 was skipped. The 4 were all of `SettingsTest`: the diary lock is now on from the start, and the test did not open the locked diary. The test is corrected. The app started in 1.5 s; with 10,000 pages the Diary took 1.0 s, Contents 0.9 s and search 0.4 s. A copy of the database from before the update is on the phone, in the app's private folder `files/before-1.1`.

Version 1.2, the owner's observations of rounds 2 and 3, is written. It was installed on the Galaxy A52 on 27 December 2026 and starts in 1.6 s. The 81 tests of the changed screens passed on the phone, with the 4 corrected settings tests. Two of them failed the first time and passed the second: `googleDrive` in `ScreensTest` did not wait for the screen, which is corrected but not yet run again on the phone; the cause for `aPastedAnswerIsCheckedAndStaysApartFromTheNote` in `AskAiTest` is unknown.

Version 1.3, the owner's observations of round 4, is written: Contents as one list with a search icon, moving a page by dragging its row, and swiping between the screens. All 145 automatic tests that run on the build machine passed, and the pictures of Contents in both languages and modes were checked. Round 5 went into the same version: a share icon on every page, the developer and address in About, and feedback by mail. All 152 tests on the build machine passed with it. At the owner's request it was installed on the Galaxy A52 over version 1.2 on 27 December 2026 and starts without an error (3.0 s at the first start after the update). A copy of the version 1.2 database is on the phone in `files/before-1.3`. No automatic test has run on the phone with version 1.3. The owner has suspended phone tests until all his observations are built; then everything is tested together.

Version 1.4, the owner's observations of round 6, is written: date at the left and Ask AI and Share at the right of a page's last line, and the search icon in Contents opens Search with the keyboard. All 154 automatic tests on the build machine passed. It was installed on the Galaxy A52 over version 1.3 on 27 December 2026 and starts without an error, in 2.9 s and 2.3 s. Eight later cold starts took 2.4 s on average with the screen off, and 1.5 s with the screen on. Root cause: the phone runs the test (debug) build and there were no settings for an optimised build (BUG-007). Version 1.2 took 1.6 s in one measurement; whether the difference comes from the measuring is not known. A copy of the version 1.3 database is on the phone in `files/before-1.4`. No automatic test has run on the phone with it.

Version 1.5 is the first optimised build (`release` in `Source/PalNote/app/build.gradle.kts`): unused code is removed and it is not debuggable. Its screens are those of 1.4. All 154 automatic tests on the build machine passed, but they test the code before it is optimised. It was installed on the Galaxy A52 over version 1.4 on 27 December 2026 and starts in 0.41 s; version 1.4 took 1.49 s (8 cold starts each, screen on). No error at the start. The other functions of the optimised build have not been tried on a phone. A copy of the version 1.4 database, without the photos, is on the phone in `files/before-1.5`; it can be reached only after a test build is installed over 1.5.

## 2. Features

Status is Planned, In progress or Done. Done means its check has passed.

| Requirement | Feature | Status | Main files | Updated |
| --- | --- | --- | --- | --- |
| FR-042, FR-046, FR-121, FR-130, FR-131 | AI handoff test, throwaway (phase 0, stage 1) | Done | `Source/poc/` | 27 Dec 2026 |
| FR-070, FR-072, FR-076, FR-077 | Google Drive backup test, throwaway (phase 0, stage 2) | In progress, phone test skipped | `Source/poc/` | 27 Dec 2026 |
| FR-003, FR-004, FR-096, FR-126, FR-135, FR-136 | Search, encryption and lock test, throwaway (phase 0, stages 3 and 4) | In progress, phone test skipped | `Source/poc/` | 27 Dec 2026 |
| FR-096, FR-100 to FR-106 | Foundation of the real app: encrypted database, four screens, Hindi and dark mode (phase 1) | In progress, waiting for the owner's check | `Source/PalNote/` | 27 Dec 2026 |
| FR-010 to FR-026, FR-030, FR-092, FR-107, FR-110 to FR-112, FR-120 | Write, read, change, delete and restore a memory with photos; drafts; encrypted photos (phase 2) | Done | `Source/PalNote/` (`editor/`, `media/`, `book/`, `data/PageStore.kt`, `settings/TornOutPagesScreen.kt`) | 27 Dec 2026 |
| FR-012, FR-017, FR-166 | Page turn, Contents, Go to date (phase 3) | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`book/`) | 27 Dec 2026 |
| FR-060, FR-061, FR-064, FR-135, FR-136 | Search with filters and marked words (phase 4) | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`search/`) | 27 Dec 2026 |
| FR-001 to FR-005, FR-007, FR-090, FR-091, FR-125 to FR-128, FR-167 to FR-169 | Cover, welcome pages, owner's details, diary lock (phase 5) | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`owner/`, `lock/`, `settings/LockScreen.kt`) | 27 Dec 2026 |
| FR-031 to FR-035, FR-040, FR-042 to FR-044, FR-046 to FR-048, FR-050, FR-051, FR-093, FR-121, FR-128, FR-130, FR-131, FR-170 | Ask AI, answers on the page, items shared into the diary (phase 6) | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`ai/`) | 27 Dec 2026 |
| FR-074, FR-075, FR-077, FR-095, FR-113, FR-114, FR-117, FR-140, FR-141 | Save the diary in a file, bring it back by merge or replace, delete all data (phase 7) | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`backup/`, `settings/PrivacyScreen.kt`) | 27 Dec 2026 |
| FR-006, FR-070, FR-072, FR-076, FR-081 to FR-083, FR-115 | Google Drive: connect, back up, restore, recovery key, reminder (phase 8). Tested with a pretend Drive only; the real one needs the owner's Google Cloud project | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`backup/`) | 27 Dec 2026 |
| FR-165 | Privacy policy in both languages, store page text, release build without a signing key (phase 9) | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`res/raw`), `Requirements/PalNote_Store_Page.md` | 27 Dec 2026 |
| FR-002, FR-012, FR-015, FR-101, FR-171 | Owner's observations, round 1: cover at every start, lock on by default, crop, page slider, tearing a page with Undo, one menu, lighter paper, title before date | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`owner/Cover.kt`, `lock/`, `media/CropScreen.kt`, `book/PageSlider.kt`, `book/PageTear.kt`) | 27 Dec 2026 |
| FR-010, FR-011, FR-040, FR-101 | Owner's observations, rounds 2 and 3: italic font for the name, Ask AI only on the page, date beside it, photos at their own angle and two side by side, page numbers on the slider | In progress, automatic tests passed on the phone, check by hand to do | `Source/PalNote/` (`book/DiaryPage.kt`, `book/PageSlider.kt`, `media/PhotoView.kt`, `ui/Type.kt`) | 27 Dec 2026 |
| FR-012, FR-016, FR-166 | Owner's observations, round 4: Contents without months, search icon, moving pages (database version 3), swiping between the screens | In progress, automatic tests passed on the build machine, not yet run on the phone | `Source/PalNote/` (`book/ContentsScreen.kt`, `book/RowDrag.kt`, `data/PageOrder.kt`, `ui/ScreenSwipe.kt`) | 27 Dec 2026 |
| FR-172, FR-173 | Owner's observations, round 5: share a page, developer and address in About, feedback by mail | In progress, automatic tests passed on the build machine, not yet run on the phone | `Source/PalNote/` (`book/SharePage.kt`, `settings/Feedback.kt`, `settings/SettingsScreen.kt`) | 27 Dec 2026 |
| FR-060, FR-172 | Owner's observations, round 6: buttons under the right thumb, search from Contents | In progress, automatic tests passed on the build machine, not yet run on the phone | `Source/PalNote/` (`book/DiaryPage.kt`, `book/ContentsScreen.kt`, `search/SearchScreen.kt`) | 27 Dec 2026 |
| None | `README.md` for visitors on GitHub, with 7 new screenshots of version 1.5. It is on `main` and says "Download coming soon". The owner made the permanent key; it is in the repository's secrets `PALNOTE_KEY` and `PALNOTE_KEY_PASSWORD`. The hand-started script `release.yml` builds and signs version 1.5 into a draft release. The signed APK was installed on an Android 11 emulator, opened, and a text page was written. The README has the download link, which works after the owner publishes the release | In progress, waiting for the release to be published | `README.md`, `Source/Images/Readme/`, `.github/workflows/release.yml` | 27 Dec 2026 |

Add a row when a plan is approved.

## 3. Open bugs

| ID | Found | Problem | How to reproduce | Requirement |
| --- | --- | --- | --- | --- |
| BUG-008 | 27 Dec 2026 | The app stops with a `NullPointerException` in `book/PageTurn.kt` (`drawPart`) when Android cannot make the picture of the page that is being turned. `layer.toImageBitmap()` then holds no bitmap. Android logs `ThreadedRenderer: Error reading image: -30001`. Not seen on a real phone | Every page turn on a slow Android 11 emulator without hardware acceleration | FR-012 |

The next ID is BUG-009.

## 4. Fixed bugs

| ID | Fixed | Cause | Fix | Check |
| --- | --- | --- | --- | --- |
| BUG-001 | 27 Dec 2026 | Headings had no colour of their own and were black on dark paper | `ui/Theme.kt` sets the ink colour for all text | Pictures of every screen in dark mode |
| BUG-002 | 27 Dec 2026 | "Your diary is empty" was placed without regard to the writing lines, so a line ran through it | Lines are as far apart as the lines of the text (`ui/BookPage.kt`, `book/DiaryScreen.kt`) | Pictures at normal and 200% text size |
| BUG-003 | 27 Dec 2026 | The text field was only as wide as its words, and handwriting reaches over the end of a word | The field fills its place (`ui/Buttons.kt`) | Pictures of the editor on the build machine; automatic tests passed on the phone, check by hand to do |
| BUG-004 | 27 Dec 2026 | Focus on the note scrolled the page | The page returns to its top (`editor/EditorScreen.kt`) | Pictures of a new page at 200%; automatic tests passed on the phone, check by hand to do |
| BUG-005 | 27 Dec 2026 | The backup page drew its status a moment late, so its buttons moved under the finger | The status is read before the page is drawn (`backup/BackupScreen.kt`) | `googleDrive` in `ScreensTest` on the build machine; automatic tests passed on the phone, check by hand to do |
| BUG-006 | 27 Dec 2026 | After Delete all diary data the new diary opened at the page where the old one was left | The kept state of the book is removed (`MainActivity.kt`) | `deleteAllRemovesEverythingAndNeedsTheOwner` on the build machine; automatic tests passed on the phone, check by hand to do |
| BUG-007 | 27 Dec 2026 | The app started slowly: 1.5 s with the screen on, 2.4 s with it off. The phone ran the test build | Optimised `release` build, plan `Plans/PalNote_Faster_Start_Plan.md` | 0.41 s on the Galaxy A52, average of 8 cold starts |

## 5. Decisions

Newest first. Only decisions the owner has made.

| Date | Decision | Reason |
| --- | --- | --- |
| 27 Dec 2026 | Leave BUG-008 for now | The owner does not see it on the phone |
| 27 Dec 2026 | The key is made with Windows, and GitHub signs the APK with a script started by hand | The owner does not want to install Java |
| 27 Dec 2026 | README directly on `main` now; the key and the APK download wait | Owner's instruction |
| 27 Dec 2026 | Make a permanent signing key before the APK is offered on GitHub | Updates install over the app and keep each diary |
| 27 Dec 2026 | README plan approved: for a wide audience, warm and simple, with the reason for the app (lost screenshots, no search, no backup), drawn sample pictures and a direct APK download | Owner's approval and instructions |
| 27 Dec 2026 | Round 6 plan approved: Share moves to the end of the page beside Ask AI, the date to the left; the search icon in Contents opens Search, and Go to date leaves Contents | Owner's choice |
| 27 Dec 2026 | Round 5 plan approved: share icon at the top right of a page, photos shared with title, note and footer; feedback by e-mail to Rajesh.Vedi@gmail.com | Owner's choice |
| 27 Dec 2026 | No tests on the phone until all observations are built; then all are tested together | Owner's instruction |
| 27 Dec 2026 | Round 4 plan approved: Contents as one list with page 1 at the top, pages moved by dragging, swiping between the screens | Owner's approval |
| 27 Dec 2026 | Round 3 plan approved: date at the right beside Ask AI, 1 and the number of pages at the ends of the slider, page number always above the pointer | Owner's choice |
| 27 Dec 2026 | Round 2 plan approved: Tiro Devanagari Hindi Italic for the owner's name (font B), Ask AI not in the menu, date at the end of the page, tilted photos, two side by side | Owner's choice |
| 27 Dec 2026 | New app icon with a smaller loop and a larger name (`Source/Images/Final Logo/App icon 2/`). The logo on the cover stays | Owner's request and approval |
| 27 Dec 2026 | Plan for the first observations approved: cover at every start as in the sample screens, lock on by default, crop, slider, tearing a page, lighter paper, title before date. Profile save (point 9) dropped | Owner's approval |
| 27 Dec 2026 | Plan for phases 4 to 9 approved: libraries AndroidX Biometric 1.4.0 and Google play-services-auth 22.0.0, ChatGPT and Gemini as first AI apps, and the app asks whose owner details to keep when two diaries are merged | Owner's approval |
| 27 Dec 2026 | A backup holds the pages as readable JSON, not as a database copy. It is safer to check, and does not depend on SQLCipher or Android | Made while building phase 7, to be confirmed by the owner |
| 27 Dec 2026 | Code all remaining phases (3 to 9) and test them on the phone all at once | Owner's instruction |
| 27 Dec 2026 | Phase 2 plan approved, with the libraries ExifInterface and Lifecycle ViewModel Compose | Owner's approval |
| 27 Dec 2026 | Phase 1 plan approved. Tests run on the owner's Galaxy A52 by USB cable, not on a cloud emulator | Owner's choice |
| 27 Dec 2026 | Move to phase 1 without the lock and speed test on a phone. Check speed in phase 4 and the lock in phase 5 | Owner's choice |
| 27 Dec 2026 | Search and lock test approved as the last test before the real app. Reading text in images moves to release 2; language and mode are checked in phases 1 and 2 | Owner's approval |
| 27 Dec 2026 | Skip the Google Drive phone test, assume it works, and move on | Owner's choice |
| 27 Dec 2026 | Google Drive test plan approved | Owner's approval |
| 27 Dec 2026 | No second round of the AI test. Test short answers, copying the question and the ChatGPT link message in phase 6 | Owner's choice |
| 27 Dec 2026 | AI answers of one or two short lines (FR-170) | Owner's request after trying the test app |
| 27 Dec 2026 | Implementation plan 1.1 approved. Coding starts with the AI handoff test only | Owner's approval |
| 27 Dec 2026 | Main rule: the app must be super easy to use. Work goes in phases, each with code review, testing and a review as a mobile user | Owner's instruction |
| 27 Dec 2026 | Write the implementation plan first; code only after the owner approves it | Owner's instruction |
| 27 Dec 2026 | Self-improvement, communication, workflow and quality rules added to `CLAUDE.md` | Owner's working rules |
| 27 Dec 2026 | The SQLite database may be read, written and updated directly; `.sql` scripts are no longer required | Owner's decision: SQLite, not a server database |
| 27 Dec 2026 | Code, database files, images and other files the app depends on go inside `Source/`; requirements, plans, skills and other `.md` files stay outside it | Owner's working rule |
| 27 Dec 2026 | Final logo: gold infinity loop with three photos and the name पलNote on the plum diary cover, in one even gold gradient (UI-104) | Owner's choice; no heart in the logo |
| 27 Dec 2026 | UI requirements 1.0 approved | Owner's approval |
| 27 Dec 2026 | The app looks and works like a real diary, with neumorphism for buttons and fields | Owner's idea for the product |
| 27 Dec 2026 | Ask for the user's name, date of birth, gender and profile photo; all optional (FR-167 to FR-169) | Owner's choice |
| 27 Dec 2026 | A small हिन्दी switch on the welcome screen (FR-101) | Owner's choice |
| 27 Dec 2026 | Redesign the logo now that the UI is final; the current logo is not final | Owner's choice |
| 27 Dec 2026 | Page turning in the first release: matte paper that follows the finger (FR-012, now P0) | Owner's choice |
| 27 Dec 2026 | The app opens on the diary book at the latest page (FR-166) | Owner's choice |
| 27 Dec 2026 | No code for now | Owner's instruction |
| 27 Dec 2026 | Requirement document approved with its recommendations: Kotlin with Jetpack Compose, Google Drive first, optional backup encryption, Android 8.0 minimum subject to testing | Owner's approval |
| 27 Dec 2026 | Keep this file and update it at the end of every task | Each session starts with the current state |
| 27 Dec 2026 | No code change without an approved implementation plan | Owner's working rule |
| 27 Dec 2026 | At most 2 images per page | Owner's choice |
| 26 Dec 2026 | Android only | Owner's focus for the product |
| 26 Dec 2026 | English interface by default, Hindi selectable | Owner's choice |
| 26 Dec 2026 | Light mode by default, dark mode selectable | Owner's choice |
| 26 Dec 2026 | Add the must-have features the first documents left out | Owner accepted the analysis |

Still open: see "Open decisions" in the requirement document. The first AI assistants and the oldest Android version depend on test results. 

## 6. Next step

0. The owner sends the rest of the observations. He tries version 1.5 on the phone meanwhile, above all a page with a photo, search, share, Ask AI, export and import. When all are built: copy the database on the phone, install, run all tests on the Galaxy A52. The automatic tests need the test build, installed over 1.5 with the same key.
1. Try by hand on the Galaxy A52: fingerprint, turning the phone, ChatGPT and Gemini, sharing into the diary, export and import, crop, slider and tearing a page.
2. The owner says the Google Cloud project is made (27 December 2026). Before that, Google refused the backup on the phone. The real Google Drive is to be tried again.
3. The owner merges the pull requests of phases 0 to 9 and of the observations in that order.
   The README is already on `main`. After the merge, change its developer links from the branch to `Source/`. Next: the owner publishes the draft release, makes the repository public, and protects `main` with a ruleset (needs a public repository or GitHub Pro). The signed APK does not install over the test build on the Galaxy A52: export the diary first, then uninstall, install and import.
4. Record the result of each acceptance criterion. Then the owner's part of `Requirements/PalNote_Store_Page.md`. Publishing needs a separate go-ahead.

Until backup has passed on the phone, only made-up memories belong in the app.

## How to update this file

- Update it as the last step of every approved task. This needs no separate approval.
- Rewrite sections 1 and 6. Do not add to them.
- Add or change rows in sections 2 to 5, and change the date at the top.
- Move a bug from "Open" to "Fixed" only after its check passes. Never reuse a bug ID.
- Write facts and file paths. Do not copy code, requirements, diary content, passwords or tokens.
- When the file passes about 300 lines, move older fixed bugs and finished features to `project_history.md`.
