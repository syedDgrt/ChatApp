# ChatApp

ChatApp is a Kotlin Android project built with Jetpack Compose. It uses Google sign-in through Credential Manager and Firebase Authentication, listens for chat messages in Cloud Firestore, and includes a separate Gemini chat screen powered by Firebase AI Logic.

## Run locally

1. Open this folder in Android Studio and install Android SDK 37. The Gradle configuration uses JDK 25.
2. Register the Android app `com.example.chatapp` in your own Firebase project. Add the SHA fingerprint for the build you will run and enable Google sign-in.
3. Download the updated Firebase configuration into `app/google-services.json`. The app reads the web OAuth client ID generated from that configuration.
4. Set up Cloud Firestore and Firebase AI Logic in your Firebase project. Configure access rules for your test accounts and configure App Check as required by your project. The debug build uses the App Check debug provider for local development.
5. Sync Gradle and run the `app` configuration on an Android device or emulator.

Use a Firebase test project for local development. Review its access rules and set up a production App Check provider before distributing the app.
