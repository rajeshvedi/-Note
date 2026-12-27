# पलNote --- Requirements Document

**Product:** पलNote\
**Tagline:** Every Moment Has a Story.\
**Document type:** Combined functional and technical requirements\
**Version:** 1.11\
**Status:** Approved by the product owner on 27 December 2026\
**Platform:** Android only\
**Date:** 27 December 2026

------------------------------------------------------------------------

## Contents

1.  Purpose
2.  Product vision
3.  Confirmed decisions
4.  Scope
5.  User roles
6.  Release plan
7.  Functional requirements
8.  Key user journeys
9.  Acceptance criteria for the first release
10. Architecture principles
11. System context and logical architecture
12. Android platform
13. Application modules
14. AI assistant integration
15. Cloud storage
16. Backup and synchronization
17. Data model
18. Local database and media storage
19. Security
20. Search design
21. Reliability and error handling
22. Non-functional requirements
23. Technology selection
24. Deployment and release
25. Risks and mitigations
26. Constraints and dependencies
27. Open decisions
28. References
29. Change history

## 1. Purpose

This is the single requirement document for पलNote, a personal visual
memory diary for Android. It combines the functional and technical
requirements, version 1.1, and replaces both.

It is not a claim that every external AI assistant exposes the
integration capabilities पलNote needs. AI-assistant integration is
subject to platform and provider capability validation.

## 2. Product vision

पलNote is a private, personal diary in which every meaningful image or
screenshot can become a page in a digital memory book. Users can add
their own notes, ask an available AI assistant about an image, preserve
useful AI responses, and find memories later through search.

The application looks, feels and works like a real diary. The welcome
screen is the closed cover, and every screen is a page of the same book.

## 3. Confirmed decisions

  -----------------------------------------------------------------------
  Area                    Decision
  ----------------------- -----------------------------------------------
  Product                 पलNote

  Platform                Android only

  Interface language      English by default; the user can change it to
                          Hindi

  Appearance              Light mode by default; the user can change it
                          to dark mode

  Images per page         Maximum 2

  Backend                 No custom application backend API

  Local database          SQLite

  Technology stack        Kotlin with Jetpack Compose

  Cloud storage           Google Drive first, one provider active at a
                          time; OneDrive and Dropbox later

  AI processing           Cloud-based, through the user's existing AI
                          assistant/account where officially supported

  AI access model         Option B: use an AI assistant/account already
                          available to the user; do not require a
                          पलNote-owned API key

  AI integration          Official Android or provider handoff only

  App unlock              Biometric-first, using native Android
                          authentication

  Local encryption keys   Android Keystore

  Backup                  Original user data and accepted AI content

  Multi-device            Backup and restore in the first release;
                          synchronization between Android devices later

  Backup encryption       Optional, with a recovery key shown at setup.
                          Losing the key makes that backup unreadable

  Backup snapshots        Keep the last five

  Image size              Maximum 50 MB per image

  Original images         Always kept on the device in the first release

  Opening screen          The diary book, at the latest page

  Page turning            Turns like a matte paper page, from the first
                          release

  Visual style            Real diary look with neumorphism for buttons
                          and fields, as set out in the UI requirements

  Owner's details         Name, date of birth, gender and profile photo;
                          all optional

  Logo                    Gold infinity loop with three photos and the name
                          पलNote on the plum diary cover

  Page order              By date; manual order only within the same date

  Oldest Android version  Android 8.0 (API level 26), subject to device
                          testing

  Release plan            As set out in the release plan section
  -----------------------------------------------------------------------

**Important distinction:** Local biometric unlock and cloud-provider
authorization are separate. A biometric does not identify a user across
devices or authorize access to a cloud account.

## 4. Scope

### 4.1 In scope

-   Create and manage diary pages.
-   Add images from camera, gallery/photo library, file picker and
    supported share actions.
-   Keep original images unchanged.
-   Add, edit and delete notes.
-   Create AI-assisted descriptions and image insights where an approved
    assistant integration permits it.
-   Provide image-and-prompt handoff to an external AI assistant where
    supported.
-   Preserve AI questions and user-selected/accepted responses when the
    integration returns them to पलNote.
-   Search diary content.
-   Organize pages with dates, titles, tags and categories.
-   Biometric-first application lock.
-   English and Hindi interface, with light and dark modes.
-   Trash, draft autosave and backup reminders.
-   Local data persistence.
-   Cloud backup and restore through Google Drive, followed later by
    other providers and synchronization between Android devices.
-   Import/export and recovery workflows.

### 4.2 Out of scope for the initial release

-   iOS and Web applications.
-   Interface languages other than English and Hindi.
-   A custom पलNote application backend/API.
-   A centrally hosted पलNote database.
-   पलNote-owned AI API keys or shared AI billing.
-   Circumventing another app's security, private APIs, session storage
    or subscription controls.
-   Guaranteed automatic retrieval of responses from an unrelated AI
    application where no official integration exists.
-   Real-time collaboration between multiple users.
-   Social feeds, public profiles or shared public diaries.

## 5. User roles

The initial product has one primary role:

**Diary owner:** The individual who creates, views, edits, searches,
backs up and restores their own memories.

There is no server-side administrator role in the backend-less
architecture. Platform and cloud-provider account administration remains
with the respective service providers and the user.

## 6. Release plan

The proof of concept in the technology section comes first.

  -----------------------------------------------------------------------
  Release  Contents                                 Requirements
  -------- ---------------------------------------- ---------------------
  1        Diary book with page-flip, images,       All 87 P0
           notes, Trash, drafts, English and Hindi, requirements
           light and dark modes, search, app lock,
           AI handoff with paste or share back,
           manual Google Drive backup, restore,
           export and import

  2        Everyday use: automatic backup, OCR, On  21 P1 requirements
           this day, reminders, favourites,
           calendar, books, bulk import, PDF export

  3        Synchronization between Android devices, FR-071, FR-078,
           and further cloud providers              FR-079, FR-080

  Later    Voice notes, location, mood, widget,     5 P2 requirements
           semantic search
  -----------------------------------------------------------------------

## 7. Functional requirements

Priority definitions: **P0** = essential for a usable first release;
**P1** = important follow-on; **P2** = later enhancement.

Screens, navigation, colours, fonts and wording are defined in
`PalNote_UI_Requirements.md`, version 1.0, approved on 27 December 2026.

Some names differ on screen: Add Memory is "Write", app lock is "Diary
lock", Trash is "Torn-out pages", and the timeline is "Contents". What
they do is the same.

### 7.1 First launch and setup

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-001   The application shall provide an introductory        P0
           onboarding explaining its diary, image, AI and
           backup capabilities.

  FR-002   Application lock shall be on from the start if the   P0
           phone has a screen lock. The user shall be able to
           turn it off, and on again.

  FR-003   When application lock is enabled, the application    P0
           shall request native biometric authentication where
           available.

  FR-004   If biometric authentication is unavailable or fails, P0
           the application shall follow the platform's
           supported device-credential fallback policy, where
           available.

  FR-005   The application shall explain that biometric unlock  P0
           does not replace cloud-account authorization.

  FR-006   The user shall be able to connect Google Drive for   P0
           backup, independently of app unlock, and may skip
           this step.

  FR-007   The application shall explain what data is sent to   P0
           external AI assistants and Google Drive before first
           use.

  FR-167   The user shall be able to set their name, date of    P0
           birth, gender and profile photo at first launch, and
           change or remove them later in Settings. All four
           are optional, and the step can be skipped.

  FR-168   The diary cover shall show the owner's name exactly  P0
           as typed, also when the diary is locked. The date of
           birth, gender and photo shall not be shown while it
           is locked.
  -----------------------------------------------------------------------

