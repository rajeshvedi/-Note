# पलNote: phase 1 plan, the foundation of the real app

**Status:** Waiting for the owner's approval. No code is written before that.
**Date:** 27 December 2026
**Based on:** `Plans/PalNote_Implementation_Plan.md`, phase 1. Requirements 1.8. UI requirements 1.1.

## 1. Goal

An app the owner can install. It opens on an empty diary page with the approved icon, colours, fonts and index tabs. It switches between English and Hindi, and between light and dark mode. The encrypted database is ready for phase 2.

**Requirements:** FR-096, FR-100 to FR-106.
**Screen requirements:** UI-001, UI-003, UI-004 (tabs only), UI-005, UI-018, UI-020, UI-080 to UI-082 (Language and Appearance only), UI-100, UI-102 to UI-108, UI-110 to UI-113.

## 2. What the user sees

| Screen | In phase 1 |
| --- | --- |
| Diary | A blank diary page: "Your diary is empty" |
| Contents | "Your memories will be listed here" |
| Search | "Search will work when you have memories" |
| Settings | Language, Appearance, About |

- **First start** is English and light, also on a phone set to Hindi and dark mode.
- **Language:** Settings, Language, हिन्दी. **Dark mode:** Settings, Appearance, Dark mode. Three taps each. Both change at once and are remembered.
- The Write button and "Add your first memory" appear in phase 2, when they work. A button that does nothing would confuse the user.
- The one-tap हिन्दी switch is on the welcome cover, which is built in phase 5.
- Other lines in Settings appear in the phase that builds them.

## 3. Order of work

1. **Database check.** Prove that Room 3, SQLCipher and Hindi search work together. If they do not, stop and ask the owner. Nothing else is built before this passes.
2. Colours, fonts, raised and pressed-in shapes, page frame and tabs.
3. The four screens, in both languages.
4. Language and appearance settings.
5. Code review, tests and use as a mobile user, as in section 4 of the implementation plan.

## 4. Files

All in `Source/PalNote/`, except the last two rows. App ID: `com.palnote.diary`. It can still be changed until the app is published.

| Files | Purpose |
| --- | --- |
| `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradlew`, `gradlew.bat`, `gradle/wrapper/`, `app/build.gradle.kts` | Build the app |
| `licenses/` (3 files) | Licences of the three fonts |
| `app/schemas/` | Record of the database structure, made by Room, needed for later updates |
| **In `app/src/main/`** | |
| `AndroidManifest.xml` | App name, icon, languages; no Android cloud copy of the diary |
| `res/values/`, `res/values-hi/` | `strings.xml` in English and Hindi |
| `res/values/`, `res/values-night/` | `colors.xml` and `themes.xml` for the first moment of the start |
| `res/xml/` | `locales_config.xml`, `data_extraction_rules.xml` |
| `res/font/` (4 files) | Kalam, Mukta (regular and semi-bold), Yatra One |
| `res/drawable/`, `res/mipmap-anydpi-v26/` | Tab icons and app icon, copied from `Source/Images/Final Logo/` |
| **In `app/src/main/java/com/palnote/diary/`** | |
| `PalNoteApp.kt`, `MainActivity.kt` | Start the app and show the chosen tab |
| `ui/Colors.kt`, `ui/Type.kt`, `ui/Theme.kt` | Named colours, fonts, light and dark |
| `ui/Shapes.kt` | Raised and pressed-in look |
| `ui/BookPage.kt`, `ui/IndexTabs.kt` | Page of the book with spine and edges, and the tabs |
| `book/DiaryScreen.kt`, `book/ContentsScreen.kt`, `search/SearchScreen.kt` | The three empty screens |
| `settings/SettingsScreen.kt`, `settings/ChoiceScreen.kt`, `settings/Appearance.kt` | Settings, the language and appearance choice, and the saved mode |
| `data/DiaryKeys.kt`, `data/DiaryDatabase.kt`, `data/Tables.kt` | Key, encrypted database, tables |
| `search/SearchText.kt` | Hindi spelling rules, taken from the tested version |
| **Tests** | |
| `app/src/androidTest/java/com/palnote/diary/DatabaseTest.kt` | Encryption, tables, Hindi search |
| `app/src/androidTest/java/com/palnote/diary/FirstStartTest.kt` | English and light at first start |
| `app/src/androidTest/java/com/palnote/diary/SettingsTest.kt` | Switching language and mode, tap limits, nothing lost |
| `app/src/androidTest/java/com/palnote/diary/ScreensTest.kt` | Every screen in four versions and at 200% text size, with screenshots |
| **Outside `Source/PalNote/`** | |
| `.github/workflows/android.yml` | Build and test on GitHub, see section 6 |
| `Skills/palnote-data-and-search/SKILL.md` | Add one search rule: remove invisible joining characters. Found in the last test |

