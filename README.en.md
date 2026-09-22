<h1 align="center">Zephyr</h1>

<p align="center">
  Local terminal on Android · Linux container · Run any CLI AI agent
</p>

<p align="center">
  <a href="README.md">中文</a> · <a href="README.en.md">English</a>
</p>

## What is it

**Zephyr** is a lightweight mobile workstation on Android:

- **Terminal as home**: opening the app drops you straight into a real shell (multi-tab, background-kept-alive).
- **Linux container**: PRoot container (built-in Alpine, custom images importable) — install packages, compile, run services.
- **Your choice of AI agent**: claude / codex / opencode and other CLI agents are installed and used inside the container; the app itself ships no AI engine.
- **Credential management**: git credentials live on the host and are mounted into the container, ready for CLI use.

## Requirements

- Android 8.0 (API 26) or later, arm64-v8a or x86_64 device
- ~500MB free space (container extraction and package installs)

## Download

[GitHub Releases](https://github.com/ipv4sec/zephyr/releases): pick `armsolo` for real devices, `x86solo` for emulators, `universal` for both.

## Documentation

See the docs site, or the in-app "Settings → User Guide".

## Tech stack

Kotlin · Jetpack Compose (Material 3) · Hilt · Coroutines/Flow · Termux terminal-emulator/view · PRoot

## License

[GPL-3.0](LICENSE). Derived from [AiCode](https://github.com/jieapi/aicode) v1.11.0.