### 7.2 Diary and page management

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-010   The application shall present memories as individual P0
           diary pages.

  FR-011   A page may contain at most 2 images, one of which is P0
           the cover image, and associated notes. If the user
           selects or shares more than 2, the application shall
           state the limit and offer to place the rest on
           additional pages.

  FR-012   The application shall present pages as a book. A     P0
           page shall turn like matte paper: it bends from the
           spine and follows the user's finger. A slider at the
           foot of the page shall lead to any page. If animations
           are turned off on the device, or the device cannot
           show the turn smoothly, pages shall slide instead.

  FR-013   The user shall be able to create a text-only page.   P0

  FR-014   The user shall be able to edit a page title, date,   P0
           notes, tags and category.

  FR-015   The user shall be able to delete a page from its     P0
           menu, or by tearing it out with two fingers. The
           application shall offer Undo for some seconds
           instead of asking first. A deleted page moves to
           Trash (FR-111).

  FR-016   New pages shall be placed where their date fits. The P1
           user shall be able to move a page to any other place
           in the book. Its date shall stay, and it shall stay
           in its place until its date is changed.

  FR-017   The application shall support browsing pages by date P0
           and timeline.

  FR-172   The user shall be able to share a page with another  P1
           app: its photos as the page shows them, its title
           and note, and the footer "Regards," with the owner's
           name. Copies shall hold no place or camera details.
           Questions, AI answers, tags, category and date shall
           not be shared.

  FR-173   The application shall name its developer and the     P1
           mail address, and let the user send feedback or
           report a problem with their own mail app. The mail
           shall show the versions of the app and the phone,
           and nothing from the diary.

  FR-018   The application shall show a page's source image     P0
           without modifying the original.

  FR-110   The application shall save drafts automatically      P0
           while the user is writing and offer to continue the
           draft after an interruption or app closure.

  FR-111   Deleted pages shall stay in Trash for 30 days, from  P0
           where the user can restore them with their images,
           notes and tags.

  FR-112   The user shall be able to delete a page permanently  P0
           from Trash or empty Trash, after a confirmation that
           this cannot be undone.

  FR-166   On a fresh start the application shall open on the   P0
           diary book, at its last page. Until the user moves
           pages, that is the page with the most recent page
           date. On return from the background it shall stay on
           the page the user was reading. If app lock is
           enabled, the user unlocks first.
  -----------------------------------------------------------------------

### 7.3 Image and attachment management

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-020   The user shall be able to add images from camera,    P0
           system photo picker, file picker and the Android
           share action.

  FR-171   After adding a photo to a page, and later while       P0
           editing, the user shall be able to crop it or use
           the whole photo. Only the page's view is cropped;
           the original stays unchanged (FR-022). An AI
           assistant receives only the cropped part.

  FR-021   The application shall copy or retain an app-managed  P0
           original asset and record its metadata.

  FR-022   The original image shall never be overwritten by AI  P0
           processing, OCR, resizing or annotation.

  FR-023   The application may create regenerable thumbnails or P0
           temporary optimized copies for display and AI
           handoff.

  FR-024   The application shall display image previews and     P0
           attachment details.

  FR-025   The user shall be able to remove an attachment from  P0
           a page without unintentionally deleting a different
           page's shared reference.

  FR-026   The application shall handle unsupported, corrupt or P0
           excessively large files with a clear message. The
           limit is 50 MB per image.

  FR-120   When a page is created from a photo, the application P0
           shall suggest the photo's capture date as the page
           date. The user can change it. If the photo has no
           date, today's date is used.

  FR-121   The application shall remove location and other      P0
           embedded metadata from the copy sent to an AI
           assistant. The original shall remain unchanged.
  -----------------------------------------------------------------------

### 7.4 Notes and AI-generated content

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-030   The user shall be able to add, edit and delete notes P0
           manually.

  FR-031   The application shall distinguish user-authored      P0
           notes from AI-generated or AI-assisted content.

  FR-032   AI-generated content shall not silently overwrite a  P0
           user-authored or user-edited note.

  FR-033   The user shall explicitly choose whether to save an  P0
           AI response as a diary note.

  FR-034   The user shall be able to edit an AI response after  P0
           saving it as a note.

  FR-035   The application shall retain the source image/page   P0
           reference for saved AI content.

  FR-036   The application shall allow the user to delete AI    P1
           interaction history and saved AI notes
           independently, subject to clear confirmation.
  -----------------------------------------------------------------------

### 7.5 AI assistant handoff and response capture

The target experience is to use the AI assistant/account already
available to the user on their device, not a पलNote-owned API key. This
capability must use official operating-system or provider-supported
integration mechanisms.

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-040   The user shall be able to select an image and enter  P0
           a custom question or instruction.

  FR-041   The application shall offer common prompt templates, P1
           such as describe image, explain screenshot, extract
           visible text, summarize, identify visible
           dates/names and translate visible text.

  FR-042   The application shall present the selected image and P0
           prompt to a compatible external AI assistant using
           an officially supported handoff mechanism.

  FR-043   Before sharing, the application shall state exactly  P0
           which image and prompt will leave the device, name
           the receiving assistant where it is known, explain
           that processing follows that provider's terms, and
           ask for permission.

  FR-044   The user shall be able to cancel before external     P0
           handoff.

  FR-045   If the assistant supports a documented               P1
           return/deep-link/share contract, the application
           shall accept returned text or supported structured
           output.

  FR-046   The application shall provide a manual capture       P0
           workflow, so the user can paste an AI response into
           the page it belongs to.

  FR-047   The application shall not claim that it can read     P0
           another AI app's private conversation, account
           session or subscription entitlement.

  FR-048   The application shall preserve a captured question   P0
           and response with timestamp, source page and
           provider label where available.

  FR-049   The user shall be able to ask follow-up questions in P1
           the external assistant. In-app continuation shall
           only be offered where an official integration
           supports it.

  FR-050   The application shall distinguish captured AI output P0
           from verified facts and shall not present AI
           inferences as certain facts.

  FR-051   If no compatible assistant or supported handoff      P0
           exists, the application shall explain the limitation
           and allow the user to continue using manual notes.

  FR-130   The application shall accept text shared from other  P0
           apps and let the user attach it to an existing page
           or a new page, marked as AI-generated or as the
           user's own.

  FR-131   The application shall offer to copy the prompt       P0
           before handoff, because an assistant may receive the
           image without the prompt.

  FR-170   The application shall ask the AI assistant for an    P0
           answer of one or two short lines, at most 160
           characters. The user shall see this request before
           sending. If a longer answer comes back, the
           application shall let the user shorten it before
           saving, and shall never cut it without telling the
           user.
  -----------------------------------------------------------------------

