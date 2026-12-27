# पलNote: UI Requirements

**Version:** 1.7\
**Status:** Approved by the owner on 27 December 2026\
**Date:** 27 December 2026\
**Applies to:** Release 1 (Android)

This document says how the screens look, connect and behave. The main document, `PalNote_Requirements_Document.md`, says what the app must do and wins if the two disagree, except for the changes listed in section 15.

Every `UI-` requirement here is for release 1. Items marked **Chosen** were decided by the owner one by one. The owner approved the rest together with this document.

**Sample screens:** https://claude.ai/artifact/UnwCqHeA7qrx5SbDNqvNZv

## 1. Choices already made by the owner

| Area | Choice |
| --- | --- |
| Home screen | Open diary book, at the latest page |
| Page turn | Turns like a real diary page, matte and not shiny, in release 1 |
| Main idea | The app looks, feels and works like a real diary. The welcome screen is the closed cover, and every screen is a page of the same book |
| Visual style | Neumorphism for buttons and fields, on diary paper. Based on the Themesberg Neumorphism UI kit: https://demo.themesberg.com/neumorphism-ui/index.html |
| Page look | The background of every screen is the diary page itself. The note has faint writing lines |
| New memory | Written on the diary page itself |
| Saved AI answers | Folded box below the note |
| Language | English by default. Hindi can be chosen on the first page after the cover and in Settings |
| Appearance | Light mode by default. Dark mode can be chosen in Settings |
| Images | At most 2 per page |
| Owner of the diary | The app asks for the user's name, date of birth, gender and profile photo |
| Logo | Gold infinity loop with three photos and the name पलNote, on the plum diary cover |

### How the diary idea is used

| In a real diary | In the app |
| --- | --- |
| Closed cover | Welcome screen |
| Strap and clasp | Diary lock, and the button that opens the diary |
| Opening the cover | Entering the app |
| First page | Short introduction |
| "This diary belongs to" page | The user's name, photo, date of birth and gender |
| Name on the cover | The user's name, as they typed it |
| Dated page | One memory |
| Turning a page | Moving between memories |
| Pen | Write a new memory |
| Photo corners | The page's photos |
| Paper clipped to the page | Saved AI answer |
| Paper labels | Tags |
| Coloured index tabs | Diary, Contents, Search, Settings |
| Contents page with page numbers | List of memories |
| Highlighter | Words found by search |
| Torn-out page | Deleted memory, kept for 30 days |

## 2. Screens

| Screen | Purpose | Opened from |
| --- | --- | --- |
| Welcome | Closed cover, then introduction, the owner's details, diary lock and backup | First launch only |
| Locked diary | Closed cover opened by fingerprint, face or phone lock | App start or return, when diary lock is on |
| Diary | Read and turn pages | App start, index tab |
| Page editor | Write or edit a page | Write, Edit |
| Photo viewer | See a photo full screen | Tap a photo |
| Contents | Find a page by its title or date, and move pages | Index tab |
| Search | Find a page by words, date, tag or category | Index tab |
| Ask AI | Choose photo, write question, check and send | Button on a page with a photo |
| Answer review | Check an AI answer before saving | Paste or share back |
| Receive shared item | Save a photo or text shared from another app | Android share |
| Settings | Preferences and data | Index tab |
| This diary belongs to | Name, photo, date of birth and gender | Welcome, Settings |
| Backup and restore | Google Drive backup | Settings |
| Export and import | Diary file without a cloud account | Settings |
| Torn-out pages | Restore or remove deleted pages | Settings |

## 3. Navigation

| ID | Requirement | Related |
| --- | --- | --- |
| UI-001 | Paper index tabs at the bottom of the page shall show Contents, Diary, Search and Settings, in this order with Write in the middle, each with an icon and a text label. The open tab shall join the page. | FR-017, FR-060 |
| UI-002 | A round pen button labelled Write shall be in the middle of the tabs, on every screen that shows them. | FR-010 |
| UI-003 | The tabs shall be hidden in the page editor, photo viewer, Ask AI, Backup, Welcome and Locked diary screens. | |
| UI-004 | The Android back action shall return to the previous screen. In the editor it shall keep the draft. From the Diary it shall leave the app. | FR-110 |
| UI-005 | Every screen shall be a page of the same book: paper as the full background, the spine on the left, page edges on the right and the cover showing around it. **Chosen** | |

