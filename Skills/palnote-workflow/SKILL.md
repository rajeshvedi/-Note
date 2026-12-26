---
name: palnote-workflow
description: Use before any coding, database or build task in the पलNote project: planning, approval, folder layout and definition of done.
---

# पलNote working rules

## Before coding

1. Read `project_context.md`, then the related requirements in `Requirements/PalNote_Requirements_Document.md`. Name their IDs in the plan.
2. Write an implementation plan: scope, files to change, steps, risks and the check that proves it works.
3. Wait for the owner's approval of the plan. Do not write code before it.
4. If the plan needs an item listed under "Open decisions", ask about that item first. Do not choose silently.

## Folders

| Folder | Contents |
| --- | --- |
| `Requirements/` | Requirement documents |
| `Source/Images/` | Logo files; never overwrite the originals |
| `Source/` | Android application code and every file it depends on |

## Database rule

- The project's SQLite database may be read, written and updated directly. No `.sql` script is needed.
- Copy the database file before deleting data or changing its structure.
- After a structure change, update the app's schema and migration code to match, through an approved plan. Users' diaries on their phones change only through app migrations.

## While coding

- Make the smallest change that meets the requirement, and match the style of nearby code.
- Fix root causes. Do not hide errors with broad catch blocks or skipped checks.
- Do not add features that have no requirement ID. Suggest them instead.

## Done means

- The check named in the plan passes, and its result is reported.
- The change works offline, in English and Hindi, and in light and dark mode.
- No note text, prompt, image content or token appears in logs.
- `project_context.md` is updated: feature status, bugs, decisions and next step.
