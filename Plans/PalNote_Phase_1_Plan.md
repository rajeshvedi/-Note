# पलNote: phase 1 plan, the foundation of the real app

**Status:** Approved by the owner on 27 December 2026, tested on the Galaxy A52 by USB cable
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

All in `Source/PalNote/`, except the last row. App ID: `com.palnote.diary`. It can still be changed until the app is published.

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

My own cloud emulator is not used any more, as the owner decided on 27 December 2026. I build the app in my workspace. The owner chooses one of these places to test it.

| Choice | Load on the computer | Good for | Limits |
| --- | --- | --- | --- |
| **Firebase Test Lab, online (recommended if nothing should be installed)** | None | All automatic tests, with screenshots, on Google's phones | [10 free test runs a day on virtual phones and 5 on real ones](https://firebase.google.com/docs/test-lab/usage-quotas-pricing). The owner uploads two files for each run. It [closes on 30 September 2027](https://firebase.google.com/docs/test-lab/android/instrumentation-test) |
| Appetize, online | None | Trying the app by hand in the browser | [30 free minutes a month, 3 minutes at a time](https://appetize.io/pricing). Not for automatic tests |
| Google's Android Emulator without Android Studio | About 2 GB to download, about 10 GB of free disk. Google advises [16 GB of memory](https://developer.android.com/studio/run/emulator) | All automatic tests, screenshots, PIN, Hindi and dark phone settings | Speed and feel differ from a real phone |
| Galaxy A52 with a USB cable | Almost none | Speed, feel, fingerprint, camera, AI apps | The phone must be connected and unlocked. Tests that change phone settings are left out |
| Genymotion | Similar | Same as Google's emulator | Also asks for [16 GB of memory](https://docs.genymotion.com/desktop/Get_started/Requirements/), and needs an account |

BlueStacks, LDPlayer and similar game players are not suggested. They run their own changed Android, so a result there does not prove that the app works on a normal phone.

**Setup of Firebase Test Lab**

1. The owner creates a free Firebase project (Spark plan, no payment method) with the test Google account.
2. For each test, I give two files: the app and its tests. The owner uploads both in the Firebase console under Test Lab and starts the test.
3. The owner sends me the result page or its screenshots. For screenshots, Google's small Test Lab library is added to the tests only, not to the app.
4. The Galaxy A52 is used to try the app by hand.

Only made-up test pages are uploaded, never a real diary.

**Setup of Google's emulator**

1. I put the emulator and one Android 14 phone image in a folder the owner chooses, outside the project folder, for example `E:\Android`.
2. If needed, the owner turns on **Windows Hypervisor Platform** in "Turn Windows features on or off" and restarts the computer. This makes the emulator fast.
3. The emulator uses a small screen and 2 GB of memory to stay light. It runs only during tests.

The emulator needs the owner's permission for me to run commands on the computer. Windows or the Claude app asks for it.

## 7. Libraries

| Library | Version | Purpose |
| --- | --- | --- |
| Jetpack Compose (foundation, Material 3) | BOM 2026.12.00 | Screens |
| Activity Compose | 1.13.1 | Start screens |
| AppCompat | 1.8.0 | App language on Android 8 to 12 |
| Room 3 with its compiler (KSP) | 3.0.3 | Database tables |
| SQLCipher and AndroidX SQLite | 4.22.0 and 2.7.1 | Encryption |
| Test Lab screenshot library, only with Firebase | Current stable | Tests only |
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
| Works on Android 14 | Automatic. Android 8 and 16 are tested before release, in phase 9 |
| Looks and feels right, and Hindi letters are clear | The owner, on the Galaxy A52 |

## 9. Risks

| Risk | Plan |
| --- | --- |
| Room 3, SQLCipher and Hindi search do not work together | Tested first. Otherwise use SQLCipher directly, after the owner agrees |
| Soft shadows are slow on older phones | Draw them once and reuse them |
| Hindi words are not natural | The owner or a Hindi reader checks the text file |
| The owner's computer is too weak for an emulator | Test on the Galaxy A52 by USB cable |

## 10. GitHub

After approval I open the pull request for phase 0. Phase 1 gets its own branch and pull request. The owner merges both.

## 11. Finished when

All automatic checks pass, the code review has no serious finding open, and the owner accepts the app on the phone. The report then includes the file plan for phase 2.

## 12. Changes made while building

- Language and appearance are chosen directly in Settings, as in the approved sample screens. This takes 2 taps in place of 3, so `settings/ChoiceScreen.kt` is not needed.
- The app is built with the Android 37.2 tools, because the newest Compose libraries need them. It still targets Android 16 and runs on Android 8.0 and later.
- The Test Lab screenshot library is not used.
- The app does not create its database yet, because nothing is stored in this phase. The tests create it and check it.
