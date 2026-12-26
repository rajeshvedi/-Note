# पलNote --- Functional Requirements Document (FRD)

**Product:** पलNote\
**Tagline:** Every Moment Has a Story.\
**Document type:** Functional Requirements Document\
**Version:** 1.0\
**Status:** Baseline draft for product and architecture review\
**Date:** 26 December 2026

------------------------------------------------------------------------

## 1. Purpose

This document defines the user-facing capabilities and functional
behaviour of पलNote, a personal visual memory diary. The application
turns photos, screenshots and personal notes into searchable diary
pages, with AI-assisted understanding and multi-device
backup/synchronization.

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
  Area                                Confirmed decision
  ----------------------------------- -----------------------------------
  Product                             पलNote

  Platforms                           Cross-platform: Android, iOS and
                                      Web

  Backend                             No custom application backend API

  Local mobile database               SQLite

  Technology stack                    Not yet selected

  Cloud storage                       Multiple providers; initial targets
                                      include Google Drive, OneDrive and
                                      Dropbox

  AI processing                       Cloud-based, through the user's
                                      existing mobile AI
                                      assistant/account where officially
                                      supported

  AI access model                     Option B: use an AI
                                      assistant/account already available
                                      to the user; do not require a
                                      पलNote-owned API key

  App unlock                          Biometric-first, using native
                                      platform authentication

  Backup                              Original user data and accepted AI
                                      content

  Multi-device                        Backup, restore and synchronization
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
-   Local data persistence.
-   Cloud backup, restore and multi-device synchronization through
    supported storage providers.
-   Import/export and recovery workflows.

### 4.2 Out of scope for the initial release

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
**P1** = important follow-on; **P2** = later enhancement.

### 6.1 First launch and setup

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-001                  The application shall   P0
                          provide an introductory 
                          onboarding explaining   
                          its diary, image, AI    
                          and backup              
                          capabilities.           

  FR-002                  The user shall be able  P0
                          to choose whether to    
                          enable application      
                          lock.                   

  FR-003                  When application lock   P0
                          is enabled, the         
                          application shall       
                          request native          
                          biometric               
                          authentication where    
                          available.              

  FR-004                  If biometric            P0
                          authentication is       
                          unavailable or fails,   
                          the application shall   
                          follow the platform's   
                          supported               
                          device-credential       
                          fallback policy, where  
                          available.              

  FR-005                  The application shall   P0
                          explain that biometric  
                          unlock does not replace 
                          cloud-account           
                          authorization.          

  FR-006                  The user shall be able  P1
                          to select and connect a 
                          supported cloud storage 
                          provider independently  
                          of app unlock.          

  FR-007                  The application shall   P0
                          explain what data is    
                          sent to external AI and 
                          cloud providers before  
                          first use.              
  -----------------------------------------------------------------------

### 6.2 Diary and page management

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-010                  The application shall   P0
                          present memories as     
                          individual diary pages. 

  FR-011                  A page may contain one  P0
                          primary image and       
                          associated notes;       
                          support for multiple    
                          attachments per page    
                          shall be configurable.  

  FR-012                  The application shall   P1
                          support a book-like     
                          page navigation         
                          experience, including   
                          page-flip animation     
                          where supported by the  
                          selected UI framework.  

  FR-013                  The user shall be able  P0
                          to create a text-only   
                          page.                   

  FR-014                  The user shall be able  P0
                          to edit a page title,   
                          date, notes, tags and   
                          category.               

  FR-015                  The user shall be able  P0
                          to delete a page after  
                          confirmation.           

  FR-016                  The application shall   P1
                          preserve page ordering  
                          and allow the user to   
                          change it.              

  FR-017                  The application shall   P0
                          support browsing pages  
                          by date and timeline.   

  FR-018                  The application shall   P0
                          show a page's source    
                          image without modifying 
                          the original.           
  -----------------------------------------------------------------------