## 4. Diary book

| ID | Requirement | Related |
| --- | --- | --- |
| UI-121 | A swipe shall lead through the screens in the order of the tabs: Contents, Diary, Search, Settings, and back. The Diary shall turn its pages first: after the last page comes Search, and before page 1 Contents. Swiping between screens shall be off while writing, cropping, asking AI and on the pages inside Settings. **Chosen** | FR-012 |
| UI-010 | On a fresh start the app shall show the closed cover. Tapping Open diary shall open the last page of the book, which is the one with the most recent page date until the user moves pages. If the app was only in the background, it shall stay on the page the user was reading. **Chosen** (opening page) | FR-166 |
| UI-011 | Pages shall run from oldest to newest. Turning back shows older pages. | FR-012, FR-016 |
| UI-012 | One page shall be shown at a time, in both upright and sideways phone positions. | FR-012 |
| UI-013 | Dragging the page sideways shall turn it like a real page. It stays fixed at the spine, bends like paper, shows its back and casts a soft shadow on the page below. It shall follow the finger, have no shine, and fall back if let go early. **Chosen** | FR-012 |
| UI-014 | An up or down swipe shall scroll a long page and shall not turn it. | FR-012 |
| UI-015 | A swipe from the screen edge shall remain the Android back gesture. Page turning shall start inside the page. | |
| UI-016 | A slim slider at the foot of the page shall lead to any page, with 1 at its left end and the number of pages at its right end. The number of the page shall always stand above the round pointer. While it is moved, that is the page it would open, and a card shall show the photo, title and date. TalkBack shall read the page number and offer Next page and Previous page. **Chosen** | NFR-010 |
| UI-123 | A Share button shall stand at the end of every page, right of Ask AI and as tall. It shall open the phone's share menu, without पलNote itself in it. **Chosen** | FR-172 |
| UI-017 | If the phone has animations turned off, or cannot show the turn smoothly, pages shall slide instead. | FR-012 |
| UI-018 | An empty diary shall show a blank page with an "Add your first memory" button. | FR-001 |
| UI-019 | If an unfinished draft exists, the Diary shall offer Continue or Discard. Discard shall ask for confirmation. | FR-110 |

## 5. Diary page

| ID | Requirement | Related |
| --- | --- | --- |
| UI-020 | The page shall be cream paper with faint writing lines under the note. In dark mode it shall be dark paper. | |
| UI-021 | Content shall appear in this order: title, photos, note, AI answers, category and tags, date. The date shall be one small, quiet line at the left. Ask AI, if the page has it, and Share shall be at the right of the same line, where the right thumb is. **Chosen** Empty parts shall not leave a gap or a label. | FR-010 |
| UI-022 | Photos shall look like prints held by photo corners, and shall be shown whole, or as the user cropped them. Each photo shall have its own tilt, which stays the same. **Chosen** Two photos shall stand side by side and lean apart, cover image first, so that the page stays short. In the editor they stay one above the other, because each has its own buttons. | FR-011, FR-018 |
| UI-023 | Tapping a photo shall open it full screen with zoom and its details: date, size and file type. | FR-024 |
| UI-024 | Saved AI answers shall appear on a folded paper slip clipped below the note, labelled "AI answer" and showing the question. Tapping shall open or fold the full answer, the date and the provider name if known. **Chosen** (folded box) | FR-031, FR-048 |
| UI-025 | An open AI answer shall say that it may contain mistakes. | FR-050 |
| UI-026 | Nothing shall be above the memory. One menu button beside the slider shall offer Edit, Paste AI answer and Delete. **Chosen** Ask AI shall be only at the end of the page, and shall appear only when the page has a photo. | FR-014, FR-040 |
| UI-027 | Pulling the page with two fingers shall tear it along the spine and follow the fingers, with a light vibration. Let go early, it shall close again. Delete shall play the same tear. **Chosen** | FR-015 |
| UI-119 | After a page is torn out, "Page torn out" with Undo shall be shown for 7 seconds, or longer if the phone's accessibility settings ask for it, and say that the page is kept for 30 days. | FR-015, FR-111 |
| UI-028 | The slider and Contents shall show page numbers. Numbers follow the order of the book, so they change when an older memory is added or a page is moved. | FR-016 |

