# Roadmap — every requested feature, one source of truth

This file exists so nothing the maintainer asks for is forgotten across sessions. **Update it in the
same change** that ships a feature: move the item to *Done* (with the version) or adjust its status.
`tests/roadmap.test.cjs` fails if an item loses its status marker or if the file is removed.

Status: `[x]` done, `[~]` partial, `[ ]` to do.

## Overview

Reorganized 12 December 2026. 157 tracked items: 81 done, 30 partial, 46 to do.
Sections are ordered by priority (P0 = fix/safety first, then P1 reliability, then P2 product & rebuilds).
Inside each section, to-do items come first, then partial, then done.

| Section | Priority | To do | Partial | Done |
|---|---|---|---|---|
| AdGuard Home: safe updates & DNS resilience (requested 12 December 2026) — **P0** | P0 | 7 | 0 | 0 |
| Security & reliability hardening (requested 12 December 2026) — **P0** | P0 | 12 | 0 | 0 |
| MCP (AI control) & OpenCode — **P0** | P0 | 6 | 0 | 8 |
| Modules: databases, connected presets and full UI localization (requested 11 December 2026) — **P0** | P0 | 3 | 5 | 2 |
| Cross-cutting hardening (requested 12 December 2026) — **P0** | P0 | 6 | 0 | 0 |
| Update experience — **P0** | P0 | 1 | 0 | 6 |
| Dashboard performance (requested 12 December 2026) — **P0** | P0 | 4 | 0 | 0 |
| Data & recovery — **P1** | P1 | 0 | 0 | 5 |
| High availability — **P1** | P1 | 0 | 1 | 2 |
| Hard Android limits (design around, never hide) — **P1** | P1 | 1 | 0 | 0 |
| 1.1 → 1.2 — control, real HA, navigation (requested 8 December 2026) — **P2** | P2 | 2 | 19 | 6 |
| Next major release — radical identity and editions (requested 10 December 2026) — **P2** | P2 | 1 | 2 | 2 |
| Rebuilds (requested 11 December 2026) — **P2** | P2 | 2 | 1 | 0 |
| Interface & localisation — **P2** | P2 | 0 | 1 | 16 |
| Guides & explanation — **P2** | P2 | 0 | 1 | 1 |
| Phone control & security — **P2** | P2 | 0 | 0 | 10 |
| Modules & monitoring — **P2** | P2 | 1 | 0 | 13 |
| DNS & AdGuard — **P2** | P2 | 0 | 0 | 4 |
| Identity & releases — **P2** | P2 | 0 | 0 | 5 |
| Repository & public identity — **P2** | P2 | 0 | 0 | 1 |


## AdGuard Home: safe updates & DNS resilience (requested 12 December 2026) — **P0**

Goal: an offered AdGuard Home update must never leave the phone without working DNS — the update either lands and is verified, or is rolled back automatically.

- [ ] Safe update job spec (implement exactly this in `ServerService.runUpdateAllJob` / per-module update path): (1) snapshot `cp -a /var/lib/adguardhome /var/lib/adguardhome.pre-update-<ts>` and record the installed version from `/lib/apk/db/installed`; (2) stop **only** the adguard process via the supervisor (no full `shutdown()` of all services); (3) targeted upgrade `apk add --no-cache adguardhome` (never a global `apk upgrade`); (4) start adguard; (5) health check with timeout: `dig +short +time=3 @127.0.0.1 -p 1053 example.com` returns an answer AND `curl -fsS -m 3 http://127.0.0.1:3000/control/status` is 200 AND port 3000 listens; (6) on success run `republishNames()` and require the named-clients list non-empty; (7) on ANY failure roll back: `apk add --no-cache "adguardhome=$PREV"` (or the cached `.apk`), restore the snapshot over `/var/lib/adguardhome`, restart adguard, re-run the health check, and write the rollback to the job log + show a badge on the module card. Acceptance (device check): install a deliberately broken/blocked adguardhome update, trigger update, then confirm `dig @127.0.0.1 -p 1053` and tailnet port 53 (via patched tailscaled 53→1053) still answer, the previous version is installed again, and the card shows the rollback.

- [ ] Targeted package upgrades: today a module update runs global `apk update && apk upgrade --no-cache`, which can change unrelated packages; change it to upgrade only the module's own packages (`apk add --no-cache <pkgs>`) so an AdGuard update can never break other modules.

- [ ] Per-module stop/start during update: stop/restart just that module's process (the supervisor already stops single services on enable/disable) instead of `shutdown()` of the whole supervisor, so DNS and all other modules stay up; the only downtime is adguard's own restart window (seconds).

- [ ] Per-module update hooks in `apps.json`: `update.before` / `update.after` / `update.verify` / `update.rollback` shell snippets under proot for every driver kind (apk/npm/file/oci/stamp); adguard gets `verify` = the DNS + admin-API health check above, `rollback` = restore snapshot + pinned previous version. `update-all` must run each target's hooks and report per-module OK / rolled-back in the batch summary.

- [ ] Hold/pin updates per module: a "hold" flag skips a module in update-all while still showing the available version, so the phone keeps working on the known-good version until the user chooses to update; the card shows "update available (held)".

- [ ] Post-update republish + verify for AdGuard: after any adguard update or restart run `republishNames()` and confirm the named-clients list is non-empty (the 1.0.27 reinstall bug class — clients lost when the data dir is recreated), showing "N clients registered" on the module card.

- [ ] Config/schema guard: record `schema_version` from `AdGuardHome.yaml` before upgrade; if the new adguardhome exits or the health check fails, the snapshot restore covers the config; additionally log AdGuard's startup stderr on failure into the job log (today the exact API error is logged, process exit reason is not).


## Security & reliability hardening (requested 12 December 2026) — **P0**

- [ ] Network security config: the manifest sets `usesCleartextTraffic="true"` app-wide; set it false and add a `networkSecurityConfig` that permits cleartext only to `127.0.0.1`/localhost (dashboard base is `http://127.0.0.1:<port>`); add a CI lint test on the flag and a grep test for stray `http://` in server code.

- [ ] Exported components audit: several activities/aliases/receivers/widgets are `exported="true"` (SaveFileActivity, AdminActivity, DockSettings alias, PhoneAdminReceiver, StatusWidget…); enumerate each, require a permission or intent validation, and add a CI manifest test that fails on any new unprotected exported component (`allowBackup=false` is already set — keep it).

- [ ] Tighten response headers: CSP currently allows `script-src 'unsafe-inline'` (needed by the inline dashboard script — drop it when the rebuild ships external JS, use nonce/hash then); add `X-Content-Type-Options: nosniff`, `Permissions-Policy`, HSTS when TLS/Serve is on; restrict `frame-src`; add a JVM test asserting the full header set.

- [ ] WebView hardening review: the in-app panel (DashboardActivity) already has no JS bridge, file access off, mixed content off, 3rd-party cookies off — keep and test them; the Solver (Cloudflare-check bypass) runs remote JS with cookies `httpOnly=false, sameSite=None` — scope those cookies to the solver's host and document the risk.

- [ ] CSRF defense-in-depth: sessions are already `HttpOnly; SameSite=Strict`, but add a per-session CSRF token required on every state-changing `/api` POST as a second layer.

- [ ] CI secret scan + log-redaction coverage: run gitleaks/trufflehog in CI; extend tests so every log path goes through `SensitiveDataCore.redactLog`.

