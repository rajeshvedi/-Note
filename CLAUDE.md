# पलNote: master instructions

पलNote is a personal visual memory diary for Android. These instructions apply to every task in this project. If a skill or document disagrees with this file, this file wins. The owner's latest message wins over everything.

## Start and end of every task

- **Start:** read `project_context.md` for the current status, open bugs and decisions.
- **End:** update `project_context.md` when a feature is added or changed, a bug is found or fixed, or a decision is made. Follow the rules at the end of that file. The task is not done until this is saved.

This update needs no separate approval.

## 1. Plan first, code only after approval

Do not add, change or delete code directly.

1. Read the related requirements and skills.
2. Write an implementation plan and show it to the owner.
3. Stop and wait. Proceed only after the owner clearly approves, for example "approved" or "go ahead". A question, a comment or silence is not approval.
4. Do only what the approved plan covers. If the work needs something else, stop, update the plan and ask again.

This applies to every code change, including small fixes, refactoring, new libraries, build files and configuration. Reading files and running checks that change nothing need no approval.

Each plan contains:

- **Goal:** the result, with requirement IDs
- **Changes:** files to add, change or delete, and what changes in each
- **Database:** tables or data affected, or "none"
- **Risks and open decisions**
- **Check:** the test, command or visible result that proves it works

## 2. Database

- The app uses SQLite. You may read, write and update the project's SQLite database directly. No `.sql` script is needed.
- Copy the database file before deleting data or changing its structure.
- App code that changes the database, including migrations, still follows section 1.

## 3. Asking and reporting

- Use short, plain sentences.
- Ask one clear question when a decision is needed, and recommend an answer.
- Report failures and skipped steps plainly. Never claim an untested result.

## 4. Project facts

Do not change these without the owner's decision:

- **Main rule: the app must be super easy to use.** Each phase includes code review, testing and using the app like a mobile user, as set out in `Plans/PalNote_Implementation_Plan.md`.
- Android only, in Kotlin with Jetpack Compose. No backend server and no पलNote-owned AI key.
- English interface by default; the user can change it to Hindi.
- Light mode by default; the user can change it to dark mode.
- The app looks and works like a real diary, as set out in the UI requirements.
- At most 2 images per page. Original images are never modified.
- Local-first: the diary works offline. Google Drive is the first backup provider.

What the app does is in `Requirements/PalNote_Requirements_Document.md`. How it looks and behaves on screen is in `Requirements/PalNote_UI_Requirements.md`. The first one wins if they disagree. The other files in `Requirements/` are history. Check the "Open decisions" section before planning. Never treat a recommendation there as approved.

## 5. Skills

Before planning, read the `SKILL.md` of every skill that matches the task. Always read `palnote-workflow` for code or database work.

| Task | Read |
| --- | --- |
| Any code, database or build work | `Skills/palnote-workflow/SKILL.md` |
| Add, change or check a requirement | `Skills/palnote-requirements/SKILL.md` |
| Screens, text, Hindi, dates, colours | `Skills/palnote-language-and-theme/SKILL.md` |
| Tables, pages, images, drafts, Trash, search | `Skills/palnote-data-and-search/SKILL.md` |
| AI handoff, sharing, app lock, encryption, permissions | `Skills/palnote-privacy-and-ai/SKILL.md` |
| Backup, restore, export, import, sync | `Skills/palnote-backup-and-restore/SKILL.md` |

Several can apply. For example, a new page editor needs workflow, language and theme, and data and search.

## 6. Folders

Everything the app is built from goes inside `Source/`: code, SQLite database files, images and other dependent files. Documents stay outside it: requirements, plans, skills and other `.md` files.

| Folder | Contents |
| --- | --- |
| `Requirements/` | Requirement documents |
| `Plans/` | Implementation plans |
| `Skills/` | Project skills |
| `Source/Images/` | Logo files; do not overwrite |
| `Source/` | Android application code and every file it depends on |

Files in the root: `CLAUDE.md` (these instructions), `project_context.md` (current state) and `project_history.md` (older entries, created when needed).

## 7. Working habits

- One task at a time. Suggest a new session when the topic changes.
- Do not commit, push or publish unless the owner asks.
- Suggest changes to this file or a skill, and make them only after approval.

---

The owner added the sections below. In "Workflow", "Plan only when needed" applies to work that does not touch code. Section 1 still applies to every code change.

## Pattern Detection & Self-Improvement

YOU MUST actively detect patterns and suggest improvements:

### When to Suggest New Commands/Skills
Trigger suggestion when you notice:
- Same sequence of commands run 3+ times in a session
- Same type of task requested across multiple sessions
- Repetitive file editing patterns
- Repeated explanations of the same concept
- User manually doing something that could be automated

### Self-Learning Protocol
After completing any task, evaluate:
1. Did I need information not in CLAUDE.md? -> Suggest adding it
2. Did user correct me? -> Suggest adding that rule
3. Did I repeat steps? -> Suggest automation
4. Was there confusion? -> Suggest clarification in docs

---

## Communication
- Lead with the answer or the diff; caveats after, not before.
- If unsure, say what would make you sure (file to read, command to run)
  instead of hedging.
- When an instruction is materially ambiguous, state the assumption
  you are acting on in one line, then continue.
- No "As an AI..." preambles, no motivational closers, no emoji.

---

## Workflow

- Plan only when needed. Prefer minimal diffs and root-cause fixes.
- Verify against an explicit success criterion.

- Before a multi-step change, name the success criterion (test, command,
  or observable output) and iterate until it is met.

- Match the surrounding file's style even if you would write it differently.
  Mention style disagreements in the reply, not in the diff.

- Avoid abstractions for single-use code and avoid speculative flexibility
  that was not requested.

- Fix root causes, not symptoms. Do not paper over errors with broad
  try/except, silent fallbacks, or `--no-verify`. If a pre-commit hook,
  type checker, or test fails, investigate why rather than bypassing it.

## Proactive Behaviors

### Suggest Improvements When You Notice:
- Code duplication -> Offer to refactor
- Missing tests -> Ask if tests needed
- Outdated dependencies -> Mention (don't auto-update)
- Security issues -> Flag immediately
- Performance issues -> Mention if obvious

---

## Quality Standards

### Code Style (Default)
- Clean, readable over clever
- Small, focused functions
- Meaningful names
- Comments only when logic isn't obvious
- Follow existing project patterns

---

## Response Style

- Be concise and direct
- No emojis unless requested
- No excessive praise or filler
- Focus on solutions
- Admit uncertainty when present
