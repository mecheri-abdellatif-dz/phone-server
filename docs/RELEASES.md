# Releases and automation policy

## Batch releases, do not ship every commit

A release is built only when **one** of these is true:

- at least **5 commits that touch `app/src/main/` or `native/`** since the last tag,
- a **critical fix** (security, data loss, a feature that stopped working),
- the maintainer explicitly asks for one.

Small documentation, test-only or translation commits ride along with the next batch; they
never trigger a release by themselves. This keeps the GitHub API and the release page quiet,
which matters because the account already had Actions suspended once.

Check what is pending with:

```sh
git log --oneline "$(git describe --tags --abbrev=0)"..HEAD -- app/src/main native
```

## Why the account was suspended, and how to keep it that way

GitHub disabled Actions on the repository (the API still says `enabled: true`, but dispatch
returns `422 Actions has been disabled for this repository`). The usual cause is automated
churn: many branches, pull requests and tags created by a bot in a short time.

Rules from now on:

- **No per-commit releases.** Follow the batch rule above.
- **No bot-created pull request storms.** The upstream sync opens at most one pull request and
  leaves it alone while it is open (`.github/workflows/sync-upstream.yml`).
- **No scheduled job more often than daily.** The sync runs once a day; nothing else is
  scheduled.
- **Releases are built and published manually** (see below) until Actions is restored. This
  also means the API sees a handful of requests per release, not per commit.
- Prefer **one organisation or account** with a normal, human-like activity pattern over
  creating repositories or releases in bulk.

## Building and publishing without Actions

The release workflow is `.github/workflows/release.yml`, but it cannot run while Actions is
disabled. The local fallback is:

```sh
dist/build-release.sh            # signed APK, refuses a debug-signed build
gh release create vX.Y.Z dist/release-X.Y.Z/*.apk dist/release-X.Y.Z/SHA256SUMS \
  --title "Phone Server X.Y.Z" --generate-notes --latest
```

`dist/build-release.sh` signs with the maintainer key (`CN=Mecheri Abdellatif`) and fails if the
APK is not signed with it, so a debug build can never be published by mistake.

## Creating the organisation (manual, web only)

Creating an organisation needs the `admin:org` scope, which the local token does not have:

1. <https://github.com/account/organizations/new> → Free plan.
2. Name it (for example `mecheri-labs`), use the maintainer's e-mail for billing.
3. **Settings → General → Danger Zone → Transfer** on the repository, to the new organisation.
4. Re-add the repository secrets there: `HOMEDROID_KEYSTORE_B64`, `HOMEDROID_KEYSTORE_PASSWORD`,
   `HOMEDROID_KEY_ALIAS`, `HOMEDROID_KEY_PASSWORD`, `SYNC_TOKEN`.
5. Change `REPO` in `Updater.kt` to the new `owner/name`, and release once from there.

## Shipped

- **1.0.1** — restored the control panel after the rebrand corrupted the CSRF header/ids/paths; whole-server one-file backup that reinstalls modules and restarts on restore.
- **1.0.2** — emergency & recovery (safe mode, reset panel layout, pre-update settings snapshot, restore, update-to-latest) from the dashboard and MCP; Solver card fits phones; user-facing text is Phone Server.
- **1.0.3** (CI) — on-phone AI runtime (`llama-runtime-<abi>.tar.gz` + `assets/llama-runtime.json`) built and shipped by `release.yml`; runtime downloaded from this repo.
- **1.0.4 (next)** — developer workspace over MCP for OpenCode (`list_projects`, `list_project_files`, `read_project_file`, `write_project_file`, `apply_patch`, `search_project`, `run_command`, `git`), optional shared projects folder; automatic `<name>.home.arpa` rewrites for tailnet devices in AdGuard.

## Features still to build

Kept here so they survive across sessions:

- **AdGuard TLS**: HTTPS admin + DoH + DoT (853) using a `tailscale cert` certificate, wired into `AdGuardHome.yaml`.
- **LAN device discovery + naming**: read the router/gateway (ARP/DHCP) and give LAN devices names/domains too, not only tailnet devices.
- **More modules**: Forgejo/Gonic/vnStat/Ntfy/Prometheus/Grafana, each with an update driver and the catalog tests.
- **HA across the cluster**: choose what is highly available per node, with health checks and failover.
- **Device Admin** (lock/wipe/password) and **app consumption control** (UsageStats, battery, standby bucket); optional Device Owner.
- **In-app Phone Control UI** as a service.
- **MCP resources + prompts** (repo tree, README, DB schema, PR review/fix-test templates) and a separate developer token scope.
- **Arabic web dashboard + website**, and the full RTL/phone-fit pass.
- **Shizuku** (optional silent install / real downgrades) — needs its API without adding a third-party Gradle dependency.
- **MCP**: write settings/update preferences, cluster and job details.