- [ ] Rename the secret-envelope prefix `hd1:` → `ps1:` with a read-fallback and migration (SecretStore.kt); add it to `docs/BRANDING.md`'s migration list with the other `homedroid` leftovers (`/var/lib/homedroid-*`, keystore aliases, `/mnt/homedroid`).

- [ ] Audit dashboard password storage: app lock already uses PBKDF2WithHmacSHA256 (AppLock.kt); confirm the dashboard password is the same salted slow hash (not raw SHA-256 of the password) and migrate if not.

- [ ] Optional encryption for `.psbackup` files: backups carry SSH keys and the password hash — offer a user password (PBKDF2 → AES-GCM) or Keystore-sealed encryption for the archive.

- [ ] Download/deploy integrity: verify checksums before install for every driver (apk repos are signed, npm already SHA-512 — extend to file/oci), and cosign-verify OCI deploy images.

- [ ] Observability for the server itself: request IDs in logs, RED metrics (p50/p95 latency, error rate per route) in `/api/diagnostics`, log size caps/rotation — the phone's own server should be as observable as the modules it hosts.

- [ ] Device-check harness: a scripted on-device checklist runner (paired with the device-check queue item) to burn down the 48 "needs device check" entries in `docs/NOTES.md`.



## MCP (AI control) & OpenCode — **P0**

- [ ] MCP `run_command` accepts long input: the inline command is capped (~4 KB) and the error only says "command is too long"; accept stdin or an uploaded script file and state the limit in the error.

- [ ] MCP `write_project_file` verifies what it wrote: it answered `{"path":"docs/ROADMAP.md","bytes":47709}` while the file stayed unchanged; read the file back, return the absolute path and fail with a clear error when the content did not persist.

- [ ] MCP git workspace can commit: on the `/mnt/homedroid` bridge `git add` and `git hash-object -w` fail with `unable to write file .git/objects/…: No such file or directory` (temp `.l2s.tmp_obj_*` files are left behind) while shell writes and `git cat-file` work, so git's temp-file+rename/link write is unsupported by the bridge; keep git workspaces on internal storage or fix the bridge, and make the built-in `git` tool return its output and support commit/push with app-managed credentials.

- [ ] MCP output and stability: return a file path for long `run_command` output instead of truncating it, retry empty/truncated MCP responses, and fix the curl POST crash or document wget as the supported client.

- [ ] `roadmap_suggest` MCP tool: an agent appends a suggestion to `docs/ROADMAP.md` (section, title, optional `docs/NOTES.md` entry) instead of hand-editing the file, so suggestions from any MCP session reach the roadmap.

- [ ] Rename the developer workspace `/mnt/homedroid` to a Phone Server path (e.g. `/mnt/phoneserver`): the mount still carries the old product name; keep a fallback/symlink for existing projects and update `docs/BRANDING.md`, the OpenCode module and the MCP tool descriptions. Device check: MCP projects and OpenCode still list and edit files after the rename.


- [x] Core tools (status, services, modules, deploys, files, diagnostics, settings, jobs, audit, updates, module_action, restart_server, emergency).

- [x] OpenCode module (1.0.18): npm `opencode-ai` installed from the musl platform package with SHA-512 verification, a generated password, a browser UI on port 4096, and the developer workspace mounted at `/mnt/homedroid/projects`; the reusable `npm` update driver reads `/opt/opencode/version` and checks `registry.npmjs.org`, with JVM and schema tests. On-phone install and a real model/tool call still need a check.

- [x] Developer workspace: list/read/write/patch/search, `run_command` in Alpine, `git`; optional shared projects folder.

- [x] MCP card shows the real Tailscale `.ts.net` address (direct HTTP port when Serve is off) instead of a `<your-tailnet>` placeholder; `run_command` defaults to `scratch` and accepts `timeout` (1.0.11).

- [x] Resources + prompts (projects, README, services, modules; review_changes, fix_failing_tests).

- [x] Write settings and update preferences (`set_settings`, `set_update_prefs`).

- [x] Separate developer token scope / per-project tokens: a token is bound to one project and only exposes the developer tools (`list_files`, `read_text_file`, `write_text_file`, `search_files`, `run_command`, `git`), stored as a SHA-256 hash, creatable and revocable from the dashboard or MCP (1.0.14).

- [x] `opencode` shown in the MCP card with a copy-paste `opencode.json` config and a connection status read from the audit log (1.0.14).

## Modules: databases, connected presets and full UI localization (requested 11 December 2026) — **P0**

- [ ] Fix PostgreSQL install on non-root Android: `initdb`/`postgres` refuse root and run as `postgres` via `su-exec`, but the OnePlus kernel lacks `CONFIG_SYSVIPC`, so `shmget(key=1385662, size=56, 03600)` returns `ENOSYS` ("Function not implemented") and `initdb` aborts with `FATAL: could not create shared memory segment: Function not implemented` — not a root or resource issue. Fix: bundle `libandroid-shmem`, preload it via `LD_PRELOAD` on the install/run command, and add `mmap`/`shared_memory_type` options so shared memory uses anonymous mmap instead of System V IPC. Device check: install PostgreSQL and confirm `initdb` finishes and the server listens on `5432`.

- [ ] Smart preset wiring between modules: when a database module is installed, offer one-click presets that fill another module's connection settings with the values that actually exist (host `127.0.0.1`, port, user, password, database name) and **test the connection before saving** — Gitea/Forgejo, Grafana, Immich, Memos, Radicale and every module whose guide today asks the user to type a database URL by hand. Presets are read from what is installed, never guessed, and a module without a database keeps working on its bundled SQLite.

- [ ] llama.cpp's GPU path crashes on Adreno and falls back to the CPU (requested 11 December 2026: «Adreno (TM) 740 crashed llama.cpp in the benchmark, so models run on the CPU · Benchmark of qwen2.5-0.5b-instruct-q4_k_m.gguf: CPU 55.5 words/s (reads 8/s), QUALCOMM Adreno(TM) 8.3 words/s (reads 92/s)»). The runtime builds Vulkan and OpenCL with Adreno kernels (`native/build-llama.sh`); on this Adreno 740 the OpenCL path aborts the benchmark, so `LlamaRuntime` marks the GPU failed and the model runs on the CPU. Investigate the crash (update llama.cpp, prefer Vulkan on Adreno, or fix the Adreno-kernel build), keep the safe CPU fallback, and re-benchmark on the phone.

