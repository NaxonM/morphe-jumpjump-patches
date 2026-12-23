# Patches

> Generated from `patches-list.json` — **v1.1.0** (`main`) · **12 patches** across **1 app** · back to [README](README.md)

---

## JumpJump VPN (app.jumpjumpvpn.jumpjumpvpn)

**Supported versions:** `3.6.5`

| Patch | Details |
|---|---|
| **AdGuard + Cloudflare DNS** | Prepends AdGuard ad-blocking DNS (94.140.14.14) before Cloudflare (1.1.1.1) and sets the VPN session label to JumpJump MOD. |
| **Bypass Limits &amp; Unlock Features** | Rewrites API responses to hide VIP/invite/ads/updates, unlocks Split Tunneling, removes runtime &amp; traffic timers, and disables Go/disk loggers. |
| **Clean Home &amp; Settings UI** | Patches Flutter AOT libapp.so (3.6.5) to hide the Home Mail button, Settings SECURITY section, and trim APP to Languages + Versions. Keeps ACCOUNT visible so you can sign in. |
| **Core Cert Spoof &amp; Unlimited Timer** | Spoofs the Play Store cert summary inside libgojni.so, disables the 90-minute runtime cutoff, and stubs native Go telemetry/pprof endpoints. |
| **Hide Account Section** | Hides the Settings ACCOUNT section in libapp.so (3.6.5). Disable this if you want to sign in to a free account for cdnPreferredIps. |
| **Hide VIP Servers** | Filters unavailable VIP locations (memberLevel &gt; 0) out of the server picker so only free locations are displayed. |
| **MOD Version Badge** | Appends " MOD" to PackageInfoPlugin's versionName so the Home top-right badge and Settings show 3.6.5 MOD. |
| **Mod Changelog Splash** | Shows a full-screen localized splash screen on launch comparing the patched build with the original JumpJump VPN 3.6.5 app. |
| **Preset Iran Split Tunneling** | Pre-populates Split Tunneling bypass mode with 21 Iranian banking, telecom, shopping, and utility apps on first launch. |
| **Quick Settings Tile** | Adds a monochrome J Quick Settings tile (JumpJump MOD) with headless connect/disconnect support even when the app is force-stopped. |
| **Remove Ads, Telemetry &amp; Debloat** | Strips ad/billing/analytics components and permissions from AndroidManifest.xml, spoofs device IDs, neutralizes AppMetrica/DataTransport/AgeSignals/PlayIntegrity, and deletes dead ad SDK assets and classes. |
| **Skip Onboarding** | Pre-populates FlutterSharedPreferences on first launch so the onboarding/consent screens are skipped. |

---
