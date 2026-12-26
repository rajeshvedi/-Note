---
name: palnote-requirements
description: Use when adding, changing, reviewing or tracing पलNote requirements, priorities, scope or open decisions.
---

# Maintaining the पलNote requirements

The single source of truth is `Requirements/PalNote_Requirements_Document.md`. The older functional and technical documents are history. Do not edit them.

## Rules

- Every requirement has an ID: `FR-` for functional, `NFR-` for quality.
- Never reuse or renumber an ID. To drop one, mark it "Withdrawn" with a reason.
- Give a new requirement the next free number, after the highest one already in the document.
- Write one testable statement with "shall". Give numbers for limits and times.
- Priorities: P0 first release, P1 follow-on, P2 later.
- A P0 item must not depend on a P1 item.

## When a requirement changes

1. Search the document for every place that mentions the subject: decisions, requirements, journeys, acceptance criteria, data model, quality targets.
2. Update all of them together.
3. Move an answered item from "Open decisions" to "Confirmed decisions".
4. Raise the version and add a line to "Change history".
5. Tell the owner what changed and what it affects.

## Fixed scope

Android only, in Kotlin with Jetpack Compose. Google Drive is the first cloud provider. No backend. No पलNote-owned AI key. English default with Hindi selectable. Light mode default with dark mode selectable. At most 2 images per page.