- [~] A database module family: **MariaDB** ships (1.0.26) installed like any other module — `apk add mariadb`, `mariadb-install-db` with a generated root password, `mariadbd --user=root` on `127.0.0.1:3306`, a data folder under `/var/lib/mariadb`, an `apk` update driver and **Connection details** (host, port, user `root`, generated password). PostgreSQL is deliberately not used: `initdb` refuses to run as root, which proot always is, so it cannot initialize without a real privileged user. **Needs a device check** (install and connect). The presets endpoint `GET /api/databases/presets` returns each installed database's host, port, user, password, database and DSN, read from what is installed and never guessed (`DatabasePresetCore` + test). Still to do: a one-click fill in each app's own configuration page (Gitea/Forgejo, Grafana, Immich, Memos) and the honest guide line that apps with their own embedded store (AdGuard Home's SQLite query log) keep it. **PostgreSQL** also ships (1.0.26): `initdb` and `postgres` refuse root, so the install runs them as the unprivileged `postgres` user through `su-exec` (proot fakes setuid); it needs a device check that the fake identity is honored, otherwise MariaDB remains the working database.

- [~] The **ntfy** module's install works end to end (reported failing 11 December 2026). 1.0.24 fixes the cause found in the phone log — `flag provided but not defined: -config`: ntfy takes `--config` only as a root flag, so the install now runs `ntfy --config "$data/server.yml" user add --role=admin admin`. Still to do: verify the install, the login shown in **Connection details** and the setup guide on a real phone.

- [~] A **VPN server / VPN service** module, free and open source (requested 11 December 2026). Unrooted Android forbids opening `/dev/net/tun` from the Alpine side, so a kernel-tun daemon (OpenVPN, ocserv) cannot run. The honest options are (a) **Tailscale exit node** (userspace WireGuard, already installed — the phone is an exit node today) as the real VPN service, and (b) a userspace proxy. 1.0.26 ships a **Shadowsocks-rust** module: `apk add shadowsocks-rust`, a generated password, `ssserver` on `0.0.0.0:8388` (AEAD `aes-256-gcm`), an `apk` update driver and **Connection details**. Still to do: a client step in the guide through it on the phone, and stating plainly that a tun-based VPN needs root.

- [~] Give **OpenCode access to the phone's local files** (requested 11 December 2026). `Alpine` binds each storage volume at its Android path when all-files access is granted, and 1.0.26 binds the **linked folder** (`Config.sharedProjectsDir`, or the phone's primary storage when none is set) at `phone/` inside the OpenCode workspace on every start, so the link survives an OpenCode reinstall. **1.0.32 fixes the part that was never created**: `/mnt/homedroid/projects` is created even before file access is granted, the default `/storage/emulated/0/Projects` is **created and saved at every server start** (`Storage.ensureAgentFolder`), `GET /api/developer/folder` reports the resolved folder, whether it exists and the `phone/` guest name, `POST` creates the folder (blank = default) or refuses with a clear message when access is missing, and the MCP page gained **Create the folder** plus a live status line. The whole phone storage stays reachable at its real `/storage/emulated/0` path. Still to do: verify on the phone that the agent lists and edits a real `/sdcard` file.

- [~] Choose what a backup includes and make restore failure-safe (requested 11 December 2026: «أريد أن تعاين وتحقق وتحسن النسخ الاحتياطي والاستعادة في حالة حدوث خلل، مع إمكانية الاختيار ماذا يضمّن… تطبيقات وبيانات خاصة بالمودلات»). 1.0.26 records the selection in the manifest (`settings`, `modules`, `media`, `databases`) and filters `Backup.roots`/`manifest`; `GET /api/backup?include=…` selects it, and an older manifest without the field still restores everything. The dashboard checkboxes and a restore guard now ship: a restore refuses a file that is not a valid backup (`Backup.verifyBackup`) and snapshots the current settings to `pre-restore.psbackup` first, so a bad restore can be undone (`Backup.snapshotBeforeRestore`/`restoreBeforeRestore`). The **SQL import** now ships as its own step (1.0.34): `POST /api/backup/sql-import` waits for MariaDB/PostgreSQL to run, then loads `dbdump/<module>.sql` back (`DatabaseDump.after`) and reports the lines in the job log; the dashboard has **Import the SQL dumps** next to **Restore from a file**, so nothing is imported on top of a restored data folder by surprise. Still to do: a full rollback of module data (not just settings). The **database dump** now ships: `DatabaseDump.before` writes `mariadb-dump`/`pg_dumpall` to `/mnt/homedroid/dbdump` and the `databases` category archives it (`DatabaseDumpCore` + test).


- [x] Every module with a login page offers **Connection details**: generated credentials where the install creates them (AdGuard Home, OpenCode, MinIO), and a plain note where it does not (Memos, Immich and Home Assistant create their first account in the web UI; Gonic starts as `admin`/`admin`, change it in the UI) (1.0.23).

- [x] Full localization of the module install UI: the memory/CPU notes in `assets/resources.json` carry `i18n` (EN/AR/PT-BR) rendered on the card, every card button and the storage labels come from the catalogue, and the Mosquitto one-off is gone (1.0.23).

## Cross-cutting hardening (requested 12 December 2026) — **P0**

- [ ] Device-check queue in the dashboard: `docs/status.json` already tracks 48 notes as "needs device check" — render them on one page (release, title, what to verify) with a one-tap Verify/Still broken button that updates `docs/NOTES.md`, so the verification debt shrinks instead of growing.

- [ ] API reference and contract tests: the server exposes ~60 `/api/*` routes (modules, ha, deploys, mcp/audit, backup, power, phone, desktop…); generate `docs/api.md` from the route table and add a CI test that every route declared in code is documented and has at least one Node contract test.

- [ ] Module install preflight: `apps.json` install/run are shell scripts run under proot; before installing, run a dry-run (`apk add --simulate`, parse the script) and gate on the device capability probe, so a module that cannot work fails fast with its category (e.g. PostgreSQL → "Not supported on this device: no CONFIG_SYSVIPC") instead of a half-installed state.

- [ ] MCP mutating tools get a dry-run: 45 tools are exposed and many change state (`write_project_file`, `apply_patch`, `module_action`, `set_*`, `git`); extend the existing read-only test console to preview writes with a diff before applying.

- [ ] Listener exposure matrix: services bind inconsistently (MariaDB 127.0.0.1, OpenCode 0.0.0.0:4096) and other apps on the phone can reach localhost; add a Security page listing every listener, its bind address and who can reach it, with a per-service bind toggle (loopback / LAN / tailnet).

- [ ] Native server manifest: the `lib*.so` servers (caddy, proot + loader, ffmpeg shim, llama/ggml, talloc…) are built by `native/build-all.sh`; keep a versioned manifest with SHA-256 per ABI and a CI test that every `.so` shipped in the APK is declared there.



## Update experience — **P0**

- [ ] Post-update watchdog: after an app update, flag the first N launches; on repeated crash/ANR right after an update, roll back automatically by re-shipping the previous build as a higher version (downgrade is blocked without root, `INSTALL_FAILED_VERSION_DOWNGRADE`) and notify via dashboard/MCP/updates; keep a last-known-good marker. Device check: install a build, force a crash, confirm the rollback notice and the restored version.

- [x] Update center: notifications, auto-download, download-then-install, triggers, MCP `list_updates`.

- [x] v1.0.8 release assets verified (APK, llama runtimes, desktop bundles, SHA256SUMS); the phone updater resolves 1.0.8 and downloads the signed APK (1.0.8).

- [x] Update card/notes always show a human summary of what the new build carries (including prose release bodies, 1.0.6).

- [x] The Updates page lists every installed module with its own Update button, always shows What's new (including the installed version), and says "newer than the latest release" when the installed build is ahead of the public one (1.0.13).

- [x] The Android app library shows the same five update states and buttons for installed modules as the dashboard (1.0.13).

- [x] Choose-where-to-save for backups and per-app exports (File System Access API with a download fallback, 1.0.6).


## Dashboard performance (requested 12 December 2026) — **P0**

- [ ] Externalize and defer the inline script: `dashboard.html` is ~970 KB with one inline `<script>` of ~759 KB / 9,102 lines that the phone WebView must parse+compile before first render (server already gzips; the cost is client parse). Move it to `/dashboard-app.js` with `defer` + long cache + ETag, split it into per-tab chunks lazy-loaded at the `// ----` section markers, minify at build time (terser in CI) and ship pre-gzipped assets, so first paint is instant and repeat opens use cache.

