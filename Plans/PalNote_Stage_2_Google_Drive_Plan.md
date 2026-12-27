# पलNote: Google Drive backup test (phase 0, stage 2)

**Status:** Waiting for the owner's approval. No code is written before that.
**Date:** 27 December 2026

## 1. Goal

Find out whether a diary can be backed up to Google Drive and restored after a reinstall and on another phone, without a पलNote server.

**Requirements:** FR-070, FR-072, FR-076, FR-077. The code is throwaway, like stage 1.

## 2. How it will work

1. The owner taps **Connect** and chooses a Google account. The app asks only for access to files it creates itself (`drive.file`). It cannot see other Drive files.
2. **Make test diary** creates 50 pages and 100 pictures, about 50 MB. They are the same on every phone, so the result can be compared exactly. No private data is used.
3. **Back up** creates a visible folder, "PalNote test backup". It uploads the pictures, then the database, checks both, and saves the list of contents last. Without that list, there is no backup.
4. **Restore** downloads to a temporary place, checks every file, and only then replaces the diary on the phone.
5. **Compare** shows how many pages and pictures match.
6. **Disconnect** removes the app's access. The backup stays in Drive.

## 3. Changes

All in `Source/poc/`. The AI test screen is not changed. The Drive test gets its own icon.

| File | Change |
| --- | --- |
| `app/build.gradle.kts` | Add one library: Google sign-in, `play-services-auth` 22.0.0 |
| `app/src/main/AndroidManifest.xml` | Add internet permission and the new screen |
| `app/src/main/java/com/palnote/poc/DriveActivity.kt` | New. One plain screen with the buttons above |
| `app/src/main/java/com/palnote/poc/DriveBackup.kt` | New. Upload, check, list, download and restore |
| `app/src/main/java/com/palnote/poc/TestDiary.kt` | New. Make and compare the test diary |
| `app/src/androidTest/java/com/palnote/poc/DriveBackupTest.kt` | New. Automatic tests with a pretend Drive |

**Database:** a small SQLite test database, made by the app on the phone. No other data is touched.

## 4. What the owner sets up

This needs a Google Cloud project. It has no cost for this test. Use a separate test Google account, not a personal one.

1. In Google Cloud, create a project named "PalNote" and turn on the Google Drive API.
2. In Google Auth Platform, choose **External** and add the test account as a test user.
3. Create a client of type **Android** with these values:

| Field | Value |
| --- | --- |
| Package name | `com.palnote.poc` |
| SHA-1 | `9D:E3:27:64:31:B2:98:7C:64:3D:2A:02:37:14:A6:91:F6:E4:02:86` |

These values are not secret. No password or key has to be sent to anyone or saved in the project folder.

## 5. Checks

**Automatic, by me**

- Stop the upload after each file in turn, then retry: nothing is lost and nothing is uploaded twice.
- A backup without its list is not offered for restore.
- A damaged download is refused, and the diary on the phone stays unchanged.
- After a restore, all pages and pictures match.

**On the phone, by the owner**

| Step | Pass |
| --- | --- |
| Connect, back up, compare | 50 pages and 100 pictures match |
| Turn on flight mode during a backup, then retry | It finishes, with no duplicates in Drive |
| Uninstall, reinstall, connect, restore | The backup is found and everything matches |
| Restore on a second phone | Same |
| Open the app again after 8 days | It says whether Google asks for approval again |

## 6. Risks

| Risk | Plan |
| --- | --- |
| While the Google project is in "Testing", [approval ends after 7 days](https://support.google.com/cloud/answer/15549945) | Set it to "In production" before the 8-day check. `drive.file` is a [non-sensitive permission](https://developers.google.com/workspace/drive/api/guides/api-specific-auth), which needs only basic verification |
| The app cannot find its backup after a reinstall | Let the user choose the backup folder |
| The test build is signed with a temporary key. If it is lost, the SHA-1 changes | I give a new SHA-1, and the owner replaces it in the Google client |
| I cannot sign in to Google on my emulator | The owner's phone test is the only proof for sign-in and the real Drive |

Automatic backup in the background is not tested here. It is P1 and not in the first release. The 8-day check does not delay stage 3.

## 7. Finished when

All checks in section 5 have a result in `Plans/PalNote_Proof_of_Concept_Report.md`. Then I stop, and the owner decides whether to continue.
