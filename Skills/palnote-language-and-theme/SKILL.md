---
name: palnote-language-and-theme
description: Use when building or reviewing any पलNote screen, text, notification, date or colour: English and Hindi interface, light and dark modes.
---

# Language and appearance

Covers FR-100 to FR-107, NFR-010, NFR-013 and NFR-014.

Read `Requirements/PalNote_UI_Requirements.md` before any screen work. It defines the screens, colours, shapes, fonts and Hindi words. Name the `UI-` IDs in the plan.

Every screen is a page of the same diary. On screen, use "Write", "Diary lock", "Torn-out pages" and "Contents", not Add Memory, app lock, Trash or timeline.

## Language

- First launch is always English, even on a phone set to Hindi. Set the app language explicitly.
- The user changes it on the welcome screen or in Settings. The screen updates at once, and an open draft survives.
- Put every visible string in resource files. Add the English and Hindi text in the same change.
- Use plural resources and locale-aware dates. Never build sentences by joining pieces.
- Never translate or alter the user's own titles, notes or tags.
- Write simple, everyday Hindi. Keep पलNote and provider names as they are. Ask a Hindi reader to review new text.

## Appearance

- First launch is always light mode, even on a phone set to dark mode.
- Use named theme colours with a light and a dark value. No fixed colours in screens.
- Apply the saved mode before the first screen is drawn.
- Text contrast is at least 4.5:1 in both modes.
- Never tint or dim the user's photos in dark mode.

## Check every screen

1. English light, English dark, Hindi light, Hindi dark.
2. Largest text size: nothing cut off, including the marks above and below Hindi letters.
3. TalkBack reads each control in the selected language.
4. Switch language and mode with unsaved text open. Nothing is lost.
