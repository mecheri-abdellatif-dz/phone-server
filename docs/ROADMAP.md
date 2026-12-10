# Roadmap — every requested feature, one source of truth

This file exists so nothing the maintainer asks for is forgotten across sessions. **Update it in the
same change** that ships a feature: move the item to *Done* (with the version) or adjust its status.
`tests/roadmap.test.cjs` fails if an item loses its status marker or if the file is removed.

Status: `[x]` done, `[~]` partial, `[ ]` to do.

## 1.1 → 1.2 — control, real HA, navigation (requested 8 December 2026)

Plan and current-code gap table: [`PLAN-1.1.md`](PLAN-1.1.md). 1.1 ships the interface and control
work; 1.2 ships the HA engine. Every item below is `[ ]` until it is implemented and tested.

- [x] Write the grounded 1.1/1.2 plan from the current code (`docs/PLAN-1.1.md`): per-area gap table, navigation map, design system, Direct Share 2.0 protocol, phone-action capability matrix, HA terms/leases/quorum/witness/replication/hot migration, AI/MCP, Dock 2.0, unified guides, work breakdown, risks and the decisions still open (8 December 2026).
- [x] Rebuild Direct Share from zero in the dashboard design system: three-step wizard (select → connect → transfer), files **and** folders, QR plus 6-digit invite, nearby device, per-file progress/resume/retry, SHA-256 verification, an explicit one-time-link fallback when P2P fails, and a room/signal API with TTL, size and rate limits (1.1: integrated into dashboard at `#shares`, WebRTC data channel with binary framing, IndexedDB resume, chunk-level SHA-256, fallback download endpoint).
- [~] Complete Phone control into one centre covering Overview, Apps, Permissions, Device and Automation: device settings (Wi-Fi, data, Bluetooth, hotspot, brightness, rotation, volume, DND, timeout, lock), per-app permissions/notifications/cache/disable/uninstall, bulk actions, and an honest capability matrix that hides nothing and explains every disabled action (Shizuku / Device Owner / system deep link). (1.1: PhoneControl.kt with full API surface; Dashboard endpoints wired; Shizuku bridge extended; PhoneAdmin lock/wipe/password integrated)
- [~] Real HA membership and failure detection: a signed `POST /cluster/heartbeat` exchanges lease terms between members, member liveness comes from the heartbeat/status probe timestamps, the fail-after window is configurable from 15 to 300 seconds on the cluster page, and the cluster protocol moved to 2 so a mixed-version cluster cannot promote on stale data (1.1: terms, liveness and fencing are wired end to end; the suspect/draining/maintenance display and round-trip time are still to do).
- [~] Real HA ownership: per-app term and lease, fencing so a stale owner cannot act, quorum of healthy members, and an explicit witness mode — 3 nodes automatic, 2 nodes manual or witness, never a silent claim of automatic failover (1.1: `HaLeaseCore` and 17 JVM tests cover quorum, term movement, witness grants and fencing; `Ha` now persists the term and owner per app, exchanges terms over `/cluster/heartbeat` before every decision, and only hands an app back to a returning primary once that phone reports the current term — the actual data copy before a handover is still to come).
- [ ] HA replication engine: content-addressed chunk store and per-app manifest, resumable full snapshot then delta sync on a configurable interval, quiesce/resume/verify hooks in `apps.json`, retention and pinning, battery-aware scheduling, encryption at rest and mutual TLS in transit.
- [~] Hot migration per app: the existing **Move** action already stops the source, streams its archive, restores it on the target and starts it there; moving an HA app now also hands the lease over (this phone becomes the primary, the term moves forward and every member is told), so the source cannot reclaim the app on its next watch (1.1). Still to do: live pre-sync and final delta, per-app quiesce/verify hooks, explicit policies (stateless, config+data, database snapshot, media path, manual), the rollback window and measured RTO/RPO.
- [ ] Stable HA endpoint and reconnect: advertise the current owner (AdGuard/mDNS plus the tailnet name), update DNS/reverse proxy with the lease, short TTL, redirect hint and a dashboard reconnect action, so clients return to the primary once it is back and the data is refreshed.
- [~] HA UI and guides: the cluster page now shows the failover mode, the majority it needs, the per-app term and a visible warning while a majority is missing, and lets the user switch between automatic (three or more phones) and manual (two phones) and set the fail-after window; member health detail, RPO/RTO, snapshot size, Sync now / Migrate / Fail over / Test failover / Rollback / Maintenance and the guided stepper are still to do.
- [x] Radical navigation rebuild: seven destinations (Home, Apps, Data, Network, Devices, AI, System) with nested tabs instead of 24 flat pages, one primary action per page, breadcrumbs, pinned and recent pages, a `Ctrl/⌘+K` command palette, a mobile bottom bar plus drawer, and redirects for every old hash (1.1: all 7 groups in sidebar, Terminal/SSH as tabs, command palette, breadcrumbs, recent pages in sidebar, mobile bottom bar, legacy hash redirects).
- [ ] Design system and identity: 4/8 px spacing, three radii, two elevations, one type scale and icon family, mandatory interaction states, Comfortable/Compact density, reduced motion and high contrast; six professional themes (Light, Dark, OLED, Midnight, Forest, Paper) plus high-contrast, `homedroid-*` ids kept as aliases, and the official Phone Server name with Mecheri Abdellatif credited as maintainer everywhere.
- [~] Notification Intelligence, built on the ntfy and Telegram settings routines already use instead of a second notification server: a severity-aware event catalogue (server online, job finished or failed, updates waiting, low battery), quiet hours that never silence critical alerts, per-event cooldowns, a test button, and a history with the result per channel. Shipped in 1.0.17 with the dashboard card, `/api/notify` endpoints, JVM rules tests and a step-by-step ntfy/Telegram guide in three languages. Still to do: module-down and disk-space events, a daily digest, per-event channel routing, and webhook delivery.
- [~] AI and MCP control: provider presets and model discovery shipped in 1.0.17 — OpenAI, Gemini, OpenRouter, Groq, DeepSeek, Mistral, xAI, Together, Fireworks, Ollama, LM Studio and a custom OpenAI-compatible endpoint, each with a key link and `/models` discovery; multiple providers can be connected at once, the chat picker filters out models the user hides per provider, and sessions can be created, renamed, deleted and migrated from the old single chat (1.0.17). 1.0.18 adds the OmniRoute preset, an ordered routing chain per task (`default`, `chat`, `brief`, `coding`: requested model first, then the chain, then the single fallback), a usage/cost/latency view with optional per-provider prices in USD per million tokens (cost only appears for providers whose price the user set), and a model manager that lists downloads with Use and Delete. 1.0.18 also adds an MCP tool permission matrix, a tool test console that runs read-only tools, a per-client request limit and copy-ready configs for five clients; project tokens still narrow a client to one project's developer tools. Still to do: per-token tool scopes and a destructive-action confirmation policy.
- [ ] Dock 2.0: Clock/Dashboard/Media/Photo modes, a tile library (weather, CPU/RAM/storage, updates, HA owner, cameras, now playing, quick actions), 1×1/2×2/3×3 layouts with drag reorder and live preview, burn-in shift, dim schedule, face/proximity wake, RTL, and no network calls from the dock.
- [ ] Unified guides and onboarding: one `GuideCore` JSON schema with why/requires/steps/action/check/troubleshoot, automatic step checks, saved progress, the same component in the dashboard and Android, a first-run wizard from zero to a configured server, and one guide source for the site.
- [ ] Performance gates for the shell: ≤300 ms first paint on LAN, ≤100 ms view switch, ≤50 ms main-thread task, polling only while the tab is visible, virtualized long lists, lazy sections, and a 2 % APK growth budget.

