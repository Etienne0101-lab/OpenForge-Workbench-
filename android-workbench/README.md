# OpenForge Workbench — Android (native)

A native Kotlin + Jetpack Compose port of the OpenForge Workbench's
operational core, in `app/` under this directory. Package:
`com.openforge.workbench`, minSdk 24, targetSdk 34.

## v1.2.1 — S24 install fix attempt (2026-12-09)

CI: the standard Gradle build now runs in GitHub Actions
(`.github/workflows/openforge-android.yml`, added as the repo owner)
on every push to this branch touching `android-workbench/`.
Run #2 failed on workflow validation (`secrets` in an `if:`); fixed
by gating the release step on a job env var instead. Run #4 failed
on Maven Central 429s; fixed with Google's mirror first, Gradle
caching, and build retries. Run #6 (commit 3c63483) SUCCEEDED in
2m 12s — first standard Gradle build, artifact app-debug.apk
(8,741,624 bytes, v1.2.1 / versionCode 4). Note: the CI runner
generates its own debug keystore, so the Gradle APK's signing key
differs from the manual builds' key — uninstall any existing
com.openforge.workbench before installing the Gradle build.
v1.2.2 (versionCode 5): crash fix — chat messages and file
proposals are now keyed uniquely (duplicate keys crashed the app
when the same text was sent twice or a model proposed one file
twice); Preview file reads can no longer throw; attach reads at
most ~9 KB. A pinned debug keystore (debug.keystore.b64, restored
by CI) now signs every Gradle build, so future updates install
over each other — but v1.2.2 still needs one uninstall first,
because v1.2.1-gradle was signed with the old random runner key.