### 7.6 Search and retrieval

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-060   The user shall be able to search page titles and     P0
           manually entered notes.

  FR-061   Search shall support filtering by date range, tag    P0
           and category.

  FR-062   The application shall index text recognised in       P1
           images (FR-137) for search.

  FR-063   The application shall search saved AI responses when P1
           the user enables or retains that content.

  FR-064   Search results shall navigate to the corresponding   P0
           diary page.

  FR-065   The application may add semantic or natural-language P2
           memory search as a later capability.

  FR-135   Search shall match complete Hindi words correctly.   P0
           For example, a search for दल shall not return दलील
           unless the user searches by prefix.

  FR-136   Search shall treat common Hindi spelling variants as P0
           equal, such as हिंदी and हिन्दी.

  FR-137   The application shall recognise Hindi and English    P1
           text in images on the device, without sending the
           image to a provider.
  -----------------------------------------------------------------------

### 7.7 Cloud backup, restore and synchronization

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-070   The user shall be able to connect and disconnect a   P0
           Google Drive account.

  FR-071   The application shall support further cloud storage  P1
           providers, such as OneDrive and Dropbox, through
           provider-specific adapters. One provider is active
           at a time.

  FR-072   The user shall be able to initiate a manual backup.  P0

  FR-073   The application shall support configurable automatic P1
           backup when a connected provider and platform permit
           it.

  FR-074   Backup shall include original images, attachments,   P0
           notes, accepted AI notes, page metadata, page
           ordering, tags, categories, the owner's details,
           preferences, Trash contents and retained AI
           conversation history.

  FR-075   Temporary processing files, thumbnails, caches,      P0
           search indexes and embeddings may be regenerated and
           need not be included in the canonical backup.

  FR-076   The application shall verify uploaded content using  P0
           file size and cryptographic hash where supported.

  FR-077   The user shall be able to restore data to a new      P0
           installation or Android device.

  FR-078   The application shall support synchronization        P1
           between the user's Android devices using the same
           authorized cloud backup location.

  FR-079   The application shall detect conflicting edits and   P1
           shall not silently discard a competing version.

  FR-080   Deletions shall be represented in synchronization    P1
           metadata so deleted items are not unintentionally
           restored from another device.

  FR-081   The user shall be able to see backup/sync status,    P0
           last successful run and actionable error
           information.

  FR-082   The application shall support retry after transient  P0
           network/provider failures.

  FR-083   The application shall not promise real-time          P0
           synchronization; synchronization timing depends on
           connectivity, platform background limits and
           provider APIs.

  FR-113   The user shall be able to export the whole diary,    P0
           including original images and the owner's details,
           to a single file at a location they choose, without
           a cloud account.

  FR-114   The user shall be able to import a पलNote export     P0
           file on the same or another Android device.

  FR-115   The application shall remind the user to back up     P0
           when changes have been unprotected for a set period.
           The default is 7 days, and the user can
           turn it off.

  FR-117   Before export, the application shall warn that the   P0
           export file is not encrypted and that anyone holding
           it can read it.

  FR-140   When restoring or importing into an app that already P0
           has pages, the application shall offer merge,
           replace or cancel, and shall state the effect of
           each.

  FR-141   The application shall refuse a backup made by a      P0
           newer, unsupported version, with a message asking
           the user to update.

  FR-142   The user shall be able to delete their पलNote cloud  P1
           backup from within the application, after
           confirmation.

  FR-143   The user shall be able to limit automatic backup to  P1
           Wi-Fi.
  -----------------------------------------------------------------------

### 7.8 Privacy and security controls

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-090   The user shall be able to enable or disable          P0
           biometric-first app lock. Disabling it requires
           authentication (FR-127).

  FR-091   The application shall use platform-native            P0
           authentication rather than collecting or storing
           biometric templates, PINs or patterns.

  FR-092   The application shall request permission only when a P0
           feature needs it.

  FR-093   The application shall disclose when images or notes  P0
           are sent to an external AI or cloud provider.

  FR-094   The user shall be able to disconnect a cloud         P1
           provider and revoke access through the provider's
           supported process.

  FR-095   The user shall be able to delete local diary data    P0
           and understand separately what may remain in cloud
           backups.

  FR-096   The application shall protect locally stored         P0
           sensitive data using platform-appropriate encryption
           and key management.

  FR-169   The owner's details shall be stored on the device,   P0
           included in backup and export, and removed when the
           user deletes all diary data. They shall never be
           sent to an AI assistant.

  FR-125   The user shall be able to choose when the app locks  P0
           after leaving it: immediately (default), after 1
           minute or after 5 minutes.

  FR-126   When app lock is enabled, the application shall hide P0
           diary content in the recent-apps view and on the
           locked screen. Only the closed cover with the
           owner's name may be shown.

  FR-127   The application shall require authentication before  P0
           app lock is disabled.

  FR-128   When content is shared into a locked app, existing   P0
           diary content shall stay hidden until the user
           unlocks.

  FR-165   The application shall provide a privacy policy in    P0
           English and Hindi, available in the app and on the
           store page. It shall name the owner's details that
           the app stores.
  -----------------------------------------------------------------------

### 7.9 Language and appearance

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-100   The interface shall be in English when the           P0
           application is first opened, whatever the device
           language.

  FR-101   The user shall be able to change the interface       P0
           language to Hindi, and back to English, on the first
           page after the cover and from Settings at any time. The
           change shall apply without reinstalling or losing
           unsaved work.

  FR-102   All screens, messages, notifications and date names  P0
           shall be available in both languages. A Hindi screen
           shall not show untranslated English text, except
           product and provider names.

  FR-103   Changing the interface language shall not translate  P0
           or change the user's own titles, notes or tags.
           Users can write in Hindi, English or both in either
           interface language.

  FR-104   The application shall open in light mode by default, P0
           whatever the device setting.

  FR-105   The user shall be able to switch between light mode  P0
           and dark mode from Settings. The choice shall be
           remembered.

  FR-106   Dark mode shall cover every screen and keep text     P0
           readable. It shall not change the colours of the
           user's photos.

  FR-107   The interface shall follow the device text size      P1
           setting without cutting off text in either language.
  -----------------------------------------------------------------------

### 7.10 Rediscovery and everyday use

These features give the user reasons to return to the diary after the
first release.

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-116   The user shall be able to see how much storage the   P1
           diary uses and clear regenerable files.

  FR-150   The application shall show "On this day" memories:   P1
           pages from the same date in earlier years.

  FR-151   The user shall be able to set a daily writing        P1
           reminder and choose its time. It is off by default.

  FR-152   The user shall be able to mark pages as favourites   P1
           and view them together.

  FR-153   The application shall provide a calendar view that   P1
           marks the days with pages.

  FR-154   The user shall be able to group pages into separate  P1
           books, such as Travel or Family.

  FR-155   The user shall be able to import many photos at once P1
           and create pages in date order, with at most 2
           images on each page.

  FR-156   The user shall be able to export a page or book as a P1
           PDF, with correct Hindi text.

  FR-157   The user shall be able to add voice notes to a page. P2

  FR-158   The user shall be able to add a location to a page.  P2

  FR-159   The user shall be able to record a mood on a page.   P2

  FR-160   The application shall offer a home screen widget for P2
           memories and quick entry.
  -----------------------------------------------------------------------

