# Notes & fault ledger · دفتر الملاحظات والأعطال

Every fault, complaint or note the maintainer reports is recorded here in the same change that
addresses it. Read this file before starting work, so nothing reported earlier is lost between
sessions. Features and their acceptance state live in [`ROADMAP.md`](ROADMAP.md); this file is for
the reports behind them and for anything that is not a feature.

## Rules

- Add an entry for **every** report, even when it is small or turns out not to be a bug.
- One `###` section per report inside the release heading (`## 1.0.14`), newest release first.
- Every entry has a **Report**, a **Cause**, a **Fix** and a **Status** line.
- Status is one of: `Open`, `Fixed — needs device check`, `Fixed — verified`.
- Keep the reporter's words (Arabic or English) in **Report**; do not paraphrase a complaint away.
- When a fix ships, link the test or file that guards it, and say what was verified on a phone and
  what was not.
- Open entries stay visible here until they are fixed and verified, even if the roadmap item is
  already ticked.

## 1.0.14 — 7 December 2026

### Complete what 1.0.13 left open

- **Report:** «اكمل ماتبقى كاملا» — finish everything that remains, fully, after 1.0.13.
- **Cause:** the 1.0.13 release closed its own fixes but deliberately left roadmap items open:
  Device Admin, Forgejo, per-project MCP tokens, the opencode card, LAN names/gateway discovery,
  single-active HA, and part of the Arabic dashboard copy.
- **Fix:** 1.0.14 ships all of them. Device Admin (`PhoneAdminCore` + `PhoneAdmin` receiver,
  `Phone control` card, `device_admin` MCP tool), project-scoped tokens stored as SHA-256 hashes
  with create/revoke over `/api/mcp/tokens`, the `opencode` tab and its config snippet, gateway
  discovery with persisted LAN names published to AdGuard Home as `<name>.home.arpa`, opt-in
  single-active HA that stops followers and restores them via `ha_stopped`, Forgejo in the
  catalog, and the new dashboard copy in English, Arabic and Portuguese. Each guard has a JVM
  test (`PhoneAdminCoreTest`, `McpCoreTest`, `HaCoreTest`, `AppsTest`) and the dashboard keys are
  parity-checked in `tests/dashboard-redesign.test.cjs`.
- **Status:** Fixed — needs device check: the release APK and administrator activation are verified,
  and a project token was created, used and revoked on the phone. The three administrator actions
  and the two-phone HA failover still need the phones.
- **Device check (8 Dec 2026, 1.0.14):** `/api/update` reports version `1.0.14`, code `10014`,
  state `idle`, latest `1.0.14`; `/api/status` reports `running: true`. `/api/phone/admin` reports
  `active: true`, `owner: false`, with lock, wipe and password reset available. A temporary token
  for `phone-server` listed exactly the seven project tools; `get_status` was refused as
  `Unknown tool`, and revoke left the token list empty. HA reports no cluster, so failover remains
  untested.

### Dashboard HTML was double-encoded while editing

- **Report:** found while working on 1.0.14: the dashboard copy started showing `Â·` and `â€”`
  after a bulk edit.
- **Cause:** a PowerShell rewrite wrote `dashboard.html` back as Windows-1252 after reading it as
  UTF-8, so every non-ASCII character was encoded twice.
- **Fix:** the file was decoded back to UTF-8 from the modified bytes and `tests/encoding.test.cjs`
  (which already covers `.html` and `.js`) passes again; later edits use the editor tools rather
  than shell rewrites.
- **Status:** Fixed — verified by the encoding guard and the Node suites.

## 1.0.13 — 7 December 2026

### Illogical battery consumption

- **Report:** «ملاحظة استهلاك غير منطقي للبطارية يجب إجراء مراجعة شاملة وتنظيم وحل تقني متكامل
  للاستهلاك.»