## 6. Add and edit a memory

| ID | Requirement | Related |
| --- | --- | --- |
| UI-030 | Write shall offer Camera, Gallery, File and Text only. | FR-013, FR-020 |
| UI-031 | The user shall write directly on a blank diary page, with places for photos, title and note where they will finally appear. Editing shall use the same screen. **Chosen** | FR-014 |
| UI-032 | Date, category and tags shall be in a small bar that stays reachable above the keyboard. | FR-014 |
| UI-033 | The date shall be filled in from the photo, or with today's date, and shall be easy to change. | FR-120 |
| UI-034 | Only a photo or some text shall be required. Title, tags and category are optional. | FR-013 |
| UI-035 | If more than 2 photos are chosen, the app shall state the limit and offer "Put the rest on new pages" or "Choose 2". No photo shall be dropped without notice. | FR-011 |
| UI-036 | With 2 photos, the user shall be able to choose the cover, swap their order, or remove either one. | FR-011, FR-025 |
| UI-037 | The editor shall show "Draft saved" quietly after saving by itself. | FR-110 |
| UI-038 | Done shall add the page at its date and show it in the book. | FR-016 |
| UI-120 | After photos are chosen or taken, each shall open on a crop page: the user drags the corners or sides, then taps Done or "Use the whole photo". A Crop button beside each photo in the editor shall open the page again. | FR-171 |
| UI-039 | A file that is damaged, unsupported or over 50 MB shall show a message that names the file and the reason. Other chosen files shall be kept. | FR-026 |

## 7. Contents and Search

| ID | Requirement | Related |
| --- | --- | --- |
| UI-040 | Contents shall list all pages in the order of the book, page 1 first and without months. Each row shall show a small cover image, the title, dots and the page number, like the contents page of a book. TalkBack shall also read the date. **Chosen** | FR-017 |
| UI-041 | A page without a title shall show the first words of its note, or its date. | FR-017 |
| UI-122 | Pressing a row for a moment and dragging it up or down shall move the page. The row lifts, the numbers change at once, and the list moves on at its edge. The page keeps its date. TalkBack shall offer Move up and Move down. **Chosen** | FR-016 |
| UI-042 | A search icon as high as the letters, at the right of the title Contents, shall open Search with the cursor in the text box and the keyboard open. Back shall return to Contents. **Chosen** Where the list is used to choose a page for a shared item, a calendar icon shall stand there and offer a date instead, which chooses the page closest to it. | FR-017 |
| UI-043 | Search shall offer filters for date range, tag and category. Active filters shall be visible and removable with one tap. | FR-061 |
| UI-044 | Results shall show the title, date and matching words marked as if with a highlighter. Tapping one shall open that page in the book, and back shall return to the results. | FR-064 |
| UI-045 | If nothing is found, the screen shall say so and offer to clear any filters. | FR-061 |

## 8. Ask AI

| ID | Requirement | Related |
| --- | --- | --- |
| UI-050 | The user shall pick one photo from the page and type a question. | FR-040 |
| UI-051 | A check screen shall show the exact photo and question that will leave the phone. It shall name the receiving app if known, and say that location data is removed and the provider's terms apply. | FR-043, FR-121 |
| UI-052 | The check screen shall offer Copy question, Continue and Cancel. | FR-044, FR-131 |
| UI-053 | On return, the page shall offer Paste answer. The app shall never show a waiting sign that suggests it can read the other app. | FR-046, FR-047 |
| UI-054 | An answer shall be shown for review with Save and Discard. The user's own note shall not change. A saved answer can be edited later. | FR-032, FR-033, FR-034 |
| UI-055 | If no suitable app is found, or sending fails, the app shall say what happened and offer to continue with a normal note. | FR-051 |

