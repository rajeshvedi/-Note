# पलNote: plan for the owner's observations, round 3

Version 1.1, 27 December 2026. Status: waiting for the owner's approval. No code is changed yet.

## Goal

| No. | Observation | Result | Requirements |
| --- | --- | --- | --- |
| 1 | The corner beside Ask AI looks empty | The date stands there, at the right end of the same line. On a page without a photo it is alone at the right. With large text it wraps to two lines | UI-021 |
| 2 | 1 at the left of the slider, the number of pages at the right | The slider stands between these two numbers | UI-016, UI-028 |
| 3 | The number of the page is always above the round pointer, also while sliding or turning | A small number stands above the pointer on every page. While the pointer is moved, it changes to the page it would open, and a card with photo, title and date stands above it, without its "1 / 9". While a page is turned with a finger, the page that appears shows its own number above its own pointer | UI-016, UI-028 |

`Images/Round_3_Page.png` shows the end of a page and moving the slider.

## Changes

All code paths are in `Source/PalNote/app/src/main/java/com/palnote/diary/`.

| File | Change |
| --- | --- |
| `book/DiaryPage.kt`, `book/DiaryScreen.kt` | Ask AI and the date in one line |
| `book/PageSlider.kt` | Numbers at both ends, number always above the pointer, card without its number |
| Tests: `ScreensTest` | Follow the new places; new checks for the numbers |
| `Requirements/PalNote_UI_Requirements.md`, `project_context.md` | UI-016, UI-021, UI-028, status |

These changes go into version 1.2, which is not on the phone yet.

## Database

None.

## Risks and open decisions

- The slider becomes a little shorter, more so with many pages or large text.
- The number above the pointer takes a thin strip of the page (about 15 dp).

## Check

1. All automatic tests pass on the build machine, and the changed screens are looked at in both languages, light and dark, at normal and 200% text size.
2. The connection to the owner's computer is restarted once more to copy the files. Version 1.2 is installed over 1.1; the diary stays.
3. On the Galaxy A52 the tests of the changed screens pass, together with the 4 open settings tests.
