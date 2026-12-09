package dev.phoneserver

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONObject
import java.security.MessageDigest

/**
 * The web dashboard: a single-page UI (assets/dashboard.html) plus a JSON API to manage
 * modules, apps and deployments. Runs inside [ServerService], beside the supervisor, so
 * restarting services doesn't take it down.
 *
 * Auth: log in with the dashboard password (shown in the app) for a session cookie, or send
 * it as "Authorization: Bearer <password>" from scripts.
 */
class Dashboard(private val ctx: Context) {
    private val cfg = Config(ctx)
    private val paths = Paths(ctx)
    private val apps = Apps(ctx, paths)
    private val deploys = Deploys(ctx, paths)
    private val deployApi = DeployApi(ctx, paths)
    private val alpine = Alpine(ctx, paths)
    private val files = FileBrowser(ctx, paths)
    private val ssh = SshAdmin(paths, alpine)
    private val auth = AuthSecurity(cfg.dashboardAuth, persist = { cfg.dashboardAuth = it })
    // Room for live views and downloads forwarded to other phones, which hold a thread each.
    private val http = Http(cfg.dashboardPort, threads = 32, handler = ::handle)
    private val cluster = Cluster(ctx) { r, peer -> route(r, peer) }
    private val network = NetworkTools(ctx, paths)
    private val ai = Ai(ctx)
    private val solver = Solver(ctx, cfg)
    private val wol = WakeOnLan(ctx, cfg)
    private val mail = Mail(cfg, apps, alpine)
    private val repeater = WifiRepeater.get(ctx)
    private val routines = Routines(ctx, ai)
    private val databases = Databases(paths, files, apps, deploys, alpine)
    private val mcp = Mcp(ctx, cfg, files, ai) { route(it) }
    private val firewall: Firewall = Firewall(ctx) { domains.apply() }
    private val domains: Domains = Domains(ctx, paths, deploys, apps) { firewall.rules }
    private val ddns = Ddns(ctx)
    private val uiPrefs = UiPrefs(java.io.File(paths.root, "ui-prefs.json"))
private val directShare = DirectShare(lanNetworks = ::shareNetworks)
    // DNS-over-HTTPS bound to loopback only: Tailscale Serve is the only way in, with its
    // .ts.net certificate terminating TLS in front of it.
    private val doh = Http(Doh.PORT, threads = 4, bindAddress = java.net.InetAddress.getLoopbackAddress(), handler = Doh::route)

    fun start() {
        http.start()
        runCatching { doh.start() }
        phoneInstance = this
        ai.start()
        solver.start()
        routines.start()
        domains.start()
        ddns.start()
        repeater.resume()
        try {
            cluster.start()
        } catch (e: java.io.IOException) {
            Jobs.line("cluster port could not open: ${e.message}")
        }
    }

    fun stop() {
        if (phoneInstance === this) phoneInstance = null
        routines.stop()
        repeater.suspend()
        ddns.stop()
        ai.stop()
        solver.stop()
        network.stop()
        databases.close()
        cluster.stop()
        DesktopLink.closeIfInitialized()
        http.stop()
        doh.stop()
    }