- [x] New Phone Server icon from `docs/logo/phone-server-mark.svg` (a phone that serves a home: signal arcs, roof and two server units, green on dark): the adaptive launcher vector `ic_launcher_fg.xml`, a monochrome `ic_launcher_mono.xml` for Android 13 themed icons, the `launcher_bg` colour, the dashboard `/favicon.svg`, and `site/img/icon-192.png`, `icon-512.png`, `apple-touch-icon.png` and `favicon-32.png` (1.0.16; it replaces the earlier MA monogram so the app and the site share one mark).
- [~] Retake every GitHub/site capture from the current build: the dashboard pages were recaptured at 1440×900, the social card was regenerated with the Phone Server 1.0.16 copy and the new mark, and the site icons/social preview were replaced (1.0.16). Still to do: the Android phone screens and the Desktop app windows, which need a real device/desktop capture session (requested 8 December 2026).
- [~] IPCam media management: the gallery now shows photo thumbnails with preview/download per capture and a **Delete** button on every item with a typed confirmation (`camera/delete` endpoint on the phone, the mock confirms removal, and `tests/camera-delete.test.cjs` covers it in en, ar and pt-BR). Still to do: multi-select, free-space information and a polish pass on the empty state (requested 8 December 2026).
- [~] High availability only for the apps the user picks, never for everything: the cluster page already toggles HA per app; 1.1 adds a per-app replication policy (stateless, config+data, database, media path, manual) and per-app failover settings so nothing becomes highly available by default.
- [ ] A professional HA cluster dashboard: member cards with heartbeat age, round-trip time, version and health, the quorum and witness state, per-app owner/term/sync/RPO, a live timeline of leases and failovers, one-click Sync/Migrate/Fail over/Rollback, and the cluster network tools (ping, traceroute, speed test, reachability) on the same page (requested 8 December 2026).
- [ ] Phone Server Desktop is part of every release, not an afterthought: the dashboard and the site offer the desktop installer for the user's platform as an **offline download** for each published version, with SHA-256 checksums and the desktop version shown beside the phone version — Windows x86_64, Linux x86_64 and Linux aarch64 only; macOS is not built or offered for now (requested 8 December 2026; platform scope confirmed 10 December 2026).
- [~] Keep serving with the screen off on vivo and other OEM skins (1.1): the watchdog now also arms a `setAndAllowWhileIdle` alarm that fires in Doze, `BootReceiver` answers the new `KEEPALIVE` broadcast and the service re-arms it on every start; Phone control has a **Keep the server running** card with Android's battery-exemption request and only the OEM screens the phone really resolves (vivo, MIUI, ColorOS, OnePlus, EMUI, Samsung), each delivered as a notification tap, in three languages. Still to verify on the vivo phone.
- [~] OmniRoute and OpenRouter provider presets with `/v1/models` discovery and a health check, so the user only pastes a base URL and key (1.1; the OpenRouter preset and `/models` discovery for all twelve presets shipped in 1.0.17, the OmniRoute preset shipped in 1.0.18, and the per-provider health check remains).