- [ ] Keyed diff rendering for polled lists: `drawModuleList()` rebuilds every module card with `innerHTML` on each 5 s `/api/modules` poll (scroll/focus are restored manually); reconcile by `data-id` (update in place), and skip all DOM writes when the payload hash is unchanged.

- [ ] One poll scheduler with AbortController: `POLL` runs ~10 timers at once (overview/modules/phone 5 s, cluster 4 s, camera 3 s, logs 2.5 s, dock 10 s, clocks 1 s); coalesce into a single scheduler, abort superseded in-flight `fetch`es, pause when `document.hidden`, and adapt intervals from the device capability probe (weak phone → longer intervals, fewer live widgets).

- [ ] Perf budgets and a device perf report: CI gate on dashboard.html / minified size; measure parse time with the Performance API on first load and report it to `/api/diagnostics`; add a Performance card showing parse ms, active pollers and last render ms.



## Data & recovery — **P1**

- [x] Restore the maintainer's data (prefs, Tailscale, Home Assistant, Gitea, AdGuard).

- [x] One-file whole-server backup with a manifest; restore reinstalls missing modules and restarts.

- [x] Per-app Export/Import data.

- [x] Emergency & recovery (safe mode, reset panel layout, pre-update settings snapshot, update-to-latest) — dashboard + MCP.

- [x] Whole-server restore UI polish and a clearer export/import experience with a choose-where-to-save dialog (1.0.6).


## High availability — **P1**

- [~] Choose what is HA per cluster node: leader election and promotion (automatic failover to the next online node, dashboard + MCP), plus an opt-in **single-active** mode that stops each follower's copy and starts it again when the node becomes leader, single-active is turned off, or the cluster goes away (1.0.14). The two-phone run still needs the phones to validate failover and the short outage.

- [x] Cluster reachability across networks: phones advertise every local IPv4 (Tailscale first), members persist alternate addresses, requests try them in order, and a member whose saved address died is recovered by probing pinned tailnet peers on port 8801 (1.0.13; fixes the OnePlus/vivo pair after a Wi-Fi change).

- [x] Real per-app HA placement: each HA app stores a chosen primary phone on every member (synced over `/api/ha`), `HaCore.owner` keeps it on the primary while that phone answered within 90 seconds and otherwise falls back to the smallest online id, the primary reclaims it when it returns, and the cluster page lets the user pick the phone per app (1.0.15; two-phone acceptance remains). Cluster leave now tells every member before clearing local state and reports `told`/`failed`, and per-peer `lastSeen` keeps keepalive from trusting a silent phone (1.0.15).


## Hard Android limits (design around, never hide) — **P1**

- [ ] Device capability probe at first run and on demand: write a machine-readable report (kernel config flags such as `CONFIG_SYSVIPC`, presence of `/dev/net/tun`, Shizuku status/grant, Device Admin vs Device Owner, all-files storage access, proot/Alpine health) into the data folder and expose it to the dashboard (`diagnostics`) and to MCP; modules and MCP tools read it to decide installability **before** an install that will fail (e.g. PostgreSQL without SysV IPC), and it drives the four module-availability categories. Device check: wipe/reinstall and confirm the report regenerates and the PostgreSQL card shows "Not supported on this device" with the reason.
- Downgrade without root/ADB is blocked (`INSTALL_FAILED_VERSION_DOWNGRADE`); “rollback” = re-ship old code as a higher version.
- Device Owner requires a factory-reset phone; Device Admin works without it for lock/wipe/password only.


## 1.1 → 1.2 — control, real HA, navigation (requested 8 December 2026) — **P2**

Plan and current-code gap table: [`PLAN-1.1.md`](PLAN-1.1.md). 1.1 ships the interface and control
work; 1.2 ships the HA engine. Every item below is `[ ]` until it is implemented and tested.

- [ ] Design system and identity: 4/8 px spacing, three radii, two elevations, one type scale and icon family, mandatory interaction states, Comfortable/Compact density, reduced motion and high contrast; six professional themes (Light, Dark, OLED, Midnight, Forest, Paper) plus high-contrast, `homedroid-*` ids kept as aliases, and the official Phone Server name with Mecheri Abdellatif credited as maintainer everywhere.

- [ ] Unified guides and onboarding: one `GuideCore` JSON schema with why/requires/steps/action/check/troubleshoot, automatic step checks, saved progress, the same component in the dashboard and Android, a first-run wizard from zero to a configured server, and one guide source for the site.

