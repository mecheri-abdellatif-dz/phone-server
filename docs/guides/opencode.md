# Connect OpenCode to Phone Server

OpenCode runs as a separate app; Phone Server provides the tools over MCP. You do **not** install
OpenCode inside Phone Server.

## 1. Turn on the developer endpoint

In Phone Server → **MCP**:

- turn on **MCP**,
- turn on **Allow write** (needed for file edits, `run_command` and `git`),
- copy the **token**.

The endpoint is `http://127.0.0.1:8800/mcp` on the phone, or
`http://<phone-ip>:8800/mcp` over the LAN / `http://<phone>.ts.net:8800/mcp` over Tailscale.

For a project-scoped setup, create a **Project token** instead (MCP → Project tokens): it only
exposes the developer tools and only inside the chosen project. The MCP card's **opencode** tab
fills the address, the token and the exact snippet into the config below, and reports the last
call from OpenCode so you can confirm the connection.

## 2. Projects live in the workspace

Projects are under the app's SSH home (`<your project>` folders). They are reachable inside Alpine
at `/mnt/homedroid/projects`, so a toolchain installed with a module can build them. In
**Settings → Developer workspace** you can also point to a shared folder such as
`/sdcard/Projects` so OpenCode and other phone apps see the same files.

## 3. OpenCode config

Add a remote MCP server to your OpenCode config (`opencode.json`):

```json
{
  "$schema": "https://opencode.ai/config.json",
  "mcp": {
    "phone-server": {
      "type": "remote",
      "url": "http://127.0.0.1:8800/mcp",
      "enabled": true,
      "headers": { "Authorization": "Bearer <your-token>" }
    }
  }
}
```

If OpenCode runs outside the phone, replace `127.0.0.1` with the phone's LAN or Tailscale address.

## 4. What the agent can do

Read-only by default:

- `list_projects`, `list_project_files`, `read_project_file`, `search_project`
- `list_modules`, `list_services`, `get_status`, `get_jobs`, `get_diagnostics`

With **Allow write**:

- `write_project_file`, `apply_patch` — edit code
- `run_command` — run builds/tests inside Alpine (install a toolchain module first)
- `git` — status/diff/log/add/commit/checkout/push/pull
- `restart_server`, `emergency`, `module_action`

Every call is written to **Logs → mcp-audit.jsonl** (`get_audit_log`).

## 5. Typical loop

1. `list_projects` → pick a project.
2. `search_project` / `read_project_file` → understand the code.
3. `apply_patch` / `write_project_file` → change it.
4. `run_command` → run the tests or build.
5. `git` with action `commit` and args like `-m "fix: ..."`.