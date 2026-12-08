# Ultra Code

Android üzərində **Linux (Ubuntu/PRoot)** mühiti və **AI coding agent** pəncərəsi.
Kotlin + Jetpack Compose ilə yazılıb, root tələb etmir.

## Nə edir

| Bölmə | İzah |
|---|---|
| **Ana ekran** | Ubuntu, PRoot və disk vəziyyəti; sürətli keçidlər |
| **Ayarlar** | Ubuntu rootfs yükləmə/quraşdırma/silmə, PRoot statusu, animasiya və şrift ayarları |
| **Error Log** | Bütün xətalar fayla yazılır; bir kliklə tam log kopyalamaq / paylaşmaq |
| **AI Coding Agents** | Opencode, Kilo Code, Aider, Goose — Ubuntu daxilində quraşdırma, nəticə jurnalı |
| **Çat** | Agent "desktop app" açılış animasiyası, mesaj baloncukları, yazır göstəricisi |
| **Terminal** | PRoot daxilində real `bash` sessiyası (root@localhost) |

## Texniki quruluş

```
app/src/main/
├── assets/proot/            # aarch64 PRoot + libtalloc + libandroid-shmem
├── java/com/ultracode/app/
│   ├── core/                # Ubuntu (rootfs), Proot, ShellSession, ErrorLog, Settings, Agents
│   └── ui/                  # theme, components, screens
└── res/                     # tema, adaptive icon
```

- **Ubuntu**: `ubuntu-base` arm64 tarball birbaşa telefona endirilir və `commons-compress` ilə açılır
  (`filesDir/ubuntu/rootfs`). Symlink/hardlink və POSIX icazələri qorunur.
- **PRoot**: `--link2symlink -0 -r <rootfs> -w /root` + `/dev`, `/proc`, `/sys` bind-ları.
  PRoot ikilisi APK-nın `assets/proot` qovluğundan ilk açılışda çıxarılır.
- **Log**: fayl + canlı `StateFlow` + `Thread.setDefaultUncaughtExceptionHandler`.
- **Animasiya**: Compose `AnimatedVisibility`, `spring`, `rememberInfiniteTransition`; bütün
  toxunma elementlərində basma-kiçilmə effekti.

## Build

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:assembleRelease
```

Çıxış: `app/build/outputs/apk/release/app-release.apk`

Release imzası üçün `keystore/ultra-release.jks` faylını qoy (parol: `ULTRA_KS_PASS`),
əks halda debug açarı ilə imzalanır.

## Məhdudiyyətlər

- PRoot sandbox-dır: real Linux kernel funksiyaları (mount, iptables, Docker) işləmir.
- Desktop GUI (X11) hazırda yoxdur; agentlər CLI rejimində işləyir.
- İlk quraşdırma ~250 MB yükləmə tələb edir (Ubuntu rootfs).
