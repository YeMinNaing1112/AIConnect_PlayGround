# AIConnectPlayground · Engineering guide

> Current verification update — The project owner reports a successful real
> ChatGPT response through https://zan-aiconnect.pages.dev/ using the official
> TensorPass AI Wallet Chrome extension on desktop. Desktop end-to-end
> connectivity is user-verified. This was not independently replayed by the
> assistant. Android Chrome handover, app authorization and live responses
> remain unverified until physical-device testing. Native Wallet and Agents
> remain preview features. The Android project now defaults to this HTTPS URL.


This guide follows one Android prototype through five phases. It uses Kotlin,
Jetpack Compose, Material 3, Hilt and Navigation Compose in a single `:app` module.
The Gradle project is named `TensorPass`. Kotlin source paths below are relative
to `app/src/main/java/dev/portfolio/tensorpass/`.

**The important product boundary** is between a real web browser and a simulated
AI account wallet. A website loaded in Browser cannot see Wallet state. Adding a
demo account or approving a sample site sends no requests and authorizes nothing.

## Phase 1 · A single activity and three destinations

One activity manages the Android window. A Compose navigation graph owns the
three destinations. This keeps the app small and makes the selected tab follow
the navigation back stack, including after system Back. Packages separate
responsibilities without the build overhead of multiple Gradle modules.

| File | Responsibility |
| --- | --- |
| `PassApplication.kt` | Starts Hilt with `@HiltAndroidApp`. |
| `MainActivity.kt` | Sets edge-to-edge system bar styles, obtains activity-scoped ViewModels and installs the Compose tree. |
| `ui/theme/PassTheme.kt` | Supplies a fixed Material 3 dark color scheme. |
| `domain/Feature.kt` | Names the three destinations without Android resources. |
| `navigation/PassShell.kt` | Maps features to resources, applies scaffold insets and routes tabs to their screens. |
| `presentation/PreviewViewModel.kt` | Keeps notice visibility in a `SavedStateHandle`. |
| `presentation/PlaceholderScreen.kt` | Historical Phase 1 component, removed in Phase 6 after all destinations gained their own screens. |

`currentBackStackEntryAsState()` drives selection. A tap on the selected tab
does nothing. A new tab uses `popUpTo` with state saving, `launchSingleTop` and
`restoreState`. The graph starts at Agents. Saving navigation state alone would
not preserve a live web page. Phase 2 adds a separate owner for that view.

**Try it.** Dismiss the Agents notice, switch tabs and rotate. The notice flag
survives configuration changes. The flag is a small piece of UI state suitable
for Android's saved-state mechanism.

## Phase 2 · Hosting a WebView safely

Compose describes the UI from state. Android's WebView is an imperative object
that owns a document, scroll position, history and a context. Holding it in an
activity-scoped ViewModel could retain the old Activity after rotation.

| File | Responsibility |
| --- | --- |
| `domain/BrowserAddress.kt` | Separates typed input from website-originated navigation. Resolves addresses, encodes search terms and checks HTTPS URLs. |
| `presentation/browser/BrowserScreen.kt` | Hosts an `AndroidView`, handles Back, keyboard insets and the destination lifecycle. |
| `presentation/browser/BrowserComponents.kt` | Draws the toolbar, address editor and retry UI. Keeps a draft local while the user edits. |
| `presentation/browser/BrowserSession.kt` | Creates and attaches the WebView, configures security, forwards callbacks and destroys it with the shell. |
| `presentation/browser/BrowserViewModel.kt` and `BrowserUiState.kt` | Track the URL, title, progress, certificate indicator, history availability and errors. |

The shell remembers one session above `NavHost`. Browser creates a host on entry
and attaches the existing WebView if available. Leaving the destination pauses
the view and releases its host. Returning reattaches the page. Disposing the
whole shell destroys the WebView. Recomposition alone does not reload it.

Typed HTTP addresses are upgraded to HTTPS. A typed query goes to DuckDuckGo.
A link from a page cannot trigger an address-bar search. The app blocks
cleartext and mixed content, disables file and content access, cancels SSL
errors, and installs no native JavaScript interface. JavaScript supports modern
websites. First-party cookies and cache can still persist in Android WebView.

**Try it.** Follow a link, scroll, switch to Wallet and return. Then press Back.
The editor closes first if open, followed by web history and finally app
navigation. On rotation the activity-scoped ViewModel retains the URL, but the
new WebView reloads it. Full page history and form state are not restored.