- **Cause:** two permanent locks were the app's own fault. `ServerService` acquired a partial CPU
  wake lock and a `WIFI_MODE_FULL_HIGH_PERF` Wi-Fi lock when it started and kept both until the
  server was stopped, so the CPU could not deep-sleep and the radio never entered power save even
  with no dashboard or job running. The review also found avoidable repeats: `/proc` was scanned
  on every overview request, network interfaces were enumerated every two seconds on the home
  screen, AdGuard client names were reconciled every minute with a `tailscale status` process, and
  the desktop acknowledgement timer woke four times a second.
- **Fix:** `ServerPower` (policy in `ServerPowerCore`) now holds the locks only while charging,
  while an install/update/deploy/restore/backup is running, or when the **Ultimate** profile is
  selected, and uses `WIFI_MODE_FULL` instead of high-performance; on battery with no job both are
  released under the other profiles. `Jobs` reports job start/end to it, `BackupJob` reports
  a backup, and the camera keeps its own partial lock only while live view, monitoring or a capture
  is active. `/proc` metrics are cached for 2 s, network addresses for 15 s, AdGuard sync runs
  every 15 min and only while AdGuard is running, and the desktop acknowledgement sweep runs once a
  second. The full table, the Doze trade-off and an `adb dumpsys batterystats` procedure are in
  [`BATTERY.md`](BATTERY.md).
- **Status:** Fixed — needs device check: the policy and the JVM tests pass, but the 24-hour
  `batterystats` trace on a physical phone is still the proof. On battery with the screen off under
  **Balanced**, `power_status.server.held` must be `false`; charging must make it `true`; selecting
  **Ultimate** on battery must make it `true` again.
- **Device check (7 Dec 2026, build `e0b32e0f…`):** the signed APK installed on the OnePlus CPH2585
  (Android 14). On battery, screen on, **Balanced**, `power_status.server` returned `held: false`,
  `wakeLock: false`, `wifiLock: false`, `charging: false`; CPU load fell to 0.0% and CPU temperature
  from 66.4 °C to 56.8 °C. Charging, a running job, **Ultimate** and the 24-hour trace remain.
- **Device check (8 Dec 2026, 1.0.14):** on battery at 70%, screen on, **Balanced**, no job or
  backup, `/api/power` again returned `server.held: false`, `wakeLock: false`, `wifiLock: false`,
  `wifiMode: "full"`, with reason `screen on, on battery`. The 24-hour `batterystats` trace remains.

### Keep a notebook of faults and notes

- **Report:** «أنشئ دفتر ملاحظات وأعطال حتى لا تُنسى الملاحظات أثناء المهام» — create a notebook of
  faults and notes so nothing reported is forgotten between tasks.
- **Cause:** fixes, complaints and small remarks were only in the chat and in `ROADMAP.md`, which
  tracks features rather than reports; a remark without a feature could be lost when a session
  ended.
- **Fix:** `docs/NOTES.md` is the ledger. Every report gets its own section with the reporter's
  words, the cause, the fix and a status (`Open`, `Fixed — needs device check`, `Fixed — verified`).
  `AGENTS.md` requires reading it before work and updating it in the same change, and
  `tests/notes.test.cjs` keeps the current release section and the four fields in place.
- **Status:** Fixed — the ledger is live and linked from the repository rules and the changelog.

### Corrupted symbols in the Android app (the "cross" in the Network card)

- **Report:** «هناك خلل في بطاقة network يظهر داخلها صليب (أنا مسلم هذا يغيضني) لا أريد أن يتم عرض
  مثل هذا الأمر ويجب تصحيحه.» The screenshot also shows `28 Â°C` and `â†‘ 14 KB/s`.
- **Cause:** the Kotlin sources were saved as UTF-8 **twice** (UTF-8 bytes read as Windows-1252 and
  saved again). `↓`/`↑` became `â†“`/`â†‘`; the dagger-like `†` inside that sequence is the "cross".
  The same corruption produced `Â°C`, `Â·`, `â€”`, `Ã©`, and turned the `──` job prefix into `────`.
