# Release plan

Living document. Update it in the same PR that changes what it describes.

**Current as of 2026-11-29.** Latest release `v0.3.10` (tagged 2026-08-18, published 2026-08-21);
`versionCode` 15, `versionName` 0.3.10. No release has been cut since. The "Planned" sections below
are the 2026-06 intent; where they disagree with `ROADMAP.md` → "Where we are", the newer measured
section wins.

## How versions work here

`versionName` / `versionCode` live in `mobile/composeApp/build.gradle.kts` and are the source of
truth. `BuildInfo.kt` duplicates them so commonMain can display a version without depending on the
Android `BuildConfig`; the `verifyBuildInfoVersion` Gradle task, wired into `check`, fails the build
if the two disagree. They did once — Gradle on 0.1.0 while the settings screen told users 1.0.0.

Pre-1.0, the **minor** number carries breaking changes. **1.0.0 is reserved for the first build that
ships end-to-end encryption switched on**, because the product's stated promise is privacy and the
version number should not claim readiness the crypto does not have.

Every release: bump both versions, add a CHANGELOG section, tag `v<version>`, attach the APK to a
GitHub release.

## Shipped

The full text lives in `CHANGELOG.md`; this is the index.

| Version | Date | What it was |
|---|---|---|
| 0.2.0 | 2026-08-12 | First build a user could log in with, and the first with working media. Prior builds pointed at the wrong API host. |
| 0.3.0 – 0.3.6 | 2026-08-13 → 2026-08-16 | The design-system and de-cloning work, plus device-driven fixes. See CHANGELOG. |
| **0.3.7** | 2026-08-17 | **Withdrawn — crashes on launch (#633).** Do not install. |
| 0.3.8 | 2026-08-17 | Undoes 0.3.7 and carries the two fixes queued behind it. |
| 0.3.9 | 2026-08-17 | Fixes found by the owner using 0.3.8 on a real phone; each reproduced, then re-checked on the emulator. |
| 0.3.10 | 2026-08-18 (published 08-21) | Thirteen merged changes, most of them a feature whose last connection was never made (blocking, archiving, muting, app lock, voice transcription, delivery/push). |

### 0.4.0 — not cut

Milestone `0.4.0 — Installable` has no open issues (24 closed) but **no 0.4.0 release exists**.
Either its exit criteria were absorbed into the 0.3.x patches or the release step was skipped; the
tracker cannot tell you which. Work continued under `0.4 — the app tells the truth` (15 open) and
`0.5.0 — Honest` (50 open) without a version being cut. Decide and record it before promising 0.4.0.

## Planned

### 0.3.0 — make it honest and operable — **superseded, kept for the record**
This section described the intent in 2026-06 and the 0.3.x line shipped without being planned this
way. One item is verifiably still open: there is **no branded domain** — the API is
`muhabbet-api.rollingcatsoftware.com` and media still uses a `cdn-muhabbet.<ip>.nip.io` name. The
other four (IDOR/SSRF, public actuator, CI, OTP provider call) were tracked in #105, #108 and the
audit issues; check each issue's state before treating it as closed rather than trusting this line.

### 0.4.0 — a stranger can use it
- Real SMS delivery on by default, so signing up does not require reading a server log.
- The camera-badge dead tap (#109) and a pass over the other overlay affordances.
- Contact sync verified against a device that actually has contacts.
- Crash reporting confirmed to be receiving events.

### 0.5.0 — per-conversation settings and named chats
The container for everything in ADR-0008, plus the cheapest genuinely novel thing in it.

- **Per-conversation settings.** The prerequisite for storage modes and for named chats.
- **Several named conversations with the same contact** — "grocery", "home", "private" — each with
  its own settings. No crypto dependency, so it can ship long before the storage modes do.
- Lottie motion pass (#101) — empty states, delivery ticks, typing, voice waveform.

### 0.6.0 — bring your own server
- Client-side base URL, so a user can point the app at a backend they run.
- Optional own S3-compatible bucket for media.
- Encrypted export to a destination the user picks, including Drive/OneDrive. This is a backup
  target, not a message store — see the design doc for why Drive cannot be the live store.
- Mode negotiation and the strictest-wins rule from ADR-0008, exercised with Cloud and BYO only.

### 0.7.0 — polish
- Lottie motion pass (#101) — empty states, delivery ticks, typing, voice waveform.
- Play Store internal testing track, once a keystore exists and the store listing is written.

### 1.0.0 — E2E on, and local-only becomes possible
Gated on the standing libsignal blocker: the Android Signal code does not compile against its own
pinned `0.86.5` API, and iOS is stubbed. Requires a crypto review and a two-device round-trip test
on real hardware. Until then the UI keeps telling users the truth: transport-encrypted only.

**Local-only conversations (ADR-0008 Mode 3) are gated on this and cannot ship earlier.** The mode
promises that no server can read the conversation; while `E2EConfig.ENABLED` is false and
`NoOpEncryption` returns plaintext, our relay can read everything. Shipping it sooner would repeat
the false-padlock defect the UI already had to be corrected for.

When it does ship, it ships as *encrypted store-and-forward* — we hold ciphertext we cannot read and
delete it on delivery — not as "we never touch it". A pure relay cannot deliver to a phone that is
switched off, and the difference is something users would discover the first night.

## Release checklist

1. `./gradlew :backend:test :shared:jvmTest :mobile:composeApp:testDebugUnitTest`
2. Bump `versionCode` / `versionName`; `./gradlew :mobile:composeApp:verifyBuildInfoVersion`
3. CHANGELOG section, dated, with a *Known issues* list that does not flatter the build
4. Drive the real journey on a device or emulator — login, send, media — before tagging
5. `git tag v<version>` and push the tag
6. Build the signed artifact, attach the APK to the GitHub release
7. Deploy the backend **with `--env-file .env.prod`** (see CLAUDE.md; omitting it takes the API down)

## Play Store status — reviewed 2026-11-29

The blockers recorded in 2026-06 are no longer the blockers:

1. **Play Developer account — exists.** `docs/PLAY_STORE_SETUP.md` is written against it.
2. **Upload keystore — exists**, and release signing reads `MUHABBET_KEYSTORE_FILE`,
   `MUHABBET_KEYSTORE_PASSWORD`, `MUHABBET_KEY_ALIAS` and `MUHABBET_KEY_PASSWORD` from the
   environment. **It is not backed up anywhere** (see `ROADMAP.md` → "Where the keys live" and #422);
   losing it means the app can never be updated under the same listing.
3. **Publishing is automated** — `mobile-release.yml`, run as
   `gh workflow run "Mobile Release" -f tag=vX.Y.Z -f play_track=internal`. A tag push alone builds
   and signs but deliberately does **not** publish. The token is minted with the OAuth2 JWT-bearer
   flow because `iamcredentials.googleapis.com` is disabled on the project.
4. **Still required before a public listing:** a store listing (icon, feature graphic, screenshots,
   description), a privacy policy at a public URL, and honest **Data safety** declarations. The
   documents in `docs/legal/` are drafts and their own headers say some claims no longer match where
   the data actually lives.

**What this repo cannot tell you:** whether an internal or production track has actually gone live.
No document records a successful upload. Treat "published on Play" as unverified until someone reads
it off the Play Console; until then the signed APK on the GitHub release is the distribution channel.