## Phase 3 · An AI wallet in Demo Mode

The first snapshot contains one ChatGPT demo with zero approved websites.
Each provider can appear once. The account selector changes the default for
this preview. Reserved `.example` domains make sample approvals easy to identify.
The recovery information card has no input or backup action.

| File | Responsibility |
| --- | --- |
| `domain/wallet/WalletRepository.kt` | Defines `AiProvider`, `WalletAccount`, `WalletSnapshot` and the suspend functions the UI needs. |
| `data/wallet/DemoWalletRepository.kt` | Owns in-memory snapshots, validates sample sites and applies account and approval changes under a coroutine mutex. |
| `di/WalletModule.kt` | Binds `WalletRepository` to `DemoWalletRepository` in Hilt's ViewModel component. |
| `presentation/wallet/WalletViewModel.kt` | Loads the snapshot, handles events, guards repeated actions and exposes read-only state. |
| `presentation/wallet/WalletUiState.kt` | Derives the screen status and represents a single active sheet or confirmation dialog. |
| `presentation/wallet/WalletScreen.kt` | Collects state, chooses the screen and routes callbacks. The Demo Mode badge stays above the scrolling content. |
| `presentation/wallet/WalletComponents.kt` | Renders account cards, site approvals, account actions and the informational backup card. |
| `presentation/wallet/WalletSheets.kt` | Provides the provider chooser, management and site sheets, and the removal dialog. |
| `presentation/wallet/ProviderIcon.kt` | Maps providers to local vector artwork and draws the animated connection indicator. |

The provider marks in `res/drawable/provider_*.xml` are adapted from LobeHub
Icons. The packaged attribution is in `app/src/main/assets/lobehub-icons-license.txt`.
Text and plural resources are in `app/src/main/res/values/wallet_strings.xml`.

### Follow an event through MVVM and StateFlow

1. Tap **Add**. The screen calls `showProviders()`. The ViewModel sets the
   active panel to `WalletPanel.Providers` and the corresponding sheet appears.
2. Choose Claude. `addAccount(Claude)` starts a coroutine in `viewModelScope`.
   The ViewModel guards against a repeated tap while the operation is active.
3. The repository creates a new snapshot with Claude selected. Re-adding an
   existing provider selects its original account and retains its approvals.
4. The ViewModel publishes the snapshot through its private `MutableStateFlow`.
   Consumers see a read-only `StateFlow` through `asStateFlow()`.
5. `collectAsStateWithLifecycle()` supplies the latest value while the screen
   is active. Compose updates the selected card, central provider and site count.
6. Open **Approved websites** and toggle `notes.example`. The repository updates
   only Claude's approval set. The site sheet remains open. Switch back to
   ChatGPT to check that its approvals are independent.

`StateFlow` holds the latest value and conflates equal values. The repository
builds new lists, sets and data-class copies so earlier snapshots remain stable.
A confirmation dialog is part of state. Rotation can redraw it without performing
a removal.

| Status | How the screen reaches it | What the user sees |
| --- | --- | --- |
| Loading | The initial read or a retry has no snapshot yet. | A progress indicator. In-memory reads can finish before the first frame. |
| ConnectedPreview | The snapshot contains a selected demo. | Provider, animated rings, explicit preview text and sample approvals. |
| Disconnected | The last demo was removed. | An inactive symbol, empty sites and Add. |
| Error | A repository operation fails. | A generic message and a reload action. The error path is tested with a failing repository. |

Removal has two steps. `requestRemoval` stores the targeted provider in the
confirmation panel. Cancel returns to Manage without a write. Confirm removes
that provider and its approvals. The repository retains an unaffected selection
or chooses the first remaining account when the selected one was removed.
Removing the last account leaves no selection.

### Why a repository and a Hilt binding?

The domain interface describes the operations and their results. It has no
Compose, Android or SDK types. A snapshot rejects duplicate providers and
invalid selections. The implementation controls how snapshots are produced.
The mutex serializes changes. The UI tap guard addresses a separate concern,
which is duplicate user actions while a request is running.

`@AndroidEntryPoint` lets the activity request its `@HiltViewModel` classes
through `by viewModels()`. Hilt sees the `WalletRepository` constructor
parameter and uses the `@Binds` declaration in `WalletModule`. The
`@ViewModelScoped` binding gives this ViewModel one repository instance.
Changing tabs or rotating retains the ViewModel. Finishing the activity or
losing the process discards this demo. A new ViewModel gets the original sample.

