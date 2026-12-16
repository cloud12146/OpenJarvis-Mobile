# OpenJarvis Mobile

A native Android companion for the [OpenJarvis](https://github.com/open-jarvis/OpenJarvis) personal-AI framework. This repository is a separate Android client; it does not copy or replace the upstream Python framework or its desktop application.

## Current features

- Native Android chat interface.
- Connects directly to Groq's OpenAI-compatible online API.
- Uses `https://api.groq.com/openai/v1` by default and discovers available models.
- Prefers `openai/gpt-oss-20b` when it is available.
- Requires the user's own Groq API key; the key is kept in memory only and is not saved to disk.
- Shows clear feedback for invalid keys and rate-limit (HTTP 429) responses.
- Hindi speech input using Android speech recognition.
- Spoken responses using Android Text-to-Speech.
- Remembers the configured server URL. API keys stay in memory only and must be re-entered after restarting the app.

## Requirements

- Android 8.0 (API 26) or newer.
- An OpenJarvis API server reachable from the phone.
- Android Studio with JDK 17 and Android SDK 35 to build locally.

## Connect to online AI (Groq)

1. Create a free account at https://console.groq.com/.
2. Create an API key at https://console.groq.com/keys.
3. Install and open the app.
4. Keep the default API URL `https://api.groq.com/openai/v1`.
5. Paste your API key and tap **SAVE & CONNECT**.
6. The app checks `GET /models` and selects `openai/gpt-oss-20b` when available.

Groq documents this OpenAI-compatible base URL and model catalogue at https://console.groq.com/docs/overview and https://console.groq.com/docs/models. Free-plan quotas and available models can change; check your Groq console for the current limits. HTTP 429 means the current rate limit has been reached. The app does not automatically upgrade or switch to a paid plan.

The API key is not persisted by the app; re-enter it after restarting. Chat messages are held in memory for the current app session. The app sends prompts to Groq for online inference, so do not submit sensitive information unless you are comfortable with the provider's data terms.

## Upstream OpenJarvis

The Android app is an online AI client inspired by the OpenJarvis project. It does not bundle the full upstream Python/Rust framework or a local language model.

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
