# AIConnectPlayground

> Current verification update — The project owner reports a successful real
> ChatGPT response through https://zan-aiconnect.pages.dev/ using the official
> TensorPass AI Wallet Chrome extension on desktop. Desktop end-to-end
> connectivity is user-verified. This was not independently replayed by the
> assistant. Android Chrome handover, app authorization and live responses
> remain unverified until physical-device testing. Native Wallet and Agents
> remain preview features. The Android project now defaults to this HTTPS URL.


An unofficial Android portfolio prototype for an AI account wallet. Agents keeps
local conversations, Browser loads live websites and AI Wallet runs in **Demo Mode**.
The Phase 5 companion uses the official AI Connect web SDK. Native Agents and
Wallet keep their preview behavior. Desktop ChatGPT responses are user-verified; Android connectivity remains unverified. See [LEARNING.md](LEARNING.md) for the design and interview guide.

## Build and test

Open the folder containing `settings.gradle` in Android Studio with JDK 17,
Android SDK platform 35, SDK Build Tools 34.0.0 and Platform Tools installed.
The Gradle project is still named `TensorPass` and its Android application ID is
`dev.portfolio.tensorpass`.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On Windows use `gradlew.bat`. The debug APK is written to
`app/build/outputs/apk/debug/app-debug.apk`. Use Android 7.0 (API 24) or later
with an up-to-date Android System WebView.

Room repository tests run on the JVM with Robolectric. The first test run needs
network access to download the Android 14 test runtime.

## Agents · Local preview

Type a description or pick one of the dinner, contract or Hebrew templates.
Edit the suggestion and press the arrow to create an agent and open its chat.
The arrow in Chat saves your message on this device. **AI replies are unavailable.**
Use Back to return to the list. The plus beside Agents brings the templates back.
Open a card’s three-dot menu to rename the agent or delete it and its messages.
Deletion requires confirmation.

Tap the provider name or the composer icon to switch between the demo accounts
in Wallet. The profile button opens preview information and a link to Wallet.
A card records the demo provider chosen when it was created. Changing the
selection or disconnecting Wallet leaves existing messages in place. Local
creation and chat also work without a selected provider.

Room keeps agents and sent messages across app restarts. Drafts survive rotation
while their destination remains active. Data is stored in the app’s private
database without additional encryption and excluded from Android database backups.
Use sample text only. Never enter secrets, credentials or sensitive documents.

## AI Connect web demonstration

The `companion/` folder contains a bundled web app using
`@tensorpass/aiconnect@0.1.24`. It discovers the official wallet, connects,
disconnects, submits a question, streams responses and supports cancellation.

```sh
cd companion
npm ci --ignore-scripts
npm start
```

Open `http://127.0.0.1:4173/` in a desktop browser with the official AI Wallet
extension for a local test. Without a wallet, the expected result is the
missing-wallet explanation. The web app contains no demo response generator.

Android Browser now includes **AI Connect demo**. Its sheet offers Chrome and
the existing Browser when a trusted HTTPS endpoint is configured. The default
build opens https://zan-aiconnect.pages.dev/.

```sh
./gradlew :app:assembleDebug -PaiConnectDemoUrl=https://your-trusted-host.example/
```

Replace the placeholder address with your own trusted endpoint. The configuration
accepts only HTTPS without credentials, a query or a fragment. In Chrome, the
web page's **Use TensorPass** action uses the SDK's documented handoff to the
official app. It requires user approval and may require Chrome's Apps on device
permission. Our WebView cannot authorize a site through the native preview Wallet.

Native data never enters the companion. Only a question explicitly submitted
on the web page is sent to the selected official wallet and its provider.
See [companion setup and testing](companion/README.md) and
[the source investigation](docs/AI_CONNECT_INVESTIGATION.md).
The [Phase 5 report](docs/PHASE5_REPORT.md) records verification and limitations.

## AI Wallet · Demo Mode

Open Wallet to see a local ChatGPT preview with no approved websites. Tap Add to
choose ChatGPT, Claude, Gemini or OpenRouter. Each provider has one demo account.
Select a card to change the default, or use Manage to select or remove an account.
Removal requires confirmation and clears that account’s sample approvals.

Tap Approved websites to toggle reserved `.example` sites for the selected demo.
These switches do not grant access to any website or affect the Browser. The
activity's WalletViewModel owns an in-memory repository through Hilt. Tab changes
and configuration changes keep its state. A new ViewModel starts a fresh demo.
The backup card is informational. No real account details or recovery data are
requested. Provider icons are adapted from LobeHub Icons under the
[MIT license](app/src/main/assets/lobehub-icons-license.txt).

## Browser

