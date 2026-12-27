# पलNote: plan for the owner's observations, round 4 (Contents and swiping)

Version 1.1, 27 December 2026. Status: approved by the owner on 27 December 2026, with page 1 at the top.

## Goal

Version 1.3 has a Contents page like the one in a book, the owner decides the order of the pages, and a swipe leads through all screens.

| No. | Observation | Result | Requirements |
| --- | --- | --- | --- |
| 1 | Remove the groups by month and year | One list without month headings | UI-040 |
| 2 | A search icon at the right instead of the date button at the top | The "Go to date" button goes. A search icon as high as the letters stands at the right, in the line of the title "Contents". It opens the same date choice as the button did. Its touch area is larger than the icon. Search by words stays in the Search tab | UI-040, UI-041 |
| 3 | [Image] [Title] ...... [Page number] | Each row is one line: small photo, title, dots, page number. The date is no longer in the row; TalkBack still reads it. A page without a title shows its first words, and a page with only a photo shows its date. A page without a photo gets a small paper with a letter, so that all titles start at the same place | UI-040 |
| 4 | Change the page number by dragging a row up or down | Press a row for a moment, then drag it. The row lifts, the others make room, and the numbers change at once. At the edge of the screen the list moves on. Letting go keeps the new order. A short press still opens the page, and a plain swipe still scrolls | FR-016, FR-017 |
| 5 | On Contents, a swipe from right to left opens the Diary | The next screen comes in beside the finger. Let go early, and it goes back | FR-012, UI-121 (new) |
| 6 | On the last page of the Diary, the same swipe opens the next screen | The Diary turns its pages first. After the last page comes Search, then Settings | FR-012, UI-121 |

`Images/Round_4_Contents.png` shows the list, and "Mango pickle" being dragged from page 4 to page 3.

`Images/Round_4_Swipe.png` shows the way through the screens.

## How swiping works

- The order is that of the tabs at the bottom: Contents, Diary, Search, Settings. Write is a button and not a screen, so it is skipped.
- From left to right the way goes back. Before page 1 of the Diary comes Contents.
- The Diary opens at the page that was open last, both from Contents and from Search. The first time after a start, that is the last page.
- Before Contents and after Settings there is nothing, so the screen stays.
- Pages keep their paper turn. Screens slide, so that the user feels the difference. With animations turned off, screens change at once.
- Swiping is off while writing, cropping, asking AI and on the pages inside Settings, so that nothing is left by mistake. The slider, tearing with two fingers and dragging a row in Contents work as before.
- The tabs at the bottom stay and show the open screen.

## What the new order means

- The order in Contents is the order of the book: turning pages, the slider and the page numbers follow it. The date of a page does not change.
- A new memory goes where its date fits, as now. A page that was moved stays where the owner put it. If its date is changed later, it moves to where the new date fits.
- The app opens at the last page of the book. Until a page is moved, that is the page with the newest date, as now.
- TalkBack users get the actions Move up and Move down.

## Changes

All code paths are in `Source/PalNote/app/src/main/java/com/palnote/diary/`.

| File | Change |
| --- | --- |
| `book/ContentsScreen.kt` | New rows, search icon, no months |
| `book/RowDrag.kt` (new) | Pressing, dragging and moving the list at the edge |
| `data/Tables.kt`, `data/DiaryDatabase.kt` | Pages ordered by one key; database version 3 |
| `data/PageStore.kt` | `move(page, between)`; the key of a new or re-dated page |
| `backup/DiaryFile.kt` | Pages from older backups get the new key |
| `res/values`, `res/values-hi` | Move up, Move down |
| `MainActivity.kt`, `ui/ScreenSwipe.kt` (new) | The four screens side by side, moved by a swipe |
| `book/PageTurn.kt`, `book/DiaryScreen.kt` | Before page 1 and after the last page the swipe goes on to the screens |
| `app/build.gradle.kts`, `app/schemas/` | Version 1.3; the new database version |
| Tests: `ScreenSwipeTest` (new), `ContentsTest`, `PageTurnTest`, `PageStoreTest`, `BackupTest`, `ScreensTest`, `CropTest` | Follow the new list; new checks for moving, new pages, older databases, older backups and swiping |
| `Requirements/`, `project_context.md` | FR-016, FR-166, UI-010, UI-028, UI-040, UI-041, UI-121 (new), status |

No new library.

## Database

The table `pages` keeps its columns. Today pages are sorted by date, and the column `orderKey` only sorts pages of the same date. After the change `orderKey` alone sorts them. It starts with the date, so at first every page stays where it is. Moving a page changes only that page. Version 3 fills in the new keys once, at the first start. Before the installation a copy of the database is kept on the phone, as for version 1.1.

## Risks and open decisions

- **Which end is at the top:** page 1 at the top, as in a printed book (recommended, and as in the picture), or the newest page at the top, as today.
- A swipe that starts at the very edge of the screen is the phone's own Back gesture, if the owner uses gestures. Swiping has to start a little inside, as in other apps.
- A backup made with 1.3 can be restored by 1.2, but the pages are then sorted by date again.
- After moving pages, the dates in the book are no longer in order. The date choice still finds the page with the nearest date.

## Check

1. All automatic tests pass on the build machine, with new ones for: moving up, down and to both ends; a moved page stays after the app is closed; a new memory after pages were moved; a database of version 2; a backup of version 1.2; swiping forward and back through all screens, from the first and last page, with an empty diary, and letting go early.
2. The Contents page is looked at in both languages, light and dark, at normal and 200% text size.
3. The connection to the owner's computer is restarted once to copy the files. The database is copied on the phone, then version 1.3 is installed over 1.2 and all tests run on the Galaxy A52.