### 6.3 Image and attachment management

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-020                  The user shall be able  P0
                          to add images from      
                          camera, photo           
                          library/gallery, file   
                          picker and supported    
                          operating-system share  
                          actions.                

  FR-021                  The application shall   P0
                          copy or retain an       
                          app-managed original    
                          asset and record its    
                          metadata.               

  FR-022                  The original image      P0
                          shall never be          
                          overwritten by AI       
                          processing, OCR,        
                          resizing or annotation. 

  FR-023                  The application may     P0
                          create regenerable      
                          thumbnails or temporary 
                          optimized copies for    
                          display and AI handoff. 

  FR-024                  The application shall   P0
                          display image previews  
                          and attachment details. 

  FR-025                  The user shall be able  P0
                          to remove an attachment 
                          from a page without     
                          unintentionally         
                          deleting a different    
                          page's shared           
                          reference.              

  FR-026                  The application shall   P0
                          handle unsupported,     
                          corrupt or excessively  
                          large files with a      
                          clear message.          
  -----------------------------------------------------------------------

### 6.4 Notes and AI-generated content

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-030                  The user shall be able  P0
                          to add, edit and delete 
                          notes manually.         

  FR-031                  The application shall   P0
                          distinguish             
                          user-authored notes     
                          from AI-generated or    
                          AI-assisted content.    

  FR-032                  AI-generated content    P0
                          shall not silently      
                          overwrite a             
                          user-authored or        
                          user-edited note.       

  FR-033                  The user shall          P0
                          explicitly choose       
                          whether to save an AI   
                          response as a diary     
                          note.                   

  FR-034                  The user shall be able  P0
                          to edit an AI response  
                          after saving it as a    
                          note.                   

  FR-035                  The application shall   P0
                          retain the source       
                          image/page reference    
                          for saved AI content.   

  FR-036                  The application shall   P1
                          allow the user to       
                          delete AI interaction   
                          history and saved AI    
                          notes independently,    
                          subject to clear        
                          confirmation.           
  -----------------------------------------------------------------------

### 6.5 AI assistant handoff and response capture

The target experience is to use the AI assistant/account already
available to the user on their device, not a पलNote-owned API key. This
capability must use official operating-system or provider-supported
integration mechanisms.

  ------------------------------------------------------------------------
  ID                      Requirement              Priority
  ----------------------- ------------------------ -----------------------
  FR-040                  The user shall be able   P0
                          to select an image and   
                          enter a custom question  
                          or instruction.          

  FR-041                  The application shall    P1
                          offer common prompt      
                          templates, such as       
                          describe image, explain  
                          screenshot, extract      
                          visible text, summarize, 
                          identify visible         
                          dates/names and          
                          translate visible text.  

  FR-042                  The application shall    P0
                          present the selected     
                          image and prompt to a    
                          compatible external AI   
                          assistant using an       
                          officially supported     
                          handoff mechanism.       

  FR-043                  Before sharing, the      P0
                          application shall inform 
                          the user that the image  
                          and prompt may leave the 
                          device and be processed  
                          under the AI provider's  
                          terms.                   

  FR-044                  The user shall be able   P0
                          to cancel before         
                          external handoff.        

  FR-045                  If the assistant         P1
                          supports a documented    
                          return/deep-link/share   
                          contract, the            
                          application shall accept 
                          returned text or         
                          supported structured     
                          output.                  

  FR-046                  If response return is    P1
                          not supported, the       
                          application shall        
                          provide a manual capture 
                          workflow, such as        
                          paste/import text, where 
                          platform capabilities    
                          permit.                  

  FR-047                  The application shall    P0
                          not claim that it can    
                          read another AI app's    
                          private conversation,    
                          account session or       
                          subscription             
                          entitlement.             

  FR-048                  The application shall    P1
                          preserve a captured      
                          question and response    
                          with timestamp, source   
                          page and provider label  
                          where available.         

  FR-049                  The user shall be able   P1
                          to ask follow-up         
                          questions in the         
                          external assistant.      
                          In-app continuation      
                          shall only be offered    
                          where an official        
                          integration supports it. 

  FR-050                  The application shall    P0
                          distinguish captured AI  
                          output from verified     
                          facts and shall not      
                          present AI inferences as 
                          certain facts.           

  FR-051                  If no compatible         P0
                          assistant or supported   
                          handoff exists, the      
                          application shall        
                          explain the limitation   
                          and allow the user to    
                          continue using manual    
                          notes.                   
  ------------------------------------------------------------------------