The boundary leaves room for an adapter that maps a future SDK to domain
objects. Real accounts would need independent identity, consent, failure and
revocation rules. The JavaScript/TypeScript AI Connect SDK is outside this
implementation. A demo selection cannot serve as evidence of authentication.

### How the animation works

The center is a provider vector over a white disc with a cyan edge. Canvas
draws three pairs of arcs at increasing radii. Each pair shares a common center.
A 2.8-second linear `rememberInfiniteTransition` provides a repeating phase.
A cosine with an offset for each radius varies opacity, so the pulse travels
outward without a visible jump at the loop boundary.

The phase is read during drawing. Compose can redraw the canvas without
recomposing the account list for every frame. The disconnected state uses
static muted arcs. Text and a checkmark carry the status independently of
motion and color. The pulse represents a visual preview only.

## Phase 4 · Agents and local conversations

Pick **Plan the dinners of my week**, edit the text and press the arrow.
The template is a shortcut for entering a description. Creating the agent
opens a new, empty conversation. Type a shopping list and send it. Back on
Agents, the card shows the latest message you wrote. The three-dot menu lets
you rename the agent or confirm deletion of the entire conversation.

The other two templates cover contract explanations and daily Hebrew practice.
All three use the same local flow. The app displays **Demo Mode** in place of a
usage estimate. There is no authenticated profile, provider quota or AI output.
Use sample text only. No credentials are required.

### File map

Kotlin paths in this table follow the package root given at the top of this
guide. Resource and build paths start at the project root.

| File | Responsibility |
| --- | --- |
| `domain/agents/Agent.kt` | Represents an agent with its original instructions, editable name, creation-time demo provider, last activity and latest message. |
| `domain/agents/ChatMessage.kt` | Holds the message ID, parent agent ID, local text and timestamp. |
| `domain/agents/AgentRepository.kt` | Defines observable reads and suspend functions for creating, renaming, deleting and saving messages. |
| `domain/agents/AiProvider.kt` | Defines a possible future reply operation. It has no implementation, Hilt binding or call site in this preview. |
| `data/agents/AgentDatabase.kt` | Declares the Room database, entities, foreign key, index, DAO and list query. |
| `data/agents/AgentRepositoryImpl.kt` | Validates input, derives a default title, timestamps writes and delegates storage to the DAO. |
| `di/AgentModule.kt` | Provides one database per application process, its DAO and the singleton repository binding. |
| `presentation/agents/AgentsUiState.kt` | Describes list and chat state plus the mutually exclusive rename and delete dialogs. |
| `presentation/agents/AgentsViewModel.kt` | Collects list changes and handles description editing, creation, navigation requests, rename and confirmation. |
| `presentation/agents/AgentChatViewModel.kt` | Reads the route ID, observes one agent and its messages and handles local drafts and saves. |
| `presentation/agents/AgentsScreen.kt` | Shows the heading, provider, templates, list, preview notice and dialogs. It also formats timestamps using device preferences. |
| `presentation/agents/AgentChatScreen.kt` | Draws the chat header, preview disclosure, empty conversation and selectable messages with newest at the bottom. |
| `presentation/agents/AgentControls.kt` | Shares the provider picker, profile sheet, composer and loading, error and retry controls. |
| `presentation/agents/AgentArtwork.kt` | Draws the wordmark and pixel art using Canvas and associates each template with its illustration. |
| `navigation/PassShell.kt` | Adds Chat to the graph and passes the same activity-owned WalletViewModel to all three consumers. |
| `app/src/main/res/values/agent_strings.xml` | Provides screen copy, accessibility labels, template text and confirmation text. |
| `app/src/main/res/values/resources.xml` | Updates the shared preview notice now that Agents has local functionality. |
| `app/build.gradle` | Adds Room with the existing kapt processor setup, Hilt navigation and test-only Robolectric. Enables resource-aware JVM tests and schema export. |
| `app/schemas/dev.portfolio.tensorpass.data.agents.AgentDatabase/1.json` | Records Room’s generated version-one schema for future migration checks. |
| `app/src/main/AndroidManifest.xml` | Registers backup and device-transfer policies. |
| `app/src/main/res/xml/backup_rules.xml` | Excludes the database directory from legacy Auto Backup. |
| `app/src/main/res/xml/data_extraction_rules.xml` | Excludes the database directory from cloud backups and device transfer on Android 12 and later. |

