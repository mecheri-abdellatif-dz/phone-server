# Handoff — Phone Server: features, faults and remaining work

Last updated: 11 December 2026. This file is the single place to resume development from
anywhere: it lists every feature and fault the maintainer reported, what shipped, what is open,
and the exact command to continue. The full detail lives in [`ROADMAP.md`](ROADMAP.md) (features),
[`NOTES.md`](NOTES.md) (reported faults, newest first) and [`releases/`](releases/).

## State at handoff

- **Published**: `v1.0.29` (14 assets, Release/Desktop/llama workflows).
- **Building**: `v1.0.30` (tidier AI page, cluster/update rows in app Settings, projects folder) and
  `v1.0.31` (ntfy install fix). Both tagged and pushed; CI builds them from the tag.
- **Phone**: OnePlus `CPH2585`, Android 14, **1.0.29 installed**, `root=false` (no working `su`),
  Shizuku installed but **stopped**.
- **Verified on the phone this session**: MariaDB installs (`installed=true`), Shadowsocks installs
  and runs, the single `ai-llama` daemon, and the AdGuard client names registered by hand.
- **Pending device verification**: ntfy (1.0.31), PostgreSQL retry (1.0.28 fix), the 1.0.30 AI page
  and Settings rows, and the projects folder.

## How to continue

```sh
git pull                # branch my-main, remote origin (SSH deploy key)
source tools/dev.sh && ./gradlew testFullDebugUnitTest lintFullDebug
node --test tests/specific.test.cjs        # media-stack.test.cjs hangs on Windows; skip it
node tools/marketing/check-site.mjs
```

Release: bump `version.properties`, add `docs/releases/vX.Y.Z.md`, a CHANGELOG section, and move the
`## X.Y.Z` heading in `docs/NOTES.md` to the new version (a test requires the newest heading to match
`version.properties`). Then `git tag vX.Y.Z` and push the tag; CI builds every APK and the desktop
and llama bundles. Device: `adb connect <ip:port>`, install the `-arm64-v8a.apk` from the release,
and check `http://127.0.0.1:8800/api/status` over `adb shell curl`.

## Features requested — status

