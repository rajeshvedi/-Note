# पलNote --- Technical Requirements Document (TRD)

**Product:** पलNote\
**Tagline:** Every Moment Has a Story.\
**Document type:** Technical Requirements Document\
**Version:** 1.1\
**Status:** Draft for product owner approval; technology selection
pending\
**Platform:** Android only\
**Date:** 26 December 2026

------------------------------------------------------------------------

## 1. Purpose

This document describes the proposed technical architecture, components,
data model, integration boundaries, security controls and operational
behaviour for पलNote.

The architecture is **Android only, local-first and backend-less**. It
does not include a custom application backend API or a centralized
पलNote database server. The Android application communicates directly with
supported cloud storage providers and, where officially possible,
external AI assistants.

## 2. Architecture principles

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
9.  **Technology neutrality:** Framework, programming language and UI
    stack remain undecided until a proof-of-concept evaluation.
10. **Portable data:** Backup and export formats do not depend on
    Android, so another platform can be added later.

## 3. Confirmed architecture decisions

  -----------------------------------------------------------------------
  Area                          Decision
  ----------------------------- -----------------------------------------
  Platform                      Android only

  Interface                     English default, Hindi selectable; light
                                mode default, dark mode selectable

  Application backend API       None

  Central application database  None

  Local database                SQLite

  Cloud storage                 Google Drive first (proposed); adapters
                                allow OneDrive and Dropbox later

  AI model processing           Cloud-based

  AI access intent              Use the user's existing mobile AI
                                assistant/account (Option B)

  AI integration                Official OS/provider handoff or
                                integration only

  App lock                      Biometric-first, native Android
                                authentication

  Local encryption keys         Android Keystore

  Backup scope                  Original user data, attachments,
                                metadata, accepted AI content and
                                retained AI conversation history

  Stack                         Not finalized
  -----------------------------------------------------------------------

## 4. System context and logical architecture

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

## 5. Platform architecture

### 5.1 Android platform services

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

### 5.2 Versions

-   Target Android 16 (API level 36) or higher, which Google Play has
    required for new apps since 31 August 2026.
-   Minimum version proposed: Android 8.0 (API level 26). Confirm after
    testing biometrics, photo picker and OCR on older devices.

### 5.3 Language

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

### 5.4 Appearance

-   Define colours as named theme values with a light and a dark set; do
    not place fixed colours in screens.
-   Use light mode on first launch, whatever the device setting, and
    store the user's choice.
-   Apply the stored mode before the first screen is drawn, to avoid a
    flash of the wrong mode.
-   Meet a text contrast ratio of at least 4.5:1 in both modes.

## 6. Application modules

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
boundaries separate. The final programming-language and framework
choices are pending.

## 7. AI assistant integration --- critical feasibility boundary

### 7.1 Intended model

The user wants पलNote to use an AI assistant/account already available
on the user's mobile device. पलNote should not embed its own provider
API secret or require the user to paste an API key.

### 7.2 Supported integration patterns

The implementation may use only documented capabilities made available
by the operating system or AI provider, such as:

-   OS share sheet / Android share intents.
-   Provider-supported deep links or app links.
-   Official SDK or extension.
-   Documented callback, return URL or share extension.
-   User-initiated copy/paste or import of an AI response.

The exact mechanisms vary by provider and platform and must be validated
individually.

### 7.3 Unsupported assumptions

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

### 7.4 AI handoff interface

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

### 7.5 User experience states

-   Assistant available and image handoff supported.
-   Assistant available but image attachment unsupported.
-   Assistant available but custom prompt handoff unsupported.
-   Assistant opened but no response-return integration exists.
-   No compatible assistant detected.
-   User cancels handoff.
-   External provider fails or requires sign-in/subscription.

The application must communicate the actual state and must not display a
fabricated successful AI result.

## 8. Cloud storage architecture