- [~] A complete, easy naming scheme for every service and component (1.1): `ServiceNamesCore` gives each installed module and the phone's own tools a stable `<name>.home.arpa` plus a URL, and the Domains page lists them with Copy and Open and a **Publish to AdGuard** button that writes one rewrite per address (Tailscale first) without overwriting names the user set by hand. Still to do: publish automatically on a schedule, a reachability check, and names for cameras and deploys.
- [ ] AdGuard Home DHCP guidance and control: show the DHCP settings (range, gateway, DNS handed to clients), let the user enable it from the dashboard, and say plainly when the phone cannot bind the privileged port 67 without root, with the working alternative of keeping the router as DHCP and AdGuard as DNS (requested 8 December 2026; the DHCP server must actually answer before it is called working).

## Next major release — radical identity and editions (requested 10 December 2026)

The maintainer asked for the next release to change the product identity radically and to ship it as
many editions/variants (global/universal, per-ABI, and the other builds the old HomeDroid published).
Every item below is `[ ]` until it ships; the whole roadmap must be reviewed in the same release so
no earlier request is silently dropped.

- [ ] Radical identity change: a new product identity (name treatment, mark, colour and type system, tone) across the Android app, launcher icon, dashboard, website, desktop app and release notes — not another rename. Agree it with the maintainer before implementation and update every surface in one release.
- [ ] A full edition matrix for every release: global/universal plus per-ABI APKs (`arm64-v8a`, `armeabi-v7a`, `x86_64`), any lite/full split the maintainer names, and desktop archives for Windows x86_64, Linux x86_64 and Linux aarch64 (no macOS build for now); each edition explicitly named, versioned, signed, checksummed (`SHA256SUMS`) and uploaded to the same GitHub release.
- [ ] Explain the editions on the site, README and release page: what each one contains, which phones/OSes it targets, the install/upgrade order, and a comparison table rather than a filename list.
- [ ] Automate the matrix in CI so one tag builds every edition, fails loudly on a missing asset, and publishes only when the whole set is present.
- [ ] Review every open `[ ]`/`[~]` item in this roadmap before the next release and either ship it, re-scope it with the maintainer, or keep it visibly open — never drop one.

