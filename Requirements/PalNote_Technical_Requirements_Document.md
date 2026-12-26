# पलNote --- Technical Requirements Document (TRD)

**Product:** पलNote\
**Tagline:** Every Moment Has a Story.\
**Document type:** Technical Requirements Document\
**Version:** 1.0\
**Status:** Proposed architecture baseline; technology selection
pending\
**Date:** 26 December 2026

------------------------------------------------------------------------

## 1. Purpose

This document describes the proposed technical architecture, components,
data model, integration boundaries, security controls and operational
behaviour for पलNote.

The architecture is **cross-platform, local-first and backend-less**. It
does not include a custom application backend API or a centralized
पलNote database server. Client applications communicate directly with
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

## 3. Confirmed architecture decisions

  -----------------------------------------------------------------------
  Area                                Decision
  ----------------------------------- -----------------------------------
  Platforms                           Android, iOS and Web

  Application backend API             None

  Central application database        None

  Mobile local database               SQLite

  Web local persistence               To be selected; IndexedDB is a
                                      candidate

  Cloud storage                       Multiple providers

  Initial provider candidates         Google Drive, Microsoft OneDrive,
                                      Dropbox

  AI model processing                 Cloud-based

  AI access intent                    Use the user's existing mobile AI
                                      assistant/account (Option B)

  AI integration                      Official OS/provider handoff or
                                      integration only

  App lock                            Biometric-first, native platform
                                      authentication

  Local encryption keys               Platform secure key storage

  Backup scope                        Original user data, attachments,
                                      metadata, accepted AI content and
                                      retained AI conversation history

  Stack                               Not finalized
  -----------------------------------------------------------------------

## 4. System context and logical architecture

``` text
+-------------------------------------------------------------+
|                       पलNote clients                        |
|              Android          iOS          Web              |
+-------------------------------+-----------------------------+
                                |
+-------------------------------v-----------------------------+
|                    Shared application core                  |
|                                                             |
| Diary | Notes | Media | Search | AI handoff | Backup | Sync |
+-------------------------------+-----------------------------+
                                |
              +-----------------+------------------+
              |                                    |
+-------------v----------------+       +-----------v----------+
|       Local data services     |       |    Security services |
|                              |       |                      |
| SQLite (mobile)              |       | Native biometrics    |
| Web local store (TBD)        |       | Secure key storage   |
| App-private media files      |       | OAuth token handling |
+-------------+----------------+       +----------------------+
              |
              | Direct client-to-provider connections
              |
+-------------v-----------------------------------------------+
|                    External provider services               |
|                                                             |
| Cloud storage: Drive | OneDrive | Dropbox                   |
| AI assistant: installed/available user-authorized assistant |
+-------------------------------------------------------------+
```

**There is no application API or application server between the client
and these providers.** Provider APIs and services remain external
dependencies.

## 5. Platform architecture

### 5.1 Android

-   Native platform APIs for camera, photo picker, file access, share
    intents and background work.
-   SQLite for structured local data.
-   App-private storage for original media and generated derivatives.
-   Android Keystore for encryption key protection.
-   BiometricPrompt with supported device-credential fallback policy.
-   WorkManager or an equivalent platform mechanism for deferrable
    backup/sync jobs.
-   Android intents/deep links/share contracts for AI assistant handoff
    where supported.

### 5.2 iOS

-   Native photo picker, document picker and share sheet.
-   SQLite or a selected cross-platform persistence abstraction.
-   App sandbox for media.
-   Keychain/Secure Enclave-backed key protection as appropriate.
-   LocalAuthentication for Face ID/Touch ID and supported device
    passcode fallback.
-   Background task APIs for best-effort synchronization.
-   Universal Links, URL schemes or share extensions only where
    officially supported by the target assistant.

### 5.3 Web

-   IndexedDB is the leading candidate for structured offline
    persistence.
-   Browser-managed file/blob storage for media, subject to quota and
    eviction behaviour.
-   WebAuthn/platform authenticator may be used for authentication or
    re-authentication, but it is not equivalent to a universal native
    app-lock mechanism.
-   Browser background execution is restricted; synchronization should
    run while the application is active or through supported browser
    facilities.
-   OAuth redirect flows must follow provider requirements and use
    secure browser storage patterns.

A Web client cannot assume it can access the mobile device's installed
AI assistant. Web AI handoff requires browser-supported share/open
mechanisms or a separately supported integration.

