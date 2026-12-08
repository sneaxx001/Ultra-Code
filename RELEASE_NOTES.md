## Ultra Code v1.0.0 — ilk buraxılış

**Android üzərində Linux + AI coding agents, bir tətbiqdə.**

### Yeniliklər
- 🐧 **Ubuntu (PRoot)**: ubuntu-base arm64 rootfs birbaşa cihaza endirilir, symlink/hardlink və POSIX icazələri qorunaraq açılır.
- ⌨️ **Terminal**: PRoot daxilində real `bash` sessiyası — `apt`, `ls`, `python3` və s. işləyir.
- 🤖 **AI Coding Agents**: Opencode, Kilo Code, Aider, Goose — Ubuntu daxilində quraşdırma, canlı quraşdırma jurnalı.
- 🪟 **Desktop App açılışı**: agent seçildikdə pəncərə animasiyası ilə "desktop tətbiq" açılır.
- 🐞 **Error Log**: bütün xətalar fayla yazılır, tam stack trace bir kliklə kopyalanır/paylaşılır.
- 🎨 **Dizayn**: Material 3, gradient/glass kartlar, spring animasiyalar, hər düymədə basma effekti.

### Texniki
- Kotlin 1.9.24 · Jetpack Compose (BOM 2024.06.00) · AGP 8.5.2 · Gradle 8.7
- minSdk 26, targetSdk 34, arm64-v8a
- PRoot ikilisi APK daxilində (`assets/proot`)

### Quraşdırma
1. `app-release.apk` faylını yüklə.
2. "Naməlum mənbələr"ə icazə ver.
3. Ayarlar → Ubuntu → **Ubuntu-nu yüklə və quraşdır** (~250 MB).
4. Agentlər bölməsindən agenti quraşdır, Terminaldan `opencode` ilə aç.

### Məlum məhdudiyyətlər
- PRoot sandbox-dır: `mount`, `iptables`, Docker işləmir.
- Desktop GUI (X11) hələ yoxdur — agentlər CLI rejimindədir.
- Rootfs yükləməsi internet tələb edir.
