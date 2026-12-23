# JumpJump VPN Patches

Modular patch bundle for **JumpJump VPN 3.6.5** (`app.jumpjumpvpn.jumpjumpvpn`, `arm64-v8a`), designed for use with [Morphe Manager](https://morphe.software).

> Independent community patch repository by **NaxonM** — not affiliated with or authored by the Morphe project. See [NOTICE](NOTICE) and [LICENSE](LICENSE).

## Add to Morphe Manager

Tap the button below or add `https://github.com/NaxonM/morphe-jumpjump-patches` manually in Morphe Manager:

<a href="https://morphe.software/add-source?github=NaxonM/morphe-jumpjump-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## Highlights

- **Localized Changelog & Update Checker**: Opens a concise 5-card comparison screen (`fa`/`ar` RTL with Android 13+ per-app `LocaleManager` support, `ru`, `tr`, `zh`, `en`) and checks GitHub Releases every 24h using `BuildConfig.PATCH_VERSION` with zero user data sent. When an update is available, tapping the banner opens **Morphe Manager**.
- **Reopen Anytime**: Tap the **`3.6.5 MOD`** badge on Home or Settings (shows a green dot when a newer patch release is available) or use the dynamic launcher shortcuts (**Mod Info** / **Patch Repo**).
- **Free Account Kept Intact**: `Hide Account Section` is disabled by default so free registration/login remains available.

## Patches Included (12)

| Patch | Target | Default | Description |
|---|---|---|---|
| **Core Cert Spoof & Unlimited Timer** | `3.6.5` (`libgojni.so`) | On | Spoofs the Play Store cert summary inside `(*CertInfo).String()`, disables the 90-minute runtime cutoff (`checkRunTimeRoutine`), and stubs Go telemetry, `pprof`, and Prometheus endpoints. |
| **Bypass Limits & Unlock Features** | `3.6.5` | On | Rewrites `apiServiceCallApi` / `sendHttpRequest` responses via `ResponseRewriter`, unlocks Split Tunneling, hides VIP/invite/ads/update prompts, removes runtime/traffic timers, and disables Go/disk loggers. |
| **Remove Ads, Telemetry & Debloat** | `3.6.5` | On | Strips ad/billing/AgeSignals/DataTransport components & permissions from `AndroidManifest.xml`, spoofs device IDs via `SyntheticFingerprint`, neutralizes AppMetrica/DataTransport/AgeSignals/PlayIntegrity, deletes 43 dead ad assets/`libunitycoherencenative.so`, and strips 38,801 dead ad classes (preserving the 6 R8-merged helper classes). |
| **Skip Onboarding** | `3.6.5` | On | Pre-populates `FlutterSharedPreferences` on first launch to skip onboarding/consent dialogs. |
| **Preset Iran Split Tunneling** | `3.6.5` | On | Pre-populates `Bypass VPN` mode (`flutter.splitMode = 2`) with 21 Iranian banking, telecom, shopping, and utility packages on first launch. |
| **AdGuard + Cloudflare DNS** | `3.6.5` | On | Prepends AdGuard ad-blocking DNS (`94.140.14.14`) before Cloudflare (`1.1.1.1`) and sets the VPN session label to `JumpJump MOD`. |
| **Quick Settings Tile** | `3.6.5` | On | Adds `app.jumpjump.extension.QuickTileService` (`JumpJump MOD`, monochrome `J` vector) with `TRANSPORT_VPN` state detection and headless connect/disconnect even after `am force-stop`. |
| **MOD Version Badge** | `3.6.5` | On | Appends ` MOD` to `PackageInfoPlugin`'s `versionName` (`3.6.5 MOD` in Home/Settings top-right, `V3.6.5 MOD` in Settings). |
| **Hide VIP Servers** | `3.6.5` | On | Filters unavailable VIP locations (`memberLevel > 0`) out of `response.bodyContent` server catalog JSON, leaving only the 13 free groups. |
| **Clean Home & Settings UI** | `3.6.5` (`libapp.so`) | On | Hides Home top-bar Mail button, Settings `SECURITY` section, and trims `APP` to `Languages` + `Versions`. Keeps `ACCOUNT` visible. |
| **Mod Changelog Splash** | `3.6.5` | On | Concise localized launch splash (`fa`/`ar` RTL, `ru`, `tr`, `zh`, `en`), Morphe Manager update checker, clickable `3.6.5 MOD` badge overlay, `Patch Repo` button, "Don't show again" toggle, and dynamic launcher shortcuts (`Mod Info` / `Patch Repo`). |
| **Hide Account Section** | `3.6.5` (`libapp.so`) | Off | Optional patch to hide the Settings `ACCOUNT` section. Leave disabled if you want to sign in to a free account. |

## Build Locally

Requires JDK 21 and an Android SDK (`local.properties` with `sdk.dir=...`).

```powershell
.\gradlew.bat generatePatchesList :patches:checkAndroidApi
```

Outputs `patches/build/libs/patches-<version>.mpp` and `patches-list.json`, verified with D8 desugaring and AnimalSniffer against Android API 26.

## Patching via Morphe CLI

```powershell
java -jar morphe-desktop-2.8.0-all.jar patch `
  -p patches\build\libs\patches-1.1.1.mpp `
  -o jumpjump-morphe-365.apk `
  app.jumpjumpvpn.jumpjumpvpn-365-merged.apk
```

## Notes

- **Native offset lock**: `Core Cert Spoof & Unlimited Timer` (`libgojni.so`) and `Clean Home & Settings UI` (`libapp.so`) verify exact original bytes before patching and are locked to JumpJump VPN `3.6.5` (`arm64-v8a`).
- **Releases**: Managed automatically via `.github/workflows/release.yml` (`semantic-release`), updating `patches-bundle.json`, `patches-list.json`, `PATCHES.md`, and `CHANGELOG.md` on each release.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