## 9. Items shared from other apps

| ID | Requirement | Related |
| --- | --- | --- |
| UI-060 | A shared photo shall open in a new page draft. The user may instead choose an existing page that has room. | FR-020 |
| UI-061 | For shared text, the user shall choose a new or existing page, and mark it as "My own words" or "AI answer". | FR-130 |
| UI-062 | If the app is locked, only the shared item shall be shown. Choosing an existing page shall need unlocking. | FR-128 |

## 10. Cover, welcome and lock

| ID | Requirement | Related |
| --- | --- | --- |
| UI-070 | After the cover, Welcome shall have four short pages: what पलNote does and how photos may be sent to AI or Google Drive, the owner's details, diary lock, and Google Drive backup. | FR-001, FR-007 |
| UI-071 | The app shall open in English. The first page after the cover shall show a small हिन्दी switch, which changes the language at once. The cover itself shall have no language switch. **Chosen** (cover without the switch) | FR-100, FR-101 |
| UI-072 | The diary lock page shall say that the lock is on and offer Next and Turn off. On a phone without a screen lock, the lock is off and the page shall offer Skip. Backup shall have a Skip option. Both shall say where to change this later. | FR-002, FR-006 |
| UI-073 | The backup screen shall offer Restore my diary for users moving from another phone. | FR-077 |
| UI-074 | The diary lock page shall say that unlocking the diary is separate from signing in to Google Drive. | FR-005 |
| UI-075 | The Locked diary screen shall show only the closed cover, with the logo, the Open diary strap with a lock on its clasp, and the owner's name. The phone's fingerprint, face or PIN screen shall come only after a tap on the strap. No other personal detail or diary content shall be visible, also in recent apps. | FR-126 |
| UI-076 | The cover shall look like the front of a closed diary, with a spine, stitched edge, pressed-in logo panel and strap. It shall not show a year. **Chosen** | FR-001 |
| UI-077 | Tapping Open diary, and unlocking if the lock is on, shall swing the cover open to the page behind it. The movement shall take less than 1 second. If animations are turned off, the page shall appear at once. | |
| UI-078 | A page titled "This diary belongs to" shall ask for the user's name, date of birth, gender and profile photo. **Chosen** (the four details) | |
| UI-079 | All four details shall be optional and the page shall have a Skip option. Gender shall offer Female, Male, Other and Prefer not to say. A date of birth in the future shall not be accepted. | |
| UI-116 | The owner's name shall be shown on the cover below the Open diary strap, centred in the space that remains. **Chosen** (place) It shall appear exactly as typed, in Hindi or English, and a long name shall wrap to a second line. If there is no name yet, as on the first launch, the space shall stay empty. | |
| UI-117 | The profile photo shall come from the camera or gallery, be adjustable to fit the frame, and not count towards the limit of 2 photos on a page. | |
| UI-118 | The details shall be stored on the phone, included in backup and export, and removed by Delete all diary data. They shall never be sent to an AI app. | |

## 11. Settings, backup and torn-out pages

| ID | Requirement | Related |
| --- | --- | --- |
| UI-080 | The owner's name and photo shall be at the top of Settings and open the "This diary belongs to" page for changes. Below it, Settings shall be one list in this order: Language, Appearance, Diary lock, Backup and restore, Export and import, Torn-out pages, Privacy, About. | |
| UI-124 | About, at the end of Settings, shall show the version, the developer and the mail address. Below it, "Feedback or a problem" shall open a new mail that is filled in. Without a mail app the address shall be copied and a message shall say so. **Chosen** | FR-173 |
| UI-081 | Language shall show "English" and "हिन्दी", each in its own script. | FR-101 |
| UI-082 | Language and appearance changes shall apply at once, without a restart message. | FR-101, FR-105 |
| UI-083 | Diary lock shall offer on or off, and lock immediately, after 1 minute or after 5 minutes. Turning it off shall need unlocking first. | FR-090, FR-125, FR-127 |
| UI-084 | Backup shall show the connected account, the last successful backup, whether newer changes are not backed up, Back up now, and Disconnect. | FR-070, FR-072, FR-081 |
| UI-085 | A running backup or restore shall show its progress and allow cancelling. An error shall say what went wrong and offer Try again. | FR-081, FR-082 |
| UI-086 | When encrypted backup is turned on, the recovery key shall be shown with Copy and Save. The user shall confirm it is stored before continuing. | |
| UI-087 | After 7 days with unprotected changes, Settings shall show a dot and the Diary a message that can be dismissed. The reminder can be turned off. | FR-115 |
| UI-088 | Before export, a warning shall say that the file is not encrypted. | FR-117 |
| UI-089 | Restore or import into a diary that has pages shall offer Merge, Replace and Cancel, each with one line on its effect. Replace shall need a second confirmation. | FR-140 |
| UI-090 | Torn-out pages shall show each page with its days left, Restore and Delete permanently. Delete all and Delete permanently shall say that this cannot be undone. | FR-111, FR-112 |
| UI-091 | Privacy shall contain the privacy policy and Delete all diary data. Deleting shall explain that a cloud backup may remain. | FR-095, FR-165 |