### Room and the repository

One row in `agents` can own zero or more rows in `messages`. Both tables use
generated integer keys. An indexed foreign key links `messages.agentId` to
`agents.id`. Saving a message against a missing agent fails. Removing an agent
cascades to its messages in the same database operation. Cancelling the
confirmation performs no write.

The list query uses a left join so empty conversations appear too. It finds the
largest message ID for each agent, takes that row’s text and uses its timestamp
for sorting. An empty chat falls back to its creation time. The conversation
query orders by message ID so messages written in the same millisecond keep
their insertion order. Compose draws only visible rows, but Room currently reads
the full conversation into memory.

The repository trims input and rejects blank values even when called outside
the UI. It takes up to 60 UTF-16 units of the first line for a starting name,
keeping the full description separately. Renaming changes only the name.
Room writes to `agents.db` in private app storage. There is no additional
database encryption, sync or account-based recovery. Clearing app data or
uninstalling removes the local history. A future schema change needs a version
increase and a tested migration that preserves user data.

### MVVM, Hilt and the shared Wallet

1. The screen collects the agent and Wallet StateFlows with
   `collectAsStateWithLifecycle()`. A template tap or keyboard edit updates
   the draft held by the destination’s ViewModel.
2. Create passes the current demo provider, or null when disconnected, into
   `AgentsViewModel`. Its coroutine calls the repository, which inserts the
   agent. An in-progress flag prevents rapid taps from duplicating writes.
3. The generated ID becomes a pending navigation request. Compose consumes the
   ID once and opens the chat. Room invalidates its observable list query when
   the database changes, so the UI has no second list to keep synchronized.
4. The chat ViewModel combines the agent and message flows into one read-only
   `StateFlow`. Send saves only the user’s text. A successful save clears the
   submitted draft while preserving any newer edit. Failure keeps the draft
   for another attempt. Retry after a read failure restarts observation.
5. After Back, the list reflects the new preview. Animated item placement
   makes changes in ordering easier to follow. The template section expands
   with `AnimatedVisibility` and the arrow color reflects input validity.

Hilt constructs each destination’s ViewModel through `hiltViewModel()`.
The singleton repository is shared across these ViewModels. The database
uses the application context, so retaining it cannot retain an activity.

Wallet has a different lifetime. Its existing repository is scoped to a single
WalletViewModel. Injecting that binding into each destination would create
independent demo selections. Instead, Agents and Chat use the WalletViewModel
already owned by MainActivity. Selecting a provider calls `selectAccount` on
that instance. Its state updates both screens and Wallet. The card’s provider
badge records the demo choice at creation. The header and composer show the
current choice. Removing an account leaves local agents and messages intact.

The existing `domain.wallet.AiProvider` enum identifies demo providers.
The separate `domain.agents.AiProvider` interface describes a future operation.
Neither selection nor sending a message makes a network request. The Browser
has no access to these conversations through a native bridge.

### Navigation and restoration

The route `chat/{agentId}` accepts a Long. The chat ViewModel reads it through
`SavedStateHandle`. An unavailable row produces a missing-agent message.
The Agents tab stays highlighted in Chat. System Back, the toolbar arrow and
tapping the selected Agents tab return to the list. On the list, Back can
collapse the expanded templates. The provider sheet offers a direct route
to the existing Wallet tab.

The scaffold consumes system insets and each screen applies IME padding around
a weighted scrolling area and bottom composer. This lets the content shrink
when the keyboard appears. The destination ViewModels retain drafts and
dialog targets across configuration changes. Compose saves panel visibility
and list position. Saved agents and sent messages survive process restarts
through Room. Unsent text is transient and can be lost when its destination
is popped or the process ends.

## Phase 5 · The official web SDK

The companion is a small JavaScript application inside `companion/`. It uses
the published SDK at version 0.1.24 with an npm lockfile. The Android app keeps
the same single activity, Hilt graph, Room database and preview data model.

Read [the investigation](docs/AI_CONNECT_INVESTIGATION.md) for source links
and [the setup guide](companion/README.md) to run it. The integration supports
the documented wallet protocol. A real desktop ChatGPT response has now been
verified by the project owner through the official Chrome extension. Android
connectivity remains unverified.

### Architecture and responsibilities

