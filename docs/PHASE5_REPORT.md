# Phase 5 implementation and verification report

> Current verification update — The project owner reports a successful real
> ChatGPT response through https://zan-aiconnect.pages.dev/ using the official
> TensorPass AI Wallet Chrome extension on desktop. Desktop end-to-end
> connectivity is user-verified. This was not independently replayed by the
> assistant. Android Chrome handover, app authorization and live responses
> remain unverified until physical-device testing. Native Wallet and Agents
> remain preview features. The Android project now defaults to this HTTPS URL.

The remaining phase-specific results below describe the earlier implementation snapshot.


The companion now uses the official published AI Connect SDK. The Android
Browser provides an entry to the configured HTTPS demo and an explicit Chrome
action. A live official-wallet connection and a real model response remain
unverified. All work is local. Nothing was deployed, no archive was exported,
and Phase 6 was not started.

## Implemented behavior

- Wallet discovery through AiConnect, initial state rendering and subscriptions.
- User-initiated connection, wallet approval status and disconnect.
- Text input, streamed onText events and final assistant text.
- Loading indicators, Stop, safe error messages and explicit retry.
- Cancellation when leaving the page or changing the active session.
- No prior prompts or native Room records included in a request.
- Android Chrome handoff through the SDK's handOverToApp method.
- Denied local network permission guidance and permission-change handling.
- Unsupported third-party WebView guidance.
- Native Browser sheet with Open in Chrome and View page in Browser.
- Build-time trusted HTTPS configuration through aiConnectDemoUrl.
- Missing-Chrome handling and an unconfigured state for the default APK.

The SDK is pinned at 0.1.24. Its source revision, published integrity, supported
methods and documented authentication paths are recorded in
[AI_CONNECT_INVESTIGATION.md](AI_CONNECT_INVESTIGATION.md).
The guide also records why web-account OAuth is deferred. That optional SDK
route stores account credentials in the website's browser storage.

## Architecture decisions

The web application owns the actual SDK state. The Android entry has no
connection repository or native SDK adapter. It sends Chrome only the fixed,
validated URL. Native Agents, Wallet, Hilt, StateFlow and Room continue using
their previous implementation.

The companion uses plain JavaScript and esbuild. The runtime dependency is
the official SDK with its transitive packages. Playwright Core is test-only.
The page sends a single explicitly submitted question per request. This keeps
native conversation history outside the web authorization boundary.

The default URL is intentionally empty because external hosting is deferred.
The default APK can demonstrate the entry and configuration explanation.
A configured build is required to open the companion from Android. Do not
interpret a configured URL or a successful launch as evidence of authorization.

## Verification results

| Check | Result and scope |
| --- | --- |
| Existing project before edits | Android tests, lint and debug build passed. |
| Web build | Passed with pinned SDK. Bundled JavaScript is approximately 84 KiB. |
| Web browser tests | 7 passed, none skipped. |
| Android unit tests | 34 passed, including all 30 previous tests and 4 new URL/launch tests. |
| Android debug build | Passed. APK signature verification passed. |
| Android lint | Zero errors, two existing warnings. |
| Native entry UI | Robolectric API 34 checks passed for unconfigured and configured builds. |
| Real wallet authorization | Unverified. |
| Real AI response | Unverified. |
| External deployment | Not performed. |

The four new Android tests cover acceptable HTTPS endpoints, ambiguous or
credential-bearing URLs, the explicit Chrome intent without attached native
data, and a missing Chrome app. The two lint warnings concern the existing
launcher icon and the existing Room kapt setup. The compiler also reports its
kapt language fallback and processor-option warnings.

The seven web tests are deliberately described by what they prove.

1. The published SDK in real Chromium, without an extension, reaches noWallet.
   Input remains disabled and the page fits a narrow viewport.
2. Android Chromium browser signals select the official app handoff route.
3. Android WebView browser signals produce unsupported-environment guidance.
4. A query or fragment prevents handoff and submission.
5. A simulated permission object exercises blocked and subsequently granted
   loopback access.
6. A test wallet arriving late exercises discovery, approval, streamed deltas,
   final text, safe text rendering, one-question requests and disconnect.
7. A test wallet exercises denial, retry, provider failure, Stop, ignored late
   callbacks and revocation.

The two wallet fixtures exist only in the test file. They do not enter the
production bundle. Their text is test data and provides no evidence of a real
AI response. Browser identification tests use supplied user-agent signals,
so they do not verify an Android operating system or official app.

Separate temporary native UI checks opened the Browser tab and its sheet,
verified the unconfigured message, compiled a sample HTTPS configuration,
captured the Chrome intent and verified that View page in Browser loads the
same URL into the existing WebView. The sample .example domain was only a
test fixture. It is absent from the default APK's configuration.

## Preserved implementation

Five existing files changed. All other 63 baseline files match their original
checksums. No existing files were removed. Agents, Wallet, their repositories,
Room schema, navigation, theme and prior tests are unchanged. BrowserScreen
adds the entry. BrowserSession, its lifecycle and SSL handling are unchanged.

## Setup

[The companion README](../companion/README.md) provides local npm commands,
browser-test setup, optional local TLS and Android URL configuration. The
root README links to it. LEARNING.md now explains all five phases, the SDK
boundary, authorization, cancellation, security, state lifetime, responsibilities
and interview questions.

A live device test requires a reachable HTTPS origin with a valid trusted
certificate, compatible Chrome, the official TensorPass app and an authorized
AI account. No physical Android device or emulator was available. App handoff,
browser permission prompts, official wallet approval, live streaming, upgrade
installation and real keyboard behavior remain unverified.

The project's debug APK is at
`app/build/outputs/apk/debug/app-debug.apk`. Its AI_CONNECT_DEMO_URL is empty.

APK SHA-256 is `91dec395007caee1df4213b4dea8eef6b14e61498eb10a0314503932cba2031b`.

## Modified files

- `.gitignore`
- `LEARNING.md`
- `README.md`
- `app/build.gradle`
- `app/src/main/java/dev/portfolio/tensorpass/presentation/browser/BrowserScreen.kt`

## Added files

- `app/src/main/java/dev/portfolio/tensorpass/domain/AiConnectDemoUrl.kt`
- `app/src/main/java/dev/portfolio/tensorpass/presentation/aiconnect/AiConnectEntry.kt`
- `app/src/main/res/values/aiconnect_strings.xml`
- `app/src/test/java/dev/portfolio/tensorpass/domain/AiConnectDemoUrlTest.kt`
- `app/src/test/java/dev/portfolio/tensorpass/presentation/aiconnect/ChromeLaunchTest.kt`
- `companion/README.md`
- `companion/build.mjs`
- `companion/package-lock.json`
- `companion/package.json`
- `companion/serve.mjs`
- `companion/src/index.html`
- `companion/src/main.js`
- `companion/src/style.css`
- `companion/test/companion.test.mjs`
- `docs/AI_CONNECT_INVESTIGATION.md`
- `docs/PHASE5_REPORT.md`

