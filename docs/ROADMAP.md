# Roadmap — every requested feature, one source of truth

This file exists so nothing the maintainer asks for is forgotten across sessions. **Update it in the
same change** that ships a feature: move the item to *Done* (with the version) or adjust its status.
`tests/roadmap.test.cjs` fails if an item loses its status marker or if the file is removed.

Status: `[x]` done, `[~]` partial, `[ ]` to do.

## Identity & releases
- [x] Sign with the maintainer key `CN=Mecheri Abdellatif` (from 0.9.9.x).
- [x] Merge upstream and keep module updates coming from their source.
- [x] Rename Homedroid → Phone Server (display, dashboard, site, README, repo `mecheri-abdellatif-dz/phone-server`).
- [x] Batch-release policy and anti-suspension rules (docs/RELEASES.md).
- [~] Package id stays `dev.homedroid` (keeps in-place updates); a `dev.phoneserver` id would need backup→uninstall→install→restore.

## Data & recovery
- [x] Restore the maintainer's data (prefs, Tailscale, Home Assistant, Gitea, AdGuard).
- [x] One-file whole-server backup with a manifest; restore reinstalls missing modules and restarts.
- [x] Per-app Export/Import data.
- [x] Emergency & recovery (safe mode, reset panel layout, pre-update settings snapshot, update-to-latest) — dashboard + MCP.
- [x] Whole-server restore UI polish and a clearer export/import experience with a choose-where-to-save dialog (1.0.6).

## DNS & AdGuard
- [x] Per-client DNS attribution fixed (rebuilt patched tailscaled).
- [x] AdGuard encrypted DNS: HTTPS admin + DoH + DoT 853 via `tailscale cert` (dashboard card + MCP `encrypted_dns`).
- [~] Automatic naming: tailnet devices get `<name>.home.arpa` rewrites; LAN devices via the router are still to do.
- [ ] LAN/gateway device discovery and naming.

## MCP (AI control) & OpenCode
- [x] Core tools (status, services, modules, deploys, files, diagnostics, settings, jobs, audit, updates, module_action, restart_server, emergency).
- [x] Developer workspace: list/read/write/patch/search, `run_command` in Alpine, `git`; optional shared projects folder.
- [x] Resources + prompts (projects, README, services, modules; review_changes, fix_failing_tests).
- [x] Write settings and update preferences (`set_settings`, `set_update_prefs`).
- [ ] Separate developer token scope / per-project tokens.
- [ ] `opencode` shown in the MCP card with a copy-paste config and connection status.

## Phone control & security
- [ ] App consumption control (UsageStats, battery optimization, standby bucket).
- [ ] Device Admin (lock/wipe/password); optional Device Owner (needs a factory-reset phone).
- [ ] In-app “Phone Control” screen as a service.
- [ ] Shizuku (silent install / real downgrades) without adding a third-party Gradle dependency.
- [x] MCP audit log and a write-token gate.

## Modules & monitoring
- [x] Gitea, Navidrome, MinIO.
- [x] Prometheus and Grafana.
- [ ] vnStat, Ntfy, Forgejo, Gonic (verify Alpine packages first).
- [x] Strict per-module update drivers with schema tests.

## High availability
- [~] Choose what is HA per cluster node: leader election and promotion (automatic failover to the next online node, dashboard + MCP). Full single-active start/stop needs two phones to validate.

## Interface & localisation
- [x] Arabic for the Android app with Latin digits.
- [ ] Arabic for the web dashboard and the website, and a full RTL/phone-fit pass.
- [x] Cloudflare Solver card fits phones; update card shows what's new.

## Update experience
- [x] Update center: notifications, auto-download, download-then-install, triggers, MCP `list_updates`.
- [x] Update card/notes always show a human summary of what the new build carries (including prose release bodies, 1.0.6).
- [x] Choose-where-to-save for backups and per-app exports (File System Access API with a download fallback, 1.0.6).

## Hard Android limits (design around, never hide)
- Downgrade without root/ADB is blocked (`INSTALL_FAILED_VERSION_DOWNGRADE`); “rollback” = re-ship old code as a higher version.
- Device Owner requires a factory-reset phone; Device Admin works without it for lock/wipe/password only.
