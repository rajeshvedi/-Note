# पलNote: phase 3 plan, the diary book

**Status:** Approved by the owner on 27 December 2026
**Date:** 27 December 2026
**Based on:** `Plans/PalNote_Implementation_Plan.md`, phase 3. Requirements 1.8. UI requirements 1.1.

## 1. Goal

The owner can turn pages like paper with a finger, and find any page from Contents or by its date. It stays fast with 10,000 pages.

**Requirements:** FR-012, FR-017, FR-166, NFR-009, NFR-010, NFR-017.
**Screen requirements:** UI-010 to UI-017, UI-028, UI-040 to UI-042, UI-108.

## 2. What the user sees

| Part | In phase 3 |
| --- | --- |
| Turning a page | Drag a page sideways and it bends like paper, stays fixed at the spine, shows its back and casts a soft shadow. It follows the finger. Let go early and it falls back. No shine |
| Previous and next buttons | They stay, and now play the same page turn |
| Animations turned off in the phone | Pages slide or change at once instead of bending |
| Long page | Up and down scrolls and never turns the page |
| Contents | Pages by month, newest first. Each row shows the date, a small cover photo, the title and the page number. A tap opens the page |
| Go to date | A button at the top of Contents opens a calendar. If there is no page on that date, the nearest one opens and the app says so |
| Opening the app | The page with the newest date. After a short time in the background, the page that was being read stays |

**Tap limits:** open a page from last month through Contents 2 (scrolling not counted); go to a date 4.

Changing the order of pages by hand (part of FR-016, P1) is not in this phase.

## 3. How the page turn works

- The page is drawn once as a picture, and that picture is bent in narrow strips while the finger moves. No photo is read and no text is laid out during the turn.
- It uses only ordinary Compose drawing, so it works on every supported Android version and needs no new library.
- The page before and the page after are prepared in advance, so a turn starts at once.
- A swipe that begins at the edge of the screen stays Android's own back gesture.
- If a turn is not smooth on the Galaxy A52, I tell you what I measured and use the slide there, as UI-017 allows.

## 4. Order of work

1. Fix the faults found in the phase 2 pictures: BUG-003 (last letter of a title cut off while editing), BUG-004 (date partly hidden on a new page in English at 200% text), and three small ones: tight calendar at 200%, a cut shadow in the Write menu, and the tick far from "Light mode" at 200%.
2. Reading the list for Contents, with a test of 10,000 made-up pages.
3. Contents and Go to date.
4. Page turn with the finger and the buttons, then the slide.
5. Code review, all tests on the Galaxy A52, use as a mobile user.

## 5. Files

All in `Source/PalNote/app/src/`. English and Hindi texts and icons are changed where needed.

| Files in `main/java/com/palnote/diary/` | Purpose |
| --- | --- |
| `book/PageTurn.kt` (new) | The finger movement, the bending page, its back and shadow, and the slide |
| `book/DiaryScreen.kt` (changed) | Shows the open page and its neighbours through the page turn |
| `book/ContentsScreen.kt` (changed) | List by month, Go to date |
| `ui/BookPage.kt` (changed) | A page that can be drawn as a picture, and a page that holds a long list |
| `ui/DateDialog.kt` (new), `editor/DetailsBar.kt` (changed) | The calendar moves out of the editor, so both screens use the same one |
| `media/PhotoView.kt`, `media/PhotoReader.kt` (changed) | Small cover photo for a row; keeps a few shown photos in memory |
| `data/DiaryDatabase.kt`, `data/PageStore.kt` (changed) | Read the rows of Contents, find the nearest date |
| `MainActivity.kt` (changed) | Open a page from Contents |
| `editor/EditorScreen.kt`, `editor/WriteMenu.kt`, `ui/Buttons.kt` (changed) | The fixes in step 1 |

| Other files | Purpose |
| --- | --- |
| `androidTest/.../PageTurnTest.kt`, `ContentsTest.kt`, `ManyPagesTest.kt` (new) | Tests |
| `androidTest/.../ScreensTest.kt`, `PageStoreTest.kt` (changed) | Pictures of Contents, nearest date |
| `androidTest/.../SettingsTest.kt` (changed) | The two-line correction from the end of phase 2: it no longer needs an empty diary |

## 6. Database

No table and no column changes, so memories already on the phone stay as they are. The speed test uses its own separate test database, never the owner's diary. If the list is too slow without a new index, I stop and ask, because that changes the database.

## 7. Libraries

None.

## 8. Checks

| Check | How |
| --- | --- |
| With 10,000 pages, Diary and Contents each open within 2 seconds | Automatic, measured on the Galaxy A52 |
| A drag past the middle turns the page; a short drag falls back; the first and last page do not turn further | Automatic |
| Up and down on a long note scrolls and does not turn | Automatic |
| With animations off, pages change without bending | Automatic |
| The page turn is smooth | Frame times measured on the Galaxy A52 with two photos on a page |
| Contents shows the right month, order, title and page number; a page without a title shows its first words or "Untitled" | Automatic |
| Go to date opens that date, or the nearest one with a message | Automatic |
| Previous and next work with TalkBack | Button names checked automatically |
| Every screen in both languages, light and dark, at 200% text size | Pictures, looked at one by one |
| BUG-003 and BUG-004 are gone | Pictures of the editor before and after, on the Galaxy A52 |

## 9. Risks

| Risk | Plan |
| --- | --- |
| The bending page is not smooth on a slower phone | Fewer strips, no shadow while moving, then the slide |
| The page turn and Android's back gesture get in each other's way | The turn starts only inside the page. Tested on the phone |
| Large pictures of pages use too much memory | At most three pages are kept |

## 10. Finished when

All checks pass, the code review has no serious finding open, and the owner has gone back to an older page once by turning and once from Contents.

**Warning for testing:** use made-up memories only. Until backup exists (phase 7), removing the app also removes the diary.
