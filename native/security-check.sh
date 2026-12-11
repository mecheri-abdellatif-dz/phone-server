#!/usr/bin/env bash
# Scan the exact Android package imports, including build tags. Module-only advisories
# in packages which are not imported (notably deprecated OpenPGP) are reported separately.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
tc="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
export GOOS=android GOARCH=arm64 CGO_ENABLED=1 CC="$tc/aarch64-linux-android29-clang" GOFLAGS=-mod=mod
tags="ts_include_cli,ts_omit_aws,ts_omit_bird,ts_omit_tap,ts_omit_kube,ts_omit_completion,ts_omit_ssh,ts_omit_wakeonlan,ts_omit_capture,ts_omit_relayserver,ts_omit_systray,ts_omit_taildrop,ts_omit_tpm,ts_omit_desktop_sessions"

# Advisories that have no fixed release for the module the upstream project pins. caddy pulls
# github.com/go-jose/go-jose/v3 (through github.com/smallstep/certificates), and upstream never
# shipped a v3 fix — its last release, v3.0.5, is still affected. The v4 line is fixed here
# (go-security-deps.txt pins go-jose/v4 v4.1.6), so only the unmaintained v3 import is excused.
# Every other advisory still fails the build. Remove an id once a fixed v3 exists.
# See docs/NOTES.md ("The release failed at the dependency security gate").
allowed="GO-2026-6810 GO-2026-6811 GO-2026-6812 GO-2026-6813"

failed=()
command -v jq >/dev/null || { echo "jq is required to read govulncheck's JSON" >&2; exit 1; }
scan() { local name=$1 dir=$2; shift 2
  echo "=== govulncheck: $name"
  local ids
  # Newline-delimited JSON; jq pulls the advisory id of every finding.
  ids=$( (cd "$dir" && govulncheck -json -scan=package "$@") 2>/dev/null | jq -r 'select(.finding) | .finding.osv' | sort -u ) || true
  local bad=""
  for id in $ids; do
    case " $allowed " in
      *" $id "*) echo "  excused (no upstream fix): $id" ;;
      *) bad="$bad $id" ;;
    esac
  done
  if [[ -n "$bad" ]]; then echo "  vulnerable:$bad" >&2; failed+=("$name"); fi
}

scan sshd "$here/sshd" ./...
scan caddy "$here/.work/caddy-v2.11.4" ./cmd/caddy
scan cloudflared "$here/.work/cloudflared-2026.9.3" ./cmd/cloudflared
scan tailscaled "$here/.work/tailscale-v1.102.5" -tags="$tags" ./cmd/tailscaled
if ((${#failed[@]})); then echo "Vulnerable: ${failed[*]}" >&2; exit 1; fi
echo "OK: no un-excused vulnerabilities"