The native Browser opens a page owned by the developer. The page constructs
one SDK client. That client discovers the official wallet, obtains the site's
approval and creates a session. An explicit Send invokes the session's chat
method. The wallet calls the visitor's provider and returns text through the
SDK. Chrome can use the official TensorPass Android app for this path.

| File | Responsibility |
| --- | --- |
| `companion/package.json`, `package-lock.json` | Pin the SDK, build tools and browser test tool. |
| `companion/build.mjs` | Bundle only production JavaScript, generate CSP socket sources from the SDK and retain license attribution. |
| `companion/serve.mjs` | Serve the built page on loopback, with optional TLS files and restricted response headers. It has no model proxy. |
| `companion/src/index.html` | Supply the status region, actions, labeled message field and answer area. |
| `companion/src/style.css` | Provide a responsive dark interface, accessible focus rings and reduced-motion support. |
| `companion/src/main.js` | Own the client subscriptions, connection controls, explicit single-question request, cancellation and text rendering. |
| `companion/test/companion.test.mjs` | Check actual SDK discovery and routing, then exercise chat through a test-only wallet provider. |
| `domain/AiConnectDemoUrl.kt` | Validate the build-time HTTPS endpoint without accepting credentials, queries or fragments. |
| `presentation/aiconnect/AiConnectEntry.kt` | Render the Browser entry sheet, load the trusted page into Browser or launch it explicitly in Chrome. |
| `presentation/browser/BrowserScreen.kt` | Add the entry above the existing page host. |
| `app/src/main/res/values/aiconnect_strings.xml` | Hold launch, configuration and unsupported-environment messages. |
| `app/build.gradle` | Generate AI_CONNECT_DEMO_URL from the optional aiConnectDemoUrl project property. |
| `domain/AiConnectDemoUrlTest.kt` under the test source root | Reject untrusted URL forms and validate allowed endpoints. |
| `presentation/aiconnect/ChromeLaunchTest.kt` under the test source root | Check the explicit browser intent, absence of attached data and missing-Chrome handling. |

Hilt, StateFlow and repository lifetimes in the native app remain as explained
in earlier phases. The entry sheet has only local presentation state. It has
no native connected flag, provider credentials or reply repository. The
Phase 4 AiProvider interface remains unbound. No SDK state enters the preview
WalletViewModel or the Room agent repository.

### Discovery and authorization

At construction, AiConnect looks for the injected wallet and asks for its
status. The companion renders the current state immediately, then subscribes
to changes. It distinguishes checking, missing wallet, disconnected wallet,
pending approval, connected and error. Only a connected wallet session enables
Send. A saved approval can reconnect on page load without sending a message.

A new site's Connect action requests authorization from the official wallet.
The wallet shows its own UI and enforces the origin's approval. A denial must
remain a failed connection. Disconnect removes the site's approval.
A change of active session cancels work and clears the current prompt and
answer so an account change cannot continue an earlier question automatically.

Chrome's Use TensorPass button calls the SDK's handOverToApp method directly
from the user's action. The SDK owns the intent, local transport and permission
watching. The app offers the supported connection route. The user remains
responsible for approval in the official wallet.

The documented optional web-account OAuth routes are deferred. Those routes
store credentials in the origin's browser storage. This companion exposes
only wallet authorization and refuses to send from a detected web account.

### Request and response lifecycle

Send trims and validates the input, creates an AbortController and calls
the connected session's chat method with a one-element user-message array.
The result area shows loading until text arrives. onText appends each delta
using text nodes. The resolved assistant message supplies the final text.
It is never interpreted as HTML.

Stop clears the active request reference and aborts its signal. Subsequent
callbacks check that reference, so an older response cannot overwrite a new
result. Provider errors leave the entered question available for an explicit
retry. Error codes map to explanatory messages without logging raw exceptions.
The SDK's final finish reason can identify a response cut short by its limit.

The web demo intentionally has no multi-turn transcript. Every Send is a new
question. It does not read Android saved messages, reuse previous web prompts,
call tools or share a native account selector.

### Browser limitations and configuration

The Android WebView can render a web application, but it has no official wallet
provider. Its native entry explains that limitation and provides Open in Chrome.
The external intent carries only the validated URL. It is constrained to
Chrome's package. Missing or disabled Chrome produces a visible error.