## 8. Key user journeys

### 8.1 Create a memory page

1.  User opens पलNote.
2.  User selects Write (Add Memory).
3.  User chooses an image or creates a text-only page.
4.  Application stores the original image in app-managed storage.
5.  Application creates a diary page and stores metadata in the local
    database.
6.  Application suggests the photo's capture date as the page date.
7.  User adds a title, notes, tags or category, and changes the date if
    needed. The draft is saved automatically.
8.  The page is available offline.

### 8.2 Ask an AI assistant about an image

1.  User opens a diary page or selects an image.
2.  User enters a question or chooses a prompt template.
3.  Application explains the external data-sharing action.
4.  User confirms.
5.  पलNote creates a copy of the image without location data and offers to
    copy the prompt.
6.  पलNote invokes an officially supported assistant handoff with the
    image and prompt, if available.
7.  User interacts with the assistant.
8.  User shares the response text back to पलNote, or copies and pastes it.
9.  User reviews and chooses whether to save it as a note.
10. पलNote stores the accepted content and its provenance.

### 8.3 Backup and restore

1.  User connects Google Drive.
2.  User chooses Backup.
3.  पलNote creates or updates a versioned manifest and uploads required
    files.
4.  Application verifies uploaded data where supported.
5.  On a new Android device, user installs पलNote and authorizes the same
    Google account.
6.  User chooses Restore.
7.  If the app already has pages, the user chooses merge, replace or
    cancel.
8.  पलNote validates the manifest and files, restores the local database
    and media, and rebuilds regenerable indexes.

### 8.4 Change language or appearance

1.  User opens Settings.
2.  User selects Hindi or English, or light or dark mode.
3.  The interface changes at once. Diary content stays as written.

### 8.5 Recover a deleted page

1.  User opens Torn-out pages (Trash) and sees deleted pages with
    the days remaining.
2.  User selects Restore.
3.  The page returns to its original date with its images, notes and
    tags.

## 9. Acceptance criteria for the first release

-   A user can create, view, edit and delete diary pages offline.
-   Original images remain unchanged after AI handoff and local
    processing.
-   A user can manually add and edit notes.
-   The app can invoke at least one supported external AI handoff path
    on Android, or clearly report that it is unavailable.
-   The app never claims automatic AI response capture unless it is
    implemented through a documented supported mechanism.
-   Biometric-first app lock uses native platform authentication.
-   A complete backup can be restored with page order and original media
    intact.
-   Failed uploads can be retried without creating duplicate logical
    pages or corrupting the backup.
-   The user can see the last successful backup and whether later
    changes are not yet backed up.
-   A fresh installation opens in English and light mode, on a device
    set to Hindi and dark mode.
-   After switching to Hindi, no P0 screen shows untranslated text, and
    existing diary content is unchanged.
-   A page accepts 2 images. Adding a third shows the limit and offers
    another page, and no selected image is lost without notice.
-   A page interrupted by closing the app can be continued from its
    draft.
-   A deleted page can be restored from Trash within 30 days.
-   A full export can be imported on another Android device with all
    pages and original images intact.
-   The image copy sent to an AI assistant contains no location data.
-   A search for हिंदी also finds हिन्दी, and a search for दल does not
    return दलील.
-   With app lock on, diary content is not visible in the recent-apps
    view.
-   The app opens on the diary book at the latest page, and pages turn
    like paper or slide where the device needs it.
-   A user can skip all four owner's details and still use the app.
-   With app lock on, the locked cover shows the owner's name and no
    other personal detail.

## 10. Architecture principles

1.  **No custom application backend:** No पलNote-hosted API, application
    server or central application database.
2.  **Local-first:** Each installation operates on its local data store
    and remains useful offline.
3.  **Original preservation:** Original images and attachments are
    immutable source assets.
4.  **Provider abstraction:** Cloud storage and AI handoff integrations
    are isolated behind interfaces.
5.  **Platform-native security:** Use native biometric/device
    authentication and platform secure storage.
6.  **Explicit external sharing:** No image or note is sent to an
    external AI provider without a user-initiated action and clear
    disclosure.
7.  **Recoverability:** Backup manifests, hashes, schema versions and
    restore validation are first-class design elements.
8.  **Eventual synchronization:** Cloud storage is a transport and
    backup medium, not a transactional shared database.
9.  **Native Android:** The application uses Kotlin with Jetpack Compose
    and Android platform services directly.
10. **Portable data:** Backup and export formats do not depend on
    Android, so another platform can be added later.

## 11. System context and logical architecture

``` text
+-------------------------------------------------------------+
|                    पलNote Android app                       |
| UI: diary, editor, search, settings (English/Hindi,         |
|     light/dark)                                             |
+-------------------------------------------------------------+
| Application core                                            |
| Diary | Notes | Media | Search | AI handoff | Backup | Sync |
+-------------------------------------------------------------+
| Local data services            Security services            |
| SQLite                         BiometricPrompt              |
| App-private media files        Android Keystore             |
| Settings                       OAuth token handling         |
+-------------------------------------------------------------+
                              |
             Direct client-to-provider connections
                              |
+-------------------------------------------------------------+
| External provider services                                  |
| Cloud storage: Google Drive (OneDrive, Dropbox later)       |
| AI assistant: installed, user-authorized assistant          |
+-------------------------------------------------------------+
```

**There is no application API or application server between the client
and these providers.** Provider APIs and services remain external
dependencies.

## 12. Android platform

### 12.1 Android platform services

-   Android system photo picker, camera, file access and share intents.
    Broad photo permission (READ_MEDIA_IMAGES) is not requested, because
    Google Play restricts it to apps that need it for their core
    function.
-   SQLite for structured local data.
-   App-private storage for original media and generated derivatives.
-   Android Keystore for encryption key protection.
-   BiometricPrompt with supported device-credential fallback policy.
-   WorkManager for deferrable backup/sync jobs, OCR and Trash cleanup.
-   Android intents/deep links/share contracts for AI assistant handoff
    where supported.
-   A share target that accepts images and plain text.
-   Android Auto Backup is limited to 25 MB per app and includes app
    files by default. Set explicit rules that exclude the database,
    media and keys, so it cannot restore a partial diary.

### 12.2 Versions

-   Target Android 16 (API level 36) or higher, which Google Play has
    required for new apps since 31 August 2026.
-   Minimum version: Android 8.0 (API level 26). Confirm after
    testing biometrics, photo picker and OCR on older devices.

### 12.3 Language

-   Keep every interface string in resource files, with English as the
    default resource and a complete Hindi resource.
-   Set the app language explicitly to English on first launch. Without
    this, a phone set to Hindi would open the app in Hindi.
-   Use Android per-app language support (AppCompat 1.6 or later, with
    stored locales for Android 12 and lower), and list both languages in
    the system app-language settings.
-   Preserve the open draft when the language changes, because Android
    recreates the screen.