## Identity & releases
- [x] Sign with the maintainer key `CN=Mecheri Abdellatif` (from 0.9.9.x).
- [x] Merge upstream and keep module updates coming from their source.
- [x] Rename Homedroid → Phone Server (display, dashboard, site, README, repo `mecheri-abdellatif-dz/phone-server`).
- [x] Batch-release policy and anti-suspension rules (docs/RELEASES.md).
- [x] Package id changed to `dev.phoneserver` (1.0.13). In-place upgrades from ≤1.0.12 not supported — users must backup → uninstall → install → restore.

## Data & recovery
- [x] Restore the maintainer's data (prefs, Tailscale, Home Assistant, Gitea, AdGuard).
- [x] One-file whole-server backup with a manifest; restore reinstalls missing modules and restarts.
- [x] Per-app Export/Import data.
- [x] Emergency & recovery (safe mode, reset panel layout, pre-update settings snapshot, update-to-latest) — dashboard + MCP.
- [x] Whole-server restore UI polish and a clearer export/import experience with a choose-where-to-save dialog (1.0.6).

## DNS & AdGuard
- [x] Per-client DNS attribution fixed (rebuilt patched tailscaled).
- [x] AdGuard encrypted DNS: HTTPS admin + DoH + DoT 853. 1.0.9 reuses the certificate tailscaled caches for HTTPS Serve (Android builds have no LocalAPI cert route); 1.0.10 moves AdGuard's DoT to 8854 so it no longer collides with the app's own DoH listener on 8853. Verified on the phone: DoH answered a real query and DoT served the `.ts.net` certificate over TLS 1.3.
- [x] Automatic naming: tailnet devices keep `<name>.home.arpa` rewrites, and named LAN devices are published the same way through the 15-minute AdGuard sync (1.0.14).
- [x] LAN/gateway device discovery and naming: the default gateway is discovered and reverse-resolved, names survive a rescan in the `network` prefs, and the dashboard shows the gateway hostname (1.0.14).

## MCP (AI control) & OpenCode
- [x] Core tools (status, services, modules, deploys, files, diagnostics, settings, jobs, audit, updates, module_action, restart_server, emergency).
- [x] OpenCode module (1.0.18): npm `opencode-ai` installed from the musl platform package with SHA-512 verification, a generated password, a browser UI on port 4096, and the developer workspace mounted at `/mnt/homedroid/projects`; the reusable `npm` update driver reads `/opt/opencode/version` and checks `registry.npmjs.org`, with JVM and schema tests. On-phone install and a real model/tool call still need a check.
- [x] Developer workspace: list/read/write/patch/search, `run_command` in Alpine, `git`; optional shared projects folder.
- [x] MCP card shows the real Tailscale `.ts.net` address (direct HTTP port when Serve is off) instead of a `<your-tailnet>` placeholder; `run_command` defaults to `scratch` and accepts `timeout` (1.0.11).
- [x] Resources + prompts (projects, README, services, modules; review_changes, fix_failing_tests).
- [x] Write settings and update preferences (`set_settings`, `set_update_prefs`).
- [x] Separate developer token scope / per-project tokens: a token is bound to one project and only exposes the developer tools (`list_files`, `read_text_file`, `write_text_file`, `search_files`, `run_command`, `git`), stored as a SHA-256 hash, creatable and revocable from the dashboard or MCP (1.0.14).
- [x] `opencode` shown in the MCP card with a copy-paste `opencode.json` config and a connection status read from the audit log (1.0.14).