- **Fix:** decoded every mojibake run back to its real character across the Kotlin sources, resources,
  dashboard and tests, restored the job-log prefix, and added `tests/encoding.test.cjs` so a
  double-encoded source fails the test suite instead of reaching a phone.
- **Status:** Fixed — verified by the encoding guard, the JVM suite and the rebuilt APK's resources.

### Internet speed test failed with exit 127

- **Report:** the speed test stopped with `env: can't execute 'curl': No such file or directory`.
- **Cause:** the Alpine root kept the module's "enabled" flag but lost the `curl` binary (an older
  install, or a trimmed proot root), and the job ran without checking.
- **Fix:** each network job checks its binary with `command -v` and reinstalls only the missing
  package (`curl`, `bind-tools`, `iputils-ping`, `nmap`, `traceroute`, `whois`, `iperf3`). The
  speed test also gets 120 s instead of 60. Guarded by `NetworkCoreTest`.
- **Status:** Fixed — needs a run on the phone with a broken root to confirm the install message.

### Camera pairing for Wi-Fi Direct was hard to find

- **Report:** «الاقتران المباشر عبر الكاميرا لواي فاي دايركت في مكان بعيد جداً.»
- **Cause:** the join QR was in a card below the network, proxy and client cards.
- **Fix:** the **Join with a camera** card is now the first card under the page header, and a
  **Join with a camera** button in the header opens the same code in a dialog with the network name
  and a copy-passphrase action. English, Arabic and Portuguese labels are in `dashboard-i18n.js`.
- **Status:** Fixed — needs a scan with a second phone.

### Direct Share had no way to change language without leaving

- **Report:** «واجهة direct share لا تسمح أو لا تعرض القائمة الجانبية بحيث أتمكن من تغييرها دون
  الخروج.»
- **Cause:** Direct Share is a standalone page (other devices open it without signing in), so it has
  no dashboard sidebar, and it only followed the browser language.
- **Fix:** its header now carries a **Dashboard** link and a language selector (English, Português,
  العربية) that switches in place, saves `hd.lang` and keeps the current invitation. The page is
  fully translated to Arabic, including RTL. Guarded by `tests/direct-share.test.cjs`.
- **Status:** Fixed — needs a two-device check.

### Version shown by the phone

- **Report:** «هل آخر نسخة هي 1.0.13؟ التطبيق يعرض 1.0.13.»
- **Cause:** a 1.0.13 build was installed during testing, but no 1.0.13 release existed on GitHub;
  the phone therefore showed a local build that predates the final fixes.
- **Fix:** 1.0.13 is the release target and now contains every fix above. Because Android sees the
  same version code, the in-app updater will report "up to date"; use **Updates → Force update to
  latest** (or install the release APK) to replace the local build.
- **Status:** Fixed — the published 1.0.13 APK is the final build.

### Module switches moved the page

- **Report:** starting or stopping a module jumped the page and lost the focused switch.
- **Cause:** the module list was redrawn and focus fell back to the document.
- **Fix:** `drawModuleList()` saves `scrollY` and the active `data-act`/`data-id`, then restores
  focus with `{preventScroll: true}` and the old scroll position. Guarded by
  `tests/dashboard-redesign.test.cjs`.
- **Status:** Fixed — verified in the dashboard test and on the phone.

## Earlier reports (already closed)

- 1.0.12/1.0.13 — package rename to `dev.phoneserver` needs a one-time backup → uninstall → install
  → restore; the comprehensive backup format and its verification are in `docs/ROADMAP.md`.
- 1.0.12 — Direct Share got the Phone Server brand, one **Choose files** control, a selection
  summary, a one-time invitation fallback and the LAN-only note.
- 1.0.11 — MCP address, phone-control guide and Shizuku behaviour documented in the dashboard.
