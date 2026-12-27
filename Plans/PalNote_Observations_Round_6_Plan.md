# पलNote: plan for the owner's observations, round 6 (thumb reach and search)

Version 1.0, 27 December 2026. Status: waiting for the owner's approval. No code is changed yet.

## Goal

The buttons of a page lie under the right thumb, and searching starts with one tap.

| No. | Observation | Result | Requirements |
| --- | --- | --- | --- |
| 1 | Date at the left; at the right first Ask AI, then Share | The last line of a page has the date at the left, then Ask AI and Share at the right. Share leaves the top right, so there is one Share button. It is as tall as Ask AI, so that it is easy to hit. A page without a photo has no Ask AI, so Share stands there alone | UI-021, UI-123, FR-172 |
| 2 | The search icon in Contents opens Search with the keyboard | One tap opens the Search screen, the cursor is in the text box and the keyboard is open. Back returns to Contents | UI-042, FR-060 |

`Images/Round_6_Page_Search.png` shows both.

## What this changes for the user

- On a long page the user scrolls to the end to share it, as with Ask AI now.
- "Go to date" leaves Contents, because the icon now opens Search. "From" and "Until" in Search find pages by date.
- When something is shared from another app and the user picks a page for it, the same list is shown, but Search cannot open there. In that list the icon is a calendar and offers the date choice as before.
- The Search tab at the bottom, and swiping to Search, work as before: the keyboard opens when the text box is tapped. Otherwise it would jump up while swiping through.
- Words from the last search are still in the text box, and the cross clears them.

## Changes

All code paths are in `Source/PalNote/app/src/main/java/com/palnote/diary/`.

| File | Change |
| --- | --- |
| `book/DiaryPage.kt`, `book/DiaryScreen.kt` | New order of the last line; Share is a raised button there |
| `ui/Buttons.kt` | A raised button with only an icon |
| `book/ContentsScreen.kt` | The search icon opens Search; the calendar icon only when a page is chosen |
| `search/SearchScreen.kt`, `ui/Buttons.kt` | The text box can be ready to type when the screen opens |
| `MainActivity.kt` | Opens Search from Contents, and Back returns there |
| `app/build.gradle.kts` | Version 1.4 |
| Tests: `ContentsTest`, `SearchTest`, `SharePageTest`, `ScreensTest`, `AskAiTest` | See Check |
| `Requirements/`, `project_context.md` | UI-021, UI-042, UI-123, status |

No new library and no new permission.

## Database

None.

## Risks and open decisions

- At 200% text size the date stands on two or three short lines beside the buttons.
- Whether the keyboard opens at once can only be seen on the phone.

No open decision.

## Check

- Tests: date left of Ask AI, and Ask AI left of Share; Share alone without a photo; the icon opens Search with the text box ready; Back returns to Contents; the Search tab does not open the keyboard; the calendar when a page is chosen.
- Pictures in both languages, light and dark, at normal and 200% text size.
- Version 1.4 is copied to the phone when the owner asks for it. The automatic tests on the phone wait until all observations are built.
