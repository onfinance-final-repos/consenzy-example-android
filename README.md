# Consenzy example: Android (Kotlin, Jetpack Compose)

An example Android app for the **Consenzy** DPDP Act consent SDK (`in.onfinance:consenzy-android`), built as a
realistic retail-finance app: sign-in, a home screen with balances and activity, offers, a privacy centre and a
profile. DPDP consent is woven in where a real app would ask for it. The banking content (balances, transactions,
offers) is fake and lives in the app; consent, preferences and rights requests go to Consenzy through the SDK. The app
is themed to the organisation it is connected to (`GET /organization` → name and regulated-entity type: Bank, NBFC,
Insurer, AMC or Payments). The React Native, Flutter and iOS example apps follow the same design.

It runs with **zero setup** in its in-app demo mode, and can also talk to the shared
[example session server](https://github.com/never2average/consenzy-example-session-server), in that server's demo mode
or against a real Consenzy organisation.

[![CI](https://github.com/never2average/consenzy-example-android/actions/workflows/ci.yml/badge.svg)](https://github.com/never2average/consenzy-example-android/actions/workflows/ci.yml)

## Screens

| Screen | What it shows | Source |
|---|---|---|
| Sign-in | The organisation's logo, name and tagline; "Log in as" one of the demo customers. A minor asks whether the child (`data_principal`) or a parent / guardian (`guardian`) is signing in. The gear opens **Developer settings**: In-app demo / Session server and the server URL. | [`SignInScreen.kt`](app/src/main/kotlin/com/example/consenzy/ui/signin/SignInScreen.kt) |
| Open an account | Session server mode only: name, +91 mobile, optional email and preferred language, checked on the device with the server's rules, then `POST /signup` and sign-in as the new customer, straight into the privacy choices. | [`SignUpScreen.kt`](app/src/main/kotlin/com/example/consenzy/ui/signup/SignUpScreen.kt) |
| Your privacy choices | Shown after sign-in while `listConsents()` is empty. `currentNotice(language)` in English or Hindi, one card per purpose with its data categories and retention, every switch off by default; `giveConsent(notice.id, purposeIds)` or Not now. A child's own session sees the s.9 guardian message instead; a guardian session gives consent for the child. | [`PrivacyChoicesScreen.kt`](app/src/main/kotlin/com/example/consenzy/ui/firstrun/PrivacyChoicesScreen.kt) |
| Home | Greeting, balance card, quick actions and recent activity (fake). When **your backend**'s consent check for `marketing` (`POST /consent-check`) says no, an offers nudge records consent for `marketing` only. | [`HomeScreen.kt`](app/src/main/kotlin/com/example/consenzy/ui/home/HomeScreen.kt) |
| Offers | Offers only while the backend check allows `marketing`, with the ledger hash as evidence; otherwise a locked state with "Turn on offers". A failed check keeps offers off. | [`OffersScreen.kt`](app/src/main/kotlin/com/example/consenzy/ui/offers/OffersScreen.kt) |
| Privacy | The notice (with language control), a switch per purpose (`giveConsent` / `withdrawConsent(id, reason)` behind a confirmation), the five rights as forms (`fileDataRequest`: access, correction, erasure, grievance, nomination) and "My requests" with status (`listDataRequests()`), including the request that arrived on WhatsApp. | [`PrivacyScreen.kt`](app/src/main/kotlin/com/example/consenzy/ui/privacy/PrivacyScreen.kt) |
| Profile | Who is signed in, Privacy centre, Help and support, Session details (mode, URLs, `acting_as`, capabilities, expiry) and Log out (`ConsentSession.logout()` revokes the `cps_` token). | [`ProfileScreen.kt`](app/src/main/kotlin/com/example/consenzy/ui/profile/ProfileScreen.kt) |

Supporting code:

| What | Source |
|---|---|
| Every SDK call the screens make, in small objects (consent collection, the backend check, preferences, rights requests, guardian consent) | [`journeys/`](app/src/main/kotlin/com/example/consenzy/journeys) |
| Session / token provider: mint a `cps_` session through the backend, build `ConsentSession` with a `sessionProvider` that returns a fresh token each time | [`session/ConsenzySessions.kt`](app/src/main/kotlin/com/example/consenzy/session/ConsenzySessions.kt) |
| The backend contract (`POST /session`, `POST /consent-check`, `GET /demo-customers`, `GET /organization`, `POST /signup`) | [`session/SessionBackend.kt`](app/src/main/kotlin/com/example/consenzy/session/SessionBackend.kt) |
| Session server client | [`session/SessionServerBackend.kt`](app/src/main/kotlin/com/example/consenzy/session/SessionServerBackend.kt) |
| Branding per organisation type, INR formatting, the fake banking content | [`brand/`](app/src/main/kotlin/com/example/consenzy/brand), [`format/`](app/src/main/kotlin/com/example/consenzy/format), [`content/`](app/src/main/kotlin/com/example/consenzy/content) |
| In-app demo (demo only): fake transport, in-memory store, local "backend", fixtures | [`demo/`](app/src/main/kotlin/com/example/consenzy/demo), [`assets/demo-fixtures.json`](app/src/main/assets/demo-fixtures.json) |
| Tests | [`app/src/test/`](app/src/test/kotlin/com/example/consenzy) |

Every call to the session server carries `X-Consenzy-App: android`. A session server with a key for this app (its `app_keys`) mints with it, so sessions, consents and rights requests from this app record its registered Consenzy application; without one the organisation's key is used.

Stable test tags (exposed as resource ids for UI Automator / Appium): `customer-row-<external_ref>`,
`minor-continue-child`, `minor-continue-guardian`, `consent-switch-<purpose code>`, `allow-selected`, `not-now`,
`turn-on-offers`, `privacy-switch-<purpose code>`, `rights-row-<access|correction|erasure|grievance|nomination>`, and
`tab-home`, `tab-offers`, `tab-privacy`, `tab-profile`.

## Run it

Requirements: Android Studio (Ladybug or later) or the Android SDK command-line tools, and JDK 17.

### 1. In-app demo (default, zero setup)

Open the project in Android Studio and run the `app` configuration, or:

```bash
./gradlew installDebug
```

The app starts in **In-app demo** mode unless a session server URL was given at build time. Sign in as a demo
customer and use the app. Nothing leaves the device: an OkHttp
[`DemoInterceptor`](app/src/main/kotlin/com/example/consenzy/demo/DemoInterceptor.kt) is passed to the SDK through
`ConsentSessionOptions(okHttpClient = …)` and answers `/v1/me/*` from synthetic data, so the **real** SDK code runs
(`cps_` token checks, JSON, Idempotency-Key, retries, 401 refresh, error parsing) and only the bytes on the wire are
fake. The demo data ([`demo-fixtures.json`](app/src/main/assets/demo-fixtures.json)) is an unchanged copy of the
session server's `src/fixtures.json`, and [`DemoStore.kt`](app/src/main/kotlin/com/example/consenzy/demo/DemoStore.kt)
ports its `src/mock.js`: notices in English and Hindi with English fallback, grant with supersede and Idempotency-Key
replay, withdrawal, rights requests with validation and a status that moves from `received` to `in_progress` (20 s)
to `completed` (60 s), the guardian rule, capabilities and logout. Demo data lives in memory until the app process ends.

### 2. Session server in demo mode

Run the [example session server](https://github.com/never2average/consenzy-example-session-server) on your machine:

```bash
git clone https://github.com/never2average/consenzy-example-session-server
cd consenzy-example-session-server
npm ci && npm start          # demo mode on http://localhost:8787
```

Then open **Developer settings** (the gear on the sign-in screen), pick **Session server** and Connect. The app calls
`http://10.0.2.2:8787` (the host machine as seen from the
Android emulator) for `POST /session` and `POST /consent-check`, and gives the SDK the `base_url` the server returns.
In demo mode that is the server itself, which serves its own mock of `/v1/me`.

To use another URL (a physical device on your network, or a deployed backend), build with it; the app then starts in
Session server mode. You can also change the URL at runtime in Developer settings.

```bash
./gradlew installDebug -PconsenzySessionServerUrl=http://192.168.1.20:8787
```

A multi-organisation session server serves each organisation under `/o/<slug>`; give that URL and the app brands
itself from `GET /o/<slug>/organization`.

Plain `http://` is only for this local development setup. Debug builds include a
[network security config](app/src/debug/res/xml/network_security_config.xml) that allows cleartext to `10.0.2.2`,
`localhost` and `127.0.0.1` only, and the app sets `ConsentSessionOptions(allowCleartext = true)` only in debug builds
when the base URL is `http://`. Add your LAN address to that file if you use a physical device. Release builds are
HTTPS-only.

### 3. A real Consenzy organisation (session server in live mode)

The app does not change. Point the session server at your organisation:

1. In the Consenzy portal, register the app under **Configuration → Applications** and issue an API key for the
   session server under **Settings → API Keys** with the `sessions:mint`, `consents:check`, `consents:write`, `requests:read`, `requests:write` and `config:write` scopes (a principal session gets only what its minting key holds).
2. Create principals for the external references you want to test, or set `ALLOWED_EXTERNAL_REFS` on the server.
3. Start the server in live mode (see its README):

   ```bash
   CONSENZY_MODE=live
   CONSENZY_BASE_URL=https://consenzy.onfinance.ai     # or your own deployment
   CONSENZY_API_KEY=cdm_…                             # on the server only, never in the app
   ```

`POST /session` then returns `base_url = https://consenzy.onfinance.ai` (or your deployment), and the SDK talks to
Consenzy directly over HTTPS with the short-lived `cps_` token. For the guardian journey, verify the guardian once in
Consenzy (`POST /v1/principals/{id}/guardian-verification`) and only mint `acting_as = guardian` after your backend has
authenticated the parent.

## Architecture: why there are no API keys in the app

```
app                            your backend (holds cdm_… key)        Consenzy
───                            ──────────────────────────────        ────────
sign in (your login)  ───────▶ POST /session        ───────────────▶ POST /v1/principal-sessions
                      ◀─────── cps_… token + base_url ◀─────────────
offers (marketing?)   ───────▶ POST /consent-check  ───────────────▶ POST /v1/consents/check
ConsentSession (cps_… only) ─────────────────────────────────────────▶ /v1/me/* (notice, consents, requests)
```

- **Org API keys (`cdm_…`) never ship in an app.** Anything in an APK can be extracted. An org key can mint sessions
  for any customer and check anyone's consent. The SDK refuses a `cdm_` key with `InvalidSessionTokenException`
  before any request.
- **The app holds only a short-lived principal session token (`cps_…`)**, minted by your backend after it has
  authenticated the customer. A `cps_` token can act for that one customer only, expires (15 minutes here), carries
  capabilities (`consents:write`, `requests:read`, `requests:write`) and is revoked by `logout()`.
- **`sessionProvider` must return a fresh token each time.** The SDK calls it lazily and again (once) on HTTP 401.
  [`ConsenzySessions.open`](app/src/main/kotlin/com/example/consenzy/session/ConsenzySessions.kt) hands out the token
  from sign-in once, then asks the backend for a new one.
- **Consent checks happen on the backend**, next to the processing they authorise, and the backend keeps
  `consent_id` and `ledger_hash` as evidence. The app only asks the backend whether it may show offers.
- **Guardians.** For a child or a person with disability, consent must come from a parent or lawful guardian (s.9).
  Your backend authenticates the guardian and mints `acting_as = guardian`; a session minted as the child is refused.

This example's session server takes `external_ref` from the request so you can pick demo customers. A production
backend must derive the customer from its own authenticated user instead and never trust the client to say who it is.

## Tests and CI

```bash
./gradlew assembleDebug testDebugUnitTest
```

The unit tests run the real SDK (`ConsentSession`) against the in-app demo transport:

- [`DemoTransportTest.kt`](app/src/test/kotlin/com/example/consenzy/demo/DemoTransportTest.kt): notices and language
  fallback; grant → list → withdraw; Idempotency-Key replay; supersede; filing every request type; the WhatsApp request
  and status progression with a fake clock; server-side validation errors; the guardian refusal and guardian grant;
  capability enforcement; logout and token refresh on 401; rejection of `cdm_` keys.
- [`JourneysTest.kt`](app/src/test/kotlin/com/example/consenzy/JourneysTest.kt): the SDK logic behind each screen:
  first-run rule, marketing-only consent and the backend check, privacy switches, every rights form, the minor's
  guardian refusal, guardian consent and nomination.
- [`SessionServerBackendTest.kt`](app/src/test/kotlin/com/example/consenzy/session/SessionServerBackendTest.kt): the
  session server contract against MockWebServer, including `/organization` under an `/o/<slug>` prefix, the SDK using
  the returned `base_url` and minting a fresh token after a 401.
- [`FormatTest.kt`](app/src/test/kotlin/com/example/consenzy/format/FormatTest.kt),
  [`BrandingTest.kt`](app/src/test/kotlin/com/example/consenzy/brand/BrandingTest.kt) and
  [`BankingContentTest.kt`](app/src/test/kotlin/com/example/consenzy/content/BankingContentTest.kt): INR amounts,
  names and dates, branding per organisation type, and the fake banking content per type.

[GitHub Actions](.github/workflows/ci.yml) builds the debug APK and runs the unit tests on every push to `main`, on
`v*` tags and on pull requests, and uploads the APK as a build artifact.

## Vendored SDK

The Consenzy Android SDK is not yet on Maven Central, so a copy of its source (core and Compose UI, version 0.1.0) is
vendored in [`vendor/consenzy-android/`](vendor/consenzy-android) and built as the Gradle projects `:consenzy-core` and
`:consenzy-ui` (see [`settings.gradle.kts`](settings.gradle.kts)). It is Apache-2.0 licensed, Copyright 2026
OnFinance, with its own [LICENSE](vendor/consenzy-android/LICENSE) and [NOTICE](vendor/consenzy-android/NOTICE). Once
the SDK is published, replace `implementation(project(":consenzy-ui"))` in
[`app/build.gradle.kts`](app/build.gradle.kts) with:

```kotlin
implementation("in.onfinance:consenzy-android:0.1.0")
implementation("in.onfinance:consenzy-android-ui:0.1.0")
```

and delete the vendor directory (details in [`vendor/consenzy-android/README.md`](vendor/consenzy-android/README.md)).

The package is `in.onfinance.consent`. `in` is a Kotlin keyword, so imports need backticks:
``import `in`.onfinance.consent.core.ConsentSession``.

## Licence

The example code is MIT licensed, Copyright (c) 2026 never2average (see [LICENSE](LICENSE)). The vendored SDK under
`vendor/consenzy-android/` is Apache-2.0, Copyright 2026 OnFinance. The Consenzy server, API and portal are
proprietary OnFinance software and are not part of this repository. All demo data is synthetic.
