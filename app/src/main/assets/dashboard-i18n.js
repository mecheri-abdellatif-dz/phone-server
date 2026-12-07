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
      'modules.start': 'Start', 'modules.restart': 'Restart',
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
      'nav.group.apps': 'التطبيقات', 'nav.group.storage': 'التخزين', 'nav.group.network': 'الشبكة',
      'nav.group.devices': 'الأجهزة', 'nav.group.ai': 'الذكاء الاصطناعي والأتمتة', 'nav.group.system': 'النظام',
      // Category titles
      'cat.media': 'الوسائط', 'cat.home': 'المنزل والأتمتة', 'cat.files': 'الملفات والملاحظات والصور',
      'cat.dev': 'التطوير والمراقبة', 'cat.security': 'الأمان وكلمات المرور', 'cat.mail': 'البريد',
      'cat.system': 'النظام', 'cat.network': 'الشبكة', 'cat.ai': 'الذكاء الاصطناعي', 'cat.other': 'تطبيقات أخرى',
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
      'modules.start': 'تشغيل', 'modules.restart': 'إعادة تشغيل',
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
    },
    'pt-BR': {
      // Navigation & chrome
      'nav.overview': 'Visão geral', 'nav.apps': 'Apps', 'nav.storage': 'Armazenamento', 'nav.network': 'Rede',
      'nav.devices': 'Dispositivos', 'nav.ai': 'IA e automação', 'nav.system': 'Sistema',
      'nav.modules': 'Módulos', 'nav.deployments': 'Implantações', 'nav.mail': 'E-mail',
      'nav.share': 'Compartilhamento direto', 'nav.files': 'Arquivos', 'nav.databases': 'Bancos de dados', 'nav.documents': 'Documentos',
      'nav.networkPage': 'Rede', 'nav.domains': 'Domínios', 'nav.ddns': 'DNS dinâmico', 'nav.firewall': 'Firewall',
      'nav.repeater': 'Repetidor Wi-Fi', 'nav.wol': 'Wake on LAN', 'nav.logs': 'Logs de solicitações',
      'nav.phone': 'Controle do telefone', 'nav.camera': 'IPCam', 'nav.cameras': 'Todas as câmeras',
      'nav.cluster': 'Cluster', 'nav.desktop': 'Desktop e MacroPads',
      'nav.aiPage': 'IA', 'nav.mcp': 'MCP', 'nav.ssh': 'Terminal e SSH', 'nav.updates': 'Atualizações', 'nav.settings': 'Configurações',
      'nav.jump': 'Ir para…', 'nav.customize': 'Personalizar', 'nav.logout': 'Sair', 'nav.update': 'Atualização disponível',
      // Navigation group headings
      'nav.group.apps': 'Apps', 'nav.group.storage': 'Armazenamento', 'nav.group.network': 'Rede',
      'nav.group.devices': 'Dispositivos', 'nav.group.ai': 'IA e automação', 'nav.group.system': 'Sistema',
      // Category titles
      'cat.media': 'Mídia', 'cat.home': 'Casa e automação', 'cat.files': 'Arquivos, notas e fotos',
      'cat.dev': 'Desenvolvimento e monitoramento', 'cat.security': 'Segurança e senhas', 'cat.mail': 'E-mail',
      'cat.system': 'Sistema', 'cat.network': 'Rede', 'cat.ai': 'IA', 'cat.other': 'Outros apps',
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
      'modules.start': 'Iniciar', 'modules.restart': 'Reiniciar',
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
