# OpenJarvis Mobile

A native Android companion for the [OpenJarvis](https://github.com/open-jarvis/OpenJarvis) personal-AI framework. This repository is a separate Android client; it does not copy or replace the upstream Python framework or its desktop application.

## Current features

- Native Android chat interface.
- Connects to an OpenJarvis API server using its OpenAI-compatible endpoints.
- Server health check and automatic model discovery.
- Optional Bearer API-key support.
- Hindi speech input using Android speech recognition.
- Spoken responses using Android Text-to-Speech.
- Remembers the configured server URL. API keys stay in memory only and must be re-entered after restarting the app.

## Requirements

- Android 8.0 (API 26) or newer.
- An OpenJarvis API server reachable from the phone.
- Android Studio with JDK 17 and Android SDK 35 to build locally.

## Start the OpenJarvis server

Follow the upstream installation guide first: https://open-jarvis.github.io/OpenJarvis/getting-started/install/

For a source installation, the upstream API server documentation describes:

```bash
uv sync --extra server
jarvis serve --host 0.0.0.0 --port 8000
```

The API server exposes `GET /health`, `GET /v1/models`, and `POST /v1/chat/completions`.

**Important:** the phone and server must be able to reach each other. For a server on your home Wi-Fi, use the computer's LAN IP (for example `http://192.168.1.20:8000`), not `localhost`. For access over the internet, use a secure HTTPS endpoint and configure server authentication. Do not expose an unauthenticated server directly to the public internet.

OpenJarvis runs inference on the configured backend. This Android app is a client and does not currently bundle a large language model or run the full Python framework on the phone.

## Build

Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device.

Command line (JDK 17, Android SDK 35, Gradle 8.9):

```bash
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow builds the debug APK on pushes and pull requests and uploads it as an artifact.

## Upstream project

OpenJarvis is maintained at https://github.com/open-jarvis/OpenJarvis. Its source code and branding remain subject to the upstream project's Apache-2.0 license and applicable trademark rights. This Android companion is an independent client implementation and is not an official Stanford/OpenJarvis release.
