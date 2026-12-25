# Changelog

All notable changes to **PulseNet-SpeedTest** (`com.pulsenet.speedtest`) are documented in this file.

## [2.0.0] - 2026-12-25

- **UI & Typography Refresh:** Blue matte theme on pure `#000000` AMOLED dark mode, Inter + Hind Siliguri typography, morphing GO speed hero, and tightened Haze 2.2.0 Liquid Glass bottom navigation pill for stronger legibility over scrolled cards.
- **Singapore Default Raw Speed:** Prioritizes Singapore submarine routes (`OVHcloud SG`, `DataPacket SG`, `Singtel SG`) for Auto Raw Speed with Mumbai/Chennai regional fallback, excludes long-haul servers from Auto ping sweeps, unlocks Android TCP window auto-tuning, scales international streams (`8 DL / 6 UL`), and labels tabs `Raw Speed` and `Cache Speed / BDIX`.
- **Cellular Diagnostics Integration:** Refined cellular radio card layout and dual-SIM telemetry display alongside Wi-Fi quality diagnostics.
- **In-App Update Checker:** Zero-server GitHub Releases update detector with mandatory changelog popup, direct APK download link, release-page button, and a manual `Check Update` button in Settings.
- **Stability & Layout Polish:** Fixed Android 16 DEX `VerifyError` by converting `AppStrings` to an `@Immutable interface`, stacked ISP/Server rows on the Speed tab, kept the summary card synced with active selected servers, and shortened the Apps tab subtitle.

## [1.0.0] - 2026-12-24

- Initial public release of PulseNet-SpeedTest (`com.pulsenet.speedtest`).
- **Wi-Fi diagnostics:** Raw vs Cache/BDIX throughput, local ISP Game Cache check (Steam, Epic, Riot/Valorant, EA), Wi-Fi router & channel analyzer, and 41-app BD reachability/block check.
- **Cellular diagnostics:** Auto-detection for 5G NR, 4G LTE, 3G, and 2G with carrier/MCC-MNC/band/signal/tower telemetry, non-blocking data-usage warning, 5s default cellular duration, and automatic BDIX/Game Cache skip on mobile data.
- **Performance & UI:** Matte/AMOLED theme, Hybrid Liquid Glass (Haze 2.2.0) with low-RAM fallback, R8 minification & resource shrinking, and automated GitHub Actions APK signing.