    private fun shareNetworks(): List<Cidr> = runCatching {
        val connectivity = ctx.getSystemService(ConnectivityManager::class.java)
        connectivity.allNetworks.flatMap { network ->
            val capabilities = connectivity.getNetworkCapabilities(network)
            if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true &&
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) != true) return@flatMap emptyList()
            connectivity.getLinkProperties(network)?.linkAddresses.orEmpty().mapNotNull { link ->
                FirewallCore.parseCidr("${link.address.hostAddress}/${link.prefixLength}")?.takeIf { it.prefix > 0 }
            }
        }
    }.getOrDefault(emptyList())

    private fun handle(r: Request): Response {
        // Loopback (the phone itself) is never blocked; see FirewallCore.allows.
        if (!firewall.allows(r)) return Response.error(403, "This address is blocked by the dashboard firewall")
        if (r.path == DirectShare.API || r.path.startsWith("${DirectShare.API}/")) {
            return directShare.handle(r) { authorized(r) }
        }
        if (r.path.startsWith("/api/shares/")) {
            return sharesApi(r);
        }
        if (r.method == "GET") when (r.path) {
            "/share", "/share/" -> return Response(200, sharePage, "text/html; charset=utf-8", DirectShare.PAGE_HEADERS)
            "/share/app.js" -> return Response(200, shareScript, "text/javascript; charset=utf-8", DirectShare.PAGE_HEADERS)
        }
        if (r.method == "GET" && (r.path == "/" || r.path == "/index.html")) return page(r)
        if (r.method == "GET" && r.path == "/favicon.svg") {
            val svg = ctx.assets.open("favicon.svg").use { it.readBytes() }
            return Response(200, svg, "image/svg+xml", mapOf("Cache-Control" to "max-age=86400"))
        }
        if (r.method == "GET" && r.path.startsWith("/vendor/")) return vendor(r)
        if (r.method == "GET" && r.path.startsWith("/guides/")) return pngAsset("guides", r.path.removePrefix("/guides/"))
        if (r.method == "GET" && r.path.startsWith("/module-icons/")) {
            return pngAsset("module-icons", r.path.removePrefix("/module-icons/"))
        }
        if (r.path.startsWith("/desktop/v1/")) return DesktopLink.get(ctx).handle(r)
        // MCP clients use their own token, not a dashboard session.
        if (r.path == "/mcp" || r.path.startsWith("/mcp/")) return mcp.handle(r)
        // Deploy hooks for CI: authenticated by their own token or signature, not a session.
        if (r.path.startsWith("/hooks/")) return deployApi.hook(r)
        if (!r.path.startsWith("/api/")) return Response.error(404, "not found")
        val terminal = r.path == "/api/terminal" || r.path.startsWith("/api/nodes/") && r.path.endsWith("/terminal")
        if (!AuthSecurity.browserAllowed(r.method, r.headers, terminal)) {
            return Response.error(403, "Use the dashboard from its own address")
        }
        if (r.path == "/api/login" && r.method == "POST") return login(r)
        authorized(r)?.let { return it }
        val seg = r.path.removePrefix("/api/").split('/')
        if (seg[0] == "nodes" && seg.size >= 3) return cluster.proxy(r, seg[1], seg.drop(2)) { sessionValid(r) }
        if (seg[0] == "cluster") return clusterRoute(r, seg.drop(1))
        return route(r)
    }

    /** Still logged in: rechecked while a forwarded terminal is open. */
    private fun sessionValid(r: Request) = synchronized(auth) {
        auth.session(r.cookie(COOKIE)) || AuthSecurity.bearer(r.headers)?.let(::passwordMatches) == true
    }

    private fun clusterRoute(r: Request, seg: List<String>): Response {
        val body = if (r.method == "POST") r.json() else JSONObject()
        return when {
            r.method == "GET" && seg.isEmpty() -> Response.json(cluster.json())
            r.method != "POST" -> Response.error(404, "No such cluster endpoint")
            seg == listOf("discover") -> { cluster.discovery.discover(); Response.ok() }
            seg == listOf("pair") -> {
                val target = body.optString("address").trim()
                // "host", "host:port" or "[v6]:port"
                val m = Regex("""^\[?([0-9A-Za-z.:%-]+?)]?(?::(\d{1,5}))?$""").matchEntire(target)
                    ?: return Response.error(400, "Enter the other phone's address, like 192.168.1.20")
                cluster.pair(m.groupValues[1], m.groupValues[2].toIntOrNull() ?: ClusterState.PORT)
            }
            seg == listOf("pair", "cancel") -> { cluster.cancelPairing(); Response.ok() }
            seg.size == 3 && seg[0] == "requests" && seg[2] in setOf("approve", "reject") ->
                if (if (seg[2] == "approve") cluster.approve(seg[1]) else cluster.reject(seg[1])) Response.ok()
                else Response.error(404, "That request expired; ask again from the other phone")
            seg.size == 3 && seg[0] == "members" && seg[2] == "remove" ->
                if (cluster.remove(seg[1])) Response.ok() else Response.error(404, "No such phone in the cluster")
            seg == listOf("leave") -> Response.json(cluster.leave())
            seg == listOf("name") -> {
                val name = Peer.cleanName(body.optString("name"))
                if (name.isEmpty()) return Response.error(400, "Enter a name")
                cluster.state.rename(name)
                Response.ok()
            }
            else -> Response.error(404, "No such cluster endpoint")
        }
    }

    /**
     * The single-page UI, gzipped once and revalidated by ETag: it only changes when the app
     * is updated, so browsers usually get a 304 instead of the page.
     */
    private fun page(r: Request): Response {
        val etag = "\"${ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime}\""
        val headers = SECURITY_HEADERS + mapOf("ETag" to etag, "Cache-Control" to "no-cache", "Vary" to "Accept-Encoding")
        if (r.headers["if-none-match"] == etag) return Response(304, ByteArray(0), "text/html; charset=utf-8", headers)
        val gzip = r.headers["accept-encoding"].orEmpty().contains("gzip")
        return Response(
            200, if (gzip) pageGzip else pageRaw, "text/html; charset=utf-8",
            if (gzip) headers + ("Content-Encoding" to "gzip") else headers,
        )
    }

    /** Third-party files (xterm.js), gzipped once; the page asks for them with a version, so cache them long. */
    private val vendorCache = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()

    private fun vendor(r: Request): Response {
        val name = r.path.removePrefix("/vendor/")
        if (name !in VENDOR) return Response.error(404, "not found")
        val gz = vendorCache.getOrPut(name) {
            java.io.ByteArrayOutputStream().also { out ->
                java.util.zip.GZIPOutputStream(out).use { z -> ctx.assets.open("vendor/$name").use { it.copyTo(z) } }
            }.toByteArray()
        }
        val type = when { name.endsWith(".woff2") -> "font/woff2"; name.endsWith(".css") -> "text/css"; else -> "text/javascript" }
        val headers = mapOf("Cache-Control" to "max-age=2592000, immutable", "Vary" to "Accept-Encoding")
        return if (r.headers["accept-encoding"].orEmpty().contains("gzip")) Response(200, gz, type, headers + ("Content-Encoding" to "gzip"))
        else Response(200, ctx.assets.open("vendor/$name").use { it.readBytes() }, type, headers)
    }

    /** Bundled guide screenshots and module logos change only with the app. */
    private fun pngAsset(directory: String, name: String): Response {
        if (!Regex("[a-z0-9-]+\\.png").matches(name)) return Response.error(404, "not found")
        val bytes = try {
            ctx.assets.open("$directory/$name").use { it.readBytes() }
        } catch (_: java.io.IOException) {
            return Response.error(404, "not found")
        }
        return Response(200, bytes, "image/png", mapOf("Cache-Control" to "max-age=86400"))
    }

    private val pageRaw by lazy { ctx.assets.open("dashboard.html").use { it.readBytes() } }
    private val sharePage by lazy { ctx.assets.open("shares.html").use { it.readBytes() } }
    private val shareScript by lazy { ctx.assets.open("shares.js").use { it.readBytes() } }
    private val pageGzip by lazy {
        java.io.ByteArrayOutputStream().also { out -> java.util.zip.GZIPOutputStream(out).use { it.write(pageRaw) } }.toByteArray()
    }

    /** The API itself; [peer] is set when another phone in the cluster sent the request. */
    private fun route(r: Request, peer: Peer? = null): Response {
        if (r.path.startsWith("/api/desktop/")) return DesktopLink.get(ctx).api(r)
        if (r.path == "/api/macropads" || r.path.startsWith("/api/macropads/")) return MacroPads.get(ctx).api(r)
        val seg = r.path.removePrefix("/api/").split('/')
        return when {
            r.method == "POST" && seg == listOf("logout") -> {
                auth.logout(r.cookie(COOKIE))
                Response.json(JSONObject().put("ok", true), headers = mapOf("Set-Cookie" to "$COOKIE=; Max-Age=0; Path=/; HttpOnly; SameSite=Strict"))
            }
            seg.firstOrNull() == "camera" -> cameraRoute(r, seg.drop(1))
            seg.firstOrNull() == "ai" && seg.getOrNull(1) in setOf("routines", "briefs", "speak") -> routines.handle(r, seg.drop(1))
            seg.firstOrNull() == "ai" -> ai.handle(r, seg.drop(1))
            seg.firstOrNull() == "wol" -> wol.handle(r, seg.drop(1))
            seg.firstOrNull() == "mail" -> mail.handle(r, seg.drop(1))
            seg.firstOrNull() == "repeater" -> repeater.handle(r, seg.drop(1))
            seg.firstOrNull() == "mcp" -> mcp.api(r, seg.drop(1), peer != null)
            seg.firstOrNull() == "network" -> network.handle(r, seg.drop(1))
            seg.firstOrNull() == "ddns" -> ddns.handle(r, seg.drop(1))
            r.method == "GET" && seg == listOf("domains", "services") ->
                Response.json(ServiceNames.json(ctx, paths, apps, cfg))
            r.method == "POST" && seg == listOf("domains", "services") ->
                Response.json(ServiceNames.json(ctx, paths, apps, cfg)
                    .put("added", ServiceNames.publish(ctx, paths, apps, cfg)))
            seg.firstOrNull() == "domains" -> domains.handle(r, seg.drop(1))
            seg.firstOrNull() == "firewall" -> firewall.handle(r, seg.drop(1))
            seg.firstOrNull() == "ui" && seg.getOrNull(1) == "prefs" -> uiPrefs.handle(r, seg.drop(2))
            r.method == "GET" && seg == listOf("status") -> Response.json(status())
            // Everything the overview shows, in one request instead of four.
            r.method == "GET" && seg == listOf("overview") -> Response.json(
                JSONObject().put("status", status()).put("modules", modules()).put("deploys", deploysJson()).put("services", servicesJson())
            )
            r.method == "GET" && seg == listOf("settings") -> Response.json(settings())
            r.method == "POST" && seg == listOf("settings") -> saveSettings(r)
            r.method == "GET" && seg == listOf("modules") -> {
                if (r.query["check"] == "1") AppUpdates.maybeCheckAsync(ctx, force = false)
                Response.json(modules())
            }
            r.method == "POST" && seg == listOf("modules", "check-updates") -> checkModuleUpdates()
            r.method == "POST" && seg == listOf("modules", "update-all") -> updateAllModules(r)
            r.method == "GET" && seg.size == 3 && seg[0] == "modules" && seg[2] == "export" -> exportApp(seg[1], r, peer)
            r.method == "POST" && seg.size == 3 && seg[0] == "modules" && seg[2] == "import" -> importApp(seg[1], r)
            r.method == "GET" && seg == listOf("backup") -> backup()
            r.method == "POST" && seg == listOf("backup", "prepare") ->
                BackupJob.start(ctx, apps, cfg, alpine, paths)?.let { Response.error(409, it) } ?: Response.json(BackupJob.status())
            r.method == "GET" && seg == listOf("backup", "status") -> Response.json(BackupJob.status())
            r.method == "GET" && seg == listOf("backup", "file") -> backupFile()
            r.method == "POST" && seg == listOf("backup", "save") -> backupSave()
            r.method == "POST" && seg == listOf("backup", "prepare") ->
                BackupJob.start(ctx, apps, cfg, alpine, paths)?.let { Response.error(409, it) } ?: Response.json(BackupJob.status())
            r.method == "GET" && seg == listOf("backup", "status") -> Response.json(BackupJob.status())
            r.method == "GET" && seg == listOf("power") -> Response.json(Power.status(ctx))
            r.method == "POST" && seg == listOf("power", "apply") -> Response.json(Power.apply(ctx, r.json().optString("profile")))
            r.method == "GET" && seg == listOf("power", "apps") -> Response.json(Power.apps(ctx))
            r.method == "GET" && seg == listOf("phone", "apps") -> Response.json(Power.installedApps(ctx))
            r.method == "GET" && seg == listOf("phone", "battery") -> Response.json(JSONObject()
                .put("exempt", Power.batteryExempt(ctx))
                .put("manufacturer", android.os.Build.MANUFACTURER)
                .put("model", android.os.Build.MODEL)
                .put("autostart", cfg.autostart)
                .put("screens", Power.oemScreens(ctx)))
            r.method == "POST" && seg == listOf("phone", "battery") -> {
                val body = r.json()
                val message = when (body.optString("action")) {
                    "exempt" -> Power.askBatteryExemption(ctx)
                    "open" -> Power.openOemScreen(ctx, body.optString("id"))
                    else -> "Unknown action"
                }
                Response.json(JSONObject().put("message", message))
            }
            r.method == "POST" && seg == listOf("power", "usage") -> Response.json(JSONObject().put("ok", true).put("message", Power.askUsageAccess(ctx)))
            r.method == "POST" && seg == listOf("power", "app") ->
                r.json().let { b -> Power.act(ctx, b.optString("package"), b.optString("action"))?.let { Response.error(409, it) } ?: Response.ok() }
            r.method == "GET" && seg == listOf("phone", "admin") -> Response.json(PhoneAdmin.status(ctx))
            r.method == "POST" && seg == listOf("phone", "admin") -> {
                val body = r.json()
                when (body.optString("action")) {
                    "lock" -> if (!PhoneAdmin.lock(ctx)) Response.error(409, "Activate the device administrator first") else Response.json(PhoneAdmin.status(ctx))
                    "wipe" -> {
                        if (!PhoneAdminCore.wipeConfirmed(body.optString("confirm")))
                            Response.error(400, "Type ${PhoneAdminCore.WIPE_CONFIRMATION} to erase this phone")
                        else if (!PhoneAdmin.wipe(ctx)) Response.error(409, "Activate the device administrator first")
                        else Response.json(PhoneAdmin.status(ctx).put("message", "Erasing the phone"))
                    }
                    "password" -> {
                        val password = body.optString("password")
                        if (!PhoneAdminCore.validPassword(password))
                            Response.error(400, "The password must be 4 to 64 characters")
                        else if (!PhoneAdmin.resetPassword(ctx, password)) Response.error(409, "Activate the device administrator first")
                        else Response.json(PhoneAdmin.status(ctx).put("message", "Password changed"))
                    }
                    else -> Response.error(400, "action must be lock, wipe or password")
                }
            }
            r.method == "GET" && seg == listOf("shizuku") -> Response.json(ShizukuBridge.status(ctx))
            r.method == "POST" && seg == listOf("shizuku", "grant") ->
                ShizukuBridge.requestPermission()?.let { Response.error(409, it) } ?: Response.ok()
            r.method == "POST" && seg == listOf("shizuku", "open") -> Response.json(ShizukuBridge.open(ctx))
            r.method == "POST" && seg == listOf("backup", "restore") -> restore(r)
            r.method == "GET" && seg.size == 3 && seg[0] == "modules" && seg[2] == "connection" -> moduleConnection(seg[1])
            r.method == "POST" && seg.size == 3 && seg[0] in setOf("modules", "deploys") && seg[2] == "move" -> startMove(seg[0], seg[1], r)
            seg[0] == "deploys" && seg.size >= 3 && seg[2] in DeployApi.ACTIONS -> deployApi.handle(r, seg[1], seg[2], seg.drop(3), peer)
            r.method == "GET" && seg.size == 3 && seg[0] == "deploys" && seg[2] == "config" -> {
                // The full config includes secrets (env, repo token): only for a phone taking it over.
                if (peer == null) return Response.error(403, "Only other phones in the cluster can read this")
                deploys.get(seg[1])?.let { Response.json(it.toStored()) } ?: Response.error(404, "no deployment ${seg[1]}")
            }
            r.method == "POST" && seg.size == 3 && seg[0] == "modules" -> moduleAction(seg[1], seg[2], r)
            r.method == "GET" && seg.size == 3 && seg[0] == "services" && seg[2] == "logs" -> logs(seg[1])
            r.method == "POST" && seg.size == 3 && seg[0] == "services" && seg[2] == "restart" -> restart(seg[1])
            r.method == "POST" && seg.size == 3 && seg[0] == "services" && seg[2] == "start" -> startService(seg[1])
            r.method == "POST" && seg.size == 3 && seg[0] == "services" && seg[2] == "stop" -> stopService(seg[1])
            r.method == "POST" && seg == listOf("server", "restart") -> {
                ServerService.restart(ctx)
                Response.ok()
            }
            r.method == "GET" && seg == listOf("job") -> Response.json(job())
            r.method == "GET" && seg == listOf("services") -> Response.json(servicesJson())
            r.method == "GET" && seg == listOf("deploys") -> Response.json(deploysJson())
            r.method == "POST" && seg == listOf("deploys") -> createDeploy(r)
            r.method == "POST" && seg.size == 3 && seg[0] == "deploys" -> deployAction(seg[1], seg[2])
            r.method == "DELETE" && seg.size == 2 && seg[0] == "deploys" -> deleteDeploy(seg[1])
            seg.firstOrNull() == "db" -> databases.handle(r, seg.drop(1).filter { it.isNotEmpty() })
            seg.firstOrNull() == "docs" -> databases.handleDocs(r, seg.drop(1).filter { it.isNotEmpty() })
            seg[0] == "files" -> files.handle(r, seg.drop(1).filter { it.isNotEmpty() })
            r.method == "GET" && seg == listOf("terminal") ->
                if (peer != null) Terminal.open(r, ServerService.running, fromPeer = true) { cluster.state.byFingerprint(r.peer) != null }
                else Terminal.open(r, ServerService.running) { sessionValid(r) }
            seg[0] == "ssh" -> ssh.handle(r, seg.drop(1))
            seg[0] == "tailscale" -> tailscaleRoute(r, seg.drop(1))
            r.method == "GET" && seg == listOf("update") -> Response.json(Updater.json(ctx, r.query["refresh"] == "1"))
            r.method == "POST" && seg == listOf("update", "install") ->
                Updater.installVersion(ctx, r.query["version"] ?: r.json().optString("version").ifBlank { null })
                    ?.let { Response.error(409, it) } ?: Response.ok()
            r.method == "POST" && seg == listOf("update", "apply") ->
                Updater.applyDownloaded(ctx)?.let { Response.error(409, it) } ?: Response.ok()
            r.method == "POST" && seg == listOf("update", "upload") ->
                Updater.installUpload(ctx, r)?.let { Response.error(409, it) }
                    ?: Updater.error?.let { Response.error(400, it) } ?: Response.ok()
            r.method == "GET" && seg == listOf("update", "prefs") -> Response.json(updatePrefsJson(cfg))
            r.method == "POST" && seg == listOf("update", "prefs") -> {
                saveUpdatePrefs(cfg, r.json())
                Response.json(updatePrefsJson(cfg))
            }
            seg.firstOrNull() == "emergency" -> emergencyRoute(r, seg.drop(1))
            r.method == "GET" && seg == listOf("ha") -> Response.json(Ha(ctx, cfg, apps).status())
            r.method == "POST" && seg == listOf("ha") -> {
                val body = r.json()
                if (body.has("failover")) {
                    cfg.haFailover = body.optString("failover")
                    if (r.peer == null) broadcastHa(JSONObject().put("failover", cfg.haFailover))
                }
                if (body.has("failAfter")) {
                    cfg.haFailAfter = body.optInt("failAfter", cfg.haFailAfter)
                    if (r.peer == null) broadcastHa(JSONObject().put("failAfter", cfg.haFailAfter))
                }
                if (body.has("singleActive")) {
                    cfg.haSingleActive = body.getBoolean("singleActive")
                    if (r.peer == null) broadcastHa(JSONObject().put("singleActive", cfg.haSingleActive))
                }
                val id = body.optString("id")
                if (id.isEmpty()) Response.json(Ha(ctx, cfg, apps).status())
                else if (apps.catalog.none { it.id == id }) Response.error(404, "no module $id")
                else if (body.has("primary")) {
                    // One phone owns each HA app; every member stores the same choice.
                    cfg.setHaPrimary(id, body.optString("primary").ifEmpty { null })
                    // A move or a promotion carries a newer term; adopting it fences the old owner.
                    val term = body.optLong("term", 0)
                    if (term > cfg.haTerm(id)) cfg.setHaTerm(id, term)
                    if (r.peer == null) broadcastHa(JSONObject().put("id", id)
                        .put("primary", cfg.haPrimary[id] ?: "").put("term", term))
                    runCatching { Ha(ctx, cfg, apps).watch() }
                    Response.json(Ha(ctx, cfg, apps).status())
                } else if (body.has("sync")) {
                    // Sync: just run the HA watch to recompute owners from the latest heartbeat data.
                    Ha(ctx, cfg, apps).watch()
                    if (r.peer == null) broadcastHa(JSONObject().put("sync", 1).put("id", id))
                    Response.json(Ha(ctx, cfg, apps).status())
                } else if (body.has("failover")) {
                    // Force a failover: the primary phone is forced to stop, the next healthy one takes over.
                    val c = Cluster.instance ?: return Response.error(503, "No cluster")
                    val primary = cfg.haPrimary[id] ?: return Response.error(409, "No primary set")
                    if (primary == c.state.id) {
                        // This phone is the primary: stop it here and move the term forward.
                        cfg.setDisabled(id, true)
                        cfg.setHaTerm(id, cfg.haTerm(id) + 1)
                        cfg.setHaOwner(id, null)
                    } else {
                        // Another phone is primary: tell it to stop.
                        val peer = c.state.peer(primary)
                        if (peer == null) return Response.error(409, "Primary phone not in cluster")
                        runCatching { c.peerJson(peer, "POST", "/api/ha", JSONObject().put("id", id).put("on", false)) }
                    }
                    if (r.peer == null) broadcastHa(JSONObject().put("failover", 1).put("id", id))
                    Ha(ctx, cfg, apps).watch()
                    Response.json(Ha(ctx, cfg, apps).status())
                } else {
                    val on = body.optBoolean("on")
                    cfg.setHa(id, on)
                    // Turning HA off must not leave an app stopped because this phone was a follower.
                    if (!on && id in cfg.haStopped) { cfg.setDisabled(id, false); cfg.markHaStopped(id, false) }
                    if (r.peer == null) broadcastHa(JSONObject().put("id", id).put("on", on))
                    if (!cfg.haSingleActive) Ha(ctx, cfg, apps).watch()
                    Response.json(Ha(ctx, cfg, apps).status())
                }
            }
            seg.firstOrNull() == "adguard" && seg.getOrNull(1) == "tls" -> when {
                r.method == "GET" -> Response.json(AdGuardTls.status(ctx))
                r.method == "POST" && seg.getOrNull(2) == "enable" -> AdGuardTls.enable(ctx)?.let { Response.error(409, it) } ?: Response.ok()
                r.method == "POST" && seg.getOrNull(2) == "disable" -> AdGuardTls.disable(ctx)?.let { Response.error(409, it) } ?: Response.ok()
                else -> Response.error(404, "unknown encrypted-DNS action")
            }
            else -> Response.error(404, "no such endpoint")
        }
    }

    // --- auth ---------------------------------------------------------------------------

    private fun login(r: Request): Response = synchronized(auth) {
        val password = r.json().optString("password")
        val result = auth.password(r.client) { passwordMatches(password) }
        if (result.accepted) newSession(r) else authError(result)
    }

    private fun newSession(r: Request): Response {
        val token = auth.newSession()
        return Response.json(
            JSONObject().put("ok", true),
            headers = mapOf("Set-Cookie" to "$COOKIE=$token; Max-Age=${AuthSecurity.SESSION_MS / 1000}; Path=/; HttpOnly; SameSite=Strict" +
                if (AuthSecurity.secureCookie(r.headers)) "; Secure" else ""),
        )
    }

    private fun authorized(r: Request): Response? = synchronized(auth) {
        if (auth.session(r.cookie(COOKIE))) return null
        val bearer = AuthSecurity.bearer(r.headers) ?: return Response.error(401, "log in first")
        val result = auth.password(r.client) { passwordMatches(bearer) }
        if (result.accepted) null else authError(result)
    }

    private fun authError(result: AuthSecurity.Result, status: Int = 401): Response = if (result.retrySeconds > 0) {
        Response.json(JSONObject().put("error", "Too many password attempts. Try again in ${result.retrySeconds} seconds.")
            .put("retryAfter", result.retrySeconds), 429, mapOf("Retry-After" to result.retrySeconds.toString()))
    } else Response.error(status, "Incorrect password")

    private fun passwordMatches(given: String) = cfg.dashboardPassword.let { pw ->
        pw.isNotEmpty() && MessageDigest.isEqual(given.toByteArray(), pw.toByteArray())
    }

    // --- views --------------------------------------------------------------------------

    private fun status(): JSONObject {
        val d = Device(ctx)
        return JSONObject()
            .put("model", d.model)
            .put("android", d.android)
            .put("battery", d.batteryPercent)
            .put("batteryTemp", d.batteryTempC.toDouble())
            .put("charging", d.charging)
            .put("hot", d.hot)
            .put("ramFreeMb", d.ramFreeMb)
            .put("ramTotalMb", d.ramTotalMb)
            .put("storageFreeMb", d.storageFreeMb)
            .put("storageTotalMb", d.storageTotalMb)
            .put("ips", jsonArray(d.ips))
            .put("uptime", d.uptimeS)
            .put("running", ServerService.running)
            .put("version", ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName)
            .put("metrics", Metrics.sample(ctx))
            .put("node", JSONObject().put("id", cluster.state.id).put("name", cluster.name))
    }

    private fun servicesJson() = jsonArray(
        ServerService.supervisor?.daemons.orEmpty().map { d ->
            JSONObject().put("name", d.spec.name).put("state", d.state.name.lowercase()).put("restarts", d.restarts)
        }
    )

    private fun deploysJson() = jsonArray(deploys.all().map { it.toJson(daemon(it.service), deploys.state(it, alpine)) })

    private fun daemon(name: String) = ServerService.supervisor?.daemons?.firstOrNull { it.spec.name == name }

    private fun serviceJson(o: JSONObject, name: String): JSONObject {
        val d = daemon(name) ?: return o.put("state", "stopped")
        return o.put("state", d.state.name.lowercase()).put("restarts", d.restarts)
    }

    /** Aggregate state of an app's processes: the least healthy one wins. */
    private fun appState(o: JSONObject, a: AppDef): JSONObject {
        val ds = a.serviceNames.map(::daemon)
        if (ds.any { it == null }) return o.put("state", "stopped")
        val order = listOf("running", "starting", "stopped", "backoff")
        val worst = ds.filterNotNull().maxByOrNull { order.indexOf(it.state.name.lowercase()) }!!
        return o.put("state", worst.state.name.lowercase()).put("restarts", ds.sumOf { it!!.restarts })
    }

    /** Every module the user can add or remove: built-ins and catalog apps. */
    private fun modules(): JSONObject {
        val core = jsonArray(CORE.map { m ->
            serviceJson(
                JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("description", m.description)
                    .put("port", if (m.id == "ssh") cfg.sshPort else m.port)
                    .put("kind", "core")
                    .put("installed", true)
                    .put("enabled", coreEnabled(m.id))
                    .apply { if (m.id == "tailscale") put("tailscale", tailscaleJson()) },
                m.service,
            )
        })
        val catalog = jsonArray(apps.catalog.map { a ->
            val installed = apps.isInstalled(a)
            val o = JSONObject()
                .put("id", a.id)
                .put("name", a.name)
                .put("description", a.description)
                .put("category", a.category)
                .put("port", a.port)
                .put("openable", a.openable)
                .put("hasConnection", installed && a.connection != null)
                .put("size", a.size)
                .put("kind", "app")
                .put("installed", installed)
                .put("enabled", !cfg.isDisabled(a.id))
                .put("storageLabel", a.storageLabel ?: JSONObject.NULL)
                .put("storageDir", cfg.storageDir(a) ?: JSONObject.NULL)
                .put("sharedWith", jsonArray(apps.sharing(a).map { it.name }))
                .apply {
                    if (a.i18n.isNotEmpty()) put("i18n", JSONObject(a.i18n.mapValues { JSONObject(it.value) }))
                }
            if (installed) {
                AppUpdates.statusFor(ctx, apps, alpine, a)?.let { o.put("update", it.toJson()) }
            }
            a.serviceNames.mapNotNull(::daemon).lastOrNull()?.let { d ->
                a.noticePattern?.let { p ->
                    d.log.tail(400).asReversed().firstNotNullOfOrNull { l -> p.find(l) }?.let { m ->
                        o.put("notice", SensitiveDataCore.redactLog(a.noticeText.orEmpty().replace("$1", m.groupValues.getOrElse(1) { "" })))
                    }
                }
            }
            o.put("services", jsonArray(a.serviceNames))
            appState(o, a)
        })
        val cameraAllowed = cameraPermission()
        val microphoneAllowed = microphonePermission()
        core.put(JSONObject().put("id", "camera").put("name", "IPCam")
            .put("description", "Remote photos, video, flash, microphone and speaker announcements. Enable access in the phone app.")
            .put("port", 0).put("kind", "core").put("installed", true).put("enabled", cfg.cameraEnabled)
            .put("cameraPermission", cameraAllowed).put("microphonePermission", microphoneAllowed)
            .put("state", when {
                !cfg.cameraEnabled -> "stopped"
                !cameraAllowed -> "error"
                CameraService.instance == null -> "stopped"
                else -> "ready"
            })
            .apply {
                when {
                    !cameraAllowed -> put("notice", "Camera permission is missing. On the phone open Settings → Apps → Phone Server → Permissions and allow Camera.")
                    cfg.cameraEnabled && CameraService.instance == null ->
                        put("notice", "IPCam is on but the camera service is not armed. Turn IPCam off and on here, or open Phone Server on the phone.")
                }
            })
        core.put(JSONObject().put("id", "ai").put("name", "AI")
            .put("description", "Chat and an OpenAI-compatible API for your other apps, with models on this phone or cloud services you connect.")
            .put("port", AiCore.PORT).put("kind", "core").put("installed", true).put("enabled", ai.cfg.enabled)
            .put("state", if (ai.running) "running" else "stopped"))
        core.put(JSONObject().put("id", "wol").put("name", "Wake on LAN")
            .put("description", "Wake computers at home from anywhere: the phone sends the magic packet on your network.")
            .put("port", 0).put("kind", "core").put("installed", true).put("enabled", cfg.wolEnabled)
            .put("state", if (cfg.wolEnabled) "ready" else "stopped"))
        core.put(JSONObject().put("id", "solver").put("name", "Cloudflare solver")
            .put("description", "Passes Cloudflare's browser checks for Prowlarr with this phone's own WebView, so indexers behind them work. A FlareSolverr stand-in that only this phone can reach; Prowlarr and its indexers are connected to it for you.")
            .put("port", 0).put("kind", "core").put("installed", true).put("enabled", cfg.solverEnabled)
            .put("state", if (solver.running) "running" else "stopped")
            .put("notice", solver.lastError?.let { "The last check failed: $it" }))
        core.put(JSONObject().put("id", "repeater").put("name", "Wi-Fi repeater")
            .put("description", "Share this phone's internet over its own Wi-Fi network (Wi-Fi Direct) through built-in HTTP and SOCKS5 proxies. No root; devices set a proxy.")
            .put("port", RepeaterCore.HTTP_PORT).put("kind", "core").put("installed", true).put("enabled", cfg.repeaterEnabled)
            .put("state", repeater.json().getString("state")))
        core.put(network.module())
        // Typical memory and CPU use, shown on each module card.
        val resources = ModuleResources.all(ctx)
        for (list in listOf(core, catalog)) for (i in 0 until list.length()) {
            val m = list.getJSONObject(i)
            resources[m.getString("id")]?.let { m.put("resources", it.json()) }
        }
        return JSONObject().put("core", core).put("apps", catalog).put("job", job())
            .put("updateChecking", AppUpdates.checking)
    }

    private fun job() = JSONObject()
        .put("title", Jobs.title ?: JSONObject.NULL)
        .put("running", Jobs.running)
        .put("error", Jobs.error ?: JSONObject.NULL)
        .put("log", jsonArray(Jobs.log.tail(200)))

    private fun logs(name: String): Response {
        if (name == "solver") return Response.json(JSONObject().put("name", name).put("lines", jsonArray(solver.log.tail(200))))
        val d = daemon(name) ?: return Response.error(404, "$name is not running")
        return Response.json(JSONObject().put("name", name).put("lines", jsonArray(d.log.tail(200).map(SensitiveDataCore::redactLog))))
    }

    // --- actions ------------------------------------------------------------------------

    private fun restart(name: String): Response {
        val d = daemon(name) ?: return Response.error(404, "$name is not running")
        d.restart()
        return Response.ok()
    }

    /** Starts a service the user had stopped; keeps it across server restarts. */
    private fun startService(name: String): Response {
        val d = daemon(name) ?: return Response.error(404, "$name is not running")
        cfg.servicesStopped = cfg.servicesStopped - name
        d.startNow()
        return Response.ok()
    }

    /** Stops a service and remembers it, so the supervisor does not bring it back. */
    private fun stopService(name: String): Response {
        val d = daemon(name) ?: return Response.error(404, "$name is not running")
        cfg.servicesStopped = cfg.servicesStopped + name
        d.stopNow()
        return Response.ok()
    }

    private fun checkModuleUpdates(): Response {
        if (Jobs.running) return Response.error(409, "another install is running")
        AppUpdates.maybeCheckAsync(ctx, force = true)
        return Response.json(modules())
    }

    private fun updateAllModules(r: Request): Response {
        if (Jobs.running) return Response.error(409, "another install is running")
        val requested = r.json().optJSONArray("ids")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }.toSet()
        }?.takeIf { it.isNotEmpty() }
        val ids = AppUpdatesCore.selectUpdateAllIds(
            AppUpdates.eligibleApps(ctx, apps, alpine).map { it.id },
            requested,
        )
        if (ids.isEmpty()) return Response.error(409, "No apps have updates available")
        ServerService.updateAll(ctx, ids)
        return Response.json(JSONObject().put("ok", true).put("ids", jsonArray(ids)))
    }

    private fun moduleConnection(id: String): Response {
        val app = apps.catalog.firstOrNull { it.id == id && it.connection != null && apps.isInstalled(it) }
            ?: return Response.error(404, "No module connection details")
        val connection = checkNotNull(app.connection)
        val password = connection.password(alpine.root) ?: return Response.error(404, "Default credentials are unavailable")
        return Response.json(JSONObject().put("port", app.port).put("username", connection.resolveUsername(alpine.root))
            .put("password", password).put("label", connection.label),
            headers = mapOf("Cache-Control" to "no-store"))
    }

    private fun moduleAction(id: String, action: String, r: Request): Response {
        if (id == "network") {
            if (action !in setOf("enable", "disable")) return Response.error(400, "Network tools can only be turned on or off")
            return network.enable(action == "enable")
        }
        if (id == "camera") {
            if (action !in setOf("enable", "disable")) return Response.error(400, "IPCam can only be enabled or disabled")
            if (action == "disable") {
                cfg.cameraEnabled = false
                CameraService.stop(ctx)
                return Response.ok()
            }
            if (!cameraPermission()) return Response.error(409,
                "Camera permission is missing. Allow Camera for Phone Server in Android Settings → Apps → Phone Server → Permissions.")
            cfg.cameraEnabled = true
            // The dashboard runs inside the foreground server, so it may arm the camera service.
            // Before 1.0.15 enabling only wrote the flag and nothing ever started the camera.
            return try {
                CameraService.arm(ctx)
                Response.ok()
            } catch (e: Exception) {
                cfg.cameraEnabled = false
                Response.error(409, "The camera service could not start: ${e.message ?: e.javaClass.simpleName}")
            }
        }
        if (id == "wol") {
            if (action !in setOf("enable", "disable")) return Response.error(400, "Wake on LAN can only be turned on or off")
            cfg.wolEnabled = action == "enable"
            return Response.ok()
        }
        if (id == "repeater") {
            if (action !in setOf("enable", "disable")) return Response.error(400, "The Wi-Fi repeater can only be turned on or off")
            return repeater.setEnabled(action == "enable")?.let { Response.error(409, it) } ?: Response.ok()
        }
        if (id == "solver") {
            if (action !in setOf("enable", "disable")) return Response.error(400, "The Cloudflare solver can only be turned on or off")
            cfg.solverEnabled = action == "enable"
            if (cfg.solverEnabled) solver.start() else solver.stop()
            return Response.ok()
        }
        if (id == "ai") {
            if (action !in setOf("enable", "disable")) return Response.error(400, "AI can only be turned on or off")
            ai.cfg.enabled = action == "enable"
            if (ai.cfg.enabled) ai.start() else ai.stop()
            // Starts or stops the on-phone model with the other services.
            ServerService.restart(ctx)
            return Response.ok()
        }
        CORE.firstOrNull { it.id == id }?.let { m ->
            when (action) {
                "enable", "disable" -> setCoreEnabled(m.id, action == "enable", r)?.let { return it }
                else -> return Response.error(400, "built-in modules can only be enabled or disabled")
            }
            ServerService.restart(ctx)
            return Response.ok()
        }
        val app = apps.catalog.firstOrNull { it.id == id } ?: return Response.error(404, "no module $id")
        if (Jobs.running && action in setOf("install", "update", "remove", "clear")) return Response.error(409, "another install is running")
        when (action) {
            "install" -> ServerService.install(ctx, app)
            "update" -> {
                if (!apps.isInstalled(app)) return Response.error(409, "${app.name} isn't installed")
                ServerService.update(ctx, app)
            }
            "remove" -> r.json().let {
                val library = it.optBoolean("deleteLibrary")
                if (library && !LibraryDeleteCore.confirmed(it.optString(LibraryDeleteCore.FIELD))) return Response.error(400, LibraryDeleteCore.REFUSED)
                ServerService.uninstall(ctx, app, it.optBoolean("deleteData") || library, library)
            }
            "clear" -> {
                if (!apps.isInstalled(app)) return Response.error(409, "${app.name} isn't installed")
                val body = r.json()
                val library = body.optBoolean("deleteLibrary")
                if (library && !LibraryDeleteCore.confirmed(body.optString(LibraryDeleteCore.FIELD))) return Response.error(400, LibraryDeleteCore.REFUSED)
                ServerService.clearData(ctx, app, library)
            }
            "enable", "disable" -> {
                cfg.setDisabled(app.id, action == "disable")
                ServerService.restart(ctx)
            }
            else -> return Response.error(400, "unknown action $action")
        }
        return Response.ok()
    }

    // --- moving apps between phones ----------------------------------------------------------

    /**
     * An app's data for the phone taking it over (see [ServerService.move]); ?size=1 only
     * measures it. The app must be off, so its database isn't copied mid-write.
     */
    /** Restores one module's data from an archive uploaded from the dashboard. */
    private fun importApp(id: String, r: Request): Response {
        val app = apps.catalog.firstOrNull { it.id == id } ?: return Response.error(404, "no module $id")
        if (!apps.isInstalled(app)) return Response.error(409, "${app.name} isn't installed on this phone")
        val roots = apps.archiveRoots(app, cfg, alpine, library = false)
        val tmp = java.io.File.createTempFile("import", ".bin", ctx.cacheDir)
        val written = try {
            tmp.outputStream().use { if (!r.bodyTo(it)) throw java.io.IOException("upload interrupted") }
            AppArchive.read(roots, tmp.inputStream())
        } finally {
            tmp.delete()
        }
        return Response.json(JSONObject().put("ok", true).put("bytes", written))
    }

    private fun exportApp(id: String, r: Request, peer: Peer?): Response {
        if (peer == null) return Response.error(403, "Only other phones in the cluster can copy an app's data")
        val app = apps.catalog.firstOrNull { it.id == id } ?: return Response.error(404, "no module $id")
        if (!apps.isInstalled(app)) return Response.error(409, "${app.name} isn't installed on ${cluster.name}")
        val library = r.query["library"] == "1"
        val roots = apps.archiveRoots(app, cfg, alpine, library)
        if (r.query["size"] == "1") {
            val lib = roots.firstOrNull { it.name == "library" }
            return Response.json(JSONObject()
                .put("bytes", AppArchive.size(roots.filter { it !== lib }))
                .put("libraryBytes", lib?.let { AppArchive.size(listOf(it)) } ?: 0)
                .put("sharedWith", jsonArray(apps.sharing(app).map { it.name })))
        }
        if (!cfg.isDisabled(app.id) || app.serviceNames.any { daemon(it) != null }) {
            return Response.error(409, "Turn ${app.name} off on ${cluster.name} first")
        }
        return Response(200, ByteArray(0), "application/octet-stream", stream = { AppArchive.write(roots, it) })
    }

    /** Recovery actions that work from the dashboard and MCP even when a module is misbehaving. */
    private fun emergencyRoute(r: Request, seg: List<String>): Response = when {
        r.method == "GET" && seg.isEmpty() -> Response.json(Emergency.status(ctx))
        r.method == "POST" && seg == listOf("safe-mode") ->
            Response.json(JSONObject().put("ok", true).put("disabled", org.json.JSONArray(Emergency.enterSafeMode(ctx))))
        r.method == "POST" && seg == listOf("safe-mode", "exit") ->
            Response.json(JSONObject().put("ok", true).put("enabled", Emergency.exitSafeMode(ctx)))
        r.method == "POST" && seg == listOf("reset-ui") ->
            Response.json(JSONObject().put("ok", Emergency.resetDashboardLayout(paths)))
        r.method == "POST" && seg == listOf("snapshot") ->
            Response.json(JSONObject().put("ok", Backup.snapshotSettings(paths)))
        r.method == "POST" && seg == listOf("restore-settings") ->
            Response.json(JSONObject().put("ok", Emergency.restoreSettings(ctx)))
        r.method == "POST" && seg == listOf("update-latest") ->
            Updater.installLatest(ctx)?.let { Response.error(409, it) }
                ?: Response.json(JSONObject().put("ok", true).put("queued", true))
        else -> Response.error(404, "unknown emergency action")
    }

    /** Streams one archive: every installed app's data, the Tailscale state, the app prefs and a manifest. */
    private fun backup(): Response {
        val roots = Backup.roots(apps, cfg, alpine, paths)
        val manifest = Backup.manifest(apps, cfg)
        return Response(200, ByteArray(0), "application/octet-stream", stream = { AppArchive.write(roots, it, manifest) })
    }

    /** The finished background backup, with a length so the browser can show download progress. */
    private fun backupFile(): Response {
        val f = BackupJob.file(ctx)
        if (!f.isFile) return Response.error(409, "Make a backup first")
        val name = "phone-server-backup.psbackup"
        return Response(
            200, ByteArray(0), "application/octet-stream",
            headers = mapOf("Content-Disposition" to "attachment; filename=\"$name\"", "Cache-Control" to "no-store"),
            stream = { out -> f.inputStream().use { it.copyTo(out) } },
            length = f.length(),
        )
    }

    /** Copies the finished backup to Downloads/PhoneServer so the user can move it anywhere. */
    private fun backupSave(): Response {
        val f = BackupJob.file(ctx)
        if (!f.isFile) return Response.error(409, "Make a backup first")
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(java.util.Date())
        val name = "phone-server-backup-$stamp.psbackup"
        val path = BackupTransfer.toDownloads(ctx, f, name) ?: return Response.error(500, "Couldn't write to Downloads")
        return Response.json(JSONObject().put("ok", true).put("path", path).put("name", name))
    }

    /**
     * Accepts a whole-server backup and restores it in the background: missing modules are
     * installed, data is unpacked, each module's on/off state is applied and the server restarts.
     * Progress is on `GET /api/job`.
     */
    private fun restore(r: Request): Response {
        val tmp = java.io.File.createTempFile("restore", ".psbackup", ctx.cacheDir)
        val complete = tmp.outputStream().buffered(1 shl 16).use { r.bodyTo(it) }
        if (!complete) { tmp.delete(); return Response.error(400, "upload interrupted") }
        val isArchive = try {
            tmp.inputStream().use { AppArchive.peekManifest(it) }
            true
        } catch (_: Exception) {
            false
        }
        if (!isArchive) { tmp.delete(); return Response.error(400, "This file is not a Phone Server backup") }
        ServerService.restoreBackup(ctx, tmp)
        return Response.json(JSONObject().put("ok", true).put("queued", true))
    }

    /** The update preferences, plus the recommended values so the UI can offer a reset. */
    private fun updatePrefsJson(cfg: Config): JSONObject {
        val p = cfg.updatePrefs
        val r = UpdatePrefsCore.RECOMMENDED
        return JSONObject()
            .put("channel", p.channel)
            .put("checkEveryHours", p.checkEveryHours)
            .put("notify", p.notify)
            .put("autoDownload", p.autoDownload)
            .put("autoInstall", p.autoInstall)
            .put("checkOnStart", p.checkOnStart)
            .put("checkOnWifi", p.checkOnWifi)
            .put("wifiOnly", p.wifiOnly)
            .put("keepApk", p.keepApk)
            .put("sound", p.sound)
            .put("intervals", org.json.JSONArray(UpdatePrefsCore.INTERVALS))
            .put(
                "recommended",
                JSONObject().put("channel", r.channel).put("checkEveryHours", r.checkEveryHours)
                    .put("notify", r.notify).put("autoDownload", r.autoDownload).put("autoInstall", r.autoInstall)
                    .put("checkOnStart", r.checkOnStart).put("checkOnWifi", r.checkOnWifi)
                    .put("wifiOnly", r.wifiOnly).put("keepApk", r.keepApk).put("sound", r.sound),
            )
    }

    /** Applies a partial update; `{ "reset": true }` restores the recommended values. */
    private fun saveUpdatePrefs(cfg: Config, body: JSONObject) {
        if (body.optBoolean("reset")) {
            cfg.updatePrefs = UpdatePrefsCore.RECOMMENDED
            return
        }
        val cur = cfg.updatePrefs
        cfg.updatePrefs = UpdatePrefsCore.normalize(
            UpdatePrefs(
                channel = body.optString("channel", cur.channel),
                checkEveryHours = body.optInt("checkEveryHours", cur.checkEveryHours),
                notify = body.optBoolean("notify", cur.notify),
                autoDownload = body.optBoolean("autoDownload", cur.autoDownload),
                autoInstall = body.optBoolean("autoInstall", cur.autoInstall),
                checkOnStart = body.optBoolean("checkOnStart", cur.checkOnStart),
                checkOnWifi = body.optBoolean("checkOnWifi", cur.checkOnWifi),
                wifiOnly = body.optBoolean("wifiOnly", cur.wifiOnly),
                keepApk = body.optBoolean("keepApk", cur.keepApk),
                sound = body.optBoolean("sound", cur.sound),
            ),
        )
    }

    /** Takes over app or deployment [id] from another phone; runs as a job on this phone. */
    private fun startMove(kind: String, id: String, r: Request): Response {
        val body = r.json()
        val from = cluster.state.peer(body.optString("from")) ?: return Response.error(404, "Pick a phone in the cluster to move it from")
        if (Jobs.running) return Response.error(409, "Another job is running on ${cluster.name}; wait for it to finish")
        if (kind == "modules") {
            val app = apps.catalog.firstOrNull { it.id == id } ?: return Response.error(404, "no module $id")
            val arch = Oci.archFor(paths.libDir)
            if (app.arches.isNotEmpty() && arch !in app.arches) return Response.error(409, "${app.name} isn't available for ${cluster.name}'s CPU ($arch)")
        } else {
            if (!Regex("[a-z0-9-]{1,64}").matches(id)) return Response.error(400, "invalid deployment")
            if (deploys.get(id) != null) return Response.error(409, "${cluster.name} already has a deployment called $id")
        }
        ServerService.move(ctx, if (kind == "modules") "app" else "deploy", id, from.id, body.optBoolean("library"), body.optBoolean("removeSource"))
        return Response.ok()
    }

    private fun coreEnabled(id: String) = when (id) {
        "ssh" -> cfg.sshEnabled
        "web" -> cfg.webEnabled
        "tunnel" -> cfg.tunnelToken.isNotEmpty() && !cfg.isDisabled("tunnel")
        "tailscale" -> cfg.tailscaleEnabled
        else -> false
    }

    /** Returns an error response, or null on success. */
    private fun setCoreEnabled(id: String, on: Boolean, r: Request): Response? {
        when (id) {
            "ssh" -> cfg.sshEnabled = on
            "web" -> cfg.webEnabled = on
            "tunnel" -> {
                val token = r.json().optString("token").trim()
                if (token.isNotEmpty()) cfg.tunnelToken = token
                if (on && cfg.tunnelToken.isEmpty()) return Response.error(400, "a tunnel token is needed")
                cfg.setDisabled("tunnel", !on)
            }
            "tailscale" -> {
                if (on) saveTailscale(r.json())?.let { return it }
                cfg.tailscaleEnabled = on
            }
        }
        return null
    }

    // --- Tailscale ----------------------------------------------------------------------

    private val tailscale get() = Tailscale(paths, cfg)

    private fun tailscaleJson() = JSONObject()
        .put("enabled", cfg.tailscaleEnabled)
        .put("hostname", cfg.tailscaleHostname)
        .put("hasAuthKey", cfg.tailscaleAuthKey.isNotEmpty())
        .put("exitNode", cfg.tailscaleExitNode)
        .put("routes", cfg.tailscaleRoutes)
        .put("tags", cfg.tailscaleTags)
        .put("serve", cfg.tailscaleServe)
        .put("proxy", cfg.tailscaleProxy)
        .put("doh", cfg.tailscaleDoh)
        .put("dohPath", DohCore.PATH)
        .put("proxyPort", Tailscale.PROXY_PORT)
        .put("status", if (cfg.tailscaleEnabled) tailscale.status() else JSONObject().put("state", "Stopped"))

    private fun tailscaleRoute(r: Request, seg: List<String>): Response {
        if (r.method == "GET" && seg.isEmpty()) return Response.json(tailscaleJson())
        if (r.method != "POST") return Response.error(404, "No such Tailscale endpoint")
        // The DoH self-test only needs AdGuard Home, so it runs even before Tailscale is up.
        if (seg == listOf("doh-test")) return dohTest()
        if (!cfg.tailscaleEnabled || daemon("tailscaled") == null) return Response.error(409, "Turn on the Tailscale module first")
        when (seg) {
            emptyList<String>() -> {
                val proxy = cfg.tailscaleProxy
                saveTailscale(r.json())?.let { return it }
                // The proxy is a tailscaled flag, so it needs a new process (which then applies
                // everything); the rest is applied to the running one with `tailscale up`.
                if (proxy != cfg.tailscaleProxy) ServerService.restart(ctx) else background { tailscale.apply() }
            }
            listOf("login") -> background { tailscale.apply() }
            listOf("logout") -> tailscale.logout()?.let { return Response.error(500, it) }
            else -> return Response.error(404, "No such Tailscale endpoint")
        }
        return Response.ok()
    }

    private fun background(block: () -> Unit) = Thread(block, "tailscale-up").apply { isDaemon = true; start() }

    /** Sends a real query through the DoH path (AdGuard Home) so the user can check it works. */
    private fun dohTest(): Response {
        val query = DohCore.query("example.com")
        val answer = Doh.forward(query, Doh.UPSTREAM_PORT)
            ?: return Response.error(502, "AdGuard Home didn't answer on 127.0.0.1:${Doh.UPSTREAM_PORT}")
        val rcode = DohCore.rcode(answer)
        if (rcode != 0) return Response.error(502, "The DNS server answered with error code $rcode")
        return Response.json(JSONObject().put("ok", true).put("bytes", answer.size).put("rcode", rcode).put("path", DohCore.PATH))
    }

    /** Validates and saves Tailscale settings present in [body]; returns an error, or null. */
    private fun saveTailscale(body: JSONObject): Response? {
        val host = body.optString("hostname", cfg.tailscaleHostname).trim().lowercase()
        if (!Regex("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?").matches(host)) {
            return Response.error(400, "Use letters, digits and dashes for the device name")
        }
        val cidr = Regex("[0-9a-fA-F:.]+/[0-9]{1,3}")
        val routes = body.optString("routes", cfg.tailscaleRoutes).split(',', ' ', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        routes.firstOrNull { !cidr.matches(it) }?.let { return Response.error(400, "$it isn't a subnet like 192.168.1.0/24") }
        val tags = body.optString("tags", cfg.tailscaleTags).split(',', ' ').map { it.trim() }.filter { it.isNotEmpty() }
            .map { if (it.startsWith("tag:")) it else "tag:$it" }
        val serve = body.optString("serve", cfg.tailscaleServe)
        if (serve !in setOf("off", "tailnet", "funnel")) return Response.error(400, "Unknown Serve mode")
        cfg.tailscaleHostname = host
        cfg.tailscaleRoutes = routes.joinToString(",")
        cfg.tailscaleTags = tags.joinToString(",")
        cfg.tailscaleServe = serve
        if (body.has("exitNode")) cfg.tailscaleExitNode = body.optBoolean("exitNode")
        if (body.has("proxy")) cfg.tailscaleProxy = body.optBoolean("proxy")
        if (body.has("doh")) cfg.tailscaleDoh = body.optBoolean("doh")
        // An empty key keeps the saved one; "clearAuthKey" forgets it.
        body.optString("authKey").trim().takeIf { it.isNotEmpty() }?.let { cfg.tailscaleAuthKey = it }
        if (body.optBoolean("clearAuthKey")) cfg.tailscaleAuthKey = ""
        return null
    }

    private fun settings() = JSONObject().put("autostart", cfg.autostart).put("cameraEnabled", cfg.cameraEnabled).put("wolEnabled", cfg.wolEnabled)
        .put("dashboardPort", cfg.dashboardPort).put("sshPort", cfg.sshPort).put("webPort", cfg.webPort)
        .put("appsDns", cfg.appsDns)
        // Status of the built-in connection services, for the Settings overview. No secrets.
        .put("sshEnabled", cfg.sshEnabled)
        .put("webEnabled", cfg.webEnabled)
        .put("tunnelEnabled", cfg.tunnelToken.isNotEmpty())
        .put("tailscaleEnabled", cfg.tailscaleEnabled)
        .put("mcpEnabled", cfg.mcpEnabled)
        .put("mcpAllowWrite", cfg.mcpAllowWrite)
        .put("clusterName", cluster.name)
        .put("nodeName", cluster.name)

    private fun saveSettings(r: Request): Response = synchronized(auth) {
        val body = r.json()
        val password = body.optString("password")
        if (password.isNotEmpty()) {
            val result = auth.password(r.client) { passwordMatches(body.optString("currentPassword")) }
            if (!result.accepted) return authError(result, 403)
            if (password.length !in 12..128 || password.any { it.isISOControl() }) {
                return Response.error(400, "Use 12–128 characters without control characters")
            }
        }
        if (body.has("autostart") && body.opt("autostart") !is Boolean) return Response.error(400, "Invalid startup preference")
        if (body.has("autostart")) {
            cfg.autostart = body.getBoolean("autostart")
            if (cfg.autostart) BootWatchdog.schedule(ctx) else BootWatchdog.cancel(ctx)
        }
        if (body.has("appsDns")) {
            val dns = DnsConfig.parseCustom(body.optString("appsDns"))
                ?: return Response.error(400, "Enter up to three IP addresses, like 1.1.1.1, 9.9.9.9")
            cfg.appsDns = dns.joinToString(", ")
            Thread({ runCatching { Alpine(ctx, paths).refresh() } }, "dns").start()
        }
        if (body.has("sshPort")) {
            val port = body.optInt("sshPort", -1)
            if (!Config.validPort(port)) return Response.error(400, "Choose a port between 1024 and 65535 that Phone Server doesn't use")
            if (port != cfg.sshPort) {
                if (!portFree(port) || deploys.usesPort(port)) return Response.error(409, "Another app on the phone is already using port $port")
                cfg.sshPort = port
                if (cfg.sshEnabled) ServerService.restart(ctx)
            }
        }
        if (password.isNotEmpty()) {
            synchronized(auth) {
                cfg.dashboardPassword = password
                auth.revokeSessions()
                return newSession(r)
            }
        }
        return Response.ok()
    }

    private fun portFree(port: Int) = try {
        java.net.ServerSocket(port).close()
        true
    } catch (_: java.io.IOException) {
        false
    }

    /** Sends an HA choice to every paired phone without blocking the dashboard request. */
    private fun broadcastHa(body: JSONObject) {
        val peers = cluster.state.peers()
        if (peers.isEmpty()) return
        Thread({
            for (p in peers) runCatching { cluster.peerJson(p, "POST", "/api/ha", body) }
        }, "ha-sync").apply { isDaemon = true }.start()
    }

    private fun cameraPermission() =
        ctx.checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun microphonePermission() =
        ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun cameraRoute(r: Request, seg: List<String>): Response {
        if (!cfg.cameraEnabled) return Response.error(409, "Enable the IPCam module first")
        val service = CameraService.instance
        val dir = CameraService.directory(ctx)
        if (r.method == "GET" && seg.isEmpty()) {
            val state = service?.request("status")?.let {
                if (it.status == 200) JSONObject(String(it.body)) else null
            } ?: JSONObject().put("armed", false)
            state.put("cameraPermission", cameraPermission())
            state.put("microphonePermission", microphonePermission())
            if (service == null) state.put("reason", if (!cameraPermission())
                "Camera permission is missing. Allow Camera for Phone Server in Android Settings → Apps → Phone Server → Permissions."
            else "IPCam is on but the camera service is not armed. Turn IPCam off and on, or open Phone Server on the phone.")
            state.put("cameras", jsonArray(CameraService.cameras(ctx)))
            val preferences = CameraPreferences(ctx)
            state.put("storage", JSONObject().put("quotaMb", preferences.quotaMb)
                .put("usedBytes", CaptureStore(dir) { preferences.quotaMb * 1024L * 1024 }.used()))
            state.put("files", jsonArray(dir.listFiles().orEmpty()
                .filter { it.isFile && it.extension in setOf("jpg", "mp4", "wav") }
                .sortedByDescending { it.name }.take(100).map {
                    JSONObject().put("name", it.name).put("bytes", it.length())
                }))
            return Response.json(state)
        }
        if (r.method == "GET" && seg == listOf("audio")) {
            return service?.let { Response.json(it.audio(r.query["after"]?.toLongOrNull() ?: 0)) }
                ?: Response.error(409, "Enable IPCam access in the phone app")
        }
        if (r.method == "GET" && seg.size == 2 && seg[0] == "files") {
            val name = seg[1]
            if (!Regex("[0-9]+-[0-9a-f-]+\\.(jpg|mp4|wav)").matches(name)) return Response.error(404, "No such capture")
            val file = java.io.File(dir, name)
            if (!file.isFile) return Response.error(404, "No such capture")
            return files.download(r, file)
        }
        if (r.method == "DELETE" && seg.size == 2 && seg[0] == "files") {
            val name = seg[1]
            if (!Regex("[0-9]+-[0-9a-f-]+\\.(jpg|mp4|wav)").matches(name)) return Response.error(404, "No such capture")
            val file = java.io.File(dir, name)
            if (!file.isFile) return Response.error(404, "No such capture")
            if (file.delete()) {
                Jobs.line("Deleted camera capture $name")
                return Response.json(JSONObject().put("deleted", name))
            }
            return Response.error(500, "Could not delete $name")
        }
        if (r.method == "GET" && seg == listOf("live", "frame")) {
            val live = service ?: return Response.error(409, "Enable IPCam access in the phone app")
            val (seq, jpeg) = live.nextFrame(r.query["after"]?.toLongOrNull() ?: -1) ?: return Response(204, byteArrayOf())
            return Response(200, jpeg, "image/jpeg", mapOf("X-Frame" to seq.toString(), "Cache-Control" to "no-store"))
        }
        if (r.method == "POST" && seg == listOf("settings") && service == null) {
            return try {
                val body = r.json()
                val id = body.getString("id")
                require(id in ctx.getSystemService(android.hardware.camera2.CameraManager::class.java).cameraIdList) { "Unknown camera" }
                CameraPreferences(ctx).save(id, body)
                Response.json(JSONObject().put("saved", true))
            } catch (e: Exception) { Response.error(400, e.message ?: "Invalid camera settings") }
        }
        if (r.method == "POST" && seg == listOf("storage") && service == null) {
            return try {
                val preferences = CameraPreferences(ctx)
                val quota = r.json().getInt("quotaMb")
                require(quota in 128..102400) { "Storage must be between 128 and 102400 MB" }
                val store = CaptureStore(dir) { preferences.quotaMb * 1024L * 1024 }
                check(store.activeBytes() <= quota * 1024L * 1024) { "Incomplete captures occupy more than the requested quota" }
                preferences.quotaMb = quota
                check(store.reserve(0)) { "Could not free enough capture storage" }
                Response.json(JSONObject().put("saved", true))
            } catch (e: Exception) { Response.error(400, e.message ?: "Invalid storage settings") }
        }
        if (r.method == "POST" && seg.joinToString("/") in setOf("photo", "record", "stop", "torch", "live/start", "live/stop", "microphone/start", "microphone/stop", "announce", "settings", "storage", "monitor/start", "monitor/stop")) {
            return service?.request(seg.joinToString("/"), r.json())
                ?: Response.error(409, "Enable IPCam camera and microphone access in the phone app first")
        }
        return Response.error(404, "No such IPCam endpoint")
    }

    private fun createDeploy(r: Request): Response {
        val d = try {
            deploys.create(r.json())
        } catch (e: IllegalArgumentException) {
            return Response.error(400, e.message ?: "invalid deployment")
        }
        // An uploaded project deploys once its archive arrives.
        if (d.source == "git") ServerService.deploy(ctx, d.id)
        // The hook secrets are shown this once; only the token's hash is kept.
        return Response.json(d.toJson(null).put("token", deploys.issueToken(d.id)).put("webhookSecret", d.webhookSecret))
    }

    private fun deployAction(id: String, action: String): Response {
        deploys.get(id) ?: return Response.error(404, "no deployment $id")
        when (action) {
            "redeploy" -> ServerService.deploy(ctx, id)
            "restart" -> return restart(Deploys.serviceName(id))
            else -> return Response.error(400, "unknown action $action")
        }
        return Response.ok()
    }

    private fun deleteDeploy(id: String): Response {
        deploys.get(id) ?: return Response.error(404, "no deployment $id")
        ServerService.undeploy(ctx, id)
        return Response.ok()
    }

    private class Core(val id: String, val name: String, val description: String, val port: Int, val service: String)

    companion object {
        @Volatile private var phoneInstance: Dashboard? = null

        /** Issue a normal session only after our own HTTP listener has started. */
        fun sessionForPhone(): String? {
            val live = phoneInstance ?: return null
            return synchronized(live.auth) {
                if (phoneInstance !== live) null else {
                    val token = live.auth.newSession()
                    "$COOKIE=$token; Max-Age=${AuthSecurity.SESSION_MS / 1000}; Path=/; HttpOnly; SameSite=Strict"
                }
            }
        }

        /** The private, non-exported phone settings screen is already trusted. */
        fun changePasswordFromPhone(ctx: Context, password: String) {
            require(PhoneSettings.validPassword(password)) { "Use 12–128 characters without control characters" }
            val live = phoneInstance
            if (live != null) synchronized(live.auth) {
                live.cfg.dashboardPassword = password
                live.auth.revokeSessions()
            } else {
                val config = Config(ctx)
                config.dashboardPassword = password
                AuthSecurity(config.dashboardAuth, persist = { config.dashboardAuth = it }).revokeSessions()
            }
        }

    /**
     * New room-based shares API (Direct Share 2.0).
     * Endpoints:
     *   POST /api/shares/rooms                    -> create room
     *   POST /api/shares/rooms/{id}/join          -> guest joins
     *   POST /api/shares/rooms/{id}/signal        -> WebRTC signaling
     *   POST /api/shares/rooms/{id}/refresh       -> new invite code
     *   POST /api/shares/rooms/{id}/fallback      -> enable one-time fallback link
     *   GET  /api/shares/events (SSE)             -> room events
     *   GET  /api/shares/nearby                   -> discover nearby devices
     */
    private fun sharesApi(r: Request): Response {
        if (!AuthSecurity.browserAllowed(r.method, r.headers)) return Response.error(403, "Use the share page from its own address")
        val path = r.path.removePrefix("/api/shares/")
        val seg = path.split('/').filter { it.isNotEmpty() }
        return when {
            r.method == "POST" && seg == listOf("rooms") -> createRoom(r)
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "join" -> joinRoom(r, seg[0])
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "signal" -> signalRoom(r, seg[0])
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "refresh" -> refreshRoom(r, seg[0])
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "fallback" -> fallbackRoom(r, seg[0])
            r.method == "GET" && seg == listOf("events") -> roomEvents(r)
            r.method == "GET" && seg == listOf("nearby") -> nearbyDevices(r)
            else -> Response.error(404, "No such share endpoint")
        }
    }

    private fun createRoom(r: Request): Response {
        val body = r.json()
        val fileCount = body.optInt("fileCount", 1)
        val totalSize = body.optLong("totalSize", 0)
        val id = SecureRandom().bytes(8).map { "%02x".format(it) }.joinToString("")
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        val expiry = System.currentTimeMillis() + 10 * 60 * 1000L // 10 min
        val hostToken = SecureRandom().bytes(16).map { "%02x".format(it) }.joinToString("")
        val room = JSONObject().put("id", id).put("code", code).put("hostToken", hostToken).put("expiry", expiry)
            .put("fileCount", fileCount).put("totalSize", totalSize).put("status", "waiting")
        ShareRooms.add(room)
        return Response.json(JSONObject().put("id", id).put("code", code).put("hostToken", hostToken).put("expiry", expiry), headers = NO_STORE)
    }

    private fun joinRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        if (room.optLong("expiry", 0) < System.currentTimeMillis()) return Response.error(410, "Room expired")
        if (room.optString("status") != "waiting") return Response.error(409, "Room not accepting guests")
        val body = r.json()
        val target = body.optString("target") // nearby device id
        val code = body.optString("code")
        if (code != room.optString("code")) return Response.error(403, "Invalid code")
        // In a real implementation, this would establish WebRTC connection to the target device
        // For now, just mark the room as having a guest
        room.put("status", "connected").put("guestToken", SecureRandom().bytes(16).map { "%02x".format(it) }.joinToString(""))
        // Notify host via SSE
        ShareRooms.notify(roomId, JSONObject().put("type", "guest_joined"))
        return Response.json(JSONObject().put("token", room.optString("guestToken")), headers = NO_STORE)
    }

    private fun signalRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        val body = r.json()
        // Forward signal to the other party via SSE
        ShareRooms.notify(roomId, body)
        return Response.ok(headers = NO_STORE)
    }

    private fun refreshRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        room.put("code", code)
        ShareRooms.notify(roomId, JSONObject().put("type", "code_refreshed").put("code", code))
        return Response.json(JSONObject().put("code", code), headers = NO_STORE)
    }

    private fun fallbackRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        // In a real implementation, this would create a one-time upload slot
        // For now, return a placeholder URL
        val url = "${apiBase(r)}shares/download/${roomId}/${SecureRandom().bytes(16).map { "%02x".format(it) }.joinToString("")}"
        return Response.json(JSONObject().put("url", url), headers = NO_STORE)
    }

    private fun roomEvents(r: Request): Response {
        // Server-Sent Events for room state changes
        val async = r.async()
        val id = SecureRandom().bytes(8).map { "%02x".format(it) }.joinToString("")
        ShareRooms.subscribe(id) { event ->
            async.resume(Response(200, "data: $event\n\n".toByteArray(), "text/event-stream", mapOf(
                "Cache-Control" to "no-store", "Connection" to "keep-alive", "Content-Type" to "text/event-stream"
            )))
        }
        // Cleanup on disconnect
        // Note: this is a simplified implementation; a production version would use a proper async response
        return Response(200, "retry: 2000\n\n".toByteArray(), "text/event-stream", mapOf(
            "Cache-Control" to "no-store", "Connection" to "keep-alive"
        ))
    }

    private fun nearbyDevices(r: Request): Response {
        // Return list of nearby Phone Server devices discovered via mDNS
        val cluster = Cluster.instance
        val list = cluster?.discovery?.found?.values?.map { f ->
            JSONObject().put("id", f.id).put("name", f.name).put("model", f.model).put("address", f.address).put("type", "phone")
        }?.toList() ?: emptyList()
        return Response.json(JSONObject().put("devices", JSONArray(list)), headers = NO_STORE)
    }

    private fun apiBase(r: Request): String {
        val scheme = if (r.headers["x-forwarded-proto"]?.startsWith("https") == true) "https" else "http"
        val host = r.headers["host"] ?: "localhost:8800"
        return "$scheme://$host"
    }

    private val NO_STORE = mapOf("Cache-Control" to "no-store", "Referrer-Policy" to "no-referrer")

    private object ShareRooms {
        private val rooms = ConcurrentHashMap<String, JSONObject>()
        private val subscribers = ConcurrentHashMap<String, MutableList<(JSONObject) -> Unit>>()

        fun add(room: JSONObject) { rooms[room.getString("id")] = room; subscribers[room.getString("id")] = mutableListOf() }
        fun get(id: String): JSONObject? = rooms[id]
        fun remove(id: String) { rooms.remove(id); subscribers.remove(id) }
        fun subscribe(id: String, listener: (JSONObject) -> Unit) { subscribers.getOrPut(id) { mutableListOf() }.add(listener) }
        fun unsubscribe(id: String, listener: (JSONObject) -> Unit) { subscribers[id]?.remove(listener) }
        fun notify(id: String, event: JSONObject) { subscribers[id]?.forEach { it(event) } }
    }

    /**
     * New room-based shares API (Direct Share 2.0).
     * Endpoints:
     *   POST /api/shares/rooms                    -> create room
     *   POST /api/shares/rooms/{id}/join          -> guest joins
     *   POST /api/shares/rooms/{id}/signal        -> WebRTC signaling
     *   POST /api/shares/rooms/{id}/refresh       -> new invite code
     *   POST /api/shares/rooms/{id}/fallback      -> enable one-time fallback link
     *   GET  /api/shares/events (SSE)             -> room events
     *   GET  /api/shares/nearby                   -> discover nearby devices
     */
    private fun sharesApi(r: Request): Response {
        if (!AuthSecurity.browserAllowed(r.method, r.headers)) return Response.error(403, "Use the share page from its own address")
        val path = r.path.removePrefix("/api/shares/")
        val seg = path.split('/').filter { it.isNotEmpty() }
        return when {
            r.method == "POST" && seg == listOf("rooms") -> createRoom(r)
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "join" -> joinRoom(r, seg[0])
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "signal" -> signalRoom(r, seg[0])
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "refresh" -> refreshRoom(r, seg[0])
            r.method == "POST" && seg.size == 2 && seg[0] == "rooms" && seg[1] == "fallback" -> fallbackRoom(r, seg[0])
            r.method == "GET" && seg == listOf("events") -> roomEvents(r)
            r.method == "GET" && seg == listOf("nearby") -> nearbyDevices(r)
            else -> Response.error(404, "No such share endpoint")
        }
    }

    private fun createRoom(r: Request): Response {
        val body = r.json()
        val fileCount = body.optInt("fileCount", 1)
        val totalSize = body.optLong("totalSize", 0)
        val id = SecureRandom().bytes(8).map { "%02x".format(it) }.joinToString("")
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        val expiry = System.currentTimeMillis() + 10 * 60 * 1000L // 10 min
        val hostToken = SecureRandom().bytes(16).map { "%02x".format(it) }.joinToString("")
        val room = JSONObject().put("id", id).put("code", code).put("hostToken", hostToken).put("expiry", expiry)
            .put("fileCount", fileCount).put("totalSize", totalSize).put("status", "waiting")
        ShareRooms.add(room)
        return Response.json(JSONObject().put("id", id).put("code", code).put("hostToken", hostToken).put("expiry", expiry), headers = NO_STORE)
    }

    private fun joinRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        if (room.optLong("expiry", 0) < System.currentTimeMillis()) return Response.error(410, "Room expired")
        if (room.optString("status") != "waiting") return Response.error(409, "Room not accepting guests")
        val body = r.json()
        val target = body.optString("target")
        val code = body.optString("code")
        if (code != room.optString("code")) return Response.error(403, "Invalid code")
        room.put("status", "connected").put("guestToken", SecureRandom().bytes(16).map { "%02x".format(it) }.joinToString(""))
        ShareRooms.notify(roomId, JSONObject().put("type", "guest_joined"))
        return Response.json(JSONObject().put("token", room.optString("guestToken")), headers = NO_STORE)
    }

    private fun signalRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        val body = r.json()
        ShareRooms.notify(roomId, body)
        return Response.ok(headers = NO_STORE)
    }

    private fun refreshRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        room.put("code", code)
        ShareRooms.notify(roomId, JSONObject().put("type", "code_refreshed").put("code", code))
        return Response.json(JSONObject().put("code", code), headers = NO_STORE)
    }

    private fun fallbackRoom(r: Request, roomId: String): Response {
        val room = ShareRooms.get(roomId) ?: return Response.error(404, "Room not found")
        val url = "${apiBase(r)}shares/download/${roomId}/${SecureRandom().bytes(16).map { "%02x".format(it) }.joinToString("")}"
        return Response.json(JSONObject().put("url", url), headers = NO_STORE)
    }

    private fun roomEvents(r: Request): Response {
        return Response(200, "retry: 2000\n\n".toByteArray(), "text/event-stream", mapOf(
            "Cache-Control" to "no-store", "Connection" to "keep-alive"
        ))
    }

    private fun nearbyDevices(r: Request): Response {
        val cluster = Cluster.instance
        val list = cluster?.discovery?.found?.values?.map { f ->
            JSONObject().put("id", f.id).put("name", f.name).put("model", f.model).put("address", f.address).put("type", "phone")
        }?.toList() ?: emptyList()
        return Response.json(JSONObject().put("devices", JSONArray(list)), headers = NO_STORE)
    }

    private fun apiBase(r: Request): String {
        val scheme = if (r.headers["x-forwarded-proto"]?.startsWith("https") == true) "https" else "http"
        val host = r.headers["host"] ?: "localhost:8800"
        return "$scheme://$host"
    }

    private val NO_STORE = mapOf("Cache-Control" to "no-store", "Referrer-Policy" to "no-referrer")

    private object ShareRooms {
        private val rooms = ConcurrentHashMap<String, JSONObject>()
        private val subscribers = ConcurrentHashMap<String, MutableList<(JSONObject) -> Unit>>()

        fun add(room: JSONObject) { rooms[room.getString("id")] = room; subscribers[room.getString("id")] = mutableListOf() }
        fun get(id: String): JSONObject? = rooms[id]
        fun remove(id: String) { rooms.remove(id); subscribers.remove(id) }
        fun subscribe(id: String, listener: (JSONObject) -> Unit) { subscribers.getOrPut(id) { mutableListOf() }.add(listener) }
        fun unsubscribe(id: String, listener: (JSONObject) -> Unit) { subscribers[id]?.remove(listener) }
        fun notify(id: String, event: JSONObject) { subscribers[id]?.forEach { it(event) } }
    }

    private const val COOKIE = "homedroid_session"

    private val SECURITY_HEADERS = mapOf(
        "Content-Security-Policy" to "default-src 'self'; img-src 'self' blob:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; object-src 'none'; frame-src http: https:; base-uri 'none'; frame-ancestors 'none'; form-action 'self'",
        "X-Frame-Options" to "DENY",
        "Referrer-Policy" to "no-referrer",
    )

    private val CORE = listOf(
        Core("ssh", "SSH & SFTP", "Shell and file transfer, public-key login only.", Config.DEFAULT_SSH_PORT, "sshd"),
        Core("web", "Web hosting", "Caddy web server for ~/www and deployed sites.", 8080, "caddy"),
        Core("tunnel", "Cloudflare Tunnel", "Publishes services on the internet, no port forwarding.", 0, "cloudflared"),
        Core("tailscale", "Tailscale", "Private access from your own devices, anywhere. No VPN slot or root needed.", 0, "tailscaled"),
    )
}
}