- [~] Complete Phone control into one centre covering Overview, Apps, Permissions, Device and Automation: device settings (Wi-Fi, data, Bluetooth, hotspot, brightness, rotation, volume, DND, timeout, lock), per-app permissions/notifications/cache/disable/uninstall, bulk actions, and an honest capability matrix that hides nothing and explains every disabled action (Shizuku / Device Owner / system deep link). (1.1: PhoneControl.kt with full API surface; Dashboard endpoints wired; Shizuku bridge extended; PhoneAdmin lock/wipe/password integrated; 1.1 also adds the pure `PhoneControlCore.kt` capability matrix, bulk/package guards and device clamping with JVM tests, the dashboard Capabilities/Device/Bulk/Apps panels in three languages and the phone-control mock. On-device Shizuku round-trip and Device Owner checks still to do. 1.0.27 adds plain fallbacks when Shizuku is absent: volume via AudioManager, DND via notification-policy access, brightness/rotation/timeout via "Modify system settings", and the Wi-Fi/data/Bluetooth/hotspot/airplane/location panels, with the matrix marking them available in plain mode. 1.0.29 adds the **root** mechanism: when `su` works the matrix shows `root` for force-stop/disable/settings and the other device actions, and a **Shell** tab (`POST /api/phone/shell`) runs any command as root or through Shizuku, reporting which one it used.

- [~] Real HA membership and failure detection: a signed `POST /cluster/heartbeat` exchanges lease terms between members, member liveness comes from the heartbeat/status probe timestamps, the fail-after window is configurable from 15 to 300 seconds on the cluster page, and the cluster protocol moved to 2 so a mixed-version cluster cannot promote on stale data (1.1: terms, liveness and fencing are wired end to end; the suspect/draining/maintenance display and round-trip time are still to do).

- [~] Real HA ownership: per-app term and lease, fencing so a stale owner cannot act, quorum of healthy members, and an explicit witness mode — 3 nodes automatic, 2 nodes manual or witness, never a silent claim of automatic failover (1.1: `HaLeaseCore` and 17 JVM tests cover quorum, term movement, witness grants and fencing; `Ha` now persists the term and owner per app, exchanges terms over `/cluster/heartbeat` before every decision, and only hands an app back to a returning primary once that phone reports the current term — the actual data copy before a handover is still to come).

- [~] HA replication engine: content-addressed chunk store and per-app manifest, resumable full snapshot then delta sync on a configurable interval, quiesce/resume/verify hooks in `apps.json`, retention and pinning, battery-aware scheduling, encryption at rest and mutual TLS in transit. 1.1 (merged): `HaReplicationCore.kt` gives a SHA-256 content-addressed chunk store with atomic writes and tamper rejection, AES-256-GCM at rest, v3 + legacy manifest parsing, delta diff/plan/apply with path-traversal guards and hash verification, resumable snapshots (torn-tail truncation), retention/pinning and a battery-aware interval policy; `HaEndpointCore.kt` adds the `ha-<app>.<cluster>.home.arpa` 30 s TTL lease with term no-regress rules; the cluster exposes mTLS `GET /cluster/ha/manifest|chunk` and `/api/ha/replication|replicate|pin|endpoint|reconnect`, and a follower pulls and applies on demand. 25 + 8 JVM tests. Still to do: the automatic follower pull loop and owner push, the mDNS/AdGuard DNS update on lease change, the dashboard reconnect button, one owned app per interval instead of a single global `lastSync`, and the `apps.json` quiesce/resume/verify hook entries.

- [~] Hot migration per app: the existing **Move** action already stops the source, streams its archive, restores it on the target and starts it there; moving an HA app now also hands the lease over (this phone becomes the primary, the term moves forward and every member is told), so the source cannot reclaim the app on its next watch (1.1). Still to do: live pre-sync and final delta, per-app quiesce/verify hooks, explicit policies (stateless, config+data, database snapshot, media path, manual), the rollback window and measured RTO/RPO.

- [~] Stable HA endpoint and reconnect: advertise the current owner (AdGuard/mDNS plus the tailnet name), update DNS/reverse proxy with the lease, short TTL, redirect hint and a dashboard reconnect action, so clients return to the primary once it is back and the data is refreshed. 1.1 (merged): `HaEndpointCore.kt`/`HaEndpoint.kt` give the stable `ha-<app>.<cluster>.home.arpa` lease with a 30 s TTL and term no-regress rules, `/api/ha/endpoint` and a reconnect action. Still to do: publish the lease through AdGuard/mDNS automatically and add the dashboard reconnect button.

- [~] HA UI and guides: the cluster page now shows the failover mode, the majority it needs, the per-app term and a visible warning while a majority is missing, and lets the user switch between automatic (three or more phones) and manual (two phones) and set the fail-after window; member health detail, RPO/RTO, snapshot size, Sync now / Migrate / Fail over / Test failover / Rollback / Maintenance and the guided stepper are still to do.

- [~] Notification Intelligence, built on the ntfy and Telegram settings routines already use instead of a second notification server: a severity-aware event catalogue (server online, job finished or failed, updates waiting, low battery, low storage, a stopped module), quiet hours that never silence critical alerts, per-event cooldowns, a test button, and a history with the result per channel. Shipped in 1.0.17 with the dashboard card, `/api/notify` endpoints, JVM rules tests and a step-by-step ntfy/Telegram guide in three languages; 1.0.21 adds the `disk.low` and `module.down` events, per-event channel routing, and a **webhook** (`notify/settings` `webhook`, validated as http(s) and POSTed as a JSON event) and a **daily digest** (`notify/settings` `digest` as HH:mm: one summary a day of the last day's events, `NotifyCore.digestDue` tested). Still to do: the dashboard fields for routing, webhook and digest.

- [~] AI and MCP control: provider presets and model discovery shipped in 1.0.17 — OpenAI, Gemini, OpenRouter, Groq, DeepSeek, Mistral, xAI, Together, Fireworks, Ollama, LM Studio and a custom OpenAI-compatible endpoint, each with a key link and `/models` discovery; multiple providers can be connected at once, the chat picker filters out models the user hides per provider, and sessions can be created, renamed, deleted and migrated from the old single chat (1.0.17). 1.0.18 adds the OmniRoute preset, an ordered routing chain per task (`default`, `chat`, `brief`, `coding`: requested model first, then the chain, then the single fallback), a usage/cost/latency view with optional per-provider prices in USD per million tokens (cost only appears for providers whose price the user set), and a model manager that lists downloads with Use and Delete. 1.0.18 also adds an MCP tool permission matrix, a tool test console that runs read-only tools, a per-client request limit and copy-ready configs for five clients; project tokens still narrow a client to one project's developer tools. Still to do: per-token tool scopes and a destructive-action confirmation policy.

- [~] Dock 2.0: Clock/Dashboard/Media/Photo modes, a tile library (weather, CPU/RAM/storage, updates, HA owner, cameras, now playing, quick actions, clock/battery/network, photo frame), 1×1/2×2/3×3 layouts with drag reorder and live preview, burn-in shift, dim schedule, face/proximity wake, RTL, and no network calls from the dock. 1.0.21 adds the pure `Dock20Core.kt` (modes, tile catalogue, layout/order normalisation, drag/drop maths, preview placement, burn-in serpentine, dim windows, wake source, RTL mirroring, the network-free invariant, JSON load/save) with 17 JVM tests and the `Dock2.kt` adapter. **1.0.33 adds what Dock 2.0 was missing in the live screen**: two new tiles — **AI model** (whether `ai-llama` answers, and which model) and **Updates** (modules + Phone Server from the last completed check, never a network call from the dock) — plus localised tile names and content in EN/AR/PT (the sheet's tile rows and the two new tiles) and a regression test for the tile behaviour. Still to do: the Clock/Dashboard/Media/Photo board with 1×1/2×2/3×3 drag reorder and live preview, and localising the rest of the sheet's prose.

- [~] Performance gates for the shell: ≤300 ms first paint on LAN, ≤100 ms view switch, ≤50 ms main-thread task, polling only while the tab is visible, virtualized long lists, lazy sections, and a 2 % APK growth budget. The dashboard page already gzips on the phone (251 KB on the wire for an 894 KB page, verified on the device); 1.0.21 extends gzip to every other text response (`HttpCompressionTest`). The first open is dominated by parsing the ~715 KB inline script in the WebView. Still to do: split that script or lazy-load sections, measure and enforce the gates, and virtualize the long lists.


- [~] Retake every GitHub/site capture from the current build: the dashboard pages were recaptured at 1440×900, the social card was regenerated with the Phone Server 1.0.16 copy and the new mark, and the site icons/social preview were replaced (1.0.16). Still to do: the Android phone screens and the Desktop app windows, which need a real device/desktop capture session (requested 8 December 2026).

- [~] High availability only for the apps the user picks, never for everything: the cluster page already toggles HA per app; 1.1 adds a per-app replication policy (stateless, config+data, database, media path, manual) and per-app failover settings so nothing becomes highly available by default.

- [~] A professional HA cluster dashboard: member cards with heartbeat age, round-trip time, version and health, the quorum and witness state, per-app owner/term/sync/RPO, a live timeline of leases and failovers, one-click Sync/Migrate/Fail over/Rollback, and the cluster network tools (ping, traceroute, speed test, reachability) on the same page (requested 8 December 2026). 1.0.21 ships all of this on the cluster page: enhanced member cards, the quorum/witness/leader panel, per-app sync state and RPO, a live lease/failover timeline, a Rollback action, the network tools, the read-only `/api/ha` fields behind them (`Ha.kt`) and 9 new tests. Still to do: persisted static-witness config (it is shown as dynamic/none) and the real replication engine behind the numbers.

- [~] Phone Server Desktop is part of every release, not an afterthought: the dashboard and the site offer the desktop installer for the user's platform as an **offline download** for each published version, with SHA-256 checksums and the desktop version shown beside the phone version — Windows x86_64, Linux x86_64 and Linux aarch64 only; macOS is not built or offered for now (requested 8 December 2026; platform scope confirmed 10 December 2026). The README and the site already give a per-version desktop archive table with the shared `SHA256SUMS` and a `--version` check; still to do: the in-dashboard offline download button that picks the visitor's platform.

- [~] Keep serving with the screen off on vivo and other OEM skins (1.1): the watchdog now also arms a `setAndAllowWhileIdle` alarm that fires in Doze, `BootReceiver` answers the new `KEEPALIVE` broadcast and the service re-arms it on every start; Phone control has a **Keep the server running** card with Android's battery-exemption request and only the OEM screens the phone really resolves (vivo, MIUI, ColorOS, OnePlus, EMUI, Samsung), each delivered as a notification tap, in three languages. Still to verify on the vivo phone.

- [~] OmniRoute and OpenRouter provider presets with `/v1/models` discovery and a health check, so the user only pastes a base URL and key (1.1; the OpenRouter preset and `/models` discovery for all twelve presets shipped in 1.0.17, the OmniRoute preset shipped in 1.0.18, and 1.0.21 adds `POST /api/ai/providers/<id>/health` — it probes `/models`, returns `ok`, latency in ms, the model count and the error, and is covered by the mock and an endpoint test; the dashboard button for it is still to add).


- [~] A complete, easy naming scheme for every service and component (1.1): `ServiceNamesCore` gives each installed module, each deployment and each camera, plus the phone's own tools, a stable `<name>.home.arpa` plus a URL, and the Domains page lists them with Copy and Open and a **Publish to AdGuard** button that writes one rewrite per address (Tailscale first) without overwriting names the user set by hand. 1.0.21 publishes on a user-set interval from the Domains page (hourly by default, 0 turns the periodic pass off), republishes immediately when AdGuard Home is (re)started — so a delete and reinstall gets every name back without waiting — and names every camera. `GET /api/domains/services?check=1` flags a name whose port is not listening. Still to do: publish the check on the site's name list automatically.

- [~] AdGuard Home DHCP guidance and control: show the DHCP settings (range, gateway, DNS handed to clients), let the user enable it from the dashboard, and say plainly when the phone cannot bind the privileged port 67 without root, with the working alternative of keeping the router as DHCP and AdGuard as DNS (requested 8 December 2026; the DHCP server must actually answer before it is called working). 1.0.21 adds the honest guidance to the AdGuard setup guide: DHCP must answer on UDP port 67, which Android forbids below 1024 without root, so the switch is left off on purpose; the guide gives the working router-DHCP + AdGuard-DNS alternative. Still to do (only on a rooted phone): a real DHCP server, which is what "working" would require.


- [x] Write the grounded 1.1/1.2 plan from the current code (`docs/PLAN-1.1.md`): per-area gap table, navigation map, design system, Direct Share 2.0 protocol, phone-action capability matrix, HA terms/leases/quorum/witness/replication/hot migration, AI/MCP, Dock 2.0, unified guides, work breakdown, risks and the decisions still open (8 December 2026).

- [x] Rebuild Direct Share from zero in the dashboard design system: three-step wizard (select → connect → transfer), files **and** folders, QR plus 6-digit invite, nearby device, per-file progress/resume/retry, SHA-256 verification, an explicit one-time-link fallback when P2P fails, and a room/signal API with TTL, size and rate limits (1.1: integrated into dashboard at `#shares`, WebRTC data channel with binary framing, IndexedDB resume, chunk-level SHA-256, fallback download endpoint).

- [x] Sort services and modules by status so what runs is at the top (requested 11 December 2026: «اريد اضافة ترتيب حسب الحالة حتى يظهر services أو المودل المشغل في الاعلى») (1.0.36): one order in `StateOrderCore.kt` (running, starting, backoff/error, stopped, not installed) used by `GET /api/services`, `GET /api/modules` and the Overview services list; the Modules page groups **Running → Needs attention → Updates → Stopped** and offers **Sort: Status (running first) / Name / Category**. JVM test `StateOrderCoreTest` and dashboard test `tests/module-sort.test.cjs`. The native Apps list still groups by category — sorting it the same way is the next step.

- [x] Radical navigation rebuild: seven destinations (Home, Apps, Data, Network, Devices, AI, System) with nested tabs instead of 24 flat pages, one primary action per page, breadcrumbs, pinned and recent pages, a `Ctrl/⌘+K` command palette, a mobile bottom bar plus drawer, and redirects for every old hash (1.1: all 7 groups in sidebar, Terminal/SSH as tabs, command palette, breadcrumbs, recent pages in sidebar, mobile bottom bar, legacy hash redirects).

- [x] New Phone Server icon from `docs/logo/phone-server-mark.svg` (a phone that serves a home: signal arcs, roof and two server units, green on dark): the adaptive launcher vector `ic_launcher_fg.xml`, a monochrome `ic_launcher_mono.xml` for Android 13 themed icons, the `launcher_bg` colour, the dashboard `/favicon.svg`, and `site/img/icon-192.png`, `icon-512.png`, `apple-touch-icon.png` and `favicon-32.png` (1.0.16; it replaces the earlier MA monogram so the app and the site share one mark).

- [x] IPCam media management: the gallery shows photo thumbnails with preview/download per capture and a **Delete** button on every item with a typed confirmation (`camera/delete` endpoint on the phone, the mock confirms removal, and `tests/camera-delete.test.cjs` covers it in en, ar and pt-BR). 1.0.21 adds selection checkboxes, a **Select all** / **Delete selected** toolbar with one confirmation, the used and free bytes from `GET /api/camera` (`storage.freeBytes`), and the empty-state copy (requested 8 December 2026).

## Next major release — radical identity and editions (requested 10 December 2026) — **P2**

The maintainer asked for the next release to change the product identity radically and to ship it as
many editions/variants (global/universal, per-ABI, and the other builds the old HomeDroid published).
Every item below is `[ ]` until it ships; the whole roadmap must be reviewed in the same release so
no earlier request is silently dropped.

- [ ] Review every open `[ ]`/`[~]` item in this roadmap before the next release and either ship it, re-scope it with the maintainer, or keep it visibly open — never drop one.


- [~] Explain the editions on the site, README and release page: the README download table, the site's Android paragraph and the release page name the ABIs and the desktop targets, and the `SHA256SUMS` file lets a download be checked. 1.0.18 adds a Lite/Full comparison table. Still to do: one table covering every ABI and desktop target with install/upgrade order.

- [~] Automate the matrix in CI so one tag builds every edition and publishes it: pushing a `v*` tag starts the Release and Desktop workflows, which build every APK (both editions) and the llama runtimes; the Release workflow now fails loudly when the Full arm64-v8a APK or any Lite APK is missing, and `release-docs.yml` refuses to move the docs until the release has its files. Still to do: extend the documented release contract (`release-docs` expected assets) to the Lite files.

- [x] Identity resolved with the maintainer (1.0.19): the name stays **Phone Server** (the "Cellar" proposal was declined) and the mark was refined into a clean icon — a phone with a subtle green gradient frame whose screen holds a house (a roof over two server units with status LEDs) under two signal arcs — across the Android app, the launcher icon, the dashboard, the website and the desktop companion. The package id, the protocol ids, the repo and asset names and the GPL-3.0 licence are unchanged, so upgrades and existing clients keep working.

- [x] A full edition matrix for every release: one tag (`v1.0.17`) published the universal APK plus per-ABI APKs (`arm64-v8a`, `armeabi-v7a`, `x86_64`), the on-phone llama.cpp runtimes (`arm64-v8a`, `x86_64`), the desktop archives for Windows x86_64, Linux x86_64 and Linux aarch64 (no macOS build for now) and a `SHA256SUMS` file, all signed where applicable and uploaded to the same GitHub release. 1.0.18 adds the **Lite/Full** split the maintainer named: an `edition` product flavor, `"edition": "full"` marks in `apps.json` and a `BuildConfig.LITE` flag, with Lite shipping the core (dashboard, files/NAS, SSH, Direct Share, MCP, cloud AI) and only the core catalog apps.

## Rebuilds (requested 11 December 2026) — **P2**

- [ ] Full modular dashboard rebuild: extract the styles and the 721 KB inline script into deferred pp.css + js/* modules, render a page on first visit, add a design system and perf-budget gates. Plan: docs/DASHBOARD-REBUILD.md.

- [ ] Cluster rebuild for real HA: keepalive, automatic recovery (follower pull loop + owner push, per-app cursor), a safe failover sequence with quorum and rollback, and the moved-DNS publication on owner change. Plan: docs/CLUSTER-REBUILD.md.

- [~] Remove the remaining **`homedroid`** branding everywhere (requested 11 December 2026: «كلمة homedroid ما زالت تظهر في العديد من الأماكن… مثلا api key الخاص بـ server ai يعتمد HD بدل PS» ثم «مازالت هناك أسماء توحي إلى homedroid مثلا توكن mcp باسم hdm يجب تغييره و ابحث أكثر عن اي دلالة لتغييرها»). The full inventory and the reason each remaining name stays is [`docs/BRANDING.md`](BRANDING.md). **1.0.34:** MCP tokens are `ps_…` (stored `hdm_` tokens migrated, same secret), the session cookie is `ps_session` (old cookie still read), theme ids are `ps-dark`/`ps-light` (old ids mapped), mDNS is `_phoneserver._tcp` with the old type still advertised and browsed, the SSH banner/terminal prefix are `SSH-2.0-PhoneServer`/`phone-server:`, the terminal token env is `PHONE_SERVER_TERMINAL_TOKEN` (sshd reads both), Caddy snippets/firewall matchers/verify path are `ps-*`/`/.well-known/phoneserver-verify/`, deploy folders are `.ps` (old pipeline/metadata still read), OCI files are `.phoneserver-image*.json` (old read as fallback), and the Gradle name, dev scripts, wake-lock tags, MCP realm, shell history helpers, comments root id and fake kernel string are clean. **Remaining, each with a migration plan in `BRANDING.md`:** module data folders `/var/lib/homedroid-*`, the guest mount `/mnt/homedroid`, `.homedroid-*` module markers, the Keystore aliases, the visible `Homedroid/` storage folder, the cluster pairing salt, the Direct Share channel name, Mosquitto's default user, and `HDMOVE1` (a file format, kept on purpose).



## Interface & localisation — **P2**

- [~] Arabic for the web dashboard, the website **and every guide page** (in-dashboard setup guides and the public guides), with a full RTL/phone-fit pass (open; English remains the base catalogue). 1.0.13 shipped the dashboard sidebar and signature in Arabic; 1.0.14 adds the Device administrator, project-token, single-active HA and network-naming copy in English, Arabic and Portuguese; 1.0.21 adds Arabic website routes (`site/ar/`, index and FAQ, RTL) with the language selector, `hreflang` and sitemap updated. Still to do: guide page bodies and the in-dashboard guide copy.

- [x] Arabic for the Android app with Latin digits.

- [x] Cloudflare Solver card fits phones; update card shows what's new.

- [x] Module catalog sorted by category with a category filter and search (1.0.8).

- [x] Module categories are declared once in `apps.json`: the dashboard, the module filter and the Android app library group the same way, with category headings that hide when a search or filter empties them (1.0.12).

- [x] Sidebar/split navigation uses one remembered accordion group; Settings was split into five tabs in 1.0.12, and 1.0.13 gives **Updates** its own System page so update links no longer detour through Settings (Settings keeps Server, Appearance, Backup and Recovery).

- [x] The maintainer signature is visible in the sidebar footer, the dock strip, the Android home screen and **Settings → Server → About**, labelled "Maintained by" so it never reads like the signed-in user (1.0.13).

- [x] A labelled language picker (English, العربية, Português) in the dashboard sidebar; changing it retranslates the sidebar entries and signature and applies RTL immediately (1.0.13).

- [x] Toggling a module on or off redraws its card without moving the page scroll or dropping keyboard focus (1.0.13).

- [x] Installed modules lead the Apps list in an **Installed** group next to **Update all**; categories group the remaining catalogue and filtered results sort installed first (1.0.13).

- [x] Direct Share page: Phone Server brand, one custom **Choose files** control, selection summary, visible one-time-invitation fallback when discovery is unavailable, informational LAN-only note, and same-tab opening in the Android WebView (1.0.12).

- [x] Dock status strip: blinking orange when an update is waiting, green when current, red on failure, plus app/tool download and backup progress, cluster size and HA leader state (1.0.8).

- [x] Settings → Services & connections: dashboard/SSH/web/Tailscale/tunnel/MCP/cluster/DNS/backup addresses, state dots, copy buttons (1.0.8).

- [x] Safe module connection details: no credentials in polled notices or routine logs (`SensitiveDataCore.redactLog`); one explicit no-store reveal per module with a label and resolved username, English/Arabic/Portuguese copy, and coverage for AdGuard, Stalwart, Syncthing, Ntfy, Radicale, MinIO, Grafana, Mosquitto, Vaultwarden, qBittorrent and aria2 (1.0.15; real generated-password check pending on a phone with those modules installed).

- [x] Unified module guides and card actions: Start/Pause (`modRunBtn`) and one `modGuideBtn` per card, persistent start/stop, installed modules grouped into Updates/Running/Stopped with update state in every group, and `i18n.ar.description` on all 25 `apps.json` entries rendered per the selected dashboard language (1.0.15; on-device visual pass pending).

- [x] Repair sidebar icon/footer rendering, Android Settings → Updates routing and dock cluster/peer status: the nav scrolls under a sticky footer without the doubled border, the collapse chevron rotates, `DashboardActivity.pages` includes `updates`, and the dock cluster tile shows peer reachability and leader state from a 30 s cached `membersJson()` (1.0.15; Android/dock appearance pending).

- [x] Firewall redesign with coverage/exposure explanation, safe guided baselines and rule simulation: `FirewallCore` gains scopes, presets and `simulate`, allow-only presets keep deny precedence, module ports are listed with exposure, the page shows cover cards and an unsaved-changes verdict, and unrooted Android enforcement limits stay explicit (1.0.15; on-phone reachability pending).


## Guides & explanation — **P2**

- [~] Arabic for every in-dashboard guide and the public guide pages, with RTL/phone-fit; the Android app is translated, 1.0.21 adds the Arabic website index and FAQ (RTL), and the guide bodies remain English (requested 6 December 2026).


- [x] English in-dashboard step-by-step guides for the 1.0.8–1.0.11 additions: phone control, Shizuku (what it unlocks, safety, fallback), backup save-where and progress, dock strip colours, module categories, encrypted DNS (HTTPS/DoH/DoT, certificate steps, limits, DoT 8854), HA and MCP. Each says what it does, when to use it, what it needs and how to check it. `docs/guides/new-features.md` matches them (1.0.11), covers the 1.0.12 navigation groups, `apps.json` categories and Direct Share invitation fallback, and now also the 1.0.13 standalone Updates page, About credit and installed-first module list.

## Phone control & security — **P2**

- [x] App consumption control: four power profiles, UsageStats app list, screen time, standby buckets, force-stop and app-info actions (1.0.8).

- [x] Comprehensive battery-consumption audit with an integrated fix: the permanent CPU/Wi-Fi locks became charging/job/Ultimate-scoped (`ServerPower` + `ServerPowerCore`), `/proc` metrics are cached 2 s, network addresses 15 s, AdGuard sync 15 min and conditional, the desktop acknowledgement sweep 1 s, and `docs/BATTERY.md` records every loop, the Doze trade-off and the remaining physical-phone `batterystats` trace (1.0.13).

- [x] Device Admin (lock/wipe/password) plus the optional Device Owner check: policies in `res/xml/device_admin.xml`, the system's own activation dialog from Settings or `phoneserver://admin`, typed `ERASE` confirmation and a confirmation dialog per action; `device_admin` MCP tool and a Phone control card (1.0.14). Activation and `active: true` / `owner: false` status were verified on the OnePlus; the three actions still need an on-device run, and Device Owner needs a factory-reset phone.

- [x] Dedicated **Phone control** page under Devices: power profiles, app use and Shizuku moved out of Settings; Settings keeps server preferences and Services & connections (1.0.11).

- [x] Shizuku (optional `dev.rikka.shizuku:api` 13.1.5): status/permission card, shell actions, silent install with fallback; untested on a physical phone (1.0.8).

- [x] MCP audit log and a write-token gate.

- [x] MCP power, app-use, Shizuku and backup tools (`power_status`, `set_power_profile`, `app_usage`, `app_control`, `shizuku_status`, `shizuku_grant`, `backup_status`, `backup_make`).

- [x] Reliable automatic server/module recovery after reboot and process death: direct-boot-aware receiver for `BOOT_COMPLETED`/`LOCKED_BOOT_COMPLETED`/`USER_UNLOCKED`/OEM quick boot/`MY_PACKAGE_REPLACED`, plus a persisted 15-minute JobScheduler watchdog that restarts the server only when autostart is on and it is not running; the watchdog follows the setting from Android and the dashboard (1.0.15; physical reboot sign-off pending).

- [x] Working IPCam startup with real permission/service/error state and recovery actions rather than the generic `needs phone setup`: camera-only permission, microphone checked at use time, enable arms the service, and the dashboard shows the specific reason (1.0.15; on-phone camera sign-off pending).

- [x] One organised phone-application control surface: one Phone control page lists every launchable app with Open/Limit/Stop/Info, search and All/Recently-used chips, keeps power profiles beside it and removes the duplicate guide/usage buttons; launching uses Shizuku `monkey` with an honest Android-10+ fallback (1.0.15; the usage list and `/api/phone/apps` were verified on the OnePlus, launching still needs a check).


## Modules & monitoring — **P2**

- [ ] Classify modules by unavailability reason instead of only "disabled"/"not installed": every module card shows one of four categories — **Ready** (runs on this phone), **Needs root / Shizuku / Device Admin** (needs elevated access to install or run), **Needs system permission** (Android permission the user must grant), **Not supported on this device** (hardware/kernel limit, e.g. no `CONFIG_SYSVIPC`, no `/dev/net/tun`). The Modules page filters by category and each card shows the specific reason plus what to do. Tracked in `docs/NOTES.md` for the PostgreSQL report.

- [x] Gitea, Navidrome, MinIO.

- [x] Prometheus and Grafana.

- [x] vnStat, Ntfy and Gonic with install/run/data/update rules and tests (1.0.8).

- [x] Memos as a pinned arm64 stamp (1.0.8).

- [x] Forgejo as an optional module beside Gitea: `apk` driver, port 13001, its own `app.ini`/data folder and a note that both are one code lineage, so install one of the two (1.0.14).

- [x] Strict per-module update drivers with schema tests.

- [x] Module inventory and reject list in `docs/MODULES-INVENTORY.md` (1.0.8).

- [x] Grafana 12.4 startup fixed (`/etc/grafana.ini`, not `/etc/grafana/grafana.ini`); install succeeded after one transient apk extraction retry and the corrected command starts the server on the phone (1.0.8).

- [x] Network tools re-check their Alpine binary before every run and reinstall the single missing package (`curl`, `dig`, `nmap`, `ping`, `whois`, `traceroute`, `iperf3`), so a stripped proot root no longer leaves the internet speed test failing with `env: can't execute 'curl'` (exit 127); the speed test also gets 120 s (1.0.13).

- [x] The Wi-Fi repeater's **Join with a camera** QR card is the first card under the page header, and a header button opens it in a dialog with the network name and a copy-passphrase action; the new labels are translated (1.0.13).

- [x] Direct Share keeps a visible **Dashboard** link and its own language picker (English, Português, العربية), follows the shared `hd.lang` choice, switches in place and is fully translated to Arabic (1.0.13).

- [x] The Android app no longer shows double-encoded text (`Â°C`, `â†‘`/`â†“` with a cross-like †, `â€”`, four-dash job logs): every mojibake run in the Kotlin sources is decoded, `Jobs` keeps its `──` prefix, and `tests/encoding.test.cjs` rejects a repeat (1.0.13).

- [x] `docs/NOTES.md` is the fault-and-notes ledger: every report keeps the reporter's words, cause, fix and status, is required by `AGENTS.md` and is guarded by `tests/notes.test.cjs` (1.0.13).


## DNS & AdGuard — **P2**

- [x] Per-client DNS attribution fixed (rebuilt patched tailscaled).

- [x] AdGuard encrypted DNS: HTTPS admin + DoH + DoT 853. 1.0.9 reuses the certificate tailscaled caches for HTTPS Serve (Android builds have no LocalAPI cert route); 1.0.10 moves AdGuard's DoT to 8854 so it no longer collides with the app's own DoH listener on 8853. Verified on the phone: DoH answered a real query and DoT served the `.ts.net` certificate over TLS 1.3.

- [x] Automatic naming: tailnet devices keep `<name>.home.arpa` rewrites, and named LAN devices are published the same way through the 15-minute AdGuard sync (1.0.14).

- [x] LAN/gateway device discovery and naming: the default gateway is discovered and reverse-resolved, names survive a rescan in the `network` prefs, and the dashboard shows the gateway hostname (1.0.14).


## Identity & releases — **P2**

- [x] Sign with the maintainer key `CN=Mecheri Abdellatif` (from 0.9.9.x).

- [x] Merge upstream and keep module updates coming from their source.

- [x] Rename Homedroid → Phone Server (display, dashboard, site, README, repo `mecheri-abdellatif-dz/phone-server`).

- [x] Batch-release policy and anti-suspension rules (docs/RELEASES.md).

- [x] Package id changed to `dev.phoneserver` (1.0.13). In-place upgrades from ≤1.0.12 not supported — users must backup → uninstall → install → restore.


## Repository & public identity — **P2**

- [x] Audit the complete README/site/screenshots against the current Phone Server app: dashboard and phone stills were recaptured from the current mock, identity and author credit were corrected (built and maintained by Mecheri Abdellatif), stale 0.9.x copy is gone, the desktop companion, issue templates, guides, site and `llms.txt`/`llms-full.txt` carry the Phone Server name, and `.gitattributes` marks docs/site as documentation and native/vendor trees as vendored so GitHub language stats stay truthful (1.0.16; published in `v1.0.16` with the APK, llama runtimes and desktop archives).

