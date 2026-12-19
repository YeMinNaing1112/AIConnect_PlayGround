# AI Connect companion

> Current verification update — The project owner reports a successful real
> ChatGPT response through https://zan-aiconnect.pages.dev/ using the official
> TensorPass AI Wallet Chrome extension on desktop. Desktop end-to-end
> connectivity is user-verified. This was not independently replayed by the
> assistant. Android Chrome handover, app authorization and live responses
> remain unverified until physical-device testing. Native Wallet and Agents
> remain preview features. The Android project now defaults to this HTTPS URL.


A local web demonstration using `@tensorpass/aiconnect@0.1.24`. It discovers
the official wallet, requests site approval, sends one text question and
renders streamed and final text. It also disconnects, cancels and reports
errors. The native Agents and Wallet remain preview features.

## Run locally

Use Node 22.19 or newer and npm. Run these commands from this directory.

```sh
npm ci --ignore-scripts
npm start
```

Open `http://127.0.0.1:4173/` in a desktop browser. The server listens only
on loopback. The official desktop extension can inject its wallet on localhost
and 127.0.0.1. Install and configure the wallet through its official interface,
then connect and explicitly send a test question. Without it, the expected
result is No wallet detected.

The first npm installation needs network access. The lockfile pins the
dependency graph. The build emits only the web application and SDK attribution
into `dist/`. It includes no test wallet. Production scripts do not import
test files.

## Test

Install a Playwright-compatible Chromium separately if needed. A system Chrome
or Chromium executable can be supplied through CHROME_BIN.

```sh
CHROME_BIN=/usr/bin/chromium npm test
```

On a machine using Playwright's browser cache, install its Chromium and run
`npm test` with CHROME_BIN unset. The seven tests distinguish ordinary SDK
discovery and browser routing from test fixtures for an approved wallet,
provider responses and permission changes. No test uses a paid account or
calls a real model. A fresh browser context and a loopback server are used
for each run. Nonlocal HTTP requests fail the test.

## HTTPS and Android

No external deployment is included. For an Android test, provide a trusted
HTTPS origin serving the contents of dist. The same hostname, port and path
must work in Chrome on the Android device. Use a dedicated origin.

The local server also accepts a certificate and matching private key, provided
as files outside the repository. The certificate must already be trusted by
the client and valid for the chosen hostname.

```sh
TLS_CERT=/path/to/certificate.pem TLS_KEY=/path/to/private.key PORT=8443 node serve.mjs
```

It still binds only to 127.0.0.1. A developer with a USB-connected test device
can use `adb reverse tcp:8443 tcp:8443` to reach this local service through the
device's loopback. Certificate trust and hostname validation still apply.
Android Chrome's wallet handoff with this setup remains unverified. Do not
disable SSL validation, change the WebView policy or add a certificate bypass
to make a development certificate work.

From the Android project root, configure the endpoint when building.

```sh
./gradlew :app:assembleDebug -PaiConnectDemoUrl=https://your-trusted-host.example/
```

Replace the example with your actual trusted address. An equivalent project
Gradle property is `aiConnectDemoUrl=https://your-trusted-host.example/`.
Do not put credentials, a query string or a fragment in this URL. An unset or
invalid value displays the unconfigured message and launches nothing.

Open Browser → AI Connect demo → Open in Chrome. On the web page, tap Use
TensorPass, authorize the site in the official app and return to Chrome.
Allow Apps on device if Chrome requests it. There is no automatic message
submission. The official wallet and a usable AI account are prerequisites.

View page in Browser loads the same URL into the existing WebView. It should
display the unsupported-environment explanation. That WebView cannot use our
native demo Wallet to grant access.

A future HTTPS server must preserve the CSP from index.html and apply
`Content-Security-Policy: frame-ancestors 'none'`,
`Referrer-Policy: no-referrer` and
`X-Content-Type-Options: nosniff` as response headers. The included loopback
server sets them. The policy's specific local socket ports come from the SDK's
`LOCAL_CONNECT_SOURCES` export. Do not replace them with a wildcard or apply
`upgrade-insecure-requests` to the SDK's documented loopback socket route.

## Privacy

Send transmits only the entered question to the connected wallet and its
provider. Previous web requests and native saved conversations are excluded.
The page holds input and output in memory. Clear removes the visible answer.
A session change clears the prompt and answer. Stop requests cancellation,
which cannot retract text the provider already received.

SDK transport sessions may survive a page reload in sessionStorage. Disconnect
revokes the site's approval. The official app also provides controls to end
its session. The prototype neither implements nor stores a native wallet.

See [the investigation](../docs/AI_CONNECT_INVESTIGATION.md) for evidence,
authentication alternatives, limitations and SDK version details.