-   Use locale-aware plurals and date names. Allow for longer Hindi text
    and taller Devanagari letters; do not fix text heights.
-   Fail the build when a Hindi string is missing.

### 12.4 Appearance

-   Follow the colours, shapes and fonts in the UI requirements. The web
    UI kit named there is a visual reference only; build the look in
    Jetpack Compose.
-   Define colours as named theme values with a light and a dark set; do
    not place fixed colours in screens.
-   Use light mode on first launch, whatever the device setting, and
    store the user's choice.
-   Apply the stored mode before the first screen is drawn, to avoid a
    flash of the wrong mode.
-   Meet a text contrast ratio of at least 4.5:1 in both modes.

## 13. Application modules

  -----------------------------------------------------------------------
  Module                     Responsibilities
  -------------------------- --------------------------------------------
  Presentation/UI            Diary book, page flip, timeline, calendar,
                             editor, search and settings

  Language and theme         String resources, language switch, light and
                             dark themes

  Diary service              Page lifecycle, drafts, Trash, ordering,
                             books, favourites, categories and tags

  Notes service              User notes and accepted AI notes

  Media service              Import, copy, preview, hash, capture date,
                             thumbnail and original preservation

  OCR service                On-device recognition of Hindi and English
                             text

  AI handoff adapter         Remove image metadata, build prompt/share
                             payload and invoke supported external
                             assistant

  AI response capture        Receive supported callback, shared text or
                             manual pasted content

  Search service             Hindi-aware normalization, full-text
                             indexing and query

  Local persistence          SQLite repositories and schema migrations

  Cloud provider adapters    OAuth, upload, download, list, metadata and
                             delete operations

  Backup service             Manifest generation, verification, restore,
                             file export and import

  Sync engine                Change tracking, revision comparison and
                             conflict resolution

  Reminder service           Backup reminder, daily writing reminder, On
                             this day

  Security service           Biometric gate, lock timing, key management
                             and secure token storage

  Diagnostics                Local logs, sync errors and user-visible
                             troubleshooting
  -----------------------------------------------------------------------

Keep UI, domain logic, persistence and provider-specific integration
boundaries separate. The application uses Kotlin with Jetpack
Compose.

## 14. AI assistant integration

### 14.1 Intended model

The user wants पलNote to use an AI assistant/account already available
on the user's mobile device. पलNote should not embed its own provider
API secret or require the user to paste an API key.

### 14.2 Supported integration patterns

The implementation may use only documented capabilities made available
by the operating system or AI provider, such as:

-   OS share sheet / Android share intents.
-   Provider-supported deep links or app links.
-   Official SDK or extension.
-   Documented callback, return URL or share extension.
-   User-initiated copy/paste or import of an AI response.

The exact mechanisms vary by provider and platform and must be validated
individually.

### 14.3 Unsupported assumptions

The architecture must not assume that पलNote can:

-   Read another app's private UI, database, messages or conversation
    history.
-   Reuse another app's authentication cookies, access tokens or private
    session.
-   Automatically access a consumer AI subscription's API quota.
-   Force a third-party AI assistant to return a structured answer to
    पलNote.
-   Keep a conversation embedded in पलNote without an official provider
    integration.

### 14.4 AI handoff interface

Proposed conceptual interface:

``` text
IAssistantHandoff
    GetCapabilities()
    BuildHandoffPayload(image, prompt, context)
    LaunchAssistant(payload)
    HandleSupportedReturn(result)
```

`GetCapabilities()` must report capabilities by provider, platform and
installed-app availability. `HandleSupportedReturn()` must be
implemented only for a documented return mechanism. A manual
import/paste workflow is the fallback.

-   Share a derived copy through a temporary read-only content link,
    never the original file.
-   Remove GPS and other embedded metadata from the copy, and apply
    image rotation before doing so.
-   Offer to copy the prompt to the clipboard. An assistant's share
    target may accept the image and ignore the text.
-   Record a pending AI question when handoff starts, so that text
    shared or pasted back can be matched to the right page.
-   The Android share sheet lets the user pick any app. Consent text
    must cover the case where the receiver is not known beforehand.

### 14.5 User experience states

-   Assistant available and image handoff supported.
-   Assistant available but image attachment unsupported.
-   Assistant available but custom prompt handoff unsupported.
-   Assistant opened but no response-return integration exists.
-   No compatible assistant detected.
-   User cancels handoff.
-   External provider fails or requires sign-in/subscription.

The application must communicate the actual state and must not display a
fabricated successful AI result.

## 15. Cloud storage

### 15.1 Provider abstraction

``` text
ICloudStorageProvider
    Authorize()
    GetAccountInfo()
    ListFiles()
    CreateFolder()
    UploadFile()
    DownloadFile()
    GetFileMetadata()
    DeleteFile()
    RevokeOrDisconnect()
```

Provider adapters:

``` text
ICloudStorageProvider
    +-- GoogleDriveProvider   (first release)
    +-- OneDriveProvider      (later)
    +-- DropboxProvider       (later)
```

The interface must account for provider-specific differences in
resumable upload, file identifiers, revision IDs, delta/change APIs,
permissions, throttling and token refresh.

### 15.2 Authorization

-   Use provider-approved OAuth flows and scopes.
-   Request the minimum scopes required.
-   Do not collect provider passwords.
-   Do not embed client secrets intended to remain confidential in a
    distributed application.
-   Store tokens only in platform-approved secure storage.
-   Support token expiry, refresh failure, reauthorization and
    disconnect.
-   Validate each provider's current policies for native public-client
    applications before implementation.
-   For Google Drive, request only the drive.file scope. It is
    non-sensitive and limited to files the app creates or the user opens
    with it.
-   Do not use the hidden Drive app-data folder for backup. Google
    deletes it when the user removes the app from Drive, and the user
    cannot see it.
-   On Android, request a Google access token through
    AuthorizationClient whenever one is needed. Without a backend there
    is no refresh token, so automatic backup must handle the case where
    the user has to approve again.
-   Confirm in the proof of concept that a reinstalled app and a second
    device can find the existing backup with the drive.file scope.

### 15.3 Cloud folder layout

A provider-neutral logical layout is recommended:

``` text
/PalNote/
    format.json
    /media/
        <sha256>                 original files, stored once
    /snapshots/
        <snapshot-id>/
            manifest.json        refers to media by hash
            data.db              consistent database copy
    /sync/                       added with synchronization
        devices/
        changes/
        tombstones/
```

Each original is uploaded once and named by its hash. Snapshots refer to
it, so a new backup uploads only new images. A media file is deleted
only when no retained snapshot refers to it. Keep the last five
snapshots.

The actual provider folder and file identifiers must be stored in local
provider metadata. The folder structure may need adaptation to each
provider's API and app-folder capabilities.

### 15.4 Backup scope

Include:

-   Original images and attachments.
-   Diary pages and page ordering.
-   User-authored notes.
-   Accepted AI-generated/AI-assisted notes.
-   Tags, categories and dates.
-   Saved AI questions and captured responses, if retained by the user.
-   User preferences and backup metadata.
-   Trash contents, with their deletion dates.
-   The owner's name, date of birth, gender and profile photo.

Exclude from canonical backup unless later required:

-   Temporary AI upload copies.
-   Thumbnails and caches.
-   Search indexes.
-   Embeddings and other regenerable derived data.
-   Temporary processing artifacts.

## 16. Backup and synchronization

### 16.1 Local-first operation

Each device maintains its own local working database. Local writes
should complete without waiting for cloud connectivity. Changes are
recorded for later synchronization.

### 16.2 Change tracking

Each logical record should have:

-   Stable globally unique ID (UUID).
-   Created and updated timestamps in UTC.
-   Revision/version number.
-   Last-modified device ID.
-   Deletion state/tombstone.
-   Schema version where applicable.

Use a durable local change/outbox table to record changes awaiting
upload.

### 16.3 Manifest

A versioned manifest should record:

-   Backup format version.
-   Application data schema version.
-   Snapshot or sync generation ID.
-   Device ID and creation time.
-   File logical IDs and provider object identifiers where needed.
-   Relative logical paths.
-   File sizes and SHA-256 hashes.
-   Record revisions and deletion markers.
-   Completion state.

Do not treat a partially uploaded manifest as a completed backup. Upload
data first, verify it, then publish/commit the completed manifest using
the provider's supported atomicity/revision mechanism.

### 16.4 Restore, export and import

-   Export produces one archive containing the manifest, database copy
    and original media, in the same format as a cloud snapshot.
-   Write the archive as a stream, so a large diary does not exhaust
    memory.
-   Treat an imported archive as untrusted: check hashes, sizes and
    paths, and reject any entry that points outside the target folder.
-   Restore into a temporary location, validate everything, then switch
    over in one step. A failed restore leaves the current diary
    unchanged.
-   Merge matches records by UUID. If both sides changed, keep both
    versions. Replace first saves a local safety copy where space
    permits.
-   Refuse a backup whose format version is newer than the app supports.
    Migrate older versions during restore.

### 16.5 Conflict handling

This applies from the release that introduces synchronization. The
required record fields exist from the first release. Initial conflict
policy:

  -----------------------------------------------------------------------
  Conflict                            Proposed handling
  ----------------------------------- -----------------------------------
  Same record changed on one device   Apply the newer valid revision
  only                                

  Different fields changed            Merge only if field-level merge is
  independently                       demonstrably safe

  Same note edited on two devices     Preserve both versions and request
                                      user resolution

  Page deleted on one device while    Preserve conflict information; do
  edited elsewhere                    not silently resurrect or destroy

  Same media object uploaded twice    Deduplicate by stable logical ID
                                      and hash where safe

  Provider upload interrupted         Resume or retry idempotently
  -----------------------------------------------------------------------

Timestamps alone are insufficient for reliable conflict resolution. Use
revisions/change records and preserve concurrent versions.

### 16.6 Synchronization limitations

-   Cloud drive APIs are not transactional databases.
-   Provider change notifications may be delayed or unavailable.
-   Mobile operating systems may defer background jobs.
-   Sync is therefore eventual, not guaranteed real-time.
-   The UI must expose pending, in-progress, successful and failed
    states.

## 17. Data model

The following is a logical model, not a finalized physical SQLite
schema.

### 17.1 Core entities

"Sync fields" means CreatedAt, UpdatedAt, Revision, LastModifiedDeviceId
and DeletedAt. Every entity marked with them can be synchronized safely
later.

  -----------------------------------------------------------------------
  Entity             Important fields
  ------------------ ----------------------------------------------------
  DiaryPage          PageId, BookId, Title, PageDate, OrderKey,
                     CategoryId, CoverPageAssetId, IsFavourite, IsDraft,
                     TrashedAt, sync fields

  MediaAsset         AssetId, OriginalPath, MimeType, SizeBytes, Sha256,
                     Width, Height, CapturedAt, sync fields

  PageAsset          PageAssetId, PageId, AssetId, OrderKey, sync fields

  DerivedAsset       DerivedId, AssetId, Kind, Path, CreatedAt (local
                     only)

  Note               NoteId, PageId, Content, SourceType,
                     SourceInteractionId, SourceAssetId, sync fields

  OwnerProfile       ProfileId, DisplayName, DateOfBirth, Gender,
                     PhotoAssetId, sync fields. One active record per
                     diary

  Tag                TagId, Name, sync fields

  PageTag            PageId, TagId, sync fields

  Category           CategoryId, Name, sync fields

  Book               BookId, Name, CoverAssetId, OrderKey, sync fields

  AIInteraction      InteractionId, PageId, AssetId, ProviderLabel,
                     Question, CapturedResponse, CaptureMethod, State,
                     sync fields

  OcrText            AssetId, Text, Language, EngineVersion, CreatedAt
                     (regenerable)

  CloudAccount       AccountId, Provider, AccountLabel,
                     AuthorizationState, CreatedAt (local only)

  CloudObject        ObjectId, AccountId, LogicalAssetId, ProviderFileId,
                     ProviderRevision, Hash, SizeBytes (local only)

  BackupRun          RunId, SnapshotId, StartedAt, FinishedAt, State,
                     ErrorCode (local only)

  Device             DeviceId, DeviceLabel, LastSeenAt, AppVersion

  ChangeLog          ChangeId, EntityType, EntityId, Operation, Revision,
                     DeviceId, CreatedAt, SyncState

  Tombstone          EntityType, EntityId, DeletedAt, Revision, DeviceId

  AppSetting         SettingKey, SettingValue, UpdatedAt
  -----------------------------------------------------------------------

### 17.2 Data rules

-   Use UUIDs for cross-device logical identifiers.
-   Store timestamps in UTC; render in the user's locale/time zone.
-   Store PageDate as a calendar date without a time zone, so an entry
    never moves to another day.
-   OrderKey is a sortable text key that allows inserting between two
    pages without renumbering the others.
-   DateOfBirth is a calendar date without a time zone and cannot be in
    the future. DisplayName is stored exactly as typed.
-   The profile photo does not count towards the limit of 2 images on a
    page.
-   The locked cover needs the owner's name before unlock. Make only the
    name available then, without opening diary data.
-   TrashedAt marks a page in Trash, which the user can restore.
    DeletedAt marks permanent deletion. DeletedAt on the record is the
    authority; a Tombstone is written from it when the record is purged.
-   A page has at most 2 active PageAsset records. Enforce this in the
    diary service for every route: editor, share, bulk import, restore
    and merge. If a merge would exceed 2, keep the extra image on an
    additional page.
-   A media file is removed only when no page, including pages in Trash
    and drafts, and no owner profile refers to it.
-   Interface language and appearance are stored as settings. Never
    store translated interface text in user records.
-   Store original media as files, not large database blobs, unless a
    platform-specific reason justifies otherwise.
-   Store paths/identifiers as references in SQLite.
-   Keep AI response provenance and capture method.
-   Distinguish user-authored, AI-generated and imported content.
-   Use soft deletion until deletion has propagated safely to configured
    backup/sync locations.
-   Never store biometric templates or device PIN/pattern values.

## 18. Local database and media storage

### 18.1 Database