Open Browser to load [TensorPass](https://tensorpass.app/) in a single WebView.
The page is served by the live website and may change independently of the app.
Tap the address to select and edit the full URL. Press Go to open a website or
send a query to DuckDuckGo. The arrow buttons move through page history. The
reload button changes to Stop during loading. Android Back closes address editing,
then goes back through page history before falling through to app navigation.

## Architecture

- One activity hosts the existing Material 3 dark theme, bottom bar and Navigation
  Compose graph. The selected tab follows the navigation back stack.
- Each Agents or Chat destination owns a Hilt ViewModel and exposes a read-only
  `StateFlow`. The two screens use the same Room repository and the activity’s
  existing WalletViewModel. The future AI provider interface has no implementation.
- `PreviewViewModel` owns the dismissible notice on Agents.
  Hilt also creates `BrowserViewModel`, which publishes read-only `StateFlow`
  updates for URL, title, progress, history controls and errors. The editor keeps
  its draft local so redirects cannot overwrite edits.
- The plain Kotlin `domain/BrowserAddress.kt` handles URL and search input.
  `presentation/browser` contains the screen, UI components, state and WebView
  integration. JUnit and coroutine test utilities are test-only.
- The Compose shell owns one lazy `BrowserSession` above the navigation graph.
  The Browser destination attaches its WebView through `AndroidView` and pauses
  it when inactive. Returning to Browser reuses the live page and history.
  Disposing the shell destroys the WebView. Activity recreation reloads the
  last URL from the ViewModel. In-page state and history are scoped to the
  current activity instance. Process death resets the browser to its home page.

### Web security and boundaries

Typed HTTP addresses are upgraded to HTTPS. The app blocks cleartext traffic,
mixed content, local file and content access, third-party cookies and non-HTTPS
top-level links. Certificate failures are always cancelled. Retry repeats the
request under the same security policy. JavaScript is enabled for web pages,
with no native JavaScript bridge. Form saving and WebView autofill are disabled.
The app does not capture credentials or persist a browsing history database.
Standard WebView cache and first-party cookies can still persist between visits.
Use test data only. Search terms are sent to DuckDuckGo on submission.

## Device verification checklist

1. Launch in system light and dark modes. Confirm the dark Agents screen, notice
   dismissal and bottom navigation.
2. Open Browser. Check the live page, title, full address on tap and load progress.
   Edit while the page loads. Confirm the keyboard leaves the editor visible.
3. Try a domain, a query with punctuation, an HTTPS site and a disallowed
   `file:` URL. Check the Go key, cancel button and Android Back.
4. Follow a link and scroll. Switch to Wallet and back. Confirm the scroll
   position, history, Back and Forward controls, then exercise system Back.
5. Stop a slow request and reload. Try a new address offline, reconnect and
   tap Retry. Check that a site with an invalid certificate cannot be opened.
6. Rotate, background and resume. Check that the browser reloads its current
   URL on rotation and the app handles the keyboard and system bars correctly.
7. In Wallet, add all four providers and scroll the selector. Approve a sample
   site for only one provider. Verify that switching providers, tabs and
   rotating preserves each provider’s approvals.
8. Cancel a removal, then confirm it. Remove all accounts, add one again and
   check that the removed account’s approvals have been cleared.
9. Select a template, edit it, rotate with the keyboard open and create the agent.
   Send a local message and check that only your own words appear. Repeat with
   another agent and make sure their histories stay separate.
10. Change demo providers from Agents. Check the new selection in Wallet.
    Remove the last account and create a local conversation while disconnected.
11. Reopen the app, verify history, rename an agent, cancel deletion, then
    confirm deletion. Check that the other conversation remains available.
12. In Browser, open AI Connect demo. Without configuration, confirm it explains
    the missing HTTPS address. With a trusted endpoint, verify View page in
    Browser and Open in Chrome. The latter must open only the configured URL.
13. On a device with the official wallet, approve the site in TensorPass and
    explicitly send a sample question from Chrome. Check streamed text, Stop,
    disconnect, approval denial, locking and reconnecting after app backgrounding.
    This end-to-end device flow remains unverified in the current environment.

## Architecture

```mermaid
flowchart TD
    UI[Compose screens] --> VM[Hilt ViewModels / StateFlow]
    VM --> R[Repository interfaces]
    R --> DB[Room agents and messages]
    R --> DEMO[In-memory demo Wallet]
    UI --> WV[Lifecycle-owned WebView]
    UI --> CH[Chrome / configured HTTPS companion]
    CH --> SDK[Official AI Connect SDK]
    SDK --> W[Official wallet authorization]
    W --> AI[AI provider]
```

The stack is Kotlin, Jetpack Compose, Material 3, Navigation Compose, Hilt,
StateFlow and Room. The companion uses JavaScript, esbuild and the official
TensorPass SDK.

## Portfolio scope

Built as an Android engineering portfolio exercise inspired by TensorPass.
This unofficial prototype is not affiliated with or endorsed by TensorPass.
The launcher mark is an original geometric A and cyan spark.

Browser loads real websites. Agents persists locally authored messages.
Native Wallet connections and website approvals are demonstrations.
The companion uses the real SDK. The project owner verified desktop wallet
authorization and a real ChatGPT response. Android responses remain unverified.

## Screenshots

These captures show the actual UI rendered by Robolectric and local Chromium.
They exclude Android system bars and do not prove physical-device behavior.

![Agents](docs/screenshots/agents.png)
![AI Connect companion without a wallet](docs/screenshots/companion.png)

## Future improvements

Device testing, accessibility and large-font testing, a reviewed production
HTTPS deployment, verified live wallet authorization, and a supported native
integration are future work. Database migrations will be needed when the
schema evolves. Draft persistence across process death is also deferred.

See [final verification](FINAL_VERIFICATION.md) for measured test results and
the security review.

## Final verification results

| Check | Result |
| --- | --- |
| Clean Gradle build | Passed, 65 tasks executed |
| Android tests | 34 passed |
| Companion browser tests | 7 passed |
| Available Robolectric UI scenarios | 3 passed |
| Lint | 0 errors, 1 existing kapt-to-KSP recommendation |
| Debug APK signature | Verified |
| Final archive | 91 files, ZIP integrity verified |

The UI scenarios cover agent creation, message persistence, rename and deletion,
Wallet controls, configuration recreation and AI Connect navigation. Web tests
use the published SDK with test-only wallet fixtures for authorized responses.
Desktop AI output is user-verified. Android connectivity and physical-device behavior remain unverified.