## 12. Neumorphism style, colours, fonts and logo

The page is paper. Buttons, fields and choices on it are made from the same paper colour, and soft light and dark shadows make them look raised or pressed in. This keeps the neumorphism of the UI kit, with diary colours in place of its grey and blue.

The kit is a web (Bootstrap) kit and cannot be used directly in an Android app. Its look is rebuilt in Jetpack Compose.

| Name | Used for | Light | Dark |
| --- | --- | --- | --- |
| Paper | Pages, buttons, fields | `#F4EDE1` | `#2E2724` |
| Slip | Clipped paper, cards | `#FAF5EB` | `#38302C` |
| Dark shadow | Lower right side | `#D5CABA` | `#1A1513` |
| Light shadow | Upper left side | `#FFFFFC` | `#423934` |
| Ink | Headings and labels | `#3A2C33` | `#F3E9DA` |
| Pen | The user's title and note | `#25356F` | `#CFDAFF` |
| Quiet text | Dates, small labels | `#66555A` | `#C9B9AB` |
| Primary | Main button, links, selected items | `#6A2C54` | `#EDB9D3` |
| On primary | Text on the main button | `#FFF6E8` | `#3B1229` |
| Error | Error text | `#A1261C` | `#FFB4A6` |
| Writing line | Lines under the note | `#DCD2C2` | `#4A403A` |
| Cover | Diary cover | `#54273F` | `#371A2A` |
| Gold | Cover title, pen button | `#E3BF7C` | `#E3BF7C` |
| Highlighter | Words found by search | `#F7D667` | `#E9C45A` |
| Diary tab | Index tab | `#EBC3AE` | `#5E3A33` |
| Contents tab | Index tab | `#E6C79F` | `#5A4430` |
| Search tab | Index tab | `#C5D3C4` | `#3B4A3F` |
| Settings tab | Index tab | `#DCC2D2` | `#533A4B` |

The contrast of the text colours was calculated. All are above 4.5:1; the lowest is 4.97:1, for gold on the lightest part of the cover.

| Shape | Used for | Shadow |
| --- | --- | --- |
| Raised | Buttons, paper slips, photos | Outer shadow on both sides |
| Pressed in | Text fields, selected choices, cover title panel | Inner shadow on both sides |

| ID | Requirement | Related |
| --- | --- | --- |
| UI-100 | Screens shall use the named colours above, not fixed colours. | NFR-014 |
| UI-105 | Screens shall use the raised and pressed-in shapes above in the same way everywhere. Raised means it can be tapped or is a card. Pressed in means selected, or a place for content. **Chosen** (style) | |
| UI-106 | Shadow shall never be the only sign of a button or a selection. Buttons shall have a clear label or icon, and selected choices shall also have a tick or a coloured label. | NFR-010 |
| UI-107 | The one main action on a screen shall be a filled plum button. | NFR-010 |
| UI-108 | Shadows shall not slow page turning or scrolling. This shall be tested on an older phone. | NFR-009 |
| UI-101 | Dark mode shall not change or dim the user's photos. | FR-106 |
| UI-102 | The title and note shall use a handwriting font, and buttons, labels and settings a plain font. Both shall support Hindi and English and be supplied with the app. First candidates are Kalam for writing, Mukta for controls and Tiro Devanagari Hindi Italic for the owner's name on the cover, subject to a check on real phones. | FR-102 |
| UI-103 | Note text shall be 16 sp or larger before the phone's text size setting is applied. | FR-107 |
| UI-104 | The app icon and logo shall use the approved files in `Source/Images/Final Logo/`: a gold infinity loop with three photos and the name पलNote. The loop and name shall run evenly from `#F9DF9F` to `#EDBF62`, with no dark patches. The single-colour icon shall use the plain loop. The app icon shall use `App icon 2` in that folder, which has a smaller loop and a larger name. **Chosen** | |