### 6.6 Search and retrieval

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-060                  The user shall be able  P0
                          to search page titles   
                          and manually entered    
                          notes.                  

  FR-061                  Search shall support    P1
                          filtering by date       
                          range, tag and          
                          category.               

  FR-062                  Where OCR text is       P1
                          available, the          
                          application shall index 
                          it for search.          

  FR-063                  The application shall   P1
                          search saved AI         
                          responses when the user 
                          enables or retains that 
                          content.                

  FR-064                  Search results shall    P0
                          navigate to the         
                          corresponding diary     
                          page.                   

  FR-065                  The application may add P2
                          semantic or             
                          natural-language memory 
                          search as a later       
                          capability.             
  -----------------------------------------------------------------------

### 6.7 Cloud backup, restore and synchronization

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-070                  The user shall be able  P1
                          to connect and          
                          disconnect supported    
                          cloud storage accounts. 

  FR-071                  The application shall   P1
                          support more than one   
                          cloud storage provider  
                          through                 
                          provider-specific       
                          adapters.               

  FR-072                  The user shall be able  P0
                          to initiate a manual    
                          backup.                 

  FR-073                  The application shall   P1
                          support configurable    
                          automatic backup when a 
                          connected provider and  
                          platform permit it.     

  FR-074                  Backup shall include    P0
                          original images,        
                          attachments, notes,     
                          accepted AI notes, page 
                          metadata, page          
                          ordering, tags,         
                          categories, preferences 
                          and retained AI         
                          conversation history.   

  FR-075                  Temporary processing    P0
                          files, thumbnails,      
                          caches, search indexes  
                          and embeddings may be   
                          regenerated and need    
                          not be included in the  
                          canonical backup.       

  FR-076                  The application shall   P0
                          verify uploaded content 
                          using file size and     
                          cryptographic hash      
                          where supported.        

  FR-077                  The user shall be able  P0
                          to restore data to a    
                          new                     
                          installation/device.    

  FR-078                  The application shall   P1
                          support synchronization 
                          between devices using   
                          the same authorized     
                          cloud backup location.  

  FR-079                  The application shall   P0
                          detect conflicting      
                          edits and shall not     
                          silently discard a      
                          competing version.      

  FR-080                  Deletions shall be      P0
                          represented in          
                          synchronization         
                          metadata so deleted     
                          items are not           
                          unintentionally         
                          restored from another   
                          device.                 

  FR-081                  The user shall be able  P1
                          to see backup/sync      
                          status, last successful 
                          run and actionable      
                          error information.      

  FR-082                  The application shall   P0
                          support retry after     
                          transient               
                          network/provider        
                          failures.               

  FR-083                  The application shall   P0
                          not promise real-time   
                          synchronization;        
                          synchronization timing  
                          depends on              
                          connectivity, platform  
                          background limits and   
                          provider APIs.          
  -----------------------------------------------------------------------

