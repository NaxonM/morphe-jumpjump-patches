# Morphe JumpJump VPN Patches

Modular [Morphe](https://github.com/MorpheApp) patch bundle for **JumpJump VPN 3.6.5** (`app.jumpjumpvpn.jumpjumpvpn`, `arm64-v8a`), ported from the standalone `jjclean-365` patch stack.

## Patches Included (12)

| Patch | Target | Description |
|---|---|---|
| **Core Cert Spoof & Unlimited Timer** | `3.6.5` (`libgojni.so`) | Spoofs the Play Store cert summary inside `(*CertInfo).String()`, disables the 90-minute runtime/clock-skew cutoff (`checkRunTimeRoutine`), and stubs Go telemetry, `pprof`, and Prometheus endpoints. |
| **Bypass Limits & Unlock Features** | `3.6.5` | Rewrites `apiServiceCallApi` / `sendHttpRequest` responses via `ResponseRewriter`, unlocks Split Tunneling, hides VIP/invite/ads/update prompts, removes runtime/traffic timers, and disables Go/disk loggers. |
| **Remove Ads, Telemetry & Debloat** | `3.6.5` | Strips ad/billing/AgeSignals/DataTransport components & permissions from `AndroidManifest.xml` (keeping `FirebaseInitProvider` + `remoteconfig` + deactivation meta), spoofs device IDs via `SyntheticFingerprint` (zero-local-register helpers), neutralizes AppMetrica/DataTransport/AgeSignals/PlayIntegrity, deletes 43 dead ad assets/`libunitycoherencenative.so`, and strips 38,801 dead ad classes (including `Lyads/`) while preserving the 6 R8-merged helper classes. |
| **Skip Onboarding** | `3.6.5` | Pre-populates `FlutterSharedPreferences` on first launch to skip onboarding/consent dialogs. |
| **Preset Iran Split Tunneling** | `3.6.5` | Pre-populates `Bypass VPN` mode (`flutter.splitMode = 2`) with 21 Iranian banking, telecom, shopping, and utility packages on first launch. |
| **AdGuard + Cloudflare DNS** | `3.6.5` | Prepends AdGuard ad-blocking DNS (`94.140.14.14`) before Cloudflare (`1.1.1.1`) and sets the VPN session label to `JumpJump MOD`. |
| **Quick Settings Tile** | `3.6.5` | Adds `app.jumpjump.extension.QuickTileService` (`JumpJump MOD`, monochrome `J` vector `res/drawable/ic_xvpn_tile.xml`) with `ConnectivityManager` `TRANSPORT_VPN` state detection and headless connect/disconnect even after `am force-stop`. |
| **MOD Version Badge** | `3.6.5` | Appends ` MOD` to `PackageInfoPlugin`'s `versionName` (`3.6.5 MOD` in Home top-right, `V3.6.5 MOD` in Settings). |
| **Mod Changelog Splash** | `3.6.5` | Shows a concise localized splash (`fa`/`ar` RTL, `ru`, `tr`, `zh`, `en`) of the key patched changes, checks GitHub Releases for patch updates (24h cached, unauthenticated), includes a `Patch Repo` button, "Don't show again" toggle, and dynamic launcher shortcuts (`Mod Info` / `Patch Repo`). |
| **Hide VIP Servers** | `3.6.5` | Filters unavailable VIP locations (`memberLevel > 0`) out of `response.bodyContent` server catalog JSON (`ResponseRewriter`), leaving only free nodes across each country. |
| **Clean Home & Settings UI** | `3.6.5` (`libapp.so`) | Hides Home top-bar Mail button, Settings `SECURITY` section, and trims `APP` to `Languages` + `Versions`. Keeps `ACCOUNT` visible for free sign-in. |
| **Hide Account Section** *(optional, default off)* | `3.6.5` (`libapp.so`) | Hides the Settings `ACCOUNT` section. Keep disabled if you want to sign in to a free account (which populates `cdnPreferredIps.cf`). |

## Build

Requires JDK 21 and an Android SDK (`local.properties` with `sdk.dir=...`).

```powershell
.\gradlew.bat generatePatchesList
```

Outputs:
- `patches/build/libs/patches-1.0.0.mpp`
- `patches-list.json`

The build runs D8 desugaring and AnimalSniffer against Android API 26 (`gummy-bears-api-26`).

## Patching via Morphe CLI

```powershell
java -jar morphe-desktop-2.8.0-all.jar patch `
  -p patches\build\libs\patches-1.0.0.mpp `
  -o jumpjump-morphe-365.apk `
  app.jumpjumpvpn.jumpjumpvpn-365-merged.apk
```

## Notes

- **Native offset lock**: `Core Cert Spoof & Unlimited Timer` (`libgojni.so`) and `Clean Home & Settings UI` (`libapp.so`) verify exact original bytes before patching and are locked to JumpJump VPN `3.6.5` (`arm64-v8a`).
- **Publishing to Morphe Manager**: Releases live at [NaxonM/morphe-jumpjump-patches](https://github.com/NaxonM/morphe-jumpjump-patches). Attach `patches-1.0.0.mpp` alongside `patches-list.json` and `patches-bundle.json` (`.github/workflows/release.yml` is already included from the template).