## Phone control & security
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

## Modules & monitoring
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

## High availability
- [x] Cluster reachability across networks: phones advertise every local IPv4 (Tailscale first), members persist alternate addresses, requests try them in order, and a member whose saved address died is recovered by probing pinned tailnet peers on port 8801 (1.0.13; fixes the OnePlus/vivo pair after a Wi-Fi change).
- [~] Choose what is HA per cluster node: leader election and promotion (automatic failover to the next online node, dashboard + MCP), plus an opt-in **single-active** mode that stops each follower's copy and starts it again when the node becomes leader, single-active is turned off, or the cluster goes away (1.0.14). The two-phone run still needs the phones to validate failover and the short outage.
- [x] Real per-app HA placement: each HA app stores a chosen primary phone on every member (synced over `/api/ha`), `HaCore.owner` keeps it on the primary while that phone answered within 90 seconds and otherwise falls back to the smallest online id, the primary reclaims it when it returns, and the cluster page lets the user pick the phone per app (1.0.15; two-phone acceptance remains). Cluster leave now tells every member before clearing local state and reports `told`/`failed`, and per-peer `lastSeen` keeps keepalive from trusting a silent phone (1.0.15).

## Interface & localisation
- [x] Arabic for the Android app with Latin digits.
- [~] Arabic for the web dashboard, the website **and every guide page** (in-dashboard setup guides and the public guides), with a full RTL/phone-fit pass (open; English remains the base catalogue). 1.0.13 shipped the dashboard sidebar and signature in Arabic; 1.0.14 adds the Device administrator, project-token, single-active HA and network-naming copy in English, Arabic and Portuguese. Page bodies, the site and the guides stay English.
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

## Repository & public identity
- [x] Audit the complete README/site/screenshots against the current Phone Server app: dashboard and phone stills were recaptured from the current mock, identity and author credit were corrected (built and maintained by Mecheri Abdellatif), stale 0.9.x copy is gone, the desktop companion, issue templates, guides, site and `llms.txt`/`llms-full.txt` carry the Phone Server name, and `.gitattributes` marks docs/site as documentation and native/vendor trees as vendored so GitHub language stats stay truthful (1.0.16; published in `v1.0.16` with the APK, llama runtimes and desktop archives).

## Guides & explanation
- [x] English in-dashboard step-by-step guides for the 1.0.8–1.0.11 additions: phone control, Shizuku (what it unlocks, safety, fallback), backup save-where and progress, dock strip colours, module categories, encrypted DNS (HTTPS/DoH/DoT, certificate steps, limits, DoT 8854), HA and MCP. Each says what it does, when to use it, what it needs and how to check it. `docs/guides/new-features.md` matches them (1.0.11), covers the 1.0.12 navigation groups, `apps.json` categories and Direct Share invitation fallback, and now also the 1.0.13 standalone Updates page, About credit and installed-first module list.
- [~] Arabic for every in-dashboard guide and the public guide pages, with RTL/phone-fit; the Android app is translated, the web guides remain English (requested 6 December 2026).

## Update experience
- [x] Update center: notifications, auto-download, download-then-install, triggers, MCP `list_updates`.
- [x] v1.0.8 release assets verified (APK, llama runtimes, desktop bundles, SHA256SUMS); the phone updater resolves 1.0.8 and downloads the signed APK (1.0.8).
- [x] Update card/notes always show a human summary of what the new build carries (including prose release bodies, 1.0.6).
- [x] The Updates page lists every installed module with its own Update button, always shows What's new (including the installed version), and says "newer than the latest release" when the installed build is ahead of the public one (1.0.13).
- [x] The Android app library shows the same five update states and buttons for installed modules as the dashboard (1.0.13).
- [x] Choose-where-to-save for backups and per-app exports (File System Access API with a download fallback, 1.0.6).

## Hard Android limits (design around, never hide)
- Downgrade without root/ADB is blocked (`INSTALL_FAILED_VERSION_DOWNGRADE`); “rollback” = re-ship old code as a higher version.
- Device Owner requires a factory-reset phone; Device Admin works without it for lock/wipe/password only.
