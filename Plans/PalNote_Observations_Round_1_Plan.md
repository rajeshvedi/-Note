# पलNote: plan for the owner's observations, round 1

**Status:** Approved by the owner on 27 December 2026. The lock is on from the start, as recommended\
**Date:** 27 December 2026\
**Based on:** the owner's message of 27 December 2026 after trying version 1.0 on the Galaxy A52. The owner then said that Contents works, and removed point 9 (save button for the profile). Point 11 is the owner's later message about the cover

## 1. Goal

The app opens like a diary, shows the memory first and keeps the tools out of the way. The 9 remaining observations and the later change of the cover are solved and tested on the phone in one round.

![How it will look](Images/Observations_Round_1.png)

## 2. What changes for the user

| No. | Observation | Why it is so today | What will change |
| --- | --- | --- | --- |
| 1 | Cover does not appear | The cover is shown only while the diary is locked, and the lock is off | The cover appears at every fresh start, and again whenever the diary has locked itself. It does not appear after a short visit to the camera or gallery. It looks like the owner's sample screen of the cover (`https://claude.ai/artifact/UnwCqHeA7qrx5SbDNqvNZv`) |
| 2 | Open should ask for fingerprint or PIN | The lock is a choice that has to be turned on first | Tap Open diary, the phone asks for fingerprint, face or PIN, and the cover swings open. This is on from the start on a phone that has a screen lock. It can be turned off in Settings |
| 3 | Crop after gallery or camera | Only the profile photo can be fitted | A crop page opens for each new photo: drag the corners, Done, or "Use the whole photo". The editor gets a Crop button to change it later. The original is kept, and AI apps get only the cropped part |
| 4 | Contents before Diary | The tabs are in the order Diary, Contents | Order: Contents, Diary, Write, Search, Settings. The app still opens on the diary. |
| 5 | Lighter page | Paper colour `#F1E9DA` | 20% lighter: `#F4EDE1`, with slips, lines and shadows to match. Dark mode stays |
| 6 | Pagination is old fashioned | Two arrows and "Page 1 of 5" | A slim slider. While it is moved, a small card shows the photo, title and date of the page. Turning with a finger stays. With TalkBack, next and previous page stay as actions |
| 7 | Tearing effect | Delete asks a question and the page is simply gone | Two fingers on the page and a pull tear it along the spine, following the fingers, with a light vibration. Let go early and it closes again. Delete plays the same tear. Then "Page torn out" with Undo is shown for some seconds, in place of the question before. The page stays in Torn-out pages for 30 days as now |
| 8 | Title at the top, date small | The date is a large number above the title | Title first, then the date as one small quiet line. Without a title the page starts with the small date. The editor gets the same order |
| 10 | Edit, Paste AI answer and Delete at the top | They stand in the header of every page | Nothing stands above the memory. One "…" button beside the slider opens Edit, Ask AI, Paste AI answer and Delete |
| 11 | Cover: no Hindi / English switch at the top right, no year, name below Open diary | The welcome cover has the switch, and the name stands above the button. The app's cover has no year, only the sample screen | The cover shows the logo, Open diary, and the owner's name centred below it. The logo sits a little higher: its panel starts at 12% of the screen height, and Open diary at 66%, on the open and the locked cover. The language switch moves to the first welcome page after the cover, so that a Hindi reader still finds it, and stays in Settings |

## 3. Files

All under `Source/PalNote/app/src/main/`.

| File | Change |
| --- | --- |
| `MainActivity.kt`, `owner/Cover.kt`, `lock/LockedScreen.kt`, `lock/DiaryLock.kt` | Cover at every fresh start, question after Open, lock on by default |
| `owner/WelcomeScreen.kt`, `settings/LockScreen.kt` | Language switch on the first welcome page, texts for a lock that is already on, and the choice to turn it off |
| `media/CropScreen.kt` (new) | Crop page |
| `media/PhotoReader.kt`, `media/PhotoView.kt`, `ai/CleanCopy.kt`, `editor/EditorScreen.kt`, `editor/EditorState.kt` | Show, send and change the cropped part |
| `ui/IndexTabs.kt` | Tab order |
| `ui/Colors.kt` | Lighter paper |
| `book/PageSlider.kt` (new), `book/DiaryScreen.kt` | Slider with its card, "…" menu, no header |
| `book/PageTear.kt` (new), `book/PageTurn.kt` | Tearing with two fingers and on Delete, Undo |
| `book/DiaryPage.kt` | Title first, small date |
| `data/Tables.kt`, `data/DiaryDatabase.kt`, `data/PageStore.kt`, `backup/DiaryFile.kt`, `backup/DiaryImport.kt` | Keep the crop, also in backup and export |
| `res/values/`, `res/values-hi/`, `res/drawable/` | Texts in both languages, icons |
| Tests in `src/androidTest/` | New tests for each point, old ones adapted |

Documents: the UI requirements and the requirement document where these points change them, for example UI-001 (tabs), UI-016 (buttons), UI-021 (order on the page) and FR-002 (lock), and `project_context.md`.

No new library and no new permission.

## 4. Database

The table `page_photos` gets four optional columns for the crop. The database goes from version 1 to 2, and the memories on the owner's phone are kept. The step is tested with a version 1 database first. Before the new version is installed, the owner saves the diary in a file.

## 5. Order of work

1. Tab order, lighter paper, title and date (4, 5, 8)
2. Cover and lock (1, 2, 11)
3. Slider and "…" menu (6, 10)
4. Tearing (7)
5. Crop with the database step (3)
6. Code review, pictures of every screen in both languages and modes, all tests on the computer, then all tests on the Galaxy A52 in one run

## 6. Decision for the owner

| Decision | Recommendation |
| --- | --- |
| Should the diary be locked from the start? The requirement says that the user chooses | Yes, on phones with a screen lock, and it can be turned off in Settings. A diary is private, and this is what observation 2 describes |

## 7. Risks

| Risk | Plan |
| --- | --- |
| The database step damages the diary | Tested with a version 1 database; the owner exports first |
| The two-finger tear starts by accident | It needs two fingers and a clear pull; letting go early closes the page; Undo and 30 days in Torn-out pages |
| Tearing is not smooth on the phone | It uses a picture of the page as page turning does; pages fade when animations are off |
| Asking for the fingerprint too often | The question comes at a fresh start and after the time chosen under Lock after |

## 8. Check

- Each observation has a test, and is tried on the Galaxy A52.
- Reading a page needs no tap. Edit and Ask AI are within 2 taps.
- A diary of version 1.0 opens after the update with all pages and photos.
- Export and import keep the crop, and the original photo is unchanged byte by byte.
