# पलNote: Hindi search, encryption and lock test (phase 0, last step before the app)

**Status:** Waiting for the owner's approval. No code is written before that.
**Date:** 27 December 2026

## 1. Goal

Prove that an encrypted diary can be searched correctly in Hindi and English, fast enough, and unlocked safely. The database of the real app depends on this, so it comes before phase 1.

**Requirements:** FR-003, FR-004, FR-096, FR-126, FR-135, FR-136. The code is throwaway, like stages 1 and 2.

## 2. Proposed change to the order of work

This is the last test before the real app starts.

| Planned test | Proposal |
| --- | --- |
| Stage 3, Hindi search | Now, in this step |
| Stage 4, encryption and lock | Now, in this step |
| Stage 3, reading text in images (OCR) | Move to release 2. It is P1 and not needed for the first release |
| Stage 6, language and appearance | Check it in the real app: language and mode in phase 1, unsaved notes in phase 2 |
| Stage 5, large files | Unchanged: before phase 7 |
| Stage 7, page turn | Unchanged: before phase 3 |
| Stage 2, real Google Drive | Skipped for now by the owner. It must pass before phase 8 starts |

## 3. How it will work

1. The test makes 10,000 pages of made-up notes in Hindi, English and mixed text.
2. They are stored in an encrypted SQLite database (SQLCipher). Its key is random and protected by the phone's secure storage (Android Keystore).
3. Search uses the Hindi rules from the `palnote-data-and-search` skill.
4. A photo is encrypted, read back and compared.
5. The screen opens only after a fingerprint or the phone's PIN.

The key does not depend on the fingerprint itself. Adding or removing a fingerprint must not lose the diary.

## 4. Changes

All in `Source/poc/`. The AI and Drive tests are not changed.

| File | Change |
| --- | --- |
| `app/build.gradle.kts` | Add SQLCipher (`sqlcipher-android` 4.22.0) and the AndroidX SQLite library it needs |
| `app/src/main/AndroidManifest.xml` | Add the new screen and fingerprint permission |
| `app/src/main/java/com/palnote/poc/SearchText.kt` | New. Hindi and English spelling rules |
| `app/src/main/java/com/palnote/poc/SecureDiary.kt` | New. Key, encrypted database, encrypted photo, search |
| `app/src/main/java/com/palnote/poc/LockActivity.kt` | New. Lock, and one button that runs all measurements |
| `app/src/androidTest/java/com/palnote/poc/SearchTest.kt` | New. Search tests |
| `app/src/androidTest/java/com/palnote/poc/SecureDiaryTest.kt` | New. Encryption tests |

**Database:** one encrypted SQLite test database, made by the app on the phone.

## 5. Checks

**Automatic, by me**

- Every search in the skill's table finds and leaves out the right notes.
- The stored note is never changed by the spelling rules.
- The database and photo files contain no readable note or picture, and do not open with a wrong key.
- The decrypted photo is identical to the original.

**On the phone, by the owner, about 5 minutes**

| Step | Pass |
| --- | --- |
| Open the screen, unlock with the fingerprint, then again with the PIN | Both work |
| Tap **Run the speed test** | The list opens within 2 seconds and search answers within 500 ms, with 10,000 pages |
| Look at the recent apps | No notes are visible |
| Add a new fingerprint in the phone settings, then open again | The diary still opens |

I cannot measure speed or use a fingerprint on my emulator. If the owner skips the phone checks, they move to phase 5 (lock) and phase 4 (speed).

## 6. Risks

| Risk | Plan |
| --- | --- |
| Encryption makes search or lists slow | Load less at once and keep small pictures ready. If it is still slow, review the limits with the owner |
| A spelling rule joins two different words | Record it, and let the owner or a Hindi reader decide |
| The app uses SQLite through Room 3, which is not part of this test | Checked first in phase 1, before anything is built on it |

Already checked: the SQLCipher 4.22.0 library includes the search feature the app needs (FTS5), which the implementation plan listed as open.

## 7. Finished when

Every automatic check has a result in the report. I then write the file plan for phase 1, the real app, and wait for approval.
