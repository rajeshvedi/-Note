# पलNote --- Functional Requirements Document (FRD)

**Product:** पलNote\
**Tagline:** Every Moment Has a Story.\
**Document type:** Functional Requirements Document\
**Version:** 1.1\
**Status:** Draft for product owner approval\
**Platform:** Android only\
**Date:** 26 December 2026

------------------------------------------------------------------------

## 1. Purpose

This document defines the user-facing capabilities and functional
behaviour of पलNote, a personal visual memory diary. The application
turns photos, screenshots and personal notes into searchable diary
pages, with AI-assisted understanding and cloud backup.
This version covers the Android application only.

This is a requirements baseline, not a claim that every external AI
assistant exposes the integration capabilities पलNote needs. The
AI-assistant integration described in this document is subject to
platform and provider capability validation.

## 2. Product vision

पलNote is a private, personal diary in which every meaningful image or
screenshot can become a page in a digital memory book. Users can add
their own notes, ask an available AI assistant about an image, preserve
useful AI responses, and find memories later through search.

## 3. Confirmed product and architecture decisions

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

  Technology stack        Not yet selected

  Cloud storage           Google Drive first (proposed); OneDrive and
                          Dropbox later

  AI processing           Cloud-based, through the user's existing AI
                          assistant/account where officially supported

  AI access model         Option B: use an AI assistant/account already
                          available to the user; do not require a
                          पलNote-owned API key

  App unlock              Biometric-first, using native Android
                          authentication

  Backup                  Original user data and accepted AI content

  Multi-device            Backup and restore in the first release;
                          synchronization between Android devices later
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

## 6. Functional requirements

Priority definitions: **P0** = essential for a usable first release;
**P1** = important follow-on; **P2** = later enhancement. Requirements
numbered FR-100 and above are new in version 1.1.

### 6.1 First launch and setup

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-001   The application shall provide an introductory        P0
           onboarding explaining its diary, image, AI and
           backup capabilities.

  FR-002   The user shall be able to choose whether to enable   P0
           application lock.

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
  -----------------------------------------------------------------------

### 6.2 Diary and page management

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

  FR-012   The application shall support a book-like page       P1
           navigation experience, including page-flip animation
           where supported by the selected UI framework.

  FR-013   The user shall be able to create a text-only page.   P0

  FR-014   The user shall be able to edit a page title, date,   P0
           notes, tags and category.

  FR-015   The user shall be able to delete a page after        P0
           confirmation. A deleted page moves to Trash
           (FR-111).

  FR-016   Pages shall be ordered by date. The user shall be    P1
           able to change the order of pages within the same
           date.

  FR-017   The application shall support browsing pages by date P0
           and timeline.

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
  -----------------------------------------------------------------------

### 6.3 Image and attachment management

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-020   The user shall be able to add images from camera,    P0
           system photo picker, file picker and the Android
           share action.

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
           proposed limit is 50 MB per image.

  FR-120   When a page is created from a photo, the application P0
           shall suggest the photo's capture date as the page
           date. The user can change it. If the photo has no
           date, today's date is used.

  FR-121   The application shall remove location and other      P0
           embedded metadata from the copy sent to an AI
           assistant. The original shall remain unchanged.
  -----------------------------------------------------------------------

### 6.4 Notes and AI-generated content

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

### 6.5 AI assistant handoff and response capture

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
  -----------------------------------------------------------------------

### 6.6 Search and retrieval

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

### 6.7 Cloud backup, restore and synchronization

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
           ordering, tags, categories, preferences, Trash
           contents and retained AI conversation history.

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
           including original images, to a single file at a
           location they choose, without a cloud account.

  FR-114   The user shall be able to import a पलNote export     P0
           file on the same or another Android device.

  FR-115   The application shall remind the user to back up     P0
           when changes have been unprotected for a set period.
           The proposed default is 7 days, and the user can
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

### 6.8 Privacy and security controls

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

  FR-125   The user shall be able to choose when the app locks  P0
           after leaving it: immediately (default), after 1
           minute or after 5 minutes.

  FR-126   When app lock is enabled, the application shall hide P0
           diary content in the recent-apps view.

  FR-127   The application shall require authentication before  P0
           app lock is disabled.

  FR-128   When content is shared into a locked app, existing   P0
           diary content shall stay hidden until the user
           unlocks.

  FR-165   The application shall provide a privacy policy in    P0
           English and Hindi, available in the app and on the
           store page.
  -----------------------------------------------------------------------

### 6.9 Language and appearance

  -----------------------------------------------------------------------
  ID       Requirement                                          Priority
  -------- ---------------------------------------------------- ---------
  FR-100   The interface shall be in English when the           P0
           application is first opened, whatever the device
           language.

  FR-101   The user shall be able to change the interface       P0
           language to Hindi, and back to English, from
           Settings at any time. The change shall apply without
           reinstalling or losing unsaved work.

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

### 6.10 Rediscovery and everyday use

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

## 7. Key user journeys

### 7.1 Create a memory page

1.  User opens पलNote.
2.  User selects Add Memory.
3.  User chooses an image or creates a text-only page.
4.  Application stores the original image in app-managed storage.
5.  Application creates a diary page and stores metadata in the local
    database.
6.  Application suggests the photo's capture date as the page date.
7.  User adds a title, notes, tags or category, and changes the date if
    needed. The draft is saved automatically.
8.  The page is available offline.

### 7.2 Ask an AI assistant about an image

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

### 7.3 Backup and restore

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

### 7.4 Change language or appearance

1.  User opens Settings.
2.  User selects Hindi or English, or light or dark mode.
3.  The interface changes at once. Diary content stays as written.

### 7.5 Recover a deleted page

1.  User opens Trash and sees deleted pages with the days remaining.
2.  User selects Restore.
3.  The page returns to its original date with its images, notes and
    tags.

## 8. Acceptance criteria for the first usable release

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

## 9. Open product decisions

These items still need a decision from the product owner. The
recommendation is used in this draft where one is needed.

  -----------------------------------------------------------------------
  No.  Decision                           Recommendation
  ---- ---------------------------------- -------------------------------
  1    Which AI assistants are targeted   Test ChatGPT and Gemini on real
       first?                             devices, then confirm

  2    Is Google Drive the first cloud    Yes
       provider, with one provider active
       at a time?

  3    Should cloud backup be encrypted   Yes, as an option, with a
       by पलNote before upload?           recovery key shown at setup.
                                          Losing the key makes that
                                          backup unreadable

  4    Is a limit of 50 MB per image      Yes
       acceptable?

  5    What is the oldest supported       Android 8.0 (API level 26),
       Android version?                   subject to device testing

  6    Should originals always stay on    Yes in the first release
       the device?

  7    Should a "follow device" option be Later, if users ask for it
       added for dark mode?

  8    Is manual page ordering limited to Yes, so that manual order and
       pages of the same date?            timeline never disagree
  -----------------------------------------------------------------------

## 10. Constraints and dependencies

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

## 11. Change history

  -----------------------------------------------------------------------
  Version  Date               Changes
  -------- ------------------ -------------------------------------------
  1.0      26 December 2026   Baseline draft

  1.1      26 December 2026   Android only. English and Hindi interface,
                              light and dark modes. Maximum 2 images per
                              page. Added FR-100 to FR-165. Raised
                              FR-006, FR-046, FR-048, FR-061, FR-070 and
                              FR-081 to P0. Moved FR-079 and FR-080 to P1
                              with synchronization
  -----------------------------------------------------------------------

------------------------------------------------------------------------

**End of Functional Requirements Document**