### 6.8 Privacy and security controls

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-090                  The user shall be able  P0
                          to enable or disable    
                          biometric-first app     
                          lock.                   

  FR-091                  The application shall   P0
                          use platform-native     
                          authentication rather   
                          than collecting or      
                          storing biometric       
                          templates, PINs or      
                          patterns.               

  FR-092                  The application shall   P0
                          request permission only 
                          when a feature needs    
                          it.                     

  FR-093                  The application shall   P0
                          disclose when images or 
                          notes are sent to an    
                          external AI or cloud    
                          provider.               

  FR-094                  The user shall be able  P1
                          to disconnect a cloud   
                          provider and revoke     
                          access through the      
                          provider's supported    
                          process.                

  FR-095                  The user shall be able  P0
                          to delete local diary   
                          data and understand     
                          separately what may     
                          remain in cloud         
                          backups.                

  FR-096                  The application shall   P0
                          protect locally stored  
                          sensitive data using    
                          platform-appropriate    
                          encryption and key      
                          management.             
  -----------------------------------------------------------------------

## 7. Key user journeys

### 7.1 Create a memory page

1.  User opens पलNote.
2.  User selects Add Memory.
3.  User chooses an image or creates a text-only page.
4.  Application stores the original image in app-managed storage.
5.  Application creates a diary page and stores metadata in the local
    database.
6.  User adds a title, date, notes, tags or category.
7.  The page is available offline.

### 7.2 Ask an AI assistant about an image

1.  User opens a diary page or selects an image.
2.  User enters a question or chooses a prompt template.
3.  Application explains the external data-sharing action.
4.  User confirms.
5.  पलNote invokes an officially supported assistant handoff with the
    image and prompt, if available.
6.  User interacts with the assistant.
7.  If a supported return mechanism exists, the response is returned to
    पलNote; otherwise the user may manually paste/import the response.
8.  User reviews and chooses whether to save it as a note.
9.  पलNote stores the accepted content and its provenance.

### 7.3 Backup and restore

1.  User connects a supported storage provider.
2.  User chooses Backup.
3.  पलNote creates or updates a versioned manifest and uploads required
    files.
4.  Application verifies uploaded data where supported.
5.  On a new device, user installs पलNote and authorizes the same cloud
    provider.
6.  User chooses Restore.
7.  पलNote validates the manifest and files, restores the local database
    and media, and rebuilds regenerable indexes.

## 8. Acceptance criteria for the first usable release

-   A user can create, view, edit and delete diary pages offline.
-   Original images remain unchanged after AI handoff and local
    processing.
-   A user can manually add and edit notes.
-   The app can invoke at least one supported external AI handoff path
    on the target platform, or clearly report that it is unavailable.
-   The app never claims automatic AI response capture unless it is
    implemented through a documented supported mechanism.
-   Biometric-first app lock uses native platform authentication.
-   A complete backup can be restored with page order and original media
    intact.
-   Failed uploads can be retried without creating duplicate logical
    pages or corrupting the backup.
-   Conflicting edits are preserved or surfaced for resolution.
-   The user can identify which content is local, backed up and awaiting
    synchronization.

## 9. Open product decisions

These items require explicit product decisions before detailed UI and
implementation sign-off:

1.  Which AI assistants are targeted first on Android, iOS and Web?
2.  Is external-app handoff acceptable as the initial AI experience,
    with manual response capture where required?
3.  Should users choose one preferred cloud provider or configure
    multiple providers simultaneously?
4.  Should cloud backup be encrypted by पलNote before upload, with a
    user-controlled recovery key?
5.  What is the expected offline retention and storage quota policy?
6.  Should a page support multiple images or only one primary image in
    the first release?
7.  What is the minimum supported OS/browser version for each platform?

## 10. Constraints and dependencies

-   AI handoff and response return depend on official provider and
    operating-system capabilities.
-   Consumer AI subscriptions do not automatically confer third-party
    API access.
-   Cloud backup and synchronization depend on provider API
    availability, quotas, OAuth policies and user authorization.
-   Web biometric authentication and persistent local storage vary by
    browser and device.
-   Background synchronization is constrained by mobile operating-system
    scheduling and battery policies.

------------------------------------------------------------------------

**End of Functional Requirements Document**
