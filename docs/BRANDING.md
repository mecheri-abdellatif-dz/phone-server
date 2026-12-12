# Branding: removing "HomeDroid" / "homedroid" / "HD"

Requested: «كلمة homedroid ما زالت تظهر في العديد من الأماكن… مثلا api key الخاص بـ server ai يعتمد
HD بدل PS» and «مازالت هناك أسماء توحي إلى homedroid مثلا توكن mcp باسم hdm يجب تغييره و ابحث أكثر
عن اي دلالة لتغييرها».

This page is the complete inventory. Anything that remains says why, and what a safe migration needs.
Visitors see "Phone Server"; internal names are cleaned release by release **without losing data of
phones already running**, which is why a few persisted identifiers wait for a migration step.

## Renamed and shipped

| Old | New | Since | Compatibility |
|---|---|---|---|
| AI API key `HD-…` | `PS-…` | 1.0.26 | old keys still accepted |
| Request header `X-Homedroid-Request` | `X-PhoneServer-Request` | 1.0.26 | old header accepted |
| Cluster headers `X-Homedroid-Model/-Where/-Note` | `X-PhoneServer-*` | 1.0.26 | old accepted |
| Preferences `hd.*` | `ps.*` | 1.0.26 | one-time migration |
| Repeater SSID `DIRECT-hd-…` | `DIRECT-ps-…` | 1.0.26 | — |
| Session cookie `homedroid_session` | `ps_session` | 1.0.34 | old cookie still read |
| Theme ids `homedroid-dark/-light` | `ps-dark`/`ps-light` | 1.0.34 | old ids mapped on load |
| MCP token `hdm_…` | `ps_…` | 1.0.34 | stored token migrated, same secret |
| Terminal token env `HOMEDROID_TERMINAL_TOKEN` | `PHONE_SERVER_TERMINAL_TOKEN` | 1.0.34 | sshd reads both |
| SSH banner `SSH-2.0-homedroid` / terminal prefix `homedroid:` | `SSH-2.0-PhoneServer` / `phone-server:` | 1.0.34 | — |
| mDNS `_homedroid._tcp` | `_phoneserver._tcp` | 1.0.34 | both advertised and browsed |
| Caddy snippets `(homedroid-log/-site/-firewall)` | `(ps-log/-site/-firewall)` | 1.0.34 | regenerated on write |
| Domain check `/.well-known/homedroid-verify/` | `/.well-known/phoneserver-verify/` | 1.0.34 | old links no longer generated |
| Caddy file `homedroid-domains.caddy` | `ps-domains.caddy` | 1.0.34 | `Caddyfile.d/*.caddy` imports either |
| Firewall matchers `@homedroid_denied/_unlisted` | `@ps_denied/@ps_unlisted` | 1.0.34 | regenerated |
| Deploy folder `.homedroid/` | `.ps/` | 1.0.34 | old pipeline/metadata still read |
| Deploy snippet `homedroid-balancer.caddy` | `ps-balancer.caddy` | 1.0.34 | regenerated |
| OCI files `.homedroid-image(-meta).json` | `.phoneserver-image(-meta).json` | 1.0.34 | old files read as fallback |
| Alpine meta `.homedroid` | `.ps` | 1.0.34 | regenerated |
| Fake kernel `6.1.0-homedroid` | `6.1.0-phone-server` | 1.0.34 | — |
| Shell history helpers `_homedroid_*` | `_ps_*` | 1.0.34 | rc rewritten on start |
| MCP auth realm `homedroid-mcp` | `phone-server-mcp` | 1.0.34 | — |
| Wake-lock tags `homedroid:server/-camera` | `phone-server:server/-camera` | 1.0.34 | — |
| Documents root id `homedroid` | `documents` | 1.0.34 | — |
| Cached update APK `homedroid-<v>.apk` | `phone-server-<v>.apk` | 1.0.34 | old cache ignored |
| Gradle project `homedroid` | `phone-server` | 1.0.34 | build output only |
| Dev tools message/vars, keystore example alias | Phone Server / `_ps_*` / `phone-server` | 1.0.34 | dev only |

## Renamed in the release branch (12 December 2026, PR #24; each keeps a legacy read-fallback)

| Old | New | How the old is still honoured |
|---|---|---|
| Module data folders `/var/lib/homedroid-*` | `/var/lib/phoneserver-*` | `Migrations` renames each persisted dir once at server start (inside the Alpine rootfs) |
| Binaries `/usr/local/bin/homedroid-*`, lib `/usr/local/lib/homedroid` | `phoneserver-*` | same migration |
| Guest mount `/mnt/homedroid` | `/mnt/phoneserver` | new bind only; old path gone after migration |
| `.homedroid-*` markers in module data | `.phoneserver-*` | media-stack log pattern and marker reads accept both prefixes |
| Keystore aliases `homedroid_secrets`, `homedroid_vault_aes` | `phoneserver_secrets`, `phoneserver_vault_aes` | decrypt tries the new alias, falls back to the legacy one |
| Pairing salt `homedroid-pair-v1` | `phoneserver-pair-v1` | `legacyCode()` accepted alongside, so existing pairs keep working |
| `Homedroid/` on shared storage | `PhoneServer/` | one-time rename in `Storage.folderOn` |
| Direct Share channel `homedroid-direct-share-v1` | `phoneserver-direct-share-v1` | both channel names listened to |
| Deploy env `HOMEDROID_STEP` | `PHONESERVER_STEP` | both read |
| androidTest package, dev tools | `dev.phoneserver` | — |

## Deliberately kept (with the migration each needs)

1. **Archive magic `HDMOVE1`** (`AppArchive`). A file format identifier: old backups and `.psapp`
   files would stop opening. Kept permanently (it is not shown anywhere).
2. **Mosquitto's first user `homedroid` and MinIO's `homedroid`** (`apps.json` default credentials,
   shown in Connection details, recorded in `usernameNote`). An installed broker/bucket already has
   that account in its own auth store; renaming the default would lock the user out. Change it in
   the module's own settings, or for new installs only after a reset.
3. **Legacy wire names as read-fallbacks**: headers `x-homedroid-request`/`x-homedroid-*`, cookie
   `homedroid_session`, mDNS `_homedroid._tcp`, theme ids, `HD-…` API keys. Old builds keep working
   against a new one; new work never emits them. Removed only in a later release.
4. **Historical release asset names** in `tests/release-docs.test.cjs` and `UpdaterTest.kt`
   (`homedroid-0.9.x.apk`). They test the updater against the real old releases on GitHub — not
   branding to remove.
5. **Native patch internals** (`native/patches/*.patch`: `homedroidClientLoopback`, comments) and
   `native/sshd/main.go`'s comment. Build-time only; rename when the patch is next rebased.
6. **Marketing/dev scripts** (`tools/marketing/*`: `HD_PASSWORD`, `/tmp/homedroid-*`). Developer
   machines only; harmless.

## Rule for new work

No user-visible string, identifier, header, cookie, file name or log line may introduce "HomeDroid",
"homedroid" or a bare "HD". Use "Phone Server", `ps_`/`ps-`/`PHONE_SERVER_*`. When a persisted name
must change, ship a fallback that reads the old one, and remove the fallback only in a later release.