### 8.1 Provider abstraction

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
    +-- GoogleDriveProvider   (first release, proposed)
    +-- OneDriveProvider      (later)
    +-- DropboxProvider       (later)
```

The interface must account for provider-specific differences in
resumable upload, file identifiers, revision IDs, delta/change APIs,
permissions, throttling and token refresh.

### 8.2 Authorization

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

### 8.3 Cloud folder layout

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
snapshots (proposed).

The actual provider folder and file identifiers must be stored in local
provider metadata. The folder structure may need adaptation to each
provider's API and app-folder capabilities.

### 8.4 Backup scope

Include:

-   Original images and attachments.
-   Diary pages and page ordering.
-   User-authored notes.
-   Accepted AI-generated/AI-assisted notes.
-   Tags, categories and dates.
-   Saved AI questions and captured responses, if retained by the user.
-   User preferences and backup metadata.
-   Trash contents, with their deletion dates.

Exclude from canonical backup unless later required:

-   Temporary AI upload copies.
-   Thumbnails and caches.
-   Search indexes.
-   Embeddings and other regenerable derived data.
-   Temporary processing artifacts.

## 9. Backup and synchronization design

### 9.1 Local-first operation

Each device maintains its own local working database. Local writes
should complete without waiting for cloud connectivity. Changes are
recorded for later synchronization.

### 9.2 Change tracking

Each logical record should have:

-   Stable globally unique ID (UUID).
-   Created and updated timestamps in UTC.
-   Revision/version number.
-   Last-modified device ID.
-   Deletion state/tombstone.
-   Schema version where applicable.

Use a durable local change/outbox table to record changes awaiting
upload.

### 9.3 Manifest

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

### 9.4 Restore, export and import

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

### 9.5 Conflict handling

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

### 9.6 Synchronization limitations

-   Cloud drive APIs are not transactional databases.
-   Provider change notifications may be delayed or unavailable.
-   Mobile operating systems may defer background jobs.
-   Sync is therefore eventual, not guaranteed real-time.
-   The UI must expose pending, in-progress, successful and failed
    states.

## 10. Data model

The following is a logical model, not a finalized physical SQLite
schema.

### 10.1 Core entities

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

### 10.2 Data rules

-   Use UUIDs for cross-device logical identifiers.
-   Store timestamps in UTC; render in the user's locale/time zone.
-   Store PageDate as a calendar date without a time zone, so an entry
    never moves to another day.
-   OrderKey is a sortable text key that allows inserting between two
    pages without renumbering the others.
-   TrashedAt marks a page in Trash, which the user can restore.
    DeletedAt marks permanent deletion. DeletedAt on the record is the
    authority; a Tombstone is written from it when the record is purged.
-   A page has at most 2 active PageAsset records. Enforce this in the
    diary service for every route: editor, share, bulk import, restore
    and merge. If a merge would exceed 2, keep the extra image on an
    additional page.
-   A media file is removed only when no page, including pages in Trash
    and drafts, refers to it.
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

## 11. Local database and media storage

### 11.1 Database

-   SQLite is the confirmed database.
-   Use parameterized database operations.
-   Define explicit schema migrations and rollback/recovery strategy.
-   Enable transactions for related local record changes.
-   Use FTS5 for full-text search. Ship a bundled SQLite build, so that
    all devices have the same version and search behaviour.
-   Store media in app-private directories.
-   Use a safe file-write sequence: write temporary file, verify, then
    move/rename to final managed location.

### 11.2 Original asset integrity

-   Never edit the original file in place.
-   Generate thumbnails and AI-optimized copies as separate derived
    assets.
-   Calculate a hash when importing and verify it after backup/restore.
-   Track the relationship between original and derived assets.
-   Remove temporary files after processing according to retention
    rules.

## 12. Security requirements

### 12.1 Application unlock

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

### 12.2 Key management and encryption

-   Encrypt the local database and original media at rest, as FR-096
    requires. Use random data keys protected by Android Keystore.
-   Keystore keys do not leave the device. A cloud backup or export must
    therefore never depend on them.
-   Client-side encryption of cloud backup is an open decision. The
    recommendation is an optional setting with a recovery key shown at
    setup.
-   Reserve encryption fields in the manifest from the first version, so
    encryption can be added without changing the backup format.
-   If client-side backup encryption is selected, define key recovery,
    device migration and lost-key consequences before implementation.
-   Do not invent a recovery mechanism that silently makes user data
    unrecoverable.

### 12.3 External data sharing

-   AI handoff must be user initiated.
-   Display a disclosure before first external image/content transfer.
-   Send only the selected image and necessary prompt/context.
-   Do not send the entire diary by default.
-   Do not claim provider-side deletion unless the provider exposes and
    confirms such capability.
-   Explain that provider retention and training practices are governed
    by the provider's account/product terms.

### 12.4 Logging

-   Do not log image contents, note bodies, prompts, AI responses,
    access tokens or secrets.
-   Use local diagnostic logs with redaction and bounded retention.
-   Provide actionable error codes without exposing sensitive provider
    responses.

## 13. Search architecture

Initial search is local and covers:

1.  Page title and note content.
2.  Tags and categories.
3.  OCR text, once on-device OCR is available.
4.  Captured AI responses where retained.

### 13.1 Hindi search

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

### 13.2 OCR

Google ML Kit lists Hindi as a supported language and is the first
candidate. Validate accuracy on screenshots and photos, and the effect
on app size.

### 13.3 Semantic search

Semantic search is a later phase. Embeddings should be treated as
regenerable derivatives. If generated by a cloud AI provider, disclose
the data transfer and do not assume local-only processing.

## 14. Reliability and error handling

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

## 15. Non-functional requirements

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
                              timeline should open within 2 seconds and
                              search should respond within 500 ms
                              (proposed). Browsing uses thumbnails and
                              pagination/virtualization.

  NFR-010  Accessibility      The UI should support TalkBack in both
                              languages, scalable text and WCAG 2.2 level
                              AA contrast (proposed).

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
                              the app closes unexpectedly (proposed).

  NFR-016  Storage            Imports, backup and export must check free
                              space first and must stream large files.
  -----------------------------------------------------------------------

## 16. Technology selection --- not finalized

With Android as the only platform, native Kotlin with Jetpack Compose is
the recommended candidate. This is a recommendation for approval, not a
decision.

  -----------------------------------------------------------------------
  Candidate           Strengths to evaluate     Risks/validation points
  ------------------- ------------------------- -------------------------
  Kotlin with Jetpack Direct access to share    A later iOS app would
  Compose             intents, photo picker,    need its own interface;
  (recommended)       biometrics, Keystore,     page-flip animation needs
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

## 17. Deployment and release model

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
-   Prepare an adaptive app icon with separate foreground and background
    layers, and a single-colour version.

## 18. Technical risks and mitigations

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

## 19. Technical decisions still open

1.  Approval of Kotlin with Jetpack Compose.
2.  First AI assistant and the exact supported handoff mechanism, after
    device testing.
3.  Google Drive as the first cloud provider.
4.  Client-side encryption of cloud backup and the recovery-key
    experience.
5.  Minimum Android version.
6.  Number of backup snapshots to keep.
7.  Conflict-resolution experience and retention policy for older note
    versions, before synchronization is built.

## 20. References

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

## 21. Change history

  -----------------------------------------------------------------------
  Version  Date               Changes
  -------- ------------------ -------------------------------------------
  1.0      26 December 2026   Proposed architecture baseline

  1.1      26 December 2026   Android only; iOS and Web sections removed.
                              Maximum 2 images per page. Added language,
                              appearance, Hindi search, Trash, drafts,
                              export and import design. Revised the data
                              model, cloud layout and encryption rules
  -----------------------------------------------------------------------

------------------------------------------------------------------------

**End of Technical Requirements Document**