The developer sets aiConnectDemoUrl when building. The project property now
defaults to https://zan-aiconnect.pages.dev/. An empty override still shows
the unconfigured sheet.
A local development server alone does not establish a usable HTTPS endpoint
on a physical Android device. TLS trust, reachability, Chrome and the official
app must all work for an end-to-end test.

The existing WebView ownership and lifecycle have not changed. File access,
content access, mixed content and SSL-error bypass remain disabled. There is
no JavaScript bridge, intent parsing from arbitrary web pages or native
callback accepting a site's assertion that it is connected.

### Security and state lifetime

Input and output exist in page memory. The companion transmits a message only
after Send. The SDK may retain local transport session material in
sessionStorage, which means refreshing the tab can reconnect. Disconnect
revokes approval, and the official app controls the local session lifetime.

The page uses bundled code and a restrictive CSP. Its permitted WebSocket
sources are exactly the SDK's ten loopback ports. The transport's cryptography
belongs to the official SDK and app. This project adds no credential collection,
authentication implementation, cryptographic protocol or API key.

The page's origin is a trust boundary. Serve it from a dedicated origin,
keep dependencies reviewed and avoid adding scripts with access to SDK
session material. Keep the specified CSP response headers when hosting it
in a future phase.

### Interview practice

**How is connectivity established?** The SDK discovers a provider, checks
origin approval and obtains a session through the wallet's supported API.
A native preview selection cannot establish that approval.

**Why use an external browser?** Our third-party WebView lacks the official
provider. TensorPass documents an Android Chrome route to the installed app.
The prototype leaves that connection to the SDK and official wallet.

**Why validate a separate URL?** The external action must open the developer's
configured demo. Using the currently visited page could forward an unrelated
site, credentials or query data into a wallet handoff.

**Why guard callbacks after aborting?** A provider can deliver events after
cancellation. Checking the active request prevents stale output from changing
the current UI even if the transport takes time to stop.

**Why is successful compilation insufficient?** Compilation verifies imports
and code generation. A mocked wallet tests local reactions to the protocol.
Only an authorized official wallet and provider can demonstrate a real answer.

**What would a future native integration require?** An officially supported
native boundary, verified authorization and a deliberate design for which
messages can leave local storage. Opening this web demo does not create such
a boundary.

## Verification and interview practice

Run from the project root with JDK 17 and the Android SDK installed. Robolectric
downloads its Android 14 runtime on the first test run. Test paths below are
relative to `app/src/test/java/dev/portfolio/tensorpass/`.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

| Test file | What to look for |
| --- | --- |
| `domain/BrowserAddressTest.kt` | Host and query handling, encoding, ports and blocked schemes. |
| `presentation/browser/BrowserViewModelTest.kt` | Late callbacks, certificate errors, retry, stopping and history. |
| `data/wallet/DemoWalletRepositoryTest.kt` | Unique providers, fallback selection, approval isolation and validation. |
| `presentation/wallet/WalletViewModelTest.kt` | Loading, duplicate taps, confirmation, approval changes, retry and reconnection. |
| `data/agents/AgentRepositoryTest.kt` | Runs file-backed Room on Robolectric, checks blank values, renaming, ordered history after reopening, isolation and cascade deletion. |
| `presentation/agents/AgentsViewModelTest.kt` | Exercises both ViewModels, disconnected creation, provider selection, duplicate submissions, blanks, dialog cancellation, deletion, error recovery and saving drafts after retry. |

The wallet tests replace the main dispatcher with a test dispatcher and advance
queued work with `runCurrent()`. This exposes the state before and after a
suspending operation without sleeping. The tests reset the dispatcher afterward.

### Interview questions

**Why use a single activity?** The three tabs share window configuration,
navigation and theme. Activity-scoped ViewModels can outlive individual
destinations. Moving state into a shorter scope would change when it resets.

**Why keep the address draft in Compose?** It belongs to one editing session.
Incoming page progress and redirects should not replace text under the cursor.

**Why are a selected account and an authenticated account different?** Selection
is local presentation state. Authentication would require independently
verified identity, and website access would require a separate grant. Neither
is created by the demo.

**Why use a sealed panel type?** A single value makes the provider picker,
account manager, site sheet and confirmation mutually exclusive. The
confirmation carries the provider to remove, avoiding ambiguity if another
account is selected.

**What should retry do after a failed write?** Reload the latest snapshot.
Blindly repeating a mutation could apply it twice if the first request
completed before its response failed.

