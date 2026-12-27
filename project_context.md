# पलNote: project context

Last updated: 27 December 2026

This file records where the project stands. Requirements are in `Requirements/PalNote_Requirements_Document.md`, and working rules are in `CLAUDE.md`.

## 1. Current status

The implementation plan for release 1 is approved. The requirement document is version 1.8 and the UI requirements are version 1.1.

Phase 0, stage 1 (AI handoff) is finished and passed, with a fallback for Gemini. Stage 2 (Google Drive) passes with a pretend Drive. The owner skipped the phone test, so the real Google Drive is unproven and must be tried before phase 8. The test app in `Source/poc/` is written and its automatic tests pass on an Android 11 emulator. The owner tried it on a phone: the photo reaches ChatGPT and Gemini, and answers can come back. Gemini does not take the question by itself, ChatGPT shares only a web link, and answers are too long. Stages 3 and 4 (Hindi search, encryption and lock) pass their automatic tests; the lock and speed have not been tried on a phone. The real app, `Source/PalNote/`, is not started, and no database exists.

## 2. Features

Status is Planned, In progress or Done. Done means its check has passed.

| Requirement | Feature | Status | Main files | Updated |
| --- | --- | --- | --- | --- |
| FR-042, FR-046, FR-121, FR-130, FR-131 | AI handoff test, throwaway (phase 0, stage 1) | Done | `Source/poc/` | 27 Dec 2026 |
| FR-070, FR-072, FR-076, FR-077 | Google Drive backup test, throwaway (phase 0, stage 2) | In progress, phone test skipped | `Source/poc/` | 27 Dec 2026 |
| FR-003, FR-004, FR-096, FR-126, FR-135, FR-136 | Search, encryption and lock test, throwaway (phase 0, stages 3 and 4) | In progress, phone test skipped | `Source/poc/` | 27 Dec 2026 |

Add a row when a plan is approved.

## 3. Open bugs

| ID | Found | Problem | How to reproduce | Requirement |
| --- | --- | --- | --- | --- |

None. The next ID is BUG-001.

## 4. Fixed bugs

| ID | Fixed | Cause | Fix | Check |
| --- | --- | --- | --- | --- |

None.

## 5. Decisions

Newest first. Only decisions the owner has made.

| Date | Decision | Reason |
| --- | --- | --- |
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

Still open: see "Open decisions" in the requirement document. The first AI assistants and the oldest Android version depend on test results. The rule for merging two different owner profiles is also open.

## 6. Next step

The owner approves `Plans/PalNote_Phase_1_Plan.md`, the first part of the real app. Still to be tried on a phone: search speed (phase 4), lock (phase 5) and Google Drive (before phase 8).

## How to update this file

- Update it as the last step of every approved task. This needs no separate approval.
- Rewrite sections 1 and 6. Do not add to them.
- Add or change rows in sections 2 to 5, and change the date at the top.
- Move a bug from "Open" to "Fixed" only after its check passes. Never reuse a bug ID.
- Write facts and file paths. Do not copy code, requirements, diary content, passwords or tokens.
- When the file passes about 300 lines, move older fixed bugs and finished features to `project_history.md`.
