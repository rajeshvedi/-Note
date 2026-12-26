---
name: palnote-backup-and-restore
description: Use for पलNote Google Drive backup, restore, file export and import, backup status and reminders, or later synchronization.
---

# Backup, restore and export

Google Drive is the first provider, and only one provider is active at a time. Backup encryption is optional, with a recovery key shown at setup.

## Backup

- Keep provider code behind `ICloudStorageProvider`. Diary logic must not know the provider.
- Request only the `drive.file` scope. Do not use the hidden app-data folder.
- Store each original once, named by its SHA-256. Snapshots refer to it.
- Upload media, then the database copy, verify both, and publish the manifest last. Without a complete manifest, there is no backup.
- Make retries safe: no duplicate files or pages.
- A backup must never need the phone's Keystore keys to be read.
- Show the last successful backup and whether later changes are unprotected.
- Google access can need approval again. Detect it and tell the user.

## Restore and import

1. Treat the file as untrusted. Check the format version, sizes, hashes and paths.
2. Refuse a newer format with a message to update the app.
3. If the app has pages, ask: merge, replace or cancel.
4. Restore to a temporary location, validate, then switch in one step.
5. On failure, leave the current diary unchanged.
6. In a merge, keep both versions of a conflict and respect 2 images per page.

## Export

- One file with all pages and originals, usable without a cloud account.
- Warn that the file is not encrypted.
- Stream the data and check free space first.

## Tests

- Stop the network, close the app and fill the storage during each operation.
- Restore on a second phone and after reinstalling.
- Compare page order, notes and image hashes before and after.