## 5. Database

A new encrypted SQLite database, made by the app on the phone.

| Table | For |
| --- | --- |
| Pages, notes, tags, page tags, categories | Phase 2 |
| Media files, page photos | Phase 2 |
| Search index | Phase 4 |
| Owner's details | Phase 5 |
| AI questions and answers | Phase 6 |
| Device | Later synchronization |

Backup tables are added in phase 8, and separate books and synchronization logs in later releases. The app then updates the database by itself, without losing data.

## 6. Where the tests run

My cloud emulator is too slow and crashes, so I propose to run the tests on GitHub, where your code already is.

- After each push, GitHub builds the app, starts an Android emulator with [hardware support](https://github.blog/changelog/2024-04-02-github-actions-hardware-accelerated-android-virtualization-now-available/) and runs all tests.
- It takes screenshots of every screen, so I can finally look at the app.
- A free GitHub account includes [$12 of use per month](https://docs.github.com/en/billing/concepts/product-billing/github-actions) for private repositories, about 2,000 minutes. Without a payment method, GitHub stops at that limit and charges nothing. If a payment method is saved, the owner should check the spending limit.
- It uses only GitHub's own actions, with read access to the code. No password or key is stored there.

If this cannot be used, the other way is Android Studio on the owner's computer.

## 7. Libraries

| Library | Version | Purpose |
| --- | --- | --- |
| Jetpack Compose (foundation, Material 3) | BOM 2026.12.00 | Screens |
| Activity Compose | 1.13.1 | Start screens |
| AppCompat | 1.8.0 | App language on Android 8 to 12 |
| Room 3 with its compiler (KSP) | 3.0.3 | Database tables |
| SQLCipher and AndroidX SQLite | 4.22.0 and 2.7.1 | Encryption |
| AndroidX Test, JUnit, Compose test | Current stable | Tests only, not in the app |

These are the current stable versions. If two of them do not work together, I use the nearest version that does and report it.

## 8. Checks

| Check | How |
| --- | --- |
| First start is English and light on a phone set to Hindi and dark | Automatic |
| Language and mode switch at once, within 3 taps, and stay after a restart | Automatic |
| The build fails when a Hindi text is missing | Remove one text and see the build fail |
| The database file cannot be read without its key | Automatic |
| Hindi search rules work through Room | Automatic |
| Nothing is cut off at 200% text size, in English and Hindi, light and dark | Screenshots, looked at one by one |
| Every tap target is at least 48 dp and is named for TalkBack | Automatic |
| Works on Android 8 and Android 16 | Automatic, on both versions |
| Looks and feels right, and Hindi letters are clear | The owner, on the Galaxy A52 |

## 9. Risks

| Risk | Plan |
| --- | --- |
| Room 3, SQLCipher and Hindi search do not work together | Tested first. Otherwise use SQLCipher directly, after the owner agrees |
| Soft shadows are slow on older phones | Draw them once and reuse them |
| Hindi words are not natural | The owner or a Hindi reader checks the text file |
| I cannot add the GitHub test file or read its results | Ask the owner for the one missing permission, or use Android Studio |

## 10. GitHub

After approval I open the pull request for phase 0. Phase 1 gets its own branch and pull request. The owner merges both.

## 11. Finished when

All automatic checks pass, the code review has no serious finding open, and the owner accepts the app on the phone. The report then includes the file plan for phase 2.