## 6. Application modules

  -----------------------------------------------------------------------
  Module                              Responsibilities
  ----------------------------------- -----------------------------------
  Presentation/UI                     Diary book, page flip, timeline,
                                      editor, search and settings

  Diary service                       Page lifecycle, ordering,
                                      categories and tags

  Notes service                       User notes and accepted AI notes

  Media service                       Import, copy, preview, hash,
                                      thumbnail and original preservation

  AI handoff adapter                  Build prompt/share payload and
                                      invoke supported external assistant

  AI response capture                 Receive supported
                                      callback/share/import or manual
                                      pasted content

  Search service                      Full-text indexing and query

  Local persistence                   SQLite repositories and schema
                                      migrations

  Cloud provider adapters             OAuth, upload, download, list,
                                      metadata and delete operations

  Backup service                      Snapshot/manifest generation,
                                      verification and restore

  Sync engine                         Change tracking, revision
                                      comparison and conflict resolution

  Security service                    Biometric gate, key management and
                                      secure token storage

  Diagnostics                         Local logs, sync errors and
                                      user-visible troubleshooting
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
    +-- GoogleDriveProvider
    +-- OneDriveProvider
    +-- DropboxProvider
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
-   Validate each provider's current policies for native, web and
    public-client applications before implementation.

### 8.3 Cloud folder layout

A provider-neutral logical layout is recommended:

``` text
/PalNote/
    /Backup/
        manifest.json
        /Snapshots/
            /<snapshot-id>/
                manifest.json
                database/
                media/
                attachments/
    /Sync/
        device-registry/
        change-logs/
        tombstones/
```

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

### 9.4 Conflict handling

Initial conflict policy:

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

### 9.5 Synchronization limitations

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

  -----------------------------------------------------------------------
  Entity                              Important fields
  ----------------------------------- -----------------------------------
  DiaryPage                           PageId, Title, PageDate, SortOrder,
                                      CategoryId, CreatedAt, UpdatedAt,
                                      Revision, DeletedAt

  MediaAsset                          AssetId, PageId, OriginalPath,
                                      MimeType, SizeBytes, Sha256, Width,
                                      Height, CreatedAt

  Note                                NoteId, PageId, Content,
                                      SourceType, CreatedAt, UpdatedAt,
                                      Revision, DeletedAt

  Tag                                 TagId, Name

  PageTag                             PageId, TagId

  Category                            CategoryId, Name

  AIInteraction                       InteractionId, PageId,
                                      ProviderLabel, Question,
                                      CapturedResponse, CreatedAt,
                                      CaptureMethod

  CloudAccount                        AccountId, Provider, AccountLabel,
                                      AuthorizationState, CreatedAt

  CloudObject                         ObjectId, AccountId,
                                      LogicalAssetId, ProviderFileId,
                                      ProviderRevision, Hash, SizeBytes

  Device                              DeviceId, DeviceLabel, LastSeenAt,
                                      AppVersion

  ChangeLog                           ChangeId, EntityType, EntityId,
                                      Operation, Revision, DeviceId,
                                      CreatedAt, SyncState

  Tombstone                           TombstoneId, EntityType, EntityId,
                                      DeletedAt, Revision, DeviceId

  AppSetting                          SettingKey, SettingValue, UpdatedAt
  -----------------------------------------------------------------------

### 10.2 Data rules

-   Use UUIDs for cross-device logical identifiers.
-   Store timestamps in UTC; render in the user's locale/time zone.
-   Store original media as files, not large database blobs, unless a
    platform-specific reason justifies otherwise.
-   Store paths/identifiers as references in SQLite.
-   Keep AI response provenance and capture method.
-   Distinguish user-authored, AI-generated and imported content.
-   Use soft deletion until deletion has propagated safely to configured
    backup/sync locations.
-   Never store biometric templates or device PIN/pattern values.

## 11. Local database and media storage

### 11.1 Mobile

-   SQLite is the confirmed mobile database.
-   Use parameterized database operations.
-   Define explicit schema migrations and rollback/recovery strategy.
-   Enable transactions for related local record changes.
-   Consider FTS5 for local full-text search, subject to selected SQLite
    build and platform compatibility.
-   Store media in app-private directories.
-   Use a safe file-write sequence: write temporary file, verify, then
    move/rename to final managed location.

### 11.2 Web

The Web local database technology remains open. IndexedDB is the primary
candidate for offline structured records and binary assets. Browser
quotas, eviction, private browsing and backup limitations must be
tested.

### 11.3 Original asset integrity

-   Never edit the original file in place.
-   Generate thumbnails and AI-optimized copies as separate derived
    assets.
-   Calculate a hash when importing and verify it after backup/restore.
-   Track the relationship between original and derived assets.
-   Remove temporary files after processing according to retention
    rules.

## 12. Security requirements

### 12.1 Application unlock

-   Android: native BiometricPrompt with supported device-credential
    fallback.
-   iOS: LocalAuthentication with supported device passcode fallback.
-   Web: platform authenticator/WebAuthn only where suitable; do not
    claim identical semantics to native app lock.
-   Do not store biometric, PIN, pattern or password secrets in SQLite.

### 12.2 Key management and encryption

-   Use Android Keystore, iOS Keychain/Secure Enclave-backed facilities
    and Web Crypto/platform-supported mechanisms as appropriate.
-   Protect encryption keys with platform secure storage.
-   Evaluate encryption at rest for the local database and media.
-   Evaluate client-side encryption of cloud backup before upload.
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

Initial search should be local:

1.  Page title and note content.
2.  Tags and categories.
3.  OCR text where generated and retained.
4.  Captured AI responses where retained.