| Feature | Status | Notes |
|---|---|---|
| Phone control centre (Overview/Apps/Permissions/Device/Automation) | Done | `PhoneControlCore`, endpoints, dashboard, EN/AR/PT. |
| More control with ADB/Shizuku **and root** | Done | Matrix has `plain`/`shizuku`/`owner`/**`root`**; `POST /api/phone/shell` runs a command root-first then Shizuku. |
| Phone control without Shizuku | Done (1.0.27) | Volume (AudioManager), DND (policy access), brightness/rotation/timeout ("Modify system settings"), network panels. |
| Cluster control in the **app interface** | Done (1.0.30) | Settings → **Phones in the cluster** opens the cluster page; Home already had a **Phones** tile. |
| Update button **without the control panel** | Done (1.0.30) | Settings → **Update Phone Server** (`Updater.installLatest`). |
| Database modules (PostgreSQL, others) | Partial | **MariaDB** works (verified installing). **PostgreSQL** fixed in 1.0.28 (`initdb` needs an empty folder; data in `/var/lib/postgres/data`) — needs a device retry. |
| Smart DB presets for Gitea/Grafana/Immich/Memos | Partial | `GET /api/databases/presets` returns host/port/user/password/database/DSN from what is installed (`DatabasePresetCore`). One-click fill in each app's own config page still open. |
| VPN service (free, open source) | Partial | **Shadowsocks-rust** module runs (verified). Tun-based VPN needs root; Tailscale exit node is the real VPN. |
| OpenCode access to phone files + a chosen/created projects folder | Done (1.0.30) | `Config.sharedProjectsDir` (created if missing with all-files access), bound at `phone/` in the agent workspace on every start (survives reinstall), OpenCode install makes `/storage/emulated/0/Projects`, every module reaches `/storage/*`. |
| Choose what a backup includes + safe restore + DB dumps | Done | `?include=settings,modules,media,databases`, checkboxes in Settings → Backup, SQL dumps (`DatabaseDumpCore`), restore refuses an invalid file and snapshots `pre-restore.psbackup`. SQL **import on restore** still open. |
| Full modular dashboard rebuild (speed) | Open | Plan in [`DASHBOARD-REBUILD.md`](DASHBOARD-REBUILD.md); the page is ~922 KB with a ~721 KB inline script. |
| Cluster rebuild (keepalive, automatic pull, moved DNS) | Open | Plan in [`CLUSTER-REBUILD.md`](CLUSTER-REBUILD.md). |
| GPU on Adreno in llama.cpp | Open | **OpenCL works** (prompt 92 tok/s), **Vulkan crashes** on Adreno 740; "auto" keeps the CPU for chat. Native task. |
| Remove the `homedroid` name everywhere | Partial | AI keys `PS-…`, repeater SSID `DIRECT-ps-…`, request/API headers `X-PhoneServer-*` (old accepted), prefs `ps.*` (migrated). Open: `.homedroid/` paths, `_homedroid._tcp`, MinIO's `homedroid` user, some docs. |
| Dock 2.0 UI, design system, unified guides, editions table | Open | Tracked in ROADMAP. |

## Faults reported — status

Open [`NOTES.md`](NOTES.md) for the full cause/fix. Summary, newest first:

- **ntfy install failed** — the phone log showed `flag provided but not defined: -config`. Fixed in
  **1.0.31**: the config goes to `/etc/ntfy/server.yml` (ntfy has no `--config` flag) and the admin is
  created with `NTFY_AUTH_FILE=… ntfy user add`. Needs a device check.
- **Many modules failed** — MariaDB and Shadowsocks install fine; ntfy and PostgreSQL were the two
  broken ones (ntfy 1.0.31, PostgreSQL 1.0.28). Retry PostgreSQL on 1.0.29+.
- **PostgreSQL** — `initdb` refused a non-empty `/var/lib/postgres`; password moved out, cluster in
  `/var/lib/postgres/data` (1.0.28).
- **AI page** — notifications blocked the page and the chat squeezed on a phone. Fixed in **1.0.30**
  (Notifications is a collapsed section, history capped at 6 + Show all, model manager flattened,
  ≤600 px layout).
- **Raw `${icon(plus)}` on the AI buttons** — fixed since **1.0.25** (`b368250`); an older installed
  build still shows it.
- **Local model "Ollama" ran as two daemons** — `Services.enabled` added `Ai.spec` twice; fixed in
  **1.0.27** (one `ai-llama`).
- **llama.cpp restarted forever** — Supervisor now gives up after 6 quick crashes (1.0.27).
- **AdGuard showed IP addresses** — `post()` never read the status; now logs the HTTP error, and the
  clients were registered by hand on the phone. Restarting AdGuard re-syncs (1.0.23+).
- **OpenCode lost its data on restart / ran unsecured** — `OPENCODE_SERVER_PASSWORD` and pinned
  `XDG_*` under `/var/lib/opencode` (1.0.24/1.0.25).
- **Uninstall protection** — Settings/Phone control toggle gated by the dashboard password (1.0.24).
- **AI could not pick a model for an external URL+token** — manual **Model** field (1.0.25).

## Concrete next steps

1. Install `v1.0.31` on the phone (Updates, or ADB), then: retry **PostgreSQL** and **ntfy**, confirm
   **one `ai-llama`**, open the **AI** page and **Settings** (cluster + update rows), and set a
   projects folder in **MCP → Phone folder for the agent**.
2. Wire the **SQL import** on restore (`DatabaseDump.after` after the restore restart).
3. Add the **one-click DB preset** fill inside Gitea/Grafana/Immich/Memos config pages.
4. Start the **dashboard modular rebuild** (biggest user complaint: first paint). The plan's Phase 1 is
   extracting the inline script to deferred `js/*` and adapting the test slicing.
5. Rebuild the **cluster** keepalive/pull/DNS (`CLUSTER-REBUILD.md`).
6. Finish the **`homedroid`** identifiers and the Adreno GPU work.

## Gotchas

- **ADB wireless drops often**; reconnect from Developer options. The app is a device administrator
  (release-signed), so local debug APKs cannot replace it — install from the CI release.
- **proot is always root**: PostgreSQL needs `su-exec postgres`; `initdb` also needs an empty folder.
- **Single-file dashboard**: preserve the `// ---- section` markers (tests slice them).
- **Batch releases**: a tag builds every asset; avoid churn; the account was suspended once before.