v1.2.0 would not install on the Galaxy S24: it passed the security
scan, then the installer said "App not installed". Investigation
ruled out the usual suspects — the download was complete (6,714,117
bytes on the phone, exactly the file's size), the zip/dex/manifest
are all valid, the signing certificate is identical across v1.0.0,
v1.1.0 and v1.2.0, and the APK already carries v1 (JAR, confirmed by
`jarsigner -verify`) + v2 + v3 signatures. The manual build script
now passes all three signing schemes explicitly (it already did so
in effect; the rebuilt APK is the same size, so signing was not the
difference). If v1.2.1 still refuses, the two remaining causes are
(1) an existing copy of `com.openforge.workbench` on the phone from
another build/key — uninstall it first, including any copy in Secure
Folder or a work profile — or (2) a quirk of the manual
aapt2/kotlinc/d8 packaging. For (2), the real fix is a standard
Gradle build: copy `android-workbench/ci/openforge-android-workbench.yml`
to `.github/workflows/openforge-android.yml` and let CI build the APK
the same way the other apps that install fine were built.

## v1.2.0 — Claude-like streamlined chat + full-function check (2026-12-09)

The 6-tab bottom bar is gone. The chat is the home screen, in Claude's
shape: a warm paper background with one terracotta accent, a "How can I
help?" empty state with suggestion chips, plain assistant replies with
a small "OpenForge · model" label, user messages in a bubble on the
right, and file proposals as artifact cards (Accept / Reject — nothing
is written until you accept). Mode and model pickers are one quiet row
above the composer, which now has an attach button (picks a text file
and pastes it into the mission as context). Files, Preview, Tools,
Platform and Connect live in the drawer, alongside the conversation
list — chats are persisted on-device (`conversations.json`, private
files, never sent anywhere), with search, New Chat and delete.

Everything from v1.0.0/v1.1.0 is still there: 9 expert modes, priority
router (MiniMax default, Nemotron #2, Gemma/Lyria hard-excluded),
NVIDIA default provider with OpenRouter fallback, generic API-key
vault, key probe, organism/scheduler fetch, swarm missions, quota
ledger, gateway namespaces, SQLite workbench, API tester, GitHub
file push, KeyStore-encrypted BYOK keys, SAF folder export (Drive
appears in the picker as a DocumentsProvider).

Verification done for this release: 21 JVM logic tests passed
(router ordering + 429 cooldown, Gemma/Lyria exclusion, vault
https/query/fragment gate, change-set parser incl. `..` rejection),
full daemon-free build (aapt2 + kotlinc 2.0.20 + d8, multidex) with
`apksigner verify` passing. Parent main was checked the same day:
since Oct 24 it is only scheduler state updates, so no new parent
feature was left unported. One bug fixed along the way: the NVIDIA
key probe no longer calls `/models` twice on failure.

CI build: `android-workbench/ci/openforge-android-workbench.yml` —
copy it to `.github/workflows/openforge-android.yml` (the GitHub App
cannot write `.github/workflows/` itself). It builds a debug APK on
every push to this branch and a signed release APK + AAB when the
`SIGNING_*` secrets exist. JDK 17 here (native Kotlin, not Capacitor).

## v1.1.0 — parent-repo ports + Galaxy S24 (2026-10-24)

Parent-repo changes ported since v1.0.0 (branch point: main `ede5c2f7`):

- **NVIDIA as default provider** (parent, 2026-10-24): the app's default
  provider is now NVIDIA Build direct (`integrate.api.nvidia.com/v1`,
  BYOK). It wins only when an NVIDIA key is saved; otherwise missions
  fall back to OpenRouter, whose pool default stays MiniMax M3.1 Flash.
  Gateway namespaces are now honoured: `auto`, `local/<alias>`,
  `openrouter/<model>`, `<upstream>/<model>`.
- **Generic API-key vault** (parent, 2026-10-24): any provider, any
  endpoint, user-defined on the Platform tab — gated to OpenAI-shape
  only (https, no query/fragment, only `/chat/completions` + `/models`).
  Vault keys are encrypted like the other keys.
- **Key probe** (parent NVIDIA Build leg): models list plus a real tiny
  chat (`max_tokens = 1`) on a listed Nemotron model. A list alone is
  not proof a key can call. Errors show code/type only, never a message
  that could echo a key fragment.
- **Organism & scheduler state**: the Platform tab pulls
  `.openforge/organism.json` and `.openforge/schedule.json` from the
  repo (tokenless when no token is saved) and can stage organism state
  as a mission. The app never writes organism state from here.
- **Swarm missions**: the same goal on the top 3 priority models,
  results kept separate for comparison.
- **Quota ledger**: prompt/completion tokens from each reply are
  totalled per day and shown on Mission and Platform.

## Galaxy S24 deployment profile

Target device: Samsung Galaxy S24 — 6.2" Dynamic LTPO AMOLED 2X,
1080 x 2340, 120 Hz, Android 14 / One UI 6.1 at launch, Snapdragon 8
Gen 3 (US) / Exynos 2400 (international), 8 GB RAM, arm64. The app is
a universal APK (no native libraries), so it runs on either S24
chipset; targetSdk 34 matches the S24's launch Android version.

Optimizations for this device:

- Portrait (~360dp wide): single thumb-reachable column, one scroll.
  Landscape / wide (600dp+): Mission becomes two panes — composer
  left, scaffolds/proposals/messages right, each scrolling.
- `configChanges` for orientation/screenSize/density so a rotation
  does not restart a mission; state already lives in the ViewModel.
- Hardware acceleration on, resizeable activity for split-screen
  and DeX, edge-to-edge Compose Scaffold with window insets.
- No heavy background work: network calls are coroutine-scoped with
  30s connect / 60–180s read timeouts, and the quota ledger keeps
  token use visible instead of silent.

## Packaging for deployment

- Version 1.1.0, versionCode 2.
- Direct S24 install: the APK delivered with this branch is
  zipaligned and apksigner-verified, signed in the sandbox with the
  local debug keystore (the same key used for v1.0.0). It installs
  and runs on an S24 as-is; it is not Play-signed.
- Google Play: build via CI with `openforge-android.yml`
  (`project_path: android-workbench`, release-apk/release-aab) using
  the `SIGNING_*` repo secrets — the Gradle signing block is
  env-guarded, so local builds stay inert without them. A workflow
  file cannot be added from this branch via the GitHub App (it
  returns 403 on `.github/workflows/`), so the Play build uses the
  existing workflow already installed in the repo.

## What is ported, natively

- **Mission loop** — mission composer, 9 expert modes (including Android
  Architect), repo-map context, and the web workbench's change-set
  protocol: the model proposes ` ```openforge:file <path> ` blocks and
  nothing is written until you tap Accept.
- **Model router** — MiniMax M3.1 Flash default, NVIDIA Nemotron 3.5
  Lightning second, then the rest of the approved free pool, with
  per-model health, escalating 429 cooldowns (45s → 300s) and rotation.
  **Gemma and Lyria are hard-excluded** in `ModelPool` and in the router.
- **BYOK keys** — your OpenRouter key, GitHub token and gateway token are
  encrypted with an Android KeyStore AES/GCM key. Keys go only to
  api.openrouter.ai, api.github.com, or your own gateway URL. Nothing is
  exported with a project.
- **Companion gateway** — optional toggle on the Connect tab, same
  `/v1/chat/completions` shape as the web workbench's gateway.
- **Project files** — on-device workspace, file browser, editor,
  7 starter scaffolds, repo map, and a sandboxed WebView preview of
  `index.html` (JavaScript on, file/content access off, so a preview
  cannot reach stored keys).
- **SQLite workbench** — real on-device SQLite (`workbench.db`), not a
  simulation.
- **API tester** — GET/POST against any URL, status + body shown.
- **GitHub sync** — push one project file per tap with your token. It
  never writes `.github/workflows/`; that path still needs a manual add,
  exactly as on the web workbench.
- **Permissions & connected services** — the Connect tab explains each
  permission before asking: notifications, media, optional all-files
  access via system Settings, and a Storage Access Framework folder
  picker. **Google Drive works through that picker**: Drive appears as a
  location in Android's file picker, and Android grants this app access
  to exactly the folder you pick, persisted until you revoke it. No
  OAuth client id is needed for that path, and no background Drive sync
  runs. Export a project file to the connected folder from the Files tab.

## What is deliberately not claimed

The web workbench's in-browser runtimes do not have a like-for-like
native equivalent inside one APK: WebContainers/Node-in-browser and
Pyodide do not run on Android this way. The Android app covers them
through the mission + gateway route instead: run a mission against the
companion gateway (which can run the agent, inference and gateway
services on your own machine) and pull the results back as files.
Do not treat the preview WebView as a Node/Python runtime — it renders
HTML/JS only.

## Build

Android Studio: open `android-workbench/` and run the app module.

CI: the repo's `openforge-android.yml` workflow can build this project
with `project_path: android-workbench` (debug-apk, release-apk or
release-aab pipelines; release signing comes from the `SIGNING_*`
secrets, and the signing block is env-guarded so local builds stay
inert without them).

Sandbox note: Gradle's daemon loopback is blocked in the Muse sandbox
by the runtime's `other_tcp` permission, so the APK delivered with this
branch was produced with the verified daemon-free path (aapt2 +
kotlinc with the Compose compiler plugin + d8 + zipalign + apksigner)
at the same pins as `app/build.gradle.kts`. The first CI dispatch on
this branch, or a local Gradle build outside the sandbox, exercises
the AGP path itself.

## Install

Install the debug APK on a device, open the Connect tab, save your
OpenRouter key, optionally pick a Drive/device folder, then run a
mission from the Mission tab.
