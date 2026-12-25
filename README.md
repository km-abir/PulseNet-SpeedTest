# PulseNet-SpeedTest

Native Android ISP & cellular diagnostic toolkit built for Bangladesh broadband and mobile networks.

[![Release v2.0.0](https://img.shields.io/badge/release-v2.0.0-10B981?style=flat-square)](https://github.com/km-abir/PulseNet-SpeedTest/releases/tag/v2.0.0)
[![License: MIT](https://img.shields.io/badge/license-MIT-3B82F6?style=flat-square)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84?style=flat-square)](https://github.com/km-abir/PulseNet-SpeedTest/releases/latest)

## Download

Grab the latest signed release APK (`PulseNet-SpeedTest-v2.0.0.apk`) and checksum file directly from GitHub Releases:

- **Latest Release:** [https://github.com/km-abir/PulseNet-SpeedTest/releases/latest](https://github.com/km-abir/PulseNet-SpeedTest/releases/latest)

Verify the download checksum before installing:

```bash
sha256sum -c PulseNet-SpeedTest-v2.0.0.apk.sha256
```

> **Note:** If you previously installed a local debug build, uninstall it first before installing the signed release APK (debug and release builds use different signing keys).

## Screenshots

| Speed Test | Quality & Cellular | BD Apps & Blocks | Report & History |
| :---: | :---: | :---: | :---: |
| ![Speed Test](docs/screenshots/speed.png) | ![Quality & Cellular](docs/screenshots/quality-cellular.png) | ![BD Apps & Blocks](docs/screenshots/apps.png) | ![Report & History](docs/screenshots/report.png) |

## Highlights

- **Wi-Fi Raw Speed vs Cache / BDIX:** Defaults Auto Raw Speed to Singapore submarine transit (`OVHcloud SG`, `DataPacket SG`, `Singtel SG`) with Mumbai/Chennai fallback and unlocked TCP auto-tuning, alongside local ISP cache/BDIX peering, Ping, Jitter, Packet Loss, Bufferbloat grade (`A+–F`), and router channel analysis.
- **Local Game Cache Check:** Detects local ISP caches for Steam, Epic Games, Riot/Valorant, and EA by comparing ISP DNS against Cloudflare DoH (`1.1.1.1`).
- **Cellular Radio Diagnostics:** Auto-detects `5G NR`, `4G LTE` (`4G+ CA`), `3G`, and `2G` with dual-SIM data subscription support, carrier MCC-MNC, band/EARFCN/NRARFCN, RSRP/RSRQ/SINR, Cell ID/PCI/TAC, valid LTE Timing Advance tower distance, non-blocking data-usage warning (`5s` default), and automatic BDIX/Game Cache skip on mobile data.
- **41 BD Apps & Block Check:** Scans essential Bangladesh social, VoIP, AI, streaming, gaming, fintech, and news domains for DNS poisoning, DPI/TLS resets, redirects, and throttling.
- **Report & History:** Auto-populated verification report (marking BDIX/Game Cache as `N/A (Mobile Data)` on cellular), `Peak / Off-Peak` and `Wi-Fi / Cellular` history badges, and `Mbps ↔ MB/s` converter.
- **Blue Matte AMOLED + Hybrid Liquid Glass UI:** Solid matte cards on `#000000` AMOLED dark mode, tightened Haze 2.2.0 Liquid Glass floating nav pill with automatic low-RAM fallback for 2–4 GB phones, Inter + Hind Siliguri typography, and English / বাংলা (বাংলাদেশ) support.

## Building from Source

```bash
# Debug APK
./gradlew assembleDebug

# Minified & resource-shrunk release APK
./gradlew assembleRelease
```

Outputs are generated under `app/build/outputs/apk/debug/` and `app/build/outputs/apk/release/`.

## Release Signing

- **Local builds:** Add a git-ignored `keystore.properties` file in the repository root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`. Without it, `assembleRelease` produces an unsigned APK.
- **GitHub Actions:** Pushing a `v*` tag runs [`.github/workflows/release.yml`](.github/workflows/release.yml), which builds, aligns, signs, verifies, generates the `.sha256` checksum, and publishes the GitHub Release using these 4 repository secrets:
  - `RELEASE_KEYSTORE_BASE64`
  - `RELEASE_STORE_PASSWORD`
  - `RELEASE_KEY_ALIAS`
  - `RELEASE_KEY_PASSWORD`

## Changelog & License

- See [CHANGELOG.md](CHANGELOG.md) for release notes.
- Licensed under the [MIT License](LICENSE).
