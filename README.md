# AI Connect Android Playground

An unofficial Android engineering prototype exploring
TensorPass AI Connect through a native Android app
and a companion web application.

## Live Demo

[Try the AI Connect Playground](https://zan-aiconnect.pages.dev/)

## Features

### Android
- Jetpack Compose dark-themed interface
- Browser with navigation and search
- Agent creation and conversation history
- Room database persistence
- Wallet interface with preview accounts
- AI Connect companion launch

### Web Companion
- Official TensorPass AI Connect SDK
- AI Wallet authorization
- Real AI responses through connected accounts
- Response streaming and cancellation
- Connection and error handling

## Technology Stack

- Kotlin
- Jetpack Compose
- Material 3
- MVVM
- Hilt
- StateFlow
- Room
- Android WebView
- JavaScript
- TensorPass AI Connect SDK
- Cloudflare Pages

## Architecture

The Android application uses MVVM, repository
interfaces, dependency injection and reactive state.

The companion website uses AI Connect to communicate
with the user's authorized TensorPass AI Wallet.

## Getting Started

### Android

1. Clone this repository.
2. Open the project in Android Studio.
3. Select JDK 17 for Gradle.
4. Sync Gradle.
5. Run on an emulator or Android device.

### Web Companion

1. Navigate to the companion directory.
2. Install dependencies with `npm ci`.
3. Build with `npm run build`.
4. Follow the project's deployment instructions.

## Verification

- Android debug build and automated tests completed.
- Desktop AI Wallet authorization tested.
- Real AI response verified through the web companion.
- Android live wallet authorization requires
  additional device verification.

## Limitations

The native Android Wallet uses preview accounts.
Agent conversations are stored locally using Room.
Live AI responses currently run through the web
companion with the official TensorPass wallet.

## Disclaimer

This is an independent, unofficial educational prototype.
TensorPass and AI Connect belong to their respective owners.

## Author

Ye Min Naing