**How would you investigate an animation performance issue?** First check
which composables recompose. Keep phase reads in drawing, then measure frame
times on a physical device. A JVM test alone cannot prove smooth rendering.

**Why pass an ID to Chat?** A stable key fits easily in saved state. It lets
the ViewModel read current records after activity recreation. Passing an
entire conversation would duplicate data and risk the saved-state size limit.

**Why use both Flow and StateFlow?** Room returns query flows. Each ViewModel
combines their results with temporary UI choices and exposes the latest screen
state to a new collector. A database write can update both screens without
requiring one screen to call the other.

**What keeps a deleted agent from leaving orphan messages?** SQLite enforces
the foreign key with cascading deletion. A test closes and reopens the
database and checks that only the other agent’s messages remain.

**Why test a repository with Room and also use a test double?** The real
database exercises generated SQL, ordering, persistence and constraints.
A small in-memory test double allows deterministic read and write failures,
retries and duplicate-tap checks in ViewModel tests.

**How would you test draft restoration?** Recreating an activity checks
the lifetime of its retained ViewModels. A fresh process has no such objects.
Only data explicitly persisted to Room is guaranteed to survive a restart.

**What would be required for real replies?** The provider contract would need
a reviewed adapter, user consent, authorization, message roles, safe failure
handling and a clear policy for which context can leave the device. Those
decisions are deferred. The local send action only inserts a user message.

### Current limits

Agents stores only local text. Wallet is memory-only, supports one preview per
provider and has no authentication, recovery implementation or live grants.
Browser is a single WebView with the lifecycle limits described above. Native preview screens generate no AI responses. The companion can request
responses through an authorized official wallet, with user-verified desktop output and unverified Android connectivity. Unit tests do not verify physical-device WebView
behavior, keyboard interactions, accessibility services or frame timing.
See [the device checklist](README.md#device-verification-checklist).


## Phase 6 · Portfolio review

The final review adds an original geometric launcher mark with adaptive support,
removes the unused Phase 1 placeholder and prepares the project for sharing.
The README supplies a Mermaid architecture diagram and labeled UI captures.
Final verification is recorded in FINAL_VERIFICATION.md.

Companion protocol fixtures remain test-only. Live Android wallet authorization,
real provider output, physical keyboard behavior, accessibility services and
animation timing require device verification. The default demo URL now targets the deployed companion.
The export includes source, Gradle wrapper, Room schema, resources, tests,
documentation and the companion lockfile. Caches, local configuration and
signing material are excluded.

## Phase 6.1 · Cloudflare Pages preparation

The companion build now emits a Cloudflare Pages _headers file. Its CSP comes
from the same template as index.html, using LOCAL_CONNECT_SOURCES from the
official SDK. The HTTP policy additionally sets frame-ancestors 'none'.
Response headers disable MIME sniffing, referrer transmission and browser
camera, microphone and geolocation access. Cache-Control uses no-store for
this small demonstration.

Cloudflare serves static HTML, JavaScript and CSS over HTTPS. HTTPS gives
the page a secure browser context for WebCrypto. The browser downloads those
assets, then the SDK discovers the official wallet. On Android Chrome, an
explicit handoff opens TensorPass for site approval. Returning to Chrome
connects to the app on the phone's loopback ports 47760–47769. These sockets
are local to the device and carry the SDK's encrypted protocol. They do not
connect to Cloudflare's loopback.

A CSP must permit these precise ws:// sources. Adding upgrade-insecure-requests
would change the intended socket route. Meta and HTTP policies both apply,
so an extra restrictive HTTP policy can block a source allowed by the meta
policy. Generating both from one template avoids that inconsistency.

Direct Upload consumes the built website, with index.html and _headers at the
archive root. The SDK is bundled locally. No backend, private key, provider
credential or build secret is needed for this wallet route. Native preview
state and Room messages remain outside the website. Hosting does not
authenticate a user or prove that a live response works.

See companion/CLOUDFLARE.md for deployment and verification steps. Preparation
includes a production build, regression tests, asset and CSP checks, credential
scanning and archive integrity verification. Cloudflare header application,
official-wallet approval and real inference still need a deployed-origin
device check. Nothing was deployed and Android was not rebuilt in this phase.

The desktop verification above supersedes the historical Phase 5 and 6.1
verification limits. It does not establish Android connectivity. The only
native change for this update is the trusted Gradle URL property.