SQLite FTS5 is a candidate for mobile full-text indexing. Web indexing
must use the selected Web persistence technology.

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

Operations should be idempotent where possible. A retry must not create
duplicate pages, notes or cloud objects.

## 15. Non-functional requirements

  ---------------------------------------------------------------------------
  ID                      Quality attribute       Requirement
  ----------------------- ----------------------- ---------------------------
  NFR-001                 Offline                 Core diary
                                                  create/view/edit/search
                                                  functions should work
                                                  without internet after
                                                  initial installation.

  NFR-002                 Integrity               Original assets must be
                                                  preserved and hash-verified
                                                  during backup/restore where
                                                  feasible.

  NFR-003                 Security                Secrets must not be
                                                  embedded in distributed
                                                  clients or written to logs.

  NFR-004                 Privacy                 External AI sharing must be
                                                  explicit and user
                                                  initiated.

  NFR-005                 Portability             Logical data and backup
                                                  format must not depend on
                                                  one cloud provider.

  NFR-006                 Recoverability          Restore must validate
                                                  manifest, schema and asset
                                                  integrity before declaring
                                                  success.

  NFR-007                 Maintainability         Provider adapters must be
                                                  isolated from diary
                                                  business logic.

  NFR-008                 Compatibility           Platform minimum versions
                                                  must be decided and tested
                                                  before release.

  NFR-009                 Performance             Timeline and page browsing
                                                  should use thumbnails and
                                                  pagination/virtualization
                                                  for large libraries.

  NFR-010                 Accessibility           UI should support platform
                                                  accessibility features,
                                                  scalable text and screen
                                                  readers.

  NFR-011                 Observability           Users should see
                                                  backup/sync status and
                                                  actionable failures without
                                                  exposing sensitive data.

  NFR-012                 Consistency             Cross-device changes must
                                                  be versioned and conflicts
                                                  must not be silently
                                                  discarded.
  ---------------------------------------------------------------------------

## 16. Technology selection --- not finalized

Evaluate the following candidates with a small proof of concept. These
are options, not decisions.

  -----------------------------------------------------------------------
  Candidate               Strengths to evaluate   Risks/validation points
  ----------------------- ----------------------- -----------------------
  Flutter                 Shared UI,              Native AI handoff,
                          cross-platform reach,   database, biometrics
                          plugin ecosystem        and background sync
                                                  plugin quality

  .NET MAUI               C#/.NET ecosystem and   Cross-platform UI
                          native platform access  fidelity, plugin
                                                  maturity and Web
                                                  strategy

  Kotlin Multiplatform    Shared domain/data      Separate UI
                          logic with native       implementation effort;
                          platform UI             Web target maturity

  React Native + Web      Reuse of React skills   Native integration,
                          and shared UI patterns  offline persistence and
                                                  Web/mobile parity
  -----------------------------------------------------------------------

A cross-platform framework does not automatically mean one identical
implementation for Android, iOS and Web. Native adapters will still be
needed for authentication, storage, share actions and background work.

### Required proof-of-concept tests

1.  Create and browse diary pages offline.
2.  Import a large image and preserve its original hash.
3.  Invoke an installed AI assistant with an image and custom prompt
    using a documented mechanism.
4.  Determine whether a response can be returned to the app.
5.  Authenticate with biometrics and secure a local key.
6.  Connect one cloud provider using an approved public-client OAuth
    flow.
7.  Upload, verify, restore and synchronize a sample diary.
8.  Simulate concurrent edits and deletion conflicts.
9.  Validate Web offline storage and data export.

## 17. Deployment and release model

-   Distribute Android and iOS clients through their respective app
    distribution channels.
-   Deploy the Web client as a static web application if the selected
    stack supports it.
-   No पलNote application server deployment is required.
-   Cloud provider APIs and AI assistant services are external
    dependencies.
-   Version the local database schema and backup format independently
    from the application version.
-   Test restore compatibility across at least the current and previous
    supported data schema versions.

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

  Browser storage         Web data loss           Encourage cloud backup
  eviction                                        and provide
                                                  export/restore

  Loss of client-side     Backup may be           Design and test
  encryption key          unrecoverable           recovery-key workflow
                                                  before enabling
                                                  encryption

  Platform background     Delayed sync            Foreground sync plus
  limits                                          best-effort scheduled
                                                  background work
  -----------------------------------------------------------------------

## 19. Technical decisions still open

1.  Cross-platform framework and programming language.
2.  Web local persistence technology.
3.  First AI assistant/provider and the exact supported integration
    mechanism on each platform.
4.  Whether the first release accepts external assistant handoff plus
    manual response capture.
5.  First cloud provider to implement and whether users may connect
    multiple providers simultaneously.
6.  Client-side encryption policy and recovery-key UX.
7.  Minimum Android, iOS and browser versions.
8.  Conflict-resolution UX and retention policy for older note versions.
9.  Whether OCR is local, provider-assisted or user-triggered through
    the external assistant.

------------------------------------------------------------------------

**End of Technical Requirements Document**