-   SQLite is the confirmed database.
-   Use parameterized database operations.
-   Define explicit schema migrations and rollback/recovery strategy.
-   Enable transactions for related local record changes.
-   Use FTS5 for full-text search. Ship a bundled SQLite build, so that
    all devices have the same version and search behaviour.
-   Store media in app-private directories.
-   Use a safe file-write sequence: write temporary file, verify, then
    move/rename to final managed location.

### 18.2 Original asset integrity

-   Never edit the original file in place.
-   Generate thumbnails and AI-optimized copies as separate derived
    assets.
-   Calculate a hash when importing and verify it after backup/restore.
-   Track the relationship between original and derived assets.
-   Remove temporary files after processing according to retention
    rules.

## 19. Security

### 19.1 Application unlock

-   Use native BiometricPrompt with supported device-credential
    fallback.
-   Lock after the chosen delay (immediately, 1 minute or 5 minutes) and
    always after the app process restarts.
-   Require authentication before the lock is disabled.
-   Hide content in the recent-apps view when the lock is enabled.
-   Show only the capture screen when content is shared into a locked
    app.
-   Do not show note text or images in notifications when the lock is
    enabled.
-   Do not store biometric, PIN, pattern or password secrets in SQLite.

### 19.2 Key management and encryption

-   Encrypt the local database and original media at rest, as FR-096
    requires. Use random data keys protected by Android Keystore.
-   Keystore keys do not leave the device. A cloud backup or export must
    therefore never depend on them.
-   Client-side encryption of cloud backup is an optional setting, with
    a recovery key shown at setup.
-   Reserve encryption fields in the manifest from the first version, so
    encryption can be added without changing the backup format.
-   Define key recovery, device migration and lost-key consequences
    before implementing backup encryption.
-   Do not invent a recovery mechanism that silently makes user data
    unrecoverable.

### 19.3 External data sharing

-   AI handoff must be user initiated.
-   Display a disclosure before first external image/content transfer.
-   Send only the selected image and necessary prompt/context.
-   Do not send the entire diary by default.
-   Do not claim provider-side deletion unless the provider exposes and
    confirms such capability.
-   Explain that provider retention and training practices are governed
    by the provider's account/product terms.

### 19.4 Logging

-   Do not log image contents, note bodies, prompts, AI responses,
    access tokens or secrets.
-   Use local diagnostic logs with redaction and bounded retention.
-   Provide actionable error codes without exposing sensitive provider
    responses.

## 20. Search design

Initial search is local and covers:

1.  Page title and note content.
2.  Tags and categories.
3.  OCR text, once on-device OCR is available.
4.  Captured AI responses where retained.

### 20.1 Hindi search

The default FTS5 tokenizer splits Hindi words at vowel signs, so a
search for दल also returns दलील. Configure the tokenizer to keep
combining marks inside words:

``` text
tokenize = "unicode61 remove_diacritics 0
            categories 'L* N* Co Mn Mc'"
```

Apply the same normalization to indexed text and to the search query.
Never change the stored note.

-   Fold nasal consonant plus halant before another consonant to
    anusvara, so हिन्दी matches हिंदी.
-   Fold chandrabindu to anusvara, so माँ matches मां.
-   Remove nukta, so ज़िंदगी matches जिंदगी.
-   Fold accents on Latin letters in the same step, because the
    tokenizer setting above keeps them.

This setting and the three Hindi rules were checked on SQLite 3.55 with
a small word sample. Repeat the test with real diary text on the bundled
Android build. Folding can join a few unrelated words, which is
acceptable for search.

### 20.2 OCR

Google ML Kit lists Hindi as a supported language and is the first
candidate. Validate accuracy on screenshots and photos, and the effect
on app size.

### 20.3 Semantic search

Semantic search is a later phase. Embeddings should be treated as
regenerable derivatives. If generated by a cloud AI provider, disclose
the data transfer and do not assume local-only processing.

## 21. Reliability and error handling

The application shall handle:

-   No network connectivity.
-   Cloud provider unavailable or rate limited.
-   OAuth token expired or revoked.
-   Storage quota exceeded.
-   Partial upload/download.
-   Corrupt manifest or missing media.
-   Hash mismatch.
-   Database migration failure.
-   Insufficient device storage.
-   Unsupported assistant or missing AI handoff capability.
-   User cancellation during import, backup or restore.
-   App closure or phone restart during import, backup, restore or
    writing.
-   Backup or export file from a newer app version.
-   Damaged or altered export file.

Operations should be idempotent where possible. A retry must not create
duplicate pages, notes or cloud objects.

## 22. Non-functional requirements

  -----------------------------------------------------------------------
  ID       Quality attribute  Requirement
  -------- ------------------ -------------------------------------------
  NFR-001  Offline            Core diary create/view/edit/search
                              functions should work without internet
                              after initial installation.

  NFR-002  Integrity          Original assets must be preserved and
                              hash-verified during backup/restore where
                              feasible.

  NFR-003  Security           Secrets must not be embedded in distributed
                              clients or written to logs.

  NFR-004  Privacy            External AI sharing must be explicit and
                              user initiated.

  NFR-005  Portability        Logical data and backup format must not
                              depend on one cloud provider.

  NFR-006  Recoverability     Restore must validate manifest, schema and
                              asset integrity before declaring success.

  NFR-007  Maintainability    Provider adapters must be isolated from
                              diary business logic.

  NFR-008  Compatibility      The minimum Android version must be decided
                              and tested before release.

  NFR-009  Performance        On a mid-range phone with 10,000 pages, the
                              Diary and Contents should each open within
                              2 seconds and search should respond within
                              500 ms. Browsing uses thumbnails and
                              pagination/virtualization. Shadows must not
                              slow page turning or scrolling.

  NFR-010  Accessibility      The UI should support TalkBack in both
                              languages, scalable text and WCAG 2.2 level
                              AA contrast.

  NFR-011  Observability      Users should see backup/sync status and
                              actionable failures without exposing
                              sensitive data.

  NFR-012  Consistency        Cross-device changes must be versioned and
                              conflicts must not be silently discarded.

  NFR-013  Localization       Every interface string must exist in
                              English and Hindi. Changing language must
                              not alter user data.

  NFR-014  Appearance         Every screen must be usable in light and
                              dark mode.

  NFR-015  Durability         At most 5 seconds of typing may be lost if
                              the app closes unexpectedly.

  NFR-016  Storage            Imports, backup and export must check free
                              space first and must stream large files.

  NFR-017  Ease of use        The app must be super easy to use. Every
                              screen must meet the tap limits and pass
                              the six questions in section 3 of the
                              implementation plan.
  -----------------------------------------------------------------------

## 23. Technology selection

The selected stack is Kotlin with Jetpack Compose. The table records the
alternatives considered.

  -----------------------------------------------------------------------
  Candidate           Strengths to evaluate     Risks/validation points
  ------------------- ------------------------- -------------------------
  Kotlin with Jetpack Direct access to share    A later iOS app would
  Compose             intents, photo picker,    need its own interface;
  (selected)          biometrics, Keystore,     page-flip animation needs
                      WorkManager and per-app   custom work
                      language

  Kotlin              Shared domain/data logic  Extra structure without
  Multiplatform       if iOS is added later     benefit while only
                                                Android ships

  Flutter             Shared UI if iOS is added Plugin quality for AI
                      later; good animation     handoff, biometrics,
                      control                   encryption and background
                                                work

  .NET MAUI           C#/.NET ecosystem and     UI fidelity, plugin
                      native platform access    maturity

  React Native        Reuse of React skills     Native integration,
                                                encrypted storage and
                                                background work
  -----------------------------------------------------------------------

