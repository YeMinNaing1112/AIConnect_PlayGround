# AI Connect integration investigation

> Current verification update — The project owner reports a successful real
> ChatGPT response through https://zan-aiconnect.pages.dev/ using the official
> TensorPass AI Wallet Chrome extension on desktop. Desktop end-to-end
> connectivity is user-verified. This was not independently replayed by the
> assistant. Android Chrome handover, app authorization and live responses
> remain unverified until physical-device testing. Native Wallet and Agents
> remain preview features. The Android project now defaults to this HTTPS URL.

The remaining phase-specific results below describe the earlier implementation snapshot.


This phase uses the published `@tensorpass/aiconnect@0.1.24` package. Its npm
tarball matched the registry's SHA-512 integrity field. The package metadata
identifies source revision `3ffa613477a9fa80b58c49cf6172a3db1b0aa5fb`.
The SDK is Apache-2.0 licensed. Its LICENSE and NOTICE are copied into the web
build. The companion lockfile records the complete dependency tree.

Evidence was read from the official sources below. Documentation pages can
change independently of the pinned package.

| Source | What was inspected |
| --- | --- |
| [JavaScript quickstart](https://tensorpass.app/docs/quickstart/javascript) | Constructing one client, initial state, subscribe, connect, disconnect, session chat and streamed text. |
| [Core reference](https://tensorpass.app/docs/reference/core) | SDK exports and types. |
| [Wallet provider protocol](https://tensorpass.app/docs/protocol/wallet-provider) | Discovery events, status, authorization, chat, cancellation and link changes. |
| [Phones](https://tensorpass.app/docs/phones) | Android Chrome handoff, app browser, external browser connection, permissions and WebView limitations. |
| [Web accounts](https://tensorpass.app/docs/providers/web-accounts) | OAuth with PKCE, credential storage and sign-out. |
| [Providers](https://tensorpass.app/docs/providers) | Account sign-in and key-based choices managed by the official wallet. |
| [Security](https://tensorpass.app/docs/security) | Origin permissions and transport security. |
| [Published npm metadata](https://registry.npmjs.org/@tensorpass%2faiconnect) | Version, integrity, exports, dependencies and source revision. |
| [Pinned client source](https://github.com/tensorpass/aiconnect/blob/3ffa613477a9fa80b58c49cf6172a3db1b0aa5fb/packages/core/src/client.ts) | Discovery, state transitions, handoff and subscriptions. |
| [Pinned browser routing](https://github.com/tensorpass/aiconnect/blob/3ffa613477a9fa80b58c49cf6172a3db1b0aa5fb/packages/core/src/walletRoute.ts) | Chromium, Firefox and third-party Android WebView handling. |
| [Pinned chat types](https://github.com/tensorpass/aiconnect/blob/3ffa613477a9fa80b58c49cf6172a3db1b0aa5fb/packages/core/src/types.ts) | ProviderSession, ChatRequest, AbortSignal, onText and ChatResponse. |
| [Official web component example](https://github.com/tensorpass/aiconnect/blob/3ffa613477a9fa80b58c49cf6172a3db1b0aa5fb/examples/web-components/index.html) | A bookshop example with a custom chat element and MCP tools. |

## Supported integration methods

The SDK supports a plain JavaScript client with a custom interface, React
integration, web components, and a fetch adapter for existing AI SDKs. The
companion uses plain JavaScript and the core SDK. It needs no framework,
MCP server, backend or additional model SDK for a single text request.

The published package includes MCP client and PDF dependencies. They are
transitive SDK dependencies. No extra MCP or PDF integration was added. The
bundle uses tree shaking. It is approximately 84 KiB of JavaScript before
HTTP compression. The website quickstart mentions an older MCP package name,
so the project follows the installed package's actual exports and dependencies.

## Platform findings

| Environment | Officially documented route | What this prototype does |
| --- | --- | --- |
| Desktop Chrome-family browser | AI Wallet extension | Uses SDK discovery and prompts for wallet approval. |
| Desktop or Android Firefox | AI Wallet extension from Firefox Add-ons | Offers the SDK's installation route if absent. |
| Android Chrome-family browser | Official TensorPass app, via `handOverToApp()` | Offers Use TensorPass. Follows `localAccess` and its changes. |
| Official TensorPass browser | App provides `window.aiwallet`, host `app` | SDK can discover that provider if the page is opened there. |
| Third-party Android WebView | No automatic wallet provider | Shows unsupported guidance. Native sheet opens the configured page in Chrome. |
| iOS Safari with TensorPass | Safari extension | Uses the SDK's discovery and installation guidance. iOS device behavior was not tested. |

The existing Android WebView is a third-party view. Its enabled JavaScript
does not supply the official wallet or confer access to its accounts. This
phase installs no native bridge, intercepts no wallet protocol, and implements
no replacement for TensorPass authentication.

In supported Android Chrome environments, the documented flow opens the
official app. The app can offer to open the page itself or keep it in Chrome.
For the latter, the SDK connects through the device's loopback WebSocket
ports 47760–47769. A browser permission may be required. A denied
`localAccess` state instructs the user to allow Apps on device in site settings.

The SDK owns the app intent, session and cryptography. The native prototype
only launches Chrome with the configured HTTPS page URL. No custom deep-link
scheme or local network protocol is implemented in Kotlin.

## Discovery and authorization

Constructing `AiConnect` starts discovery. The published provider code looks
for `window.aiwallet`, listens for `aiwallet:announce`, and dispatches
`aiwallet:request`. It waits 300 ms before concluding that an injected wallet
is absent. A late announcement or a completed Android handoff can still
establish a connection.

The initial render reads `client.state`. `subscribe` reports changes and does
not replay that initial value. A discovered wallet receives a status request.
A previously approved origin can already be connected. On a new origin,
`connect()` asks the wallet for approval. Refusals and closed approval windows
must remain errors, even when the app has demo accounts.

`disconnect()` removes the site's wallet approval. Link changes report
locking, account changes or revocation. The companion cancels and clears the
current answer and prompt when an active session changes.

## Chat and streaming

The text-only API is `state.session.chat({ messages, onText, signal })`.
`onText` carries incremental text, and the resolved response contains the
final assistant message, finish reason and model. `AbortController` supplies
the documented cancellation signal. The companion also ignores events from a
request that was stopped or replaced, covering delayed provider callbacks.

The broader SDK offers `runConversation` for tool loops, `finalAnswer` for the
last answer, and a fetch adapter for other AI SDKs. None is required by this
single-question demonstration. Each Send submits one explicitly entered
question. Native Room records and earlier web prompts are never appended.

## Authentication choices and security limits

The official wallet manages account sign-in, plan accounts and API-key
providers. This companion only requests site approval through that wallet.

The SDK also documents browser-based OpenRouter and TensorPass sign-in.
OpenRouter can be offered without a site key. TensorPass web sign-in needs
a site key. These flows use OAuth 2 with PKCE and store account credentials in
the website origin's localStorage. The companion provides no sign-in button,
site key, callback handler or credential input. Use a dedicated origin to avoid
inheriting an unrelated web-account session. An existing such session is
explicitly rejected for sending.

Wallet credentials are not exposed to the page through the wallet protocol.
The Android local transport does store SDK session material in sessionStorage.
The published `localSession.js` stores a serialized JWK, even though imported
WebCrypto keys are nonextractable during use. Do not interpret the documentation's
nonextractability wording as making this origin safe against script injection.

The CSP permits only bundled scripts and styles, and the ten SDK-exported
loopback WebSocket sources. It has no wildcard network destination. The SDK
encrypts the local transport. This does not require relaxing native WebView
cleartext policy, mixed content rules or certificate checks. SDK 0.1.24 includes
a compatibility path for the older local handshake. This prototype relies on
the SDK implementation and has not independently audited its cryptography.

There is no telemetry key, CDN script, analytics, credential collection,
browser transcript persistence or application request logging. Output is
inserted as text. It cannot become executable provider-supplied HTML.

## Verification boundaries

The web tests run the published SDK in headless Chromium on loopback HTTP, a
browser-recognized secure development context. Discovery with no installed
wallet is exercised directly. Android routing uses supplied user-agent signals.
Permission transitions use a simulated Permissions API object. Authorized
chat, streaming, refusals and cancellation use a test-only provider fixture.

These checks prove local integration behavior. They do not prove an Android
app handoff, official wallet authorization or a live provider response. Those
need a compatible physical device, official TensorPass wallet, authorized
account and trusted HTTPS origin. None was available as a complete live test
setup in this phase.
