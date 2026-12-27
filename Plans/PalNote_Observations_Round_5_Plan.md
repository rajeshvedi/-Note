# पलNote: plan for the owner's observations, round 5 (sharing, About and feedback)

Version 1.0, 27 December 2026. Status: waiting for the owner's approval. No code is changed yet.

## Goal

The user can share a page with one tap, sees who made the app, and can send feedback or report a problem without a new account.

| No. | Observation | Result | Requirements |
| --- | --- | --- | --- |
| 1 | A share icon that shares the page's images and text with the footer "Regards, Owner Name" | A share icon beside the three dots at the bottom of every page, so that it is seen without scrolling. It opens the share menu of the phone (WhatsApp, Gmail and so on). It sends the photos, the title, the note and the footer | FR-172 (new), UI-123 (new) |
| 2 | Developer name and mail address in About | About shows the version, "Developer: Rajesh Chaturvedi" and "Rajesh.Vedi@gmail.com". A tap on the address opens a new mail | FR-173 (new), UI-124 (new) |
| 3 | The user can send feedback and report problems | A row "Feedback or a problem" below About. It opens the user's own mail app with address and subject filled in | FR-173, UI-124 |

`Images/Round_5_Share_Feedback.png` shows all of it.

## Which way for feedback

| Way | Good for the user | Against it |
| --- | --- | --- |
| **E-mail (recommended)** | The phone normally has a mail app and an account already. The user can add a screenshot, and gets an answer. Private | The user needs a mail account set up on the phone |
| WhatsApp | The easiest for many people in India | Every user would see the owner's phone number. WhatsApp is introducing user names that avoid this, but its own page still says that they can only be reserved |
| Google Form | No mail account needed | Opens a web page. No answer to the user unless they write their address. The owner must create the form |
| Review on Google Play | Known to users | Public, works only after publishing, and is meant for ratings and not for solving a problem |
| GitHub | Good for developers | Needs an account that most users do not have |

E-mail comes first. After the app is on Google Play, a row "Rate the app" can be added. WhatsApp can be added when user names work, or with a separate business number.

## How sharing works

- Photos go out as the page shows them, with their crop. They are copies: the original is only read, and place, date and camera details are left out, as with Ask AI.
- The text is the title, the note, an empty line and "Regards," with the name of the owner below it. When the app is in Hindi the footer is "सादर,". Without a name in "This diary belongs to" there is no footer.
- Questions, AI answers, category, tags and the date are not sent.
- A page without a photo is sent as text only. A page without words is sent with its photos and the footer.
- Nothing is sent before the user picks an app and sends it there. पलNote itself is not offered in the list.
- With two photos the other app decides where the text goes. WhatsApp is reported to put it under both photos, and some apps leave out the text beside photos. An app cannot change this. It is tried on the phone.
- The icon is not shown on an empty diary.

## How feedback works

- The mail holds "What do you like, or what went wrong?", space to write, and one last line with the app version, the phone model and the Android version. The user sees this line and can delete it. Nothing from the diary is added.
- If there is no mail app, the address is copied and a message says so.
- The app itself sends nothing.

## Changes

All code paths are in `Source/PalNote/app/src/main/java/com/palnote/diary/`.

| File | Change |
| --- | --- |
| `book/SharePage.kt` (new) | The text with its footer, and the share menu |
| `ai/CleanCopy.kt` | Copies of two photos at once |
| `book/DiaryScreen.kt`, `book/PageSlider.kt` | The share icon; the slider gets a little shorter |
| `settings/Feedback.kt` (new) | The mail with its first words |
| `settings/SettingsScreen.kt` | Developer, address and the row for feedback |
| `res/drawable/ic_share.xml`, `res/drawable/ic_feedback.xml` (new) | Icons |
| `res/values`, `res/values-hi` | New words in both languages |
| `res/raw` (privacy policy, both languages), `Requirements/PalNote_Store_Page.md` | One sentence on sharing a page and on feedback by mail |
| Tests: `SharePageTest`, `FeedbackTest` (new), `ScreensTest` | See Check |
| `Requirements/`, `project_context.md` | FR-172, FR-173, UI-123, UI-124, status |

No new library and no new permission. It goes into version 1.3, which is not on the phone yet.

## Database

None.

## Risks and open decisions

- The mail address becomes public: everyone who has the app can read it. A separate address for the app can be used instead; it is one line to change.
- Very long notes may be cut by the app that receives them. This is tried on the phone.
- When the diary is locked, it may ask for the lock after the user returns from the other app, as set in Diary lock.

Open: share the photos with the text (recommended, as asked), or one picture of the whole page. A picture looks the same in every app, but its text cannot be copied, and long notes become small.

## Check

- Tests: text with title, note and footer in both languages; no name; no photo; two photos with crop and without place details; answers, category and tags are not in the text; the diary's originals are unchanged; address, subject and last line of the mail; no mail app on the phone.
- Pictures of the page and of Settings in both languages, light and dark, at normal and 200% text size.
- On the phone, together with everything else when the owner says so: share a made-up page with one and with two photos to WhatsApp and Gmail, and open the feedback mail. Nothing is sent without the owner.