## 13. Accessibility and feedback

| ID | Requirement | Related |
| --- | --- | --- |
| UI-110 | Everything that can be tapped shall be at least 48 x 48 dp. | NFR-010 |
| UI-111 | TalkBack shall read every control in the chosen language. | NFR-010 |
| UI-112 | At 200% text size, no text shall be cut off in either language, including the marks above and below Hindi letters. | FR-107 |
| UI-113 | Colour shall never be the only sign of a state. Errors, dots and selections shall also have text or an icon. | NFR-010 |
| UI-114 | Messages shall say what happened and what to do next, without technical codes. | NFR-011 |
| UI-115 | A phone permission shall be asked for only when its feature is used. If it is refused, the app shall explain what will not work and offer another way. | FR-092 |

## 14. Main words in both languages

A Hindi reader should check these before release.

| English | Hindi |
| --- | --- |
| Diary | डायरी |
| Contents | विषय सूची |
| Search | खोजें |
| Settings | सेटिंग्स |
| This diary belongs to | यह डायरी इनकी है |
| Your name | आपका नाम |
| Date of birth | जन्म तिथि |
| Gender | लिंग |
| Female / Male / Other | महिला / पुरुष / अन्य |
| Prefer not to say | नहीं बताना है |
| Add your photo | अपनी तस्वीर लगाएँ |
| Skip | छोड़ें |
| Write | लिखें |
| Open diary | डायरी खोलें |
| Unlock | ताला खोलें |
| Add your first memory | अपनी पहली याद जोड़ें |
| Camera / Gallery / File / Text only | कैमरा / गैलरी / फ़ाइल / केवल लिखें |
| Done / Cancel | हो गया / रद्द करें |
| Draft saved | ड्राफ़्ट सहेजा गया |
| Ask AI | एआई से पूछें |
| AI answer | एआई का उत्तर |
| Paste answer | उत्तर पेस्ट करें |
| My own words | मेरे अपने शब्द |
| Light mode / Dark mode | लाइट मोड / डार्क मोड |
| Diary lock | डायरी का ताला |
| Back up now | अभी बैकअप लें |
| Not backed up | बैकअप नहीं हुआ |
| Try again | फिर से कोशिश करें |
| Torn-out pages | फाड़े हुए पन्ने |
| Restore | वापस लाएँ |
| Delete permanently | हमेशा के लिए हटाएँ |

## 15. Changes needed in the main document

1. **FR-101:** allow the language to be changed on the first welcome screen as well as in Settings.
2. **NFR-009:** the 2-second target names the "timeline". Apply it to both the Diary and Contents.
3. **Names:** the main document says "Add Memory", "app lock" and "Trash". On screen these are Write, Diary lock and Torn-out pages. What they do is unchanged.
4. **New requirement, owner's details:** add the name, date of birth, gender and profile photo to the functional requirements, the stored data, backup and export, Delete all diary data and the privacy policy.

## 16. Not in this version

Calendar, favourites, On this day, separate books, PDF export and other release 2 screens are not designed here. A two-page view for tablets and wide screens is also left for later.

## 17. How approval is checked

- Every release 1 screen is reviewed in English light, English dark, Hindi light and Hindi dark.
- Each screen is reviewed at normal and 200% text size, and with TalkBack.
- A new user can create a page with a photo and find it again from Contents and Search without help.
