// Dashboard localization: catalogues + helpers. Loaded before dashboard.html's inline script.
// The dashboard reads the saved language from /api/settings; the Android app stores it in Config.
// RTL: set <html dir="rtl" lang="ar"> and flip layout via CSS logical properties.
(function() {
  const catalogs = {
    en: {
      // Navigation & chrome
      'nav.overview': 'Overview', 'nav.apps': 'Apps', 'nav.storage': 'Storage', 'nav.network': 'Network',
      'nav.devices': 'Devices', 'nav.ai': 'AI & automation', 'nav.system': 'System',
      'nav.modules': 'Modules', 'nav.deployments': 'Deployments', 'nav.mail': 'Mail',
      'nav.share': 'Direct Share', 'nav.files': 'Files', 'nav.databases': 'Databases', 'nav.documents': 'Documents',
      'nav.networkPage': 'Network', 'nav.domains': 'Domains', 'nav.ddns': 'Dynamic DNS', 'nav.firewall': 'Firewall',
      'nav.repeater': 'Wi-Fi repeater', 'nav.wol': 'Wake on LAN', 'nav.logs': 'Request logs',
      'nav.phone': 'Phone control', 'nav.camera': 'IPCam', 'nav.cameras': 'All cameras',
      'nav.cluster': 'Cluster', 'nav.desktop': 'Desktop & MacroPads',
      'nav.aiPage': 'AI', 'nav.mcp': 'MCP', 'nav.ssh': 'Terminal & SSH', 'nav.updates': 'Updates', 'nav.settings': 'Settings',
      'nav.jump': 'Jump to…', 'nav.customize': 'Customize', 'nav.logout': 'Log out', 'nav.update': 'Update available',
      // Navigation group headings
      'nav.group.apps': 'Apps', 'nav.group.storage': 'Storage', 'nav.group.network': 'Network',
      'nav.group.devices': 'Devices', 'nav.group.ai': 'AI & automation', 'nav.group.system': 'System',
      // Category titles
      'cat.media': 'Media', 'cat.home': 'Home & automation', 'cat.files': 'Files, notes & photos',
      'cat.dev': 'Developer & monitoring', 'cat.security': 'Security & passwords', 'cat.mail': 'Mail',
      'cat.system': 'System', 'cat.network': 'Network', 'cat.ai': 'AI', 'cat.other': 'Other apps',
      // Phone control
      'phone.title': 'Phone control',
  'phone.keepalive': 'Keep the server running', 'phone.batteryLoading': 'Checking background restrictions…',
  'svc.title': 'Names for every service', 'svc.sub': 'Open these names on your LAN or over Tailscale once they are published to AdGuard Home.',
  'svc.publish': 'Publish to AdGuard', 'svc.ready': 'AdGuard Home answers DNS for your devices.',
  'svc.noAdguard': 'Install and enable AdGuard Home to publish these names; the addresses below work without it.',
  'svc.copy': 'Copy', 'svc.open': 'Open', 'svc.loading': 'Reading service names…', 'svc.published': 'Names published to AdGuard Home',
  'phone.battery.title': 'Background running', 'phone.battery.exempt': 'Android will not optimise this app away.',
  'phone.battery.notExempt': 'Android may stop the server to save battery, especially with the screen off.',
  'phone.battery.allow': 'Allow background running', 'phone.battery.posted': 'Posted a notification on the phone',
  'phone.battery.hint': 'On vivo, MIUI, ColorOS and similar skins also allow autostart and background activity for Phone Server. Each button posts a notification on the phone; tap it to open that screen.',
  'camera.delete.title': 'Delete capture', 'camera.delete.text': 'Delete', 'camera.delete.undo': '? This cannot be undone.', 'camera.delete.confirm': 'Delete', 'camera.delete.done': 'Deleted',
  'vault.title': 'Credential Vault', 'vault.sub': 'Secure storage for all your module passwords and API keys. Protected by biometric authentication.',
  'vault.loading': 'Loading vault…', 'vault.empty': 'No credentials stored yet.',
  'vault.entries': 'Stored Credentials', 'vault.add': 'Add Credential',
  'vault.addIdPrompt': 'Enter a unique ID for this credential:', 'vault.modulePrompt': 'Module/app name (optional):',
  'vault.labelPrompt': 'Display label:', 'vault.usernamePrompt': 'Username (optional):',
  'vault.passwordPrompt': 'Password:', 'vault.added': 'Credential added',
  'vault.deleteTitle': 'Delete credential', 'vault.deleteText': 'Delete', 'vault.deleteConfirm': '?', 'vault.deleteConfirmBtn': 'Delete', 'vault.deleted': 'Credential deleted',
  'vault.revealTitle': 'Credential revealed', 'vault.revealText': 'Password for', 'vault.copyBtn': 'Copy', 'vault.doneBtn': 'Done', 'vault.copied': 'Copied to clipboard',
  'vault.empty': 'No credentials stored yet.', 'vault.noUsername': 'No username', 'vault.updated': 'Updated',
      'phone.sub': 'Choose how this phone balances battery and speed, open or stop its apps, and grant the optional access that unlocks more.',
      'phone.power': 'Battery & performance', 'phone.apps': 'Apps on this phone', 'phone.optional': 'Optional access',
      'phone.loading': 'Loading power profiles…', 'phone.appsLoading': 'Reading installed apps…',
      'phone.search': 'Search by name or package', 'phone.allApps': 'All apps', 'phone.recentApps': 'Recently used',
      'phone.refresh': 'Refresh', 'phone.noMatch': 'No app matches this search.',
      'phone.noUsage': 'Android only reveals app use after you grant Usage access.',
      'phone.noUsageShort': 'Grant Usage access to see which apps used the screen.',
      'phone.allowUsage': 'Allow usage access', 'phone.checkNotification': 'Check the phone notification',
      'phone.appsHint': 'Open starts the app on the phone. Limit and Stop need Shizuku to be reliable; Info opens Android’s own app page.',
      'phone.open': 'Open', 'phone.limit': 'Limit', 'phone.stop': 'Stop', 'phone.info': 'Info',
      'phone.stopAsk': 'Force-stop this app?',
      'phone.stopAskBody': 'This app stops now. Android may restart it later; its data is kept.',
      'phone.launching': 'Opening on the phone…', 'phone.stopped': 'Stop requested',
      'phone.limited': 'App limited', 'phone.infoOpened': 'Opened app info on the phone',
      'phone.profileActive': 'Active', 'phone.profileUse': 'Use',
      'phone.profileSaved': 'Profile saved; some Shizuku actions need permission',
      'phone.profileApplied': 'Power profile applied',
      'phone.batteryUnknown': 'battery unknown', 'phone.charging': 'charging',
      'phone.held': 'held', 'phone.released': 'released', 'phone.active': 'active', 'phone.idle': 'idle',
      'phone.unknown': 'unknown', 'phone.serverLocks': 'Server locks',
      'phone.locksHint': 'The CPU and Wi-Fi locks are held only while charging or while a job runs.',
      'phone.batterySaver': 'Battery saver', 'phone.on': 'on', 'phone.off': 'off',
      'phone.usageAccess': 'Usage access', 'phone.allowed': 'allowed', 'phone.notAllowed': 'not allowed',
      'phone.needsShizuku': 'This profile also changes',
      'phone.needsShizukuTail': 'That part needs Shizuku; the server-side part already applied.',
      'power.profile.extreme.title': 'Ultimate',
      'power.profile.extreme.summary': 'Everything stays awake: no dimming, full brightness and fixed performance. Use while charging or when modules must never wait.',
      'power.profile.balanced.title': 'Balanced (recommended)',
      'power.profile.balanced.summary': 'Best for everyday use: the CPU and Wi-Fi sleep when idle on battery, and the screen dims after ten idle minutes.',
      'power.profile.saver.title': 'Battery saver',
      'power.profile.saver.summary': 'Dims sooner and turns on Android’s battery saver. On battery the server may answer later and background work can wait.',
      'power.profile.max.title': 'Maximum saver',
      'power.profile.max.summary': 'For a phone on a small battery: dims after two minutes, low brightness and battery saver. The server process still runs.',
      // Pages
      'page.overview': 'Overview', 'page.modules': 'Modules', 'page.deployments': 'Deployments',
      'page.files': 'Files', 'page.ssh': 'Terminal & SSH', 'page.phone': 'Phone control',
      'page.cluster': 'Cluster', 'page.ai': 'AI', 'page.updates': 'Updates', 'page.settings': 'Settings',
      'page.camera': 'IPCam', 'page.cameras': 'All cameras', 'page.network': 'Network',
      // Wi-Fi repeater
      'repeater.joinCamera': 'Join with a camera',
      'repeater.qrHint': 'Scan this with another phone’s camera or its Wi-Fi settings.',
      'repeater.qrOn': 'The code holds the passphrase. It only joins the Wi-Fi; the device still needs the proxy settings.',
      'repeater.qrOff': 'The network is off, so this code won’t connect until you turn it on.',
      'repeater.showText': 'Show the text in the code',
      'repeater.copyPass': 'Copy passphrase',
      // Settings tabs
      'tab.server': 'Server', 'tab.appearance': 'Appearance', 'tab.backup': 'Backup', 'tab.recovery': 'Recovery',
      'settings.server.title': 'Server', 'settings.server.sub': 'Autostart, SSH, DNS and dashboard password.',
      'settings.appearance.title': 'Appearance', 'settings.appearance.sub': 'Layouts, themes, fonts and OLED care.',
      'settings.backup.title': 'Backup & restore', 'settings.backup.sub': 'One file holds everything. Keep it safe.',
      'settings.recovery.title': 'Emergency & recovery', 'settings.recovery.sub': 'Safe mode, layout reset and snapshots.',
      // Common
      'common.save': 'Save', 'common.cancel': 'Cancel', 'common.close': 'Close', 'common.back': 'Back',
      'common.logout': 'Log out',
      'common.next': 'Next', 'common.done': 'Done', 'common.retry': 'Retry', 'common.loading': 'Loading…',
      'common.copy': 'Copy', 'common.copied': 'Copied', 'common.error': 'Error', 'common.success': 'Success',
      'common.confirm': 'Confirm', 'common.delete': 'Delete', 'common.edit': 'Edit', 'common.add': 'Add',
      'common.remove': 'Remove', 'common.search': 'Search', 'common.filter': 'Filter', 'common.all': 'All',
      'common.none': 'None', 'common.yes': 'Yes', 'common.no': 'No', 'common.ok': 'OK',
      // Modules
      'modules.title': 'Modules', 'modules.sub': 'Installed modules and their state',
      'modules.installed': 'Installed', 'modules.available': 'Available', 'modules.category': 'Category',
      'modules.search': 'Search modules…', 'modules.updateAll': 'Update all', 'modules.checkUpdates': 'Check for updates',
      'modules.upToDate': 'Up to date', 'modules.outdated': 'Update available', 'modules.checking': 'Checking…',
      'modules.unknown': 'Unknown', 'modules.error': 'Error', 'modules.install': 'Install', 'modules.open': 'Open',
      'modules.update': 'Update', 'modules.remove': 'Remove', 'modules.clear': 'Clear', 'modules.export': 'Export',
      'modules.import': 'Import', 'modules.guide': 'Setup guide', 'modules.logs': 'Logs', 'modules.stop': 'Stop',
      'modules.allCurrent': 'All up to date', 'modules.checkFailed': 'Check failed',
      'modules.updatesTitle': 'Module updates', 'modules.noneInstalled': 'No modules are installed yet.',
      'modules.updateHint': 'installed · each checked against its own source; settings and data are kept.',
      'modules.noneInstalledHint': 'Open Modules to install one; updates will then appear here.',
      'mod.start': 'Start', 'mod.pause': 'Pause', 'mod.guide': 'Guide',
      'mod.startHint': 'Start it and keep it on after a restart',
      'mod.pauseHint': 'Stop it until you start it again',
      'mod.group.updates': 'Updates', 'mod.group.running': 'Running', 'mod.group.stopped': 'Stopped',
      'modules.start': 'Start', 'modules.restart': 'Restart',
      // Connection details (revealed explicitly, never in polled status)
      'conn.title': 'Connection details', 'conn.host': 'Host', 'conn.port': 'Port', 'conn.user': 'Username',
      'conn.password': 'Default password', 'conn.rpcSecret': 'RPC secret', 'conn.adminToken': 'Admin token',
      'conn.failed': 'Connection details are unavailable', 'conn.hint': 'Shown here once. Close this dialog to clear it.',
      // Updates page
      'updates.title': 'Updates', 'updates.sub': 'Phone Server itself: check, download and install a release. Module updates live in Modules.',
      'updates.check': 'Check now', 'updates.install': 'Download and install', 'updates.force': 'Force update to latest',
      'updates.guide': 'How updates work', 'updates.current': 'Up to date', 'updates.available': 'Update available',
      'updates.downloading': 'Downloading…', 'updates.installing': 'Installing…', 'updates.ready': 'Ready to install',
      'updates.confirm': 'Confirm on phone', 'updates.failed': 'Update failed',
      // About
      'about.title': 'About', 'about.maintained': 'Maintained by', 'about.source': 'Source code and releases',
      'about.signature': '<span class="sig-mono" aria-hidden="true">MA</span><span class="sig-text"><span class="sig-line">Maintained by</span><span class="sig-name">Mecheri Abdellatif</span></span>',
      // Guides
      'guide.back': 'Back', 'guide.next': 'Next', 'guide.done': 'Done', 'guide.step': 'Step',
      // Dock strip
      'dock.updates': 'Updates', 'dock.download': 'Download', 'dock.backup': 'Backup', 'dock.cluster': 'Cluster',
      'dock.ha': 'HA', 'dock.version': 'Version',
      // Device administrator
      'admin.titleOptional': 'Device administrator (optional)', 'admin.title': 'Device administrator',
      'admin.loading': 'Checking the device administrator…',
      'admin.body': 'Lock the screen, erase the phone or reset its lock-screen password from here.',
      'admin.owner': 'Device owner', 'admin.active': 'Administrator on', 'admin.off': 'Not activated',
      'admin.lock': 'Lock now', 'admin.password': 'New lock-screen password', 'admin.setPassword': 'Set password',
      'admin.wipeTitle': 'Erase this phone.', 'admin.wipeBody': 'This wipes every account, app and file on the phone. It cannot be undone.',
      'admin.wipeType': 'Type this word to enable the button:', 'admin.confirmLabel': 'Confirmation', 'admin.erase': 'Erase phone',
      'admin.inactive': 'Not activated. Android shows its own confirmation dialog; nothing is granted until you approve it there.',
      'admin.activate': 'Activate on the phone',
      'admin.activateHint': 'On a computer, open the Phone Server app on the phone → Settings → Device administrator. Activation only works from the phone itself.',
      'admin.ownerHint': 'To make it the device owner (needed for some policies), the phone must be factory-reset with no accounts. Then run:',
      'admin.stillWorks': 'Without an administrator, Phone Server still works; these three actions are simply unavailable.',
      'admin.needPassword': 'Use at least 4 characters', 'admin.typeFirst': 'Type the confirmation word first',
      'admin.passwordAsk': 'Change the lock-screen password?', 'admin.passwordAskBody': 'The phone locks immediately with the new password. Keep it somewhere safe.', 'admin.passwordConfirm': 'Change password',
      'admin.lockAsk': 'Lock the phone now?', 'admin.lockAskBody': 'The screen locks immediately and needs the phone’s password, PIN or pattern.', 'admin.lockConfirm': 'Lock now',
      'admin.wipeAsk': 'ERASE THIS PHONE?', 'admin.wipeAskBody': 'Every account, app, photo and file is deleted immediately. This cannot be undone.', 'admin.wipeConfirm': 'Erase everything',
      'admin.locking': 'Locking the phone', 'admin.done': 'Done',
      // Project tokens
      'mcp.projects.title': 'Project tokens',
      'mcp.projects.body': 'A project token opens only the developer tools (files, search, run_command and git) and only inside one project. It cannot restart services, change settings or see other projects. Leave Allow changes off for a read-only token.',
      'mcp.projects.empty': 'No project tokens yet.', 'mcp.projects.name': 'Name', 'mcp.projects.project': 'Project',
      'mcp.projects.create': 'Create token', 'mcp.projects.created': 'Created', 'mcp.projects.key': 'Key', 'mcp.projects.revoke': 'Revoke',
      'mcp.projects.once': 'Copy this now; it is shown once:', 'mcp.projects.made': 'Project token made',
      'mcp.projects.revoked': 'Token revoked', 'mcp.projects.copied': 'Token copied',
      'mcp.opencode.where': 'Add to opencode.json (or opencode.jsonc) in your project or home folder, then restart opencode:',
      'mcp.opencode.connected': 'Connected. Last call from opencode:',
      'mcp.opencode.waiting': 'No call from opencode yet. After adding the config, ask it something about this phone.',
      // High availability
      'ha.single.title': 'Only one active copy',
      'ha.single.on': 'On: follower phones stop their copy, so only the leader serves the app. A brief outage happens during failover.',
      'ha.single.off': 'Off: a follower keeps its copy running and the leader is promoted after a failover. Nothing is stopped.',
      'ha.single.enable': 'Turn on', 'ha.single.disable': 'Turn off',
      'ha.single.askTitle': 'Stop the extra copies?',
      'ha.single.askBody': 'Each follower phone stops its copy of every highly-available app, so only the leader serves them. A failover then includes a short outage while the next phone starts them.',
      'ha.single.askConfirm': 'Only one copy', 'ha.single.toastOn': 'Single-active failover on', 'ha.single.toastOff': 'Follower copies stay running',
      'ha.status.online': 'phones online',
      'ha.status.body': 'Each highly-available app runs on its primary phone and moves to the next online phone if that one goes offline.',
      'ha.role.primary': 'Primary on this phone', 'ha.role.follower': 'Follower: takes over if the primary is offline',
      'ha.role.off': 'No phone online right now', 'ha.role.local': 'Runs on this phone only',
      'ha.stop': 'Stop HA', 'ha.make': 'Make HA', 'ha.primary.label': 'Runs on',
      'ha.primary.auto': 'Automatic (first online phone)', 'ha.primary.toast': 'Primary phone saved',
  'ha.mode.label': 'Failover', 'ha.mode.auto': 'Automatic (three or more phones)', 'ha.mode.manual': 'Manual (two phones)',
  'ha.mode.witness': 'Witness', 'ha.mode.hint': 'Automatic failover needs a majority: three phones or more. With two phones a promotion waits for you.',
  'ha.mode.saved': 'Failover mode saved', 'ha.failAfter.label': 'Fail after (seconds)', 'ha.failAfter.saved': 'Failover timing saved',
  'ha.witness.saved': 'Witness mode saved', 'ha.witnessPhone.saved': 'Witness phone saved',
  'ha.witness.label': 'Witness', 'ha.witness.none': 'None', 'ha.witness.static': 'Static (configured phone)', 'ha.witness.dynamic': 'Dynamic (any online phone)',
  'ha.witness.staticPhone': 'Static witness phone', 'ha.witness.selectPhone': 'Select a phone',
  'ha.cluster.title': 'Cluster health', 'ha.cluster.sub': 'Majority ${healthy} of ${needed} phones answering · ${mode} · can lose ${spare} more before there is no majority.',
  'ha.cluster.ok': 'Healthy', 'ha.cluster.warn': 'At risk', 'ha.cluster.bad': 'No majority',
  'ha.health.online': 'Online', 'ha.health.warn': 'Slow to answer', 'ha.health.suspect': 'Suspect', 'ha.health.down': 'Down',
  'ha.health.rtt': 'answers in ${rtt} ms', 'ha.health.since': 'no answer for ${age}s',
  'ha.app.enabled': 'HA on', 'ha.app.disabled': 'HA off', 'ha.app.noQuorum': 'No majority',
  'ha.app.owner': 'Owner', 'ha.app.termLabel': 'Term ${term}', 'ha.app.healthyLabel': '${healthy} of ${needed} answering',
  'ha.app.syncNow': 'Sync now', 'ha.app.failOver': 'Fail over', 'ha.app.migrate': 'Migrate',
  'ha.app.syncSent': 'Sync sent to the other phones',
  'ha.app.failOverTitle': 'Fail over now?', 'ha.app.failOverText': 'Stops the app on the primary and starts it on this phone. There will be a short outage.',
  'ha.app.failOverConfirm': 'Fail over', 'ha.app.failOverDone': 'Fail over done',
  'ha.app.migrateTitle': 'Migrate app?', 'ha.app.migrateText': 'Moves', 'ha.app.migrateTo': 'to this phone',
  'ha.app.migrateConfirm': 'Migrate', 'ha.app.migrateDone': 'Migrated',
  'ha.app.anotherPhone': 'another phone', 'ha.app.empty': 'No apps installed on this phone yet.',
  'ha.term': 'term', 'ha.waiting': 'Waiting for a majority', 'ha.promoted': 'Took over while the primary was offline',
  'ha.quorum.label': 'majority',
      'ha.node.this': 'this phone', 'ha.empty': 'No apps installed on this phone.',
      // Network naming
      'network.discoveryHint': "mDNS, SSDP and TCP checks of the phone's local /24 or smaller, plus the router itself. Devices that stay quiet may not be found. Named devices are published as <span class=\"mono\">&lt;name&gt;.home.arpa</span> in AdGuard Home when it is running.",
    },
    ar: {
      // Navigation & chrome
      'nav.overview': 'نظرة عامة', 'nav.apps': 'التطبيقات', 'nav.storage': 'التخزين', 'nav.network': 'الشبكة',
      'nav.devices': 'الأجهزة', 'nav.ai': 'الذكاء الاصطناعي والأتمتة', 'nav.system': 'النظام',
      'nav.modules': 'الوحدات', 'nav.deployments': 'النشر', 'nav.mail': 'البريد',
      'nav.share': 'مشاركة مباشرة', 'nav.files': 'الملفات', 'nav.databases': 'قواعد البيانات', 'nav.documents': 'المستندات',
      'nav.networkPage': 'الشبكة', 'nav.domains': 'النطاقات', 'nav.ddns': 'DNS ديناميكي', 'nav.firewall': 'جدار الحماية',
      'nav.repeater': 'مكرر Wi-Fi', 'nav.wol': 'إيقاظ عبر LAN', 'nav.logs': 'سجلات الطلبات',
      'nav.phone': 'تحكم الهاتف', 'nav.camera': 'كاميرا IP', 'nav.cameras': 'كل الكاميرات',
      'nav.cluster': 'المجموعة', 'nav.desktop': 'سطح المكتب وMacroPads',
      'nav.aiPage': 'الذكاء الاصطناعي', 'nav.mcp': 'MCP', 'nav.ssh': 'الطرفية وSSH', 'nav.updates': 'التحديثات', 'nav.settings': 'الإعدادات',
      'nav.jump': 'انتقل إلى…', 'nav.customize': 'تخصيص', 'nav.logout': 'تسجيل خروج', 'nav.update': 'تحديث متاح',
      // Navigation group headings
  'svc.title': 'أسماء لكل خدمة', 'svc.sub': 'افتح هذه الأسماء على شبكتك المحلية أو عبر Tailscale بعد نشرها في AdGuard Home.',
  'svc.publish': 'نشر في AdGuard', 'svc.ready': 'AdGuard Home يجيب على DNS لأجهزتك.',
  'svc.noAdguard': 'ثبّت وفعّل AdGuard Home لنشر هذه الأسماء؛ العناوين أدناه تعمل بدونه.',
  'svc.copy': 'نسخ', 'svc.open': 'فتح', 'svc.loading': 'جارٍ قراءة أسماء الخدمات…', 'svc.published': 'نُشرت الأسماء في AdGuard Home',
  'vault.title': 'خزنة بيانات الاعتماد', 'vault.sub': 'تخزين آمن لجميع كلمات مرور الوحدات ومفاتيح API. محمية بالمصادقة البيومترية.',
  'vault.loading': 'جاري تحميل الخزنة…', 'vault.empty': 'لا توجد بيانات اعتماد مخزنة بعد.',
  'vault.entries': 'بيانات الاعتماد المخزنة', 'vault.add': 'إضافة بيانات اعتماد',
  'vault.addIdPrompt': 'أدخل معرف فريد لبيانات الاعتماد هذه:', 'vault.modulePrompt': 'اسم الوحدة/التطبيق (اختياري):',
  'vault.labelPrompt': 'الاسم المعروض:', 'vault.usernamePrompt': 'اسم المستخدم (اختياري):',
  'vault.passwordPrompt': 'كلمة المرور:', 'vault.added': 'تمت إضافة بيانات الاعتماد',
  'vault.deleteTitle': 'حذف بيانات الاعتماد', 'vault.deleteText': 'احذف', 'vault.deleteConfirm': '؟', 'vault.deleteConfirmBtn': 'احذف', 'vault.deleted': 'تم حذف بيانات الاعتماد',
  'vault.revealTitle': 'تم الكشف عن بيانات الاعتماد', 'vault.revealText': 'كلمة المرور لـ', 'vault.copyBtn': 'نسخ', 'vault.doneBtn': 'تم', 'vault.copied': 'تم النسخ إلى الحافظة',
  'vault.empty': 'لا توجد بيانات اعتماد مخزنة بعد.', 'vault.noUsername': 'لا يوجد اسم مستخدم', 'vault.updated': 'تم التحديث',
      'nav.group.apps': 'التطبيقات', 'nav.group.storage': 'التخزين', 'nav.group.network': 'الشبكة',
      'nav.group.devices': 'الأجهزة', 'nav.group.ai': 'الذكاء الاصطناعي والأتمتة', 'nav.group.system': 'النظام',
      // Category titles
  'phone.keepalive': 'إبقاء الخادم يعمل', 'phone.batteryLoading': 'جارٍ فحص قيود الخلفية…',
  'phone.battery.title': 'العمل في الخلفية', 'phone.battery.exempt': 'لن يقيّد أندرويد هذا التطبيق لتوفير البطارية.',
  'phone.battery.notExempt': 'قد يوقف أندرويد الخادم لتوفير البطارية، خاصة عند إطفاء الشاشة.',
  'phone.battery.allow': 'السماح بالعمل في الخلفية', 'phone.battery.posted': 'أُرسل إشعار على الهاتف',
  'phone.battery.hint': 'على vivo وMIUI وColorOS والواجهات المشابهة، اسمح أيضاً بالتشغيل التلقائي والنشاط في الخلفية لـPhone Server. كل زر يرسل إشعاراً على الهاتف؛ اضغطه لفتح تلك الشاشة.',
  'camera.delete.title': 'حذف اللقطة', 'camera.delete.text': 'احذف', 'camera.delete.undo': '؟ لا يمكن التراجع.', 'camera.delete.confirm': 'احذف', 'camera.delete.done': 'حُذف',
      'cat.media': 'الوسائط', 'cat.home': 'المنزل والأتمتة', 'cat.files': 'الملفات والملاحظات والصور',
      'cat.dev': 'التطوير والمراقبة', 'cat.security': 'الأمان وكلمات المرور', 'cat.mail': 'البريد',
      'cat.system': 'النظام', 'cat.network': 'الشبكة', 'cat.ai': 'الذكاء الاصطناعي', 'cat.other': 'تطبيقات أخرى',
      // Phone control
      'phone.title': 'تحكم الهاتف',
      'phone.sub': 'اختر كيف يوازن هذا الهاتف بين البطارية والسرعة، وافتح تطبيقاته أو أوقفها، وامنح الوصول الاختياري الذي يفتح مزايا أكثر.',
      'phone.power': 'البطارية والأداء', 'phone.apps': 'التطبيقات على هذا الهاتف', 'phone.optional': 'وصول اختياري',
      'phone.loading': 'تحميل أنماط الطاقة…', 'phone.appsLoading': 'قراءة التطبيقات المثبتة…',
      'phone.search': 'ابحث بالاسم أو اسم الحزمة', 'phone.allApps': 'كل التطبيقات', 'phone.recentApps': 'المستخدمة حديثاً',
      'phone.refresh': 'تحديث', 'phone.noMatch': 'لا يوجد تطبيق يطابق هذا البحث.',
      'phone.noUsage': 'لا يكشف أندرويد استخدام التطبيقات إلا بعد منح صلاحية الوصول إلى الاستخدام.',
      'phone.noUsageShort': 'امنح صلاحية الوصول إلى الاستخدام لترى التطبيقات التي استخدمت الشاشة.',
      'phone.allowUsage': 'السماح بالوصول إلى الاستخدام', 'phone.checkNotification': 'افتح الإشعار على الهاتف',
      'phone.appsHint': '«فتح» يشغّل التطبيق على الهاتف. «تقييد» و«إيقاف» يحتاجان Shizuku ليعملا بثبات؛ «معلومات» يفتح صفحة التطبيق في أندرويد.',
      'phone.open': 'فتح', 'phone.limit': 'تقييد', 'phone.stop': 'إيقاف', 'phone.info': 'معلومات',
      'phone.stopAsk': 'إيقاف هذا التطبيق بالقوة؟',
      'phone.stopAskBody': 'سيتوقف التطبيق الآن. قد يعيد أندرويد تشغيله لاحقاً؛ بياناته محفوظة.',
      'phone.launching': 'جارٍ الفتح على الهاتف…', 'phone.stopped': 'طُلب الإيقاف',
      'phone.limited': 'تم تقييد التطبيق', 'phone.infoOpened': 'فُتحت معلومات التطبيق على الهاتف',
      'phone.profileActive': 'مفعّل', 'phone.profileUse': 'استخدم',
      'phone.profileSaved': 'حُفظ النمط؛ بعض إجراءات Shizuku تحتاج إذناً',
      'phone.profileApplied': 'طُبّق نمط الطاقة',
      'phone.batteryUnknown': 'البطارية غير معروفة', 'phone.charging': 'يشحن',
      'phone.held': 'محتفظ به', 'phone.released': 'مُحرَّر', 'phone.active': 'نشط', 'phone.idle': 'خامل',
      'phone.unknown': 'غير معروف', 'phone.serverLocks': 'أقفال الخادم',
      'phone.locksHint': 'تُحتفظ أقفال المعالج وWi-Fi فقط أثناء الشحن أو تشغيل مهمة.',
      'phone.batterySaver': 'موفّر البطارية', 'phone.on': 'مفعّل', 'phone.off': 'متوقف',
      'phone.usageAccess': 'الوصول إلى الاستخدام', 'phone.allowed': 'مسموح', 'phone.notAllowed': 'غير مسموح',
      'phone.needsShizuku': 'هذا النمط يغيّر أيضاً',
      'phone.needsShizukuTail': 'هذا الجزء يحتاج Shizuku؛ الجزء الخاص بالخادم طُبّق بالفعل.',
      'power.profile.extreme.title': 'الأقصى',
      'power.profile.extreme.summary': 'يبقى كل شيء مستيقظاً: بلا تعتيم، سطوع كامل وأداء ثابت. استخدمه أثناء الشحن أو عندما لا يجب أن تنتظر الوحدات.',
      'power.profile.balanced.title': 'متوازن (موصى به)',
      'power.profile.balanced.summary': 'الأفضل للاستخدام اليومي: ينام المعالج وWi-Fi عند الخمول على البطارية، وتعتّم الشاشة بعد عشر دقائق.',
      'power.profile.saver.title': 'موفّر البطارية',
      'power.profile.saver.summary': 'يعتّم أبكر ويشغّل موفّر بطارية أندرويد. على البطارية قد يتأخر الخادم وقد تنتظر المهام الخلفية.',
      'power.profile.max.title': 'أقصى توفير',
      'power.profile.max.summary': 'لهاتف ببطارية صغيرة: تعتيم بعد دقيقتين وسطوع منخفض وموفّر بطارية. تظل عملية الخادم تعمل.',
      // Pages
      'page.overview': 'نظرة عامة', 'page.modules': 'الوحدات', 'page.deployments': 'النشر',
      'page.files': 'الملفات', 'page.ssh': 'الطرفية وSSH', 'page.phone': 'تحكم الهاتف',
      'page.cluster': 'المجموعة', 'page.ai': 'الذكاء الاصطناعي', 'page.updates': 'التحديثات', 'page.settings': 'الإعدادات',
      'page.camera': 'كاميرا IP', 'page.cameras': 'كل الكاميرات', 'page.network': 'الشبكة',
      // Wi-Fi repeater
      'repeater.joinCamera': 'الانضمام بالكاميرا',
      'repeater.qrHint': 'امسح هذا الرمز بكاميرا هاتف آخر أو من إعدادات الواي فاي فيه.',
      'repeater.qrOn': 'يحتوي الرمز على كلمة المرور. وهو يصل بالواي فاي فقط؛ ما زال الجهاز بحاجة إلى إعدادات الوسيط.',
      'repeater.qrOff': 'الشبكة متوقفة، لذا لن يتصل هذا الرمز حتى تشغّلها.',
      'repeater.showText': 'إظهار النص داخل الرمز',
      'repeater.copyPass': 'نسخ كلمة المرور',
      // Settings tabs
      'tab.server': 'الخادم', 'tab.appearance': 'المظهر', 'tab.backup': 'نسخ احتياطي', 'tab.recovery': 'استرداد',
      'settings.server.title': 'الخادم', 'settings.server.sub': 'التشغيل التلقائي، SSH، DNS وكلمة مرور لوحة التحكم.',
      'settings.appearance.title': 'المظهر', 'settings.appearance.sub': 'التخطيطات، السمات، الخطوط وحماية OLED.',
      'settings.backup.title': 'نسخ احتياطي واسترداد', 'settings.backup.sub': 'ملف واحد يحتوي كل شيء. احفظه بأمان.',
      'settings.recovery.title': 'الطوارئ والاسترداد', 'settings.recovery.sub': 'الوضع الآمن، إعادة التخطيط واللقطات.',
      // Common
      'common.save': 'حفظ', 'common.cancel': 'إلغاء', 'common.close': 'إغلاق', 'common.back': 'رجوع',
      'common.logout': 'تسجيل الخروج',
      'common.next': 'التالي', 'common.done': 'تم', 'common.retry': 'إعادة المحاولة', 'common.loading': 'جارٍ التحميل…',
      'common.copy': 'نسخ', 'common.copied': 'تم النسخ', 'common.error': 'خطأ', 'common.success': 'نجاح',
      'common.confirm': 'تأكيد', 'common.delete': 'حذف', 'common.edit': 'تعديل', 'common.add': 'إضافة',
      'common.remove': 'إزالة', 'common.search': 'بحث', 'common.filter': 'تصفية', 'common.all': 'الكل',
      'common.none': 'لا شيء', 'common.yes': 'نعم', 'common.no': 'لا', 'common.ok': 'موافق',
      // Modules
      'modules.title': 'الوحدات', 'modules.sub': 'الوحدات المثبتة وحالتها',
      'modules.installed': 'مثبتة', 'modules.available': 'متاحة', 'modules.category': 'الفئة',
      'modules.search': 'ابحث في الوحدات…', 'modules.updateAll': 'تحديث الكل', 'modules.checkUpdates': 'التحقق من التحديثات',
      'modules.upToDate': 'محدّث', 'modules.outdated': 'تحديث متاح', 'modules.checking': 'جارٍ التحقق…',
      'modules.unknown': 'غير معروف', 'modules.error': 'خطأ', 'modules.install': 'تثبيت', 'modules.open': 'فتح',
      'modules.update': 'تحديث', 'modules.remove': 'إزالة', 'modules.clear': 'مسح', 'modules.export': 'تصدير',
      'modules.import': 'استيراد', 'modules.guide': 'دليل الإعداد', 'modules.logs': 'السجلات', 'modules.stop': 'إيقاف',
      'modules.allCurrent': 'كلها محدّثة', 'modules.checkFailed': 'فشل التحقق',
      'modules.updatesTitle': 'تحديثات الوحدات', 'modules.noneInstalled': 'لا توجد وحدات مثبتة بعد.',
      'modules.updateHint': 'مثبتة · كل واحدة تُفحص من مصدرها؛ الإعدادات والبيانات محفوظة.',
      'modules.noneInstalledHint': 'افتح الوحدات لتثبيت واحدة؛ ستظهر تحديثاتها هنا.',
      'mod.start': 'تشغيل', 'mod.pause': 'إيقاف مؤقت', 'mod.guide': 'الدليل',
      'mod.startHint': 'شغّله وأبقه يعمل بعد إعادة التشغيل',
      'mod.pauseHint': 'أوقفه حتى تشغّله مرة أخرى',
      'mod.group.updates': 'تحديثات', 'mod.group.running': 'قيد التشغيل', 'mod.group.stopped': 'متوقفة',
      'modules.start': 'تشغيل', 'modules.restart': 'إعادة تشغيل',
      // Connection details (revealed explicitly, never in polled status)
      'conn.title': 'بيانات الدخول', 'conn.host': 'الخادم', 'conn.port': 'المنفذ', 'conn.user': 'اسم المستخدم',
      'conn.password': 'كلمة المرور الافتراضية', 'conn.rpcSecret': 'سر RPC', 'conn.adminToken': 'رمز المدير',
      'conn.failed': 'بيانات الدخول غير متاحة', 'conn.hint': 'تُعرض هنا مرة واحدة. أغلق النافذة لمسحها.',
      // Updates page
      'updates.title': 'التحديثات', 'updates.sub': 'تحديثات Phone Server نفسها: تحقق ونزّل وثبّت إصداراً. تحديثات الوحدات في الوحدات.',
      'updates.check': 'تحقق الآن', 'updates.install': 'تنزيل وتثبيت', 'updates.force': 'تحديث قسري للأحدث',
      'updates.guide': 'كيف تعمل التحديثات', 'updates.current': 'محدّث', 'updates.available': 'تحديث متاح',
      'updates.downloading': 'جارٍ التنزيل…', 'updates.installing': 'جارٍ التثبيت…', 'updates.ready': 'جاهز للتثبيت',
      'updates.confirm': 'أكّد على الهاتف', 'updates.failed': 'فشل التحديث',
      // About
      'about.title': 'حول', 'about.maintained': 'يُشرف عليه', 'about.source': 'الكود المصدري والإصدارات',
      'about.signature': '<span class="sig-mono" aria-hidden="true">MA</span><span class="sig-text"><span class="sig-line">يُشرف عليه</span><span class="sig-name">Mecheri Abdellatif</span></span>',
      // Guides
      'guide.back': 'رجوع', 'guide.next': 'التالي', 'guide.done': 'تم', 'guide.step': 'خطوة',
      // Dock strip
      'dock.updates': 'التحديثات', 'dock.download': 'تنزيل', 'dock.backup': 'نسخ احتياطي', 'dock.cluster': 'المجموعة',
      'dock.ha': 'توفر عالي', 'dock.version': 'الإصدار',
      // Device administrator
      'admin.titleOptional': 'مسؤول الجهاز (اختياري)', 'admin.title': 'مسؤول الجهاز',
      'admin.loading': 'جارٍ التحقق من مسؤول الجهاز…',
      'admin.body': 'اقفل الشاشة أو امسح الهاتف أو أعد تعيين كلمة مرور شاشة القفل من هنا.',
      'admin.owner': 'مالك الجهاز', 'admin.active': 'المسؤول مفعّل', 'admin.off': 'غير مفعّل',
      'admin.lock': 'اقفل الآن', 'admin.password': 'كلمة مرور شاشة القفل الجديدة', 'admin.setPassword': 'تعيين كلمة المرور',
      'admin.wipeTitle': 'امسح هذا الهاتف.', 'admin.wipeBody': 'يمسح هذا كل حساب وتطبيق وملف على الهاتف. لا يمكن التراجع عنه.',
      'admin.wipeType': 'اكتب هذه الكلمة لتفعيل الزر:', 'admin.confirmLabel': 'التأكيد', 'admin.erase': 'امسح الهاتف',
      'admin.inactive': 'غير مفعّل. يعرض أندرويد نافذة التأكيد الخاصة به؛ لا يُمنح شيء حتى توافق هناك.',
      'admin.activate': 'فعّله على الهاتف',
      'admin.activateHint': 'من حاسوب، افتح تطبيق Phone Server على الهاتف ← الإعدادات ← مسؤول الجهاز. التفعيل يعمل من الهاتف نفسه فقط.',
      'admin.ownerHint': 'لجعله مالك الجهاز (يلزم لبعض السياسات)، يجب إعادة ضبط الهاتف إلى إعدادات المصنع بلا حسابات. ثم نفّذ:',
      'admin.stillWorks': 'بدون مسؤول، يبقى Phone Server يعمل؛ هذه الإجراءات الثلاثة فقط غير متاحة.',
      'admin.needPassword': 'استخدم 4 أحرف على الأقل', 'admin.typeFirst': 'اكتب كلمة التأكيد أولاً',
      'admin.passwordAsk': 'تغيير كلمة مرور شاشة القفل؟', 'admin.passwordAskBody': 'يُقفل الهاتف فوراً بكلمة المرور الجديدة. احفظها في مكان آمن.', 'admin.passwordConfirm': 'غيّر كلمة المرور',
      'admin.lockAsk': 'أتقفل الهاتف الآن؟', 'admin.lockAskBody': 'تُقفل الشاشة فوراً وتحتاج كلمة مرور الهاتف أو رمزه أو نمطه.', 'admin.lockConfirm': 'اقفل الآن',
      'admin.wipeAsk': 'هل تمسح هذا الهاتف؟', 'admin.wipeAskBody': 'يُحذف كل حساب وتطبيق وصورة وملف فوراً. لا يمكن التراجع عن هذا.', 'admin.wipeConfirm': 'امسح كل شيء',
      'admin.locking': 'جارٍ قفل الهاتف', 'admin.done': 'تم',
      // Project tokens
      'mcp.projects.title': 'رموز المشاريع',
      'mcp.projects.body': 'رمز المشروع يفتح أدوات المطور فقط (الملفات والبحث وrun_command وgit) وداخل مشروع واحد فقط. لا يمكنه إعادة تشغيل الخدمات أو تغيير الإعدادات أو رؤية مشاريع أخرى. اترك "السماح بالتغييرات" مغلقاً لرمز للقراءة فقط.',
      'mcp.projects.empty': 'لا رموز مشاريع بعد.', 'mcp.projects.name': 'الاسم', 'mcp.projects.project': 'المشروع',
      'mcp.projects.create': 'أنشئ رمزاً', 'mcp.projects.created': 'أُنشئ', 'mcp.projects.key': 'المفتاح', 'mcp.projects.revoke': 'أبطل',
      'mcp.projects.once': 'انسخه الآن؛ يُعرض مرة واحدة:', 'mcp.projects.made': 'أُنشئ رمز المشروع',
      'mcp.projects.revoked': 'أُبطل الرمز', 'mcp.projects.copied': 'نُسخ الرمز',
      'mcp.opencode.where': 'أضفه إلى opencode.json (أو opencode.jsonc) في مشروعك أو مجلدك الرئيسي، ثم أعد تشغيل opencode:',
      'mcp.opencode.connected': 'متصل. آخر نداء من opencode:',
      'mcp.opencode.waiting': 'لا نداء من opencode بعد. بعد إضافة الإعداد، اطلب منه شيئاً عن هذا الهاتف.',
      // High availability
      'ha.single.title': 'نسخة نشطة واحدة فقط',
      'ha.single.on': 'مفعّل: توقف الهواتف التابعة نسختها، فلا يخدم التطبيق إلا القائد. يحدث انقطاع قصير أثناء التحويل.',
      'ha.single.off': 'متوقف: تبقي الهواتف التابعة نسختها عاملة ويُرقّى القائد بعد التحويل. لا يُوقف شيء.',
      'ha.single.enable': 'شغّله', 'ha.single.disable': 'أوقفه',
      'ha.single.askTitle': 'أوقف النسخ الإضافية؟',
      'ha.single.askBody': 'يوقف كل هاتف تابع نسخته من كل تطبيق عالي التوفر، فلا يخدمها إلا القائد. عندها يتضمن التحويل انقطاعاً قصيراً حتى يشغّلها الهاتف التالي.',
      'ha.single.askConfirm': 'نسخة واحدة فقط', 'ha.single.toastOn': 'تحويل النسخة الواحدة مفعّل', 'ha.single.toastOff': 'نسخ التابعين تبقى عاملة',
      'ha.status.online': 'هاتف متصل',
      'ha.status.body': 'يعمل كل تطبيق عالي التوفر على هاتفه الأساسي، وينتقل إلى أول هاتف متصل إذا انقطع الأساسي.',
      'ha.role.primary': 'أساسي على هذا الهاتف', 'ha.role.follower': 'تابع: يتولى إذا انقطع الأساسي',
      'ha.role.off': 'لا يوجد هاتف متصل الآن', 'ha.role.local': 'يعمل على هذا الهاتف فقط',
      'ha.stop': 'أوقف التوفر العالي', 'ha.make': 'اجعله عالي التوفر', 'ha.primary.label': 'يعمل على',
      'ha.primary.auto': 'تلقائي (أول هاتف متصل)', 'ha.primary.toast': 'تم حفظ الهاتف الأساسي',
  'ha.mode.label': 'وضع التبديل', 'ha.mode.auto': 'تلقائي (ثلاثة هواتف أو أكثر)', 'ha.mode.manual': 'يدوي (هاتفان)',
  'ha.witness.label': 'شاهد', 'ha.witness.none': 'لا أحد', 'ha.witness.static': 'ثابت (هاتف مهيأ)', 'ha.witness.dynamic': 'ديناميكي (أي هاتف متصل)',
  'ha.witness.staticPhone': 'هاتف شاهد ثابت', 'ha.witness.selectPhone': 'اختر هاتفاً',
  'ha.mode.witness': 'بشاهد', 'ha.mode.hint': 'التبديل التلقائي يحتاج أغلبية: ثلاثة هواتف أو أكثر. مع هاتفين ينتظر التبديل موافقتك.',
  'ha.witness.saved': 'تم حفظ وضع الشاهد', 'ha.witnessPhone.saved': 'تم حفظ هاتف الشاهد',
  'ha.mode.saved': 'حُفظ وضع التبديل', 'ha.failAfter.label': 'التبديل بعد (ثانية)', 'ha.failAfter.saved': 'حُفظ توقيت التبديل',
  'ha.cluster.title': 'صحة الكلستر', 'ha.cluster.sub': 'أغلبية ${healthy} من ${needed} هواتف تجيب · ${mode} · يمكن خسارة ${spare} هواتف أخرى قبل عدم وجود أغلبية.',
  'ha.cluster.ok': 'سليم', 'ha.cluster.warn': 'معرض للخطر', 'ha.cluster.bad': 'لا أغلبية',
  'ha.health.online': 'متصل', 'ha.health.warn': 'بطيء في الرد', 'ha.health.suspect': 'مشتبه', 'ha.health.down': 'منقطع',
  'ha.health.rtt': 'يرد خلال ${rtt} ميلي ثانية', 'ha.health.since': 'لا رد منذ ${age} ثانية',
  'ha.app.enabled': 'التوافر العالي مفعل', 'ha.app.disabled': 'التوافر العالي معطل', 'ha.app.noQuorum': 'لا أغلبية',
  'ha.app.owner': 'المالك', 'ha.app.termLabel': 'الدور ${term}', 'ha.app.healthyLabel': '${healthy} من ${needed} تجيب',
  'ha.app.syncNow': 'مزامنة الآن', 'ha.app.failOver': 'تبديل', 'ha.app.migrate': 'نقل',
  'ha.app.syncSent': 'أُرسلت المزامنة إلى الهواتف الأخرى',
  'ha.app.failOverTitle': 'تبديل الآن؟', 'ha.app.failOverText': 'يوقف التطبيق على الرئيسي ويبدأه على هذا الهاتف. سيكون هناك انقطاع قصير.',
  'ha.app.failOverConfirm': 'تبديل', 'ha.app.failOverDone': 'تم التبديل',
  'ha.app.migrateTitle': 'نقل التطبيق؟', 'ha.app.migrateText': 'ينقل', 'ha.app.migrateTo': 'إلى هذا الهاتف',
  'ha.app.migrateConfirm': 'نقل', 'ha.app.migrateDone': 'نُقل',
  'ha.app.anotherPhone': 'هاتف آخر', 'ha.app.empty': 'لا توجد تطبيقات مثبتة على هذا الهاتف بعد.',
  'ha.term': 'الدور', 'ha.waiting': 'في انتظار الأغلبية', 'ha.promoted': 'تولّى العمل بينما كان الرئيسي غير متصل',
  'ha.quorum.label': 'الأغلبية',
      'ha.node.this': 'هذا الهاتف', 'ha.empty': 'لا توجد تطبيقات مثبتة على هذا الهاتف.',
      // Network naming
      'network.discoveryHint': 'فحوص mDNS وSSDP وTCP لشبكة الهاتف المحلية /24 أو أصغر، مع الموجه نفسه. قد لا تُكتشف الأجهزة الصامتة. تُنشر الأجهزة المسماة كـ<span class="mono">&lt;name&gt;.home.arpa</span> في AdGuard Home عند تشغيله.',
    },
    'pt-BR': {
      // Navigation & chrome
      'nav.overview': 'Visão geral', 'nav.apps': 'Apps', 'nav.storage': 'Armazenamento', 'nav.network': 'Rede',
  'vault.title': 'Cofre de Credenciais', 'vault.sub': 'Armazenamento seguro para todas as senhas dos módulos e chaves de API. Protegido por autenticação biométrica.',
  'vault.loading': 'Carregando cofre…', 'vault.empty': 'Nenhuma credencial armazenada ainda.',
  'vault.entries': 'Credenciais Armazenadas', 'vault.add': 'Adicionar Credencial',
  'vault.addIdPrompt': 'Digite um ID único para esta credencial:', 'vault.modulePrompt': 'Nome do módulo/app (opcional):',
  'vault.labelPrompt': 'Rótulo de exibição:', 'vault.usernamePrompt': 'Nome de usuário (opcional):',
  'vault.passwordPrompt': 'Senha:', 'vault.added': 'Credencial adicionada',
  'vault.deleteTitle': 'Excluir credencial', 'vault.deleteText': 'Excluir', 'vault.deleteConfirm': '?', 'vault.deleteConfirmBtn': 'Excluir', 'vault.deleted': 'Credencial excluída',
  'vault.revealTitle': 'Credencial revelada', 'vault.revealText': 'Senha para', 'vault.copyBtn': 'Copiar', 'vault.doneBtn': 'Pronto', 'vault.copied': 'Copiado para a área de transferência',
  'vault.empty': 'Nenhuma credencial armazenada ainda.', 'vault.noUsername': 'Sem nome de usuário', 'vault.updated': 'Atualizado',
      'nav.devices': 'Dispositivos', 'nav.ai': 'IA e automação', 'nav.system': 'Sistema',
  'svc.title': 'Nomes para cada serviço', 'svc.sub': 'Abra estes nomes na sua LAN ou pelo Tailscale depois de publicá-los no AdGuard Home.',
  'svc.publish': 'Publicar no AdGuard', 'svc.ready': 'O AdGuard Home responde ao DNS dos seus dispositivos.',
  'svc.noAdguard': 'Instale e ative o AdGuard Home para publicar estes nomes; os endereços abaixo funcionam sem ele.',
  'svc.copy': 'Copiar', 'svc.open': 'Abrir', 'svc.loading': 'Lendo nomes dos serviços…', 'svc.published': 'Nomes publicados no AdGuard Home',
      'nav.modules': 'Módulos', 'nav.deployments': 'Implantações', 'nav.mail': 'E-mail',
      'nav.share': 'Compartilhamento direto', 'nav.files': 'Arquivos', 'nav.databases': 'Bancos de dados', 'nav.documents': 'Documentos',
      'nav.networkPage': 'Rede', 'nav.domains': 'Domínios', 'nav.ddns': 'DNS dinâmico', 'nav.firewall': 'Firewall',
      'nav.repeater': 'Repetidor Wi-Fi', 'nav.wol': 'Wake on LAN', 'nav.logs': 'Logs de solicitações',
      'nav.phone': 'Controle do telefone', 'nav.camera': 'IPCam', 'nav.cameras': 'Todas as câmeras',
      'nav.cluster': 'Cluster', 'nav.desktop': 'Desktop e MacroPads',
      'nav.aiPage': 'IA', 'nav.mcp': 'MCP', 'nav.ssh': 'Terminal e SSH', 'nav.updates': 'Atualizações', 'nav.settings': 'Configurações',
  'phone.keepalive': 'Manter o servidor em execução', 'phone.batteryLoading': 'Verificando restrições em segundo plano…',
  'phone.battery.title': 'Execução em segundo plano', 'phone.battery.exempt': 'O Android não vai restringir este app para economizar bateria.',
  'phone.battery.notExempt': 'O Android pode parar o servidor para economizar bateria, principalmente com a tela desligada.',
  'phone.battery.allow': 'Permitir execução em segundo plano', 'phone.battery.posted': 'Notificação enviada no celular',
  'phone.battery.hint': 'Em vivo, MIUI, ColorOS e skins semelhantes, permita também a inicialização automática e a atividade em segundo plano do Phone Server. Cada botão envia uma notificação no celular; toque nela para abrir a tela.',
  'camera.delete.title': 'Excluir captura', 'camera.delete.text': 'Excluir', 'camera.delete.undo': '? Isto não pode ser desfeito.', 'camera.delete.confirm': 'Excluir', 'camera.delete.done': 'Excluído',
      'nav.jump': 'Ir para…', 'nav.customize': 'Personalizar', 'nav.logout': 'Sair', 'nav.update': 'Atualização disponível',
      // Navigation group headings
      'nav.group.apps': 'Apps', 'nav.group.storage': 'Armazenamento', 'nav.group.network': 'Rede',
      'nav.group.devices': 'Dispositivos', 'nav.group.ai': 'IA e automação', 'nav.group.system': 'Sistema',
      // Category titles
      'cat.media': 'Mídia', 'cat.home': 'Casa e automação', 'cat.files': 'Arquivos, notas e fotos',
      'cat.dev': 'Desenvolvimento e monitoramento', 'cat.security': 'Segurança e senhas', 'cat.mail': 'E-mail',
      'cat.system': 'Sistema', 'cat.network': 'Rede', 'cat.ai': 'IA', 'cat.other': 'Outros apps',
      // Phone control
      'phone.title': 'Controle do telefone',
      'phone.sub': 'Escolha como este telefone equilibra bateria e velocidade, abra ou pare apps e conceda o acesso opcional que libera mais.',
      'phone.power': 'Bateria e desempenho', 'phone.apps': 'Apps neste telefone', 'phone.optional': 'Acesso opcional',
      'phone.loading': 'Carregando perfis de energia…', 'phone.appsLoading': 'Lendo apps instalados…',
      'phone.search': 'Buscar por nome ou pacote', 'phone.allApps': 'Todos os apps', 'phone.recentApps': 'Usados recentemente',
      'phone.refresh': 'Atualizar', 'phone.noMatch': 'Nenhum app corresponde a esta busca.',
      'phone.noUsage': 'O Android só mostra o uso dos apps depois que você concede o Acesso ao uso.',
      'phone.noUsageShort': 'Conceda Acesso ao uso para ver quais apps usaram a tela.',
      'phone.allowUsage': 'Permitir acesso ao uso', 'phone.checkNotification': 'Veja a notificação no telefone',
      'phone.appsHint': '“Abrir” inicia o app no telefone. “Limitar” e “Parar” precisam do Shizuku para funcionar bem; “Info” abre a página do app no Android.',
      'phone.open': 'Abrir', 'phone.limit': 'Limitar', 'phone.stop': 'Parar', 'phone.info': 'Info',
      'phone.stopAsk': 'Forçar a parada deste app?',
      'phone.stopAskBody': 'O app para agora. O Android pode reiniciá-lo depois; os dados são mantidos.',
      'phone.launching': 'Abrindo no telefone…', 'phone.stopped': 'Parada solicitada',
      'phone.limited': 'App limitado', 'phone.infoOpened': 'Informações do app abertas no telefone',
      'phone.profileActive': 'Ativo', 'phone.profileUse': 'Usar',
      'phone.profileSaved': 'Perfil salvo; algumas ações do Shizuku precisam de permissão',
      'phone.profileApplied': 'Perfil de energia aplicado',
      'phone.batteryUnknown': 'bateria desconhecida', 'phone.charging': 'carregando',
      'phone.held': 'mantido', 'phone.released': 'liberado', 'phone.active': 'ativo', 'phone.idle': 'ocioso',
      'phone.unknown': 'desconhecido', 'phone.serverLocks': 'Bloqueios do servidor',
      'phone.locksHint': 'Os bloqueios de CPU e Wi-Fi só ficam ativos durante a carga ou enquanto uma tarefa roda.',
      'phone.batterySaver': 'Economia de bateria', 'phone.on': 'ligado', 'phone.off': 'desligado',
      'phone.usageAccess': 'Acesso ao uso', 'phone.allowed': 'permitido', 'phone.notAllowed': 'não permitido',
      'phone.needsShizuku': 'Este perfil também altera',
      'phone.needsShizukuTail': 'Essa parte precisa do Shizuku; a parte do servidor já foi aplicada.',
      'power.profile.extreme.title': 'Máximo',
      'power.profile.extreme.summary': 'Tudo fica acordado: sem escurecer, brilho total e desempenho fixo. Use durante a carga ou quando os módulos não podem esperar.',
      'power.profile.balanced.title': 'Equilibrado (recomendado)',
      'power.profile.balanced.summary': 'Melhor para o dia a dia: CPU e Wi-Fi dormem quando ocioso na bateria, e a tela escurece após dez minutos.',
      'power.profile.saver.title': 'Economia de bateria',
      'power.profile.saver.summary': 'Escurece mais cedo e ativa a economia de bateria do Android. Na bateria o servidor pode demorar mais e o trabalho em segundo plano espera.',
      'power.profile.max.title': 'Economia máxima',
      'power.profile.max.summary': 'Para telefone com bateria pequena: escurece após dois minutos, brilho baixo e economia de bateria. O processo do servidor continua rodando.',
      // Pages
      'page.overview': 'Visão geral', 'page.modules': 'Módulos', 'page.deployments': 'Implantações',
      'page.files': 'Arquivos', 'page.ssh': 'Terminal e SSH', 'page.phone': 'Controle do telefone',
      'page.cluster': 'Cluster', 'page.ai': 'IA', 'page.updates': 'Atualizações', 'page.settings': 'Configurações',
      'page.camera': 'IPCam', 'page.cameras': 'Todas as câmeras', 'page.network': 'Rede',
      // Wi-Fi repeater
      'repeater.joinCamera': 'Entrar com a câmera',
      'repeater.qrHint': 'Escaneie com a câmera de outro telefone ou nas configurações de Wi-Fi dele.',
      'repeater.qrOn': 'O código contém a senha. Ele só entra no Wi-Fi; o dispositivo ainda precisa das configurações de proxy.',
      'repeater.qrOff': 'A rede está desligada; o código só conecta depois que você a ligar.',
      'repeater.showText': 'Mostrar o texto do código',
      'repeater.copyPass': 'Copiar senha',
      // Settings tabs
      'tab.server': 'Servidor', 'tab.appearance': 'Aparência', 'tab.backup': 'Backup', 'tab.recovery': 'Recuperação',
      'settings.server.title': 'Servidor', 'settings.server.sub': 'Inicialização automática, SSH, DNS e senha do painel.',
      'settings.appearance.title': 'Aparência', 'settings.appearance.sub': 'Layouts, temas, fontes e cuidados com OLED.',
      'settings.backup.title': 'Backup e restauração', 'settings.backup.sub': 'Um arquivo contém tudo. Mantenha-o seguro.',
      'settings.recovery.title': 'Emergência e recuperação', 'settings.recovery.sub': 'Modo seguro, redefinição de layout e snapshots.',
      // Common
      'common.save': 'Salvar', 'common.cancel': 'Cancelar', 'common.close': 'Fechar', 'common.back': 'Voltar',
      'common.logout': 'Sair',
      'common.next': 'Avançar', 'common.done': 'Concluído', 'common.retry': 'Tentar novamente', 'common.loading': 'Carregando…',
      'common.copy': 'Copiar', 'common.copied': 'Copiado', 'common.error': 'Erro', 'common.success': 'Sucesso',
      'common.confirm': 'Confirmar', 'common.delete': 'Excluir', 'common.edit': 'Editar', 'common.add': 'Adicionar',
      'common.remove': 'Remover', 'common.search': 'Buscar', 'common.filter': 'Filtrar', 'common.all': 'Todos',
      'common.none': 'Nenhum', 'common.yes': 'Sim', 'common.no': 'Não', 'common.ok': 'OK',
      // Modules
      'modules.title': 'Módulos', 'modules.sub': 'Módulos instalados e seu estado',
      'modules.installed': 'Instalados', 'modules.available': 'Disponíveis', 'modules.category': 'Categoria',
      'modules.search': 'Buscar módulos…', 'modules.updateAll': 'Atualizar tudo', 'modules.checkUpdates': 'Verificar atualizações',
      'modules.upToDate': 'Atualizado', 'modules.outdated': 'Atualização disponível', 'modules.checking': 'Verificando…',
      'modules.unknown': 'Desconhecido', 'modules.error': 'Erro', 'modules.install': 'Instalar', 'modules.open': 'Abrir',
      'modules.update': 'Atualizar', 'modules.remove': 'Remover', 'modules.clear': 'Limpar', 'modules.export': 'Exportar',
      'modules.import': 'Importar', 'modules.guide': 'Guia de configuração', 'modules.logs': 'Logs', 'modules.stop': 'Parar',
      'modules.allCurrent': 'Tudo atualizado', 'modules.checkFailed': 'Falha na verificação',
      'modules.updatesTitle': 'Atualizações dos módulos', 'modules.noneInstalled': 'Nenhum módulo instalado ainda.',
      'modules.updateHint': 'instalados · cada um verificado na própria fonte; ajustes e dados são mantidos.',
      'modules.noneInstalledHint': 'Abra Módulos para instalar um; as atualizações aparecerão aqui.',
      'mod.start': 'Iniciar', 'mod.pause': 'Pausar', 'mod.guide': 'Guia',
      'mod.startHint': 'Inicie e mantenha ligado após reiniciar',
      'mod.pauseHint': 'Pare até iniciar de novo',
      'mod.group.updates': 'Atualizações', 'mod.group.running': 'Rodando', 'mod.group.stopped': 'Parados',
      'modules.start': 'Iniciar', 'modules.restart': 'Reiniciar',
      // Connection details (revealed explicitly, never in polled status)
      'conn.title': 'Dados de conexão', 'conn.host': 'Servidor', 'conn.port': 'Porta', 'conn.user': 'Usuário',
      'conn.password': 'Senha padrão', 'conn.rpcSecret': 'Segredo RPC', 'conn.adminToken': 'Token de administrador',
      'conn.failed': 'Os dados de conexão não estão disponíveis', 'conn.hint': 'Mostrado aqui uma vez. Feche a janela para limpar.',
      // Updates page
      'updates.title': 'Atualizações', 'updates.sub': 'O próprio Phone Server: verificar, baixar e instalar uma versão. Atualizações de módulos ficam em Módulos.',
      'updates.check': 'Verificar agora', 'updates.install': 'Baixar e instalar', 'updates.force': 'Forçar atualização para a versão mais recente',
      'updates.guide': 'Como funcionam as atualizações', 'updates.current': 'Atualizado', 'updates.available': 'Atualização disponível',
      'updates.downloading': 'Baixando…', 'updates.installing': 'Instalando…', 'updates.ready': 'Pronto para instalar',
      'updates.confirm': 'Confirmar no telefone', 'updates.failed': 'Falha na atualização',
      // About
      'about.title': 'Sobre', 'about.maintained': 'Mantido por', 'about.source': 'Código-fonte e versões',
      'about.signature': '<span class="sig-mono" aria-hidden="true">MA</span><span class="sig-text"><span class="sig-line">Mantido por</span><span class="sig-name">Mecheri Abdellatif</span></span>',
      // Guides
      'guide.back': 'Voltar', 'guide.next': 'Avançar', 'guide.done': 'Concluído', 'guide.step': 'Passo',
      // Dock strip
      'dock.updates': 'Atualizações', 'dock.download': 'Download', 'dock.backup': 'Backup', 'dock.cluster': 'Cluster',
      'dock.ha': 'Alta disponibilidade', 'dock.version': 'Versão',
      // Device administrator
      'admin.titleOptional': 'Administrador do dispositivo (opcional)', 'admin.title': 'Administrador do dispositivo',
      'admin.loading': 'Verificando o administrador do dispositivo…',
      'admin.body': 'Bloqueie a tela, apague o celular ou redefina a senha da tela de bloqueio por aqui.',
      'admin.owner': 'Proprietário do dispositivo', 'admin.active': 'Administrador ativo', 'admin.off': 'Não ativado',
      'admin.lock': 'Bloquear agora', 'admin.password': 'Nova senha da tela de bloqueio', 'admin.setPassword': 'Definir senha',
      'admin.wipeTitle': 'Apagar este celular.', 'admin.wipeBody': 'Isto apaga todas as contas, apps e arquivos do celular. Não pode ser desfeito.',
      'admin.wipeType': 'Digite esta palavra para habilitar o botão:', 'admin.confirmLabel': 'Confirmação', 'admin.erase': 'Apagar celular',
      'admin.inactive': 'Não ativado. O Android mostra a própria caixa de confirmação; nada é concedido até você aprovar lá.',
      'admin.activate': 'Ativar no celular',
      'admin.activateHint': 'No computador, abra o app Phone Server no celular → Configurações → Administrador do dispositivo. A ativação só funciona no próprio celular.',
      'admin.ownerHint': 'Para torná-lo proprietário do dispositivo (necessário para algumas políticas), o celular precisa estar recém-formatado e sem contas. Depois execute:',
      'admin.stillWorks': 'Sem um administrador, o Phone Server continua funcionando; apenas estas três ações ficam indisponíveis.',
      'admin.needPassword': 'Use pelo menos 4 caracteres', 'admin.typeFirst': 'Digite a palavra de confirmação primeiro',
      'admin.passwordAsk': 'Alterar a senha da tela de bloqueio?', 'admin.passwordAskBody': 'O celular bloqueia imediatamente com a nova senha. Guarde-a em local seguro.', 'admin.passwordConfirm': 'Alterar senha',
      'admin.lockAsk': 'Bloquear o celular agora?', 'admin.lockAskBody': 'A tela bloqueia imediatamente e pede a senha, o PIN ou o padrão do celular.', 'admin.lockConfirm': 'Bloquear agora',
      'admin.wipeAsk': 'APAGAR ESTE CELULAR?', 'admin.wipeAskBody': 'Todas as contas, apps, fotos e arquivos são apagados imediatamente. Isto não pode ser desfeito.', 'admin.wipeConfirm': 'Apagar tudo',
      'admin.locking': 'Bloqueando o celular', 'admin.done': 'Concluído',
      // Project tokens
      'mcp.projects.title': 'Tokens por projeto',
      'mcp.projects.body': 'Um token de projeto abre apenas as ferramentas de desenvolvedor (arquivos, busca, run_command e git) e apenas dentro de um projeto. Ele não reinicia serviços, não altera configurações nem vê outros projetos. Deixe Permitir alterações desligado para um token somente leitura.',
      'mcp.projects.empty': 'Ainda não há tokens de projeto.', 'mcp.projects.name': 'Nome', 'mcp.projects.project': 'Projeto',
      'mcp.projects.create': 'Criar token', 'mcp.projects.created': 'Criado', 'mcp.projects.key': 'Chave', 'mcp.projects.revoke': 'Revogar',
      'mcp.projects.once': 'Copie agora; ele aparece uma única vez:', 'mcp.projects.made': 'Token de projeto criado',
      'mcp.projects.revoked': 'Token revogado', 'mcp.projects.copied': 'Token copiado',
      'mcp.opencode.where': 'Adicione ao opencode.json (ou opencode.jsonc) no seu projeto ou pasta pessoal e reinicie o opencode:',
      'mcp.opencode.connected': 'Conectado. Última chamada do opencode:',
      'mcp.opencode.waiting': 'Nenhuma chamada do opencode ainda. Depois de adicionar a configuração, peça algo sobre este celular.',
      // High availability
      'ha.single.title': 'Apenas uma cópia ativa',
      'ha.single.on': 'Ligado: os celulares seguidores param a própria cópia, então só o líder serve o app. Há uma breve indisponibilidade durante o failover.',
      'ha.single.off': 'Desligado: o seguidor mantém a cópia rodando e o líder é promovido após um failover. Nada é parado.',
      'ha.single.enable': 'Ligar', 'ha.single.disable': 'Desligar',
      'ha.single.askTitle': 'Parar as cópias extras?',
      'ha.single.askBody': 'Cada celular seguidor para a cópia de todos os apps de alta disponibilidade, então só o líder os serve. O failover passa a incluir uma breve indisponibilidade enquanto o próximo celular os inicia.',
      'ha.single.askConfirm': 'Só uma cópia', 'ha.single.toastOn': 'Failover de cópia única ligado', 'ha.single.toastOff': 'As cópias dos seguidores continuam rodando',
  'ha.witness.label': 'Testemunha', 'ha.witness.none': 'Nenhuma', 'ha.witness.static': 'Estática (celular configurado)', 'ha.witness.dynamic': 'Dinâmica (qualquer celular online)',
  'ha.witness.staticPhone': 'Celular de testemunha estática', 'ha.witness.selectPhone': 'Selecione um celular',
      'ha.status.online': 'celulares online',
  'ha.mode.label': 'Failover', 'ha.mode.auto': 'Automático (três ou mais celulares)', 'ha.mode.manual': 'Manual (dois celulares)',
  'ha.witness.saved': 'Modo de testemunha salvo', 'ha.witnessPhone.saved': 'Celular de testemunha salvo',
  'ha.mode.witness': 'Com testemunha', 'ha.mode.hint': 'O failover automático precisa de maioria: três celulares ou mais. Com dois celulares, a promoção espera por você.',
  'ha.mode.saved': 'Modo de failover salvo', 'ha.failAfter.label': 'Trocar após (segundos)', 'ha.failAfter.saved': 'Tempo de failover salvo',
  'ha.cluster.title': 'Saúde do cluster', 'ha.cluster.sub': 'Maioria ${healthy} de ${needed} celulares respondendo · ${mode} · pode perder mais ${spare} antes de não haver maioria.',
  'ha.cluster.ok': 'Saudável', 'ha.cluster.warn': 'Em risco', 'ha.cluster.bad': 'Sem maioria',
  'ha.health.online': 'Online', 'ha.health.warn': 'Lento para responder', 'ha.health.suspect': 'Suspeito', 'ha.health.down': 'Offline',
  'ha.health.rtt': 'responde em ${rtt} ms', 'ha.health.since': 'sem resposta há ${age}s',
  'ha.app.enabled': 'HA ligado', 'ha.app.disabled': 'HA desligado', 'ha.app.noQuorum': 'Sem maioria',
  'ha.app.owner': 'Dono', 'ha.app.termLabel': 'Termo ${term}', 'ha.app.healthyLabel': '${healthy} de ${needed} respondendo',
  'ha.app.syncNow': 'Sincronizar agora', 'ha.app.failOver': 'Failover', 'ha.app.migrate': 'Migrar',
  'ha.app.syncSent': 'Sincronização enviada aos outros celulares',
  'ha.app.failOverTitle': 'Failover agora?', 'ha.app.failOverText': 'Para o app no primário e inicia neste celular. Haverá uma interrupção breve.',
  'ha.app.failOverConfirm': 'Failover', 'ha.app.failOverDone': 'Failover feito',
  'ha.app.migrateTitle': 'Migrar app?', 'ha.app.migrateText': 'Move', 'ha.app.migrateTo': 'para este celular',
  'ha.app.migrateConfirm': 'Migrar', 'ha.app.migrateDone': 'Migrado',
  'ha.app.anotherPhone': 'outro celular', 'ha.app.empty': 'Nenhum app instalado neste celular ainda.',
  'ha.term': 'termo', 'ha.waiting': 'Aguardando maioria', 'ha.promoted': 'Assumiu enquanto o principal estava offline',
  'ha.quorum.label': 'maioria',
      'ha.status.body': 'Cada app de alta disponibilidade roda no celular principal e passa para o próximo celular online se esse ficar offline.',
      'ha.role.primary': 'Principal neste celular', 'ha.role.follower': 'Seguidor: assume se o principal ficar offline',
      'ha.role.off': 'Nenhum celular online agora', 'ha.role.local': 'Roda apenas neste celular',
      'ha.stop': 'Parar HA', 'ha.make': 'Tornar HA', 'ha.primary.label': 'Roda em',
      'ha.primary.auto': 'Automático (primeiro celular online)', 'ha.primary.toast': 'Celular principal salvo',
      'ha.node.this': 'este celular', 'ha.empty': 'Nenhum app instalado neste celular.',
      // Network naming
      'network.discoveryHint': 'Verificações mDNS, SSDP e TCP da rede local /24 ou menor do celular, mais o próprio roteador. Aparelhos silenciosos podem não ser encontrados. Aparelhos nomeados são publicados como <span class="mono">&lt;name&gt;.home.arpa</span> no AdGuard Home quando ele está rodando.',
    },
  };

  // RTL languages
  const RTL = new Set(['ar']);

  // Current language (set by init)
  let currentLang = 'en';

  // Translate a key; falls back to English, then the key itself
  function t(key) {
    return catalogs[currentLang]?.[key] || catalogs.en[key] || key;
  }

  // Check if current language is RTL
  function isRTL() {
    return RTL.has(currentLang);
  }

  // Get text direction
  function dir() {
    return isRTL() ? 'rtl' : 'ltr';
  }

  // Apply a language: set the document direction and remember it for the next load.
  function applyLanguage(lang) {
    if (!catalogs[lang]) lang = 'en';
    currentLang = lang;
    document.documentElement.lang = lang;
    document.documentElement.dir = dir();
    // Store for next load
    try { localStorage.setItem('hd.lang', lang); } catch {}
    // Dispatch event for dynamic content
    document.dispatchEvent(new CustomEvent('langchange', {detail: {lang, dir: dir()}}));
  }

  // Initialize from storage or browser
  function init() {
    let lang = 'en';
    try { lang = localStorage.getItem('hd.lang') || navigator.language || 'en'; } catch {}
    // Normalize to available catalog
    const base = lang.split('-')[0];
    if (catalogs[lang]) applyLanguage(lang);
    else if (catalogs[base]) applyLanguage(base);
    else applyLanguage('en');
  }

  // Initialize language selector dropdown
  function initLanguageSelector() {
    const sel = document.getElementById('langSelect');
    if (!sel) return;
    // Clear and populate
    sel.innerHTML = '';
    for (const [code, cat] of Object.entries(catalogs)) {
      const opt = document.createElement('option');
      opt.value = code;
      opt.textContent = cat['nav.overview'] === 'Overview' ? code.toUpperCase() : cat['nav.overview'];
      // Use native name for the option
      if (code === 'ar') opt.textContent = 'العربية';
      else if (code === 'pt-BR') opt.textContent = 'Português (Brasil)';
      else opt.textContent = 'English';
      sel.appendChild(opt);
    }
    sel.value = currentLang;
    sel.onchange = () => setLanguage(sel.value);
  }

  // Translate all elements with data-i18n or data-i18n-html
  function translatePage() {
    // data-i18n: set textContent
    document.querySelectorAll('[data-i18n]').forEach(el => {
      const key = el.getAttribute('data-i18n');
      if (key) el.textContent = t(key);
    });
    // data-i18n-html: set innerHTML
    document.querySelectorAll('[data-i18n-html]').forEach(el => {
      const key = el.getAttribute('data-i18n-html');
      if (key) el.innerHTML = t(key);
    });
    // Update language selector if it exists
    const sel = document.getElementById('langSelect');
    if (sel) sel.value = currentLang;
  }

  // Change the language and retranslate everything already on the page.
  function setLanguage(lang) {
    applyLanguage(lang);
    translatePage();
    const sel = document.getElementById('langSelect');
    if (sel) sel.value = currentLang;
  }

  // Export
  window.DashboardI18n = {t, isRTL, dir, setLanguage, init, initLanguageSelector, translatePage, catalogs, currentLang: () => currentLang};
})();
