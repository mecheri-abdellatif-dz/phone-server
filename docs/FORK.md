# Phone Server fork — what we changed and why it survives upstream

This repository is a fork of <https://github.com/mecheri-abdellatif-dz/phone-server>. It keeps the upstream
project's features and adds a few of our own. This file is the inventory: if a change looks
mysterious, a `// FORK:` comment in the code points here, and every feature has a test so a
merge that quietly drops it fails CI.

## Fork features

| Feature | Files | Tests |
| --- | --- | --- |
| Per-client IPs for tailnet DNS (patched `tailscaled` loopback map) | `native/patches/tailscale-local-port-map.patch`, `Tailscale.kt` | `AdGuardClientsCoreTest` |
| Named AdGuard Home clients from tailnet devices | `AdGuardClients.kt`, `AdGuardClientsCore.kt`, `ServerService.kt` | `AdGuardClientsCoreTest` |
| Whole-server backup and restore | `Backup.kt`, `Dashboard.kt` (`/api/backup`) | `AppArchive`/`Backup` usage in tests |
| Install any published version, with downgrade guidance | `Updater.kt`, `dashboard.html` | `UpdaterTest`, `dashboard-mock`, `dashboard-redesign` |
| Update settings center, phone notification, auto-download | `UpdatePrefsCore.kt`, `UpdateNotifications.kt`, `Updater.kt`, `Config.kt`, `dashboard.html` | `UpdatePrefsCoreTest`, mock tests |
| Serialised `apk` runs (fixes "Unable to lock database") | `Alpine.kt`, `ApkLockCore.kt` | `ApkLockCoreTest` |
| Start/stop services from the overview | `Supervisor.kt`, `Dashboard.kt`, `Config.kt` | mock tests |
| DNS-over-HTTPS on the tailnet name | `Doh.kt`, `DohCore.kt`, `Tailscale.kt`, `Dashboard.kt` | `DohCoreTest` |
| Self-hosted signed releases + upstream sync | `.github/workflows/release.yml`, `.github/workflows/sync-upstream.yml` | CI only |

## How this stays compatible with upstream

- **New files first.** Fork logic lives in its own files (`Backup.kt`, `ApkLockCore.kt`,
  `UpdatePrefsCore.kt`, `UpdateNotifications.kt`, `DohCore.kt`, `AdGuardClients*`). Upstream
  files are touched as little as possible.
- **`// FORK:` markers.** Every edit inside an upstream file starts with a short `// FORK:`
  comment saying what and why, so a conflict is easy to resolve by hand.
- **Tests are the guardrail.** Each feature has a JVM or Node test. `node --test tests/*.test.cjs`
  and `./gradlew testDebugUnitTest` must pass after every upstream merge.
- **Sync by merge commit, not squash.** `.github/workflows/sync-upstream.yml` merges upstream
  into `my-main` with a real merge commit (via a pull request), so upstream stays an ancestor
  and later syncs merge cleanly. Real conflicts open a PR instead of overwriting our work.
- **Independent release pipeline.** Our keys (`HOMEDROID_KEYSTORE_*` secrets) and
  `release.yml` build and publish signed APKs from this fork; `govulncheck` gates a release.
  Even if upstream stops, the fork still builds and ships.
- **No new runtime dependencies.** The Android app still uses only the SDK and the Kotlin
  standard library; anything that would add a dependency (for example Shizuku) is opt-in and
  must not be required by the default path.
