# पलNote: slow start, root cause and plan

Version 1.0, 27 December 2026. Status: approved by the owner on 27 December 2026.

## Root cause

**The phone runs the developer's test build (debug build), not a finished build.** The project has never been given settings for a finished, optimised build. The diary's own work at the start is small.

| Finding | Evidence |
| --- | --- |
| The start takes 2.4 s | 8 cold starts of version 1.4 on the Galaxy A52: 2.37 to 2.57 s. Samsung Calculator on the same phone: 0.46 s |
| Android cannot prepare the app's code in advance | The phone reports the app as "debuggable" and its code as `run-from-apk`. The code is translated while the app starts |
| The app carries far too much code | 39 MB of code in 12 files. `app/build.gradle.kts` has no `buildTypes` block, so unused code is never removed. With removal switched on in a trial build it is 3.8 MB in 1 file |
| The time goes to general work, not to the diary | A record of one start up to the first screen: 43% in the screen library (Compose), 29% in Android itself, 15% in other libraries and class loading, 7% in opening the large code files, 5% in पलNote's own functions |

Smaller causes:

- The encrypted database is opened in the background at the same time as the first screen is drawn. The first screen waited at most 0.13 s for such parts, in a record that itself slows the app down.
- The cover is drawn with shadows, leather grain and its own fonts. Building it took about 7% of the record.

Not the cause: battery saving, heat or a low battery. The phone was at 100%, 28.5 °C, with power saving off.

What is not proven: the optimised build has not run on a phone, so the gain is an expectation, not a measurement. The screen was off while measuring. The record slows the app, so its shares are a guide only.

## Goal

The app starts in 1.2 s or less on the Galaxy A52, as the average of 8 cold starts with the screen on (NFR-017).

## Changes

### Step 1: a finished, optimised build

| File | Change |
| --- | --- |
| `Source/PalNote/app/build.gradle.kts` | Add a `release` build that removes unused code and resources and is not debuggable. Version 1.5 |
| `Source/PalNote/app/proguard-rules.pro` (new) | Only the rules that the checks show to be needed, for example for the encrypted database. While building: not needed so far, because the encrypted database brings its own rules, so the file is not made |

For the owner's phone the build is signed with the same key as now, by an option given at build time. So it installs over version 1.4 and the diary stays. The key for Google Play is still made later by the owner. No key goes into the project folder.

### Step 2: only if step 1 misses the goal

A new record is made with the optimised build. Then the largest remaining part is changed, for example opening the database after the first screen, or a lighter cover. This gets its own short plan.

## Database

No change to tables or data. A copy of the database is made on the phone before the update, in `files/before-1.5`.

## Risks

- Removing unused code can remove something that is needed. The app would then stop in that place. So every main function is tried with the optimised build before it counts as done.
- Android gives no access to the private files of a finished build. Later copies of the database need the test build, which can be installed over it with the same key.
- The automatic tests still use the test build. They stay suspended, as the owner asked.

## Check

1. The build, the code check and all tests on the build machine pass.
2. On the phone: version 1.5 installs over 1.4, and the diary opens with all pages.
3. 8 cold starts with the screen on, for version 1.4 before the update and version 1.5 after it.
4. By hand on the phone: unlock, write a page with a photo, search, share, Ask AI, export and import, change language and dark mode.

## Result

Measured on the Galaxy A52 on 27 December 2026, 8 cold starts each, screen on:

| Build | Average | Range |
| --- | --- | --- |
| Version 1.4, test build | 1.49 s | 1.46 to 1.53 s |
| Version 1.5, optimised build | 0.41 s | 0.39 to 0.43 s |
| Version 1.5 after Android's own preparation at night | 0.41 s | 0.38 to 0.50 s |

The goal of 1.2 s is met, so step 2 is not needed. With the screen off, version 1.4 had taken 2.4 s. Checks 1 to 3 are done, except that the pages were not looked at. Check 4 is left to the owner.