### Required proof-of-concept tests

1.  Invoke an installed AI assistant with an image and custom prompt
    using a documented mechanism.
2.  Determine whether the prompt arrives, and whether a response can be
    shared back to the app.
3.  Connect Google Drive, then upload, verify and restore a sample diary
    after reinstalling and on a second phone.
4.  Search Hindi, English and mixed text with the configured tokenizer
    on a real device.
5.  Recognise Hindi and English text in screenshots and photos on the
    device.
6.  Encrypt the local database and media, and measure the effect on
    browsing speed.
7.  Authenticate with biometrics and secure a local key.
8.  Import a large image and preserve its original hash.
9.  Switch language and appearance while a draft is open, without losing
    text.
10. Export and import a diary of at least 2 GB.
11. Turn paper-like pages with soft shadows, two large images and a long
    note, on an older phone.

## 24. Deployment and release

-   Distribute the Android application through Google Play.
-   No पलNote application server deployment is required.
-   Complete the Google Play data safety form and publish the privacy
    policy before release.
-   Configure the Google Cloud project, consent screen and app signing
    details needed for Google Drive access.
-   Cloud provider APIs and AI assistant services are external
    dependencies.
-   Version the local database schema and backup format independently
    from the application version.
-   Test restore compatibility across at least the current and previous
    supported data schema versions.
-   Use the approved logo files in `Source/Images/Final Logo/` for the adaptive
    app icon: separate foreground and background layers, and a
    single-colour version.

## 25. Risks and mitigations

  -----------------------------------------------------------------------
  Risk                    Impact                  Mitigation
  ----------------------- ----------------------- -----------------------
  AI assistant does not   In-app AI workflow may  Validate providers
  expose a supported      be limited              early; support external
  handoff/return contract                         handoff and manual
                                                  response import

  Consumer AI account     User may need to        Do not assume
  cannot be used by       interact outside पलNote subscription/API
  third-party app                                 equivalence; document
                                                  provider-specific
                                                  support

  No backend for sync     Conflict and recovery   Versioned manifests,
  coordination            complexity              change logs, tombstones
                                                  and conflict UI

  Cloud provider API      Backup/sync failures    Provider adapters,
  changes or quotas                               retries, clear status
                                                  and export fallback

  Loss of client-side     Backup may be           Design and test
  encryption key          unrecoverable           recovery-key workflow
                                                  before enabling
                                                  encryption

  Platform background     Delayed backup or sync  Foreground backup plus
  limits                                          best-effort scheduled
                                                  background work

  Phone lost before any   Permanent loss of the   Backup reminder,
  backup                  diary                   visible backup status
                                                  and file export

  Google permission       Automatic backup stops  Detect it, notify the
  expires or is withdrawn                         user and offer to
                                                  reconnect

  Hindi translation falls Mixed-language screens  Build check for missing
  behind                                          strings and review by a
                                                  Hindi reader
  -----------------------------------------------------------------------

## 26. Constraints and dependencies

-   AI handoff and response return depend on official provider and
    Android capabilities.
-   Consumer AI subscriptions do not automatically confer third-party
    API access.
-   Cloud backup and synchronization depend on provider API
    availability, quotas, OAuth policies and user authorization.
-   Background backup is constrained by Android scheduling and battery
    policies.
-   Google Play policies govern photo permissions, privacy disclosures
    and the target Android version.

## 27. Open decisions

All other recommendations were approved on 27 December 2026 and moved to
the confirmed decisions. These items remain open because they depend on
test results or later work.

  -----------------------------------------------------------------------
  No.  Decision                           When it is decided
  ---- ---------------------------------- -------------------------------
  1    Which AI assistants are supported  After testing ChatGPT and
       first?                             Gemini on real devices

  2    Is Android 8.0 confirmed as the    After device testing
       oldest version?

  3    How are conflicts shown, and how   Before synchronization is built
       long are older note versions kept?

  4    Should a "follow device" option be Later, if users ask for it
       added for dark mode?

  5    When a restore is merged and the   Before restore is built.
       owner's details differ, which are  Recommendation: ask the user,
       kept?                              with the details on the phone
                                          preselected
  -----------------------------------------------------------------------

## 28. References

-   [Android per-app
    language](https://developer.android.com/guide/topics/resources/app-languages)
-   [Google Play target API
    level](https://developer.android.com/google/play/requirements/target-sdk)
-   [Google Play photo permission
    policy](https://support.google.com/googleplay/android-developer/answer/14115180)
-   [Android Auto
    Backup](https://developer.android.com/identity/data/autobackup)
-   [Google Drive
    scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth)
-   [Google Drive app-data
    folder](https://developers.google.com/drive/appdata)
-   [Google authorization on
    Android](https://developer.android.com/identity/authorization)
-   [Bundled SQLite
    driver](https://developer.android.com/kotlin/multiplatform/sqlite?authuser=2)
-   [ML Kit text recognition
    languages](https://developers.google.com/ml-kit/vision/text-recognition/languages)

## 29. Change history

  -----------------------------------------------------------------------
  Version  Date               Changes
  -------- ------------------ -------------------------------------------
  1.0      26 December 2026   Functional and technical baseline drafts

  1.1      26 December 2026   Android only; English and Hindi; light and
                              dark modes; left-out features added;
                              maximum 2 images per page

  1.2      27 December 2026   Both documents combined into this one.
                              Release plan added. No requirement changed

  1.3      27 December 2026   Approved. Recommended answers moved to
                              confirmed decisions, including Kotlin with
                              Jetpack Compose and Google Drive first. No
                              requirement added or removed

  1.4      27 December 2026   FR-012 moved from P1 to P0. FR-166 added:
                              the app opens on the diary book at the
                              latest page

  1.5      27 December 2026   Aligned with the approved UI requirements
                              1.0. Added FR-167 to FR-169 for the owner's
                              details. Changed FR-012, FR-074, FR-101,
                              FR-113, FR-126, FR-165, FR-166 and NFR-009

  1.6      27 December 2026   Final logo approved. No requirement added or
                              removed

  1.7      27 December 2026   NFR-017 added: the app must be super easy to
                              use

  1.8      27 December 2026   FR-170 added: AI answers of one or two short
                              lines

  1.9      27 December 2026   The owner's first observations: FR-171
                              added (crop). Changed FR-002 (lock on from
                              the start), FR-012 (slider), FR-015 (tear out
                              and Undo) and FR-101 (language switch)

  1.10     27 December 2026   The owner's fourth observations: changed
                              FR-016 (pages can be moved) and FR-166 (the
                              app opens at the last page)

  1.11     27 December 2026   The owner's fifth observations: added
                              FR-172 (share a page) and FR-173 (developer
                              and feedback)
  -----------------------------------------------------------------------

------------------------------------------------------------------------

**End of Requirements Document**
