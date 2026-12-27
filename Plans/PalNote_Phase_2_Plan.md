# पलNote: phase 2 plan, pages and photos

**Status:** Waiting for the owner's approval. No code is written before that.
**Date:** 27 December 2026
**Based on:** `Plans/PalNote_Implementation_Plan.md`, phase 2. Requirements 1.8. UI requirements 1.1.

## 1. Goal

The owner can write a memory with up to 2 photos, read it, change it, delete it and bring it back. Nothing is lost if the app is closed halfway.

**Requirements:** FR-010, FR-011, FR-013 to FR-015, FR-018, FR-020 (sharing into the app comes in phase 6), FR-021 to FR-026, FR-030, FR-092, FR-096, FR-107, FR-110 to FR-112, FR-120, NFR-015, NFR-016.
**Screen requirements:** UI-002, UI-003, UI-018 to UI-023, UI-026 (Edit and Delete), UI-027, UI-030 to UI-039, UI-090, UI-115.

## 2. What the user sees

| Screen | In phase 2 |
| --- | --- |
| Diary | The newest page with date, title, photos, note, category and tags. Buttons for the previous and next page. The real page turn comes in phase 3 |
| Write button | Round pen button in the middle of the tabs. Offers Camera, Gallery, File and Text only |
| Page editor | The user writes on the page itself. Date, category and tags are in a small bar above the keyboard. "Draft saved" appears quietly |
| Photo viewer | One photo full screen, with zoom, date, size and file type |
| Torn-out pages | Opened from Settings. Each page with its days left, Restore and Delete permanently |

Contents and Search keep their messages until phases 3 and 4. An empty diary now also shows "Add your first memory".

**Tap limits:** text-only memory 3, memory with one photo 5, restore a deleted page 3.

## 3. How data is kept safe

- **Original photos** are copied into the app and never changed. The copy is written under a temporary name, compared with the original by its SHA-256, and only then put in place.
- **Encryption:** photos and thumbnails are encrypted, like the database. Their key is protected by the phone's Android Keystore.
- **Drafts** are saved within 5 seconds of typing and when the app leaves the screen.
- **Removing a photo** deletes its file only when no page, draft or torn-out page uses it.
- **Torn-out pages** older than 30 days are deleted when the app starts.
- **Permissions:** none are needed. The camera is opened through the phone's own camera app, and photos through Android's photo picker.

## 4. Order of work

1. Page and photo storage, with its tests. No screen is built before these pass.
2. Page editor with text, date, category, tags and drafts.
3. Camera, gallery, file picker, limits and messages.
4. Reading a page, photo viewer.
5. Delete, Torn-out pages.
6. Code review, all tests on the Galaxy A52, use as a mobile user.

## 5. Files

All in `Source/PalNote/app/src/`. Text files, icons and the build file from phase 1 are changed where needed.

| Files in `main/java/com/palnote/diary/` | Purpose |
| --- | --- |
| `data/PageStore.kt` (new) | Save, change, delete and restore pages, with the limit of 2 photos |
| `data/DiaryDatabase.kt`, `data/Tables.kt`, `data/DiaryKeys.kt` (changed) | Reading and writing the tables, key for photos |
| `media/PhotoStore.kt` (new) | Copy, check, encrypt and remove originals |
| `media/PhotoReader.kt` (new) | Date, size and rotation of a photo; thumbnails |
| `media/PhotoSources.kt` (new) | Camera, gallery and file picker |
| `media/PhotoView.kt`, `media/PhotoViewer.kt` (new) | A photo on the page and full screen |
| `editor/WriteMenu.kt` (new) | Camera, Gallery, File, Text only |
| `editor/EditorScreen.kt`, `editor/EditorState.kt` (new) | Writing on the page, drafts |
| `editor/DetailsBar.kt` (new) | Date, category and tags |
| `book/DiaryScreen.kt` (changed), `book/DiaryPage.kt` (new) | Show a page, previous and next, Edit and Delete |
| `settings/TornOutPagesScreen.kt` (new), `settings/SettingsScreen.kt` (changed) | Torn-out pages |
| `ui/Buttons.kt` (new), `ui/IndexTabs.kt`, `ui/BookPage.kt` (changed) | Shared buttons and confirmation, the Write button |
| `PalNoteApp.kt`, `MainActivity.kt` (changed) | Open the database, move between the new screens |

| Other files | Purpose |
| --- | --- |
| `main/AndroidManifest.xml` (changed), `main/res/xml/camera_files.xml` (new) | Let the camera app write one photo for पलNote |
| `androidTest/.../PageStoreTest.kt`, `PhotoStoreTest.kt`, `EditorTest.kt`, `TornOutPagesTest.kt` (new), `ScreensTest.kt` (changed) | Tests |

## 6. Database

The app creates its encrypted database on the phone for the first time, with the tables from phase 1. No table is added. If a column has to change while building, it is changed in version 1, because no real diary exists yet.

## 7. Libraries

| Library | Version | Purpose |
| --- | --- | --- |
| AndroidX ExifInterface | 1.4.2 | Date and rotation of a photo |
| AndroidX Lifecycle ViewModel Compose | 2.11.1 | Keeps the editor's text when the phone is turned |

## 8. Checks

| Check | How |
| --- | --- |
| A page with 2 photos survives closing the app by force | Automatic, and by hand on the phone |
| The original's SHA-256 is unchanged, and the stored file shows nothing of the photo | Automatic |
| At most 5 seconds of typing are lost | Automatic |
| A third photo shows the limit, and no photo is dropped silently | Automatic |
| Damaged file, wrong type, over 50 MB, full storage | Automatic, with a clear message each time |
| A deleted page comes back with photos, note and tags; after 30 days it is gone | Automatic |
| A photo used by two pages stays when one page is deleted | Automatic |
| Every screen in both languages, light and dark, at 200% text size | Pictures, looked at one by one |
| Camera, gallery, tap limits, the phone being turned | On the Galaxy A52 |

## 9. Risks

| Risk | Plan |
| --- | --- |
| Large photos use too much memory | Read them in parts and show a smaller copy |
| Some phone cameras save HEIC, which older Android versions cannot show | Tell the user which file cannot be shown, and keep the others |
| The keyboard covers the writing line | Tested on the phone with large text |

## 10. Finished when

All checks pass, the code review has no serious finding open, and the owner has written, changed, deleted and restored a memory on the phone.

**Warning for testing:** use made-up memories only. Until backup exists (phase 7), removing the app also removes the diary.
