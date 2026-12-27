# पलNote: plan for the owner's observations, round 2

Version 1.0, 27 December 2026. Status: waiting for the owner's approval. No code is changed yet.

## Goal

Version 1.2 contains the owner's four observations from using version 1.1 on the Galaxy A52.

| No. | Observation | Result | Requirements |
| --- | --- | --- | --- |
| 1 | The font of the owner's name on the cover is not liked; smooth or italic may look good | A smooth italic font. Choices are in `Images/Round_2_Name_Fonts.png`. **Recommended: B**, because it is a true italic in both English and Hindi | UI-102, UI-116 |
| 2 | Ask AI is in the three-dot menu and on the page | The menu holds only Edit, Paste AI answer and Delete | UI-026 |
| 3 | Date just above the Ask AI button | The date moves from below the title to the end of the page, just above Ask AI. A page without a photo has no Ask AI button; its date is the last line | UI-021 |
| 4 | Photos at different angles; two photos smaller, so the page stays short | Every photo has its own tilt, between 1.5 and 4 degrees to the left or right. It stays the same each time the page is opened. Two photos stand side by side and lean in opposite directions | UI-022 |

`Images/Round_2_Page.png` shows points 3 and 4.

## Changes

All code paths are in `Source/PalNote/app/src/main/java/com/palnote/diary/`.

| File | Change |
| --- | --- |
| `res/font/` | Add the chosen font (free, Open Font License). Delete `yatra_one_regular.ttf`, which nothing else uses |
| `ui/Type.kt` | `CoverName` uses the new font |
| `book/DiaryScreen.kt` | Remove Ask AI from the menu; less space above the Ask AI button |
| `book/DiaryPage.kt` | Date at the end; two photos in one row, sharing the width by their shapes |
| `media/PhotoView.kt` | Tilt taken from the photo itself instead of its place |
| `editor/EditorScreen.kt` | Date below the note, as on the finished page; it also stays in the bar at the bottom. Two photos stay one above the other, because each has its own buttons, but are at most half as high |
| `app/build.gradle.kts` | Version 1.2 |
| Tests: `ScreensTest`, `EditorTest`, `AskAiTest` | Follow the new places. New checks: two photos share a row, the tilt of a photo does not change, the menu has no Ask AI |
| `Requirements/PalNote_UI_Requirements.md` | UI-021, UI-022, UI-026, UI-102 |
| `project_context.md` | Status, feature row, decisions |

One photo keeps its present size. Photos in Contents and Search are small list pictures and stay straight. Tapping a photo still opens it full screen, not tilted.

## Database

None. No page or photo is changed.

## Risks and open decisions

- **Font:** A, B or C. In C, Hindi names stay in a plain font, because that font has no Hindi letters.
- Two photos side by side are small on the page. A tap opens them full screen.
- On a long page the date is only seen after scrolling. Contents and the slider's card still show it.

## Check

1. All automatic tests pass on the build machine. Pictures of the cover, page and editor are looked at in both languages, light and dark, at normal and 200% text size.
2. The connection to the owner's computer is restarted once, to copy version 1.2 and its tests. It is installed over 1.1; the diary stays.
3. On the Galaxy A52, the tests of every changed screen pass, together with the 4 settings tests that failed for 1.1 because of a mistake in the test.
