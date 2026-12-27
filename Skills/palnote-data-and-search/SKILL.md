---
name: palnote-data-and-search
description: Use for पलNote database tables, SQLite data, page and image rules, drafts, Trash, or Hindi and English search.
---

# Data and search

The full entity list is in the "Data model" section of the requirement document.

## Data rules

- Use UUIDs for record IDs. Store timestamps in UTC.
- Store PageDate as a plain calendar date without a time zone.
- Synchronized entities carry CreatedAt, UpdatedAt, Revision, LastModifiedDeviceId and DeletedAt from the first release.
- TrashedAt means in Trash for 30 days and restorable. DeletedAt means permanently deleted.
- OrderKey is a sortable text key. Do not renumber other pages when one moves.
- Use transactions for related changes, and parameters for all values.

## Images

- The owner's profile photo does not count as a page image. Do not remove its file while the profile uses it.
- At most 2 active images per page. Enforce it in the diary service for the editor, share, bulk import, restore and merge.
- With more than 2, tell the user and offer additional pages. Never drop an image silently.
- Never modify an original. Write to a temporary file, verify the SHA-256, then move it into place.
- Remove a media file only when no page, Trash item or draft refers to it.

## Hindi search

The default FTS5 tokenizer splits Hindi words at vowel signs. Use:

```sql
tokenize = "unicode61 remove_diacritics 0 categories 'L* N* Co Mn Mc'"
```

Normalize a copy of the text for the index, and the query in the same way. Never change the stored note:

1. Decompose the text and remove nukta.
2. Change chandrabindu to anusvara.
3. Change nasal consonant plus halant before a consonant to anusvara.
4. Fold accents on Latin letters.
5. Remove invisible joining characters (U+200C and U+200D). Then recompose.

## Search tests that must pass

| Search | Finds | Does not find |
| --- | --- | --- |
| दल | दल | दलील |
| हिंदी | हिन्दी, हिंदी | |
| मां | माँ | |
| जिंदगी | ज़िंदगी | |
| संबंध | सम्बन्ध | |
| cafe | Café | |
| क्या | क्‍या, typed with an invisible joiner | |
