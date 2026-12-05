# SOFI — Build Guide (v1.0)

## Requirements
- JDK 17, Gradle 8.2.2, Android SDK 34, build-tools 34.0.0
- Kotlin 1.9.22 (candidate), AGP 8.2.2 (candidate), Compose 1.5.8

## Generate Gradle wrapper (one-time)
cd android
gradle wrapper --gradle-version 8.2.2

## Build Android
cd android
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease

## Run backend
cd backend
pip install -r requirements.txt
export GROQ_API_KEY=...
uvicorn app.main:app --reload

## Module graph
:app -> :overlay :device-bridge :samsung :tools :voice :assistant :wallpaper :ai-host :core :permissions :secure-storage
:overlay -> :core :device-bridge :samsung :voice :permissions
:ai-host -> :core

## Safety
No Gemini. Samsung official APIs only. No root/shell/Accessibility/NotificationListener.
API key server-side only. Wallpaper never silent. Overlay needs user grant.