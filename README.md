 
<div align="center">

# 💜 AirGesture

### ✨ AI-POWERED TOUCH-FREE ANDROID CONTROL ✨

<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&size=22&pause=900&color=9B7BFF&center=true&vCenter=true&width=700&lines=Control+your+phone+with+hand+gestures;Powered+by+Computer+Vision+and+AI;Smart+Interaction+%7C+Voice+%7C+Accessibility;Move+Your+Hand.+Control+Your+World." alt="Animated AirGesture introduction"/>

<br/>

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose)
![MediaPipe](https://img.shields.io/badge/Computer%20Vision-MediaPipe-00A67E?style=for-the-badge)
![Firebase](https://img.shields.io/badge/Backend-Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)

**A smarter, more accessible and interactive Android experience.**

[Features](#-features) • [AI Model](#-ai--computer-vision) • [Firebase](#-firebase-integration) • [Installation](#-installation) • [Author](#-author)

</div>

---

## 🌟 About AirGesture

AirGesture is an innovative Android application that allows users to interact with supported smartphone functions using hand gestures and voice-based controls.

The application combines computer vision, hand landmark detection, gesture recognition and Android accessibility technology to provide a touch-free interaction experience.

Users can move their hand in front of the camera to control an air pointer, perform supported gestures, navigate videos and interact with presentation slides.

The project focuses on accessibility, innovation, intelligent interaction and a modern Android user experience.

## 🚀 Features

| Feature | Description |
|---|---|
| 🖐️ Air Gesture Control | Interact using hand movements |
| 🎯 Air Pointer | Move pointer using index finger |
| 🤏 Pinch Control | Supported tap and drag interactions |
| ✋ Open Palm | Next-video gesture after holding |
| ✊ Closed Fist | Previous-video gesture after holding |
| 👆 Dwell Interaction | Hands-free pointer selection |
| 🎤 Voice Control | Voice-based interaction |
| 📊 Presentation Mode | Navigate slides using gestures |
| 🎮 Hand Game Mode | Gesture-based game interaction |
| 🤖 AI Gesture Recognition | Optional AI-assisted classification |
| 💬 AI Assistant | In-app assistant interface |
| 👤 User Profile | Profile and user preferences |
| 📈 Activity Tracking | Track supported application activities |
| 🔥 Firebase Integration | Authentication and cloud services when configured |
| ⚙️ Settings | Configure interaction preferences |
| 🌙 Theme Support | Light and dark appearance |

## 🧠 AI & Computer Vision

### Google MediaPipe Hand Landmarker

AirGesture uses Google MediaPipe Tasks Vision Hand Landmarker for camera-based hand tracking.

**Main responsibilities:**

- Detects hands from camera frames.
- Identifies 21 hand landmarks.
- Tracks finger positions.
- Provides normalized landmark coordinates.
- Supplies landmark data to the gesture engine.

### AI Gesture Classifier

The project also includes a `GestureClassifier` component.

When the AI model option is enabled, it:

- Receives hand landmark information.
- Predicts a gesture label.
- Produces a confidence score.
- Helps identify supported gestures such as palm, fist, point and pinch.

### Rule-Based Recognition

The application also uses geometric calculations and hand-position rules.

Combining rule-based detection with AI-assisted predictions helps the gesture engine interpret hand movements.

*The exact classifier architecture and model asset filename should be confirmed from the classifier source and model assets.*

## ✋ Gesture Controls

| Gesture | Action |
|---|---|
| ☝️ Index Finger | Move air pointer |
| 🤏 Pinch | Tap or drag |
| ✋ Open Palm + Hold | Next video |
| ✊ Closed Fist + Hold | Previous video |
| 👆 Two Fingers | Supported scrolling interaction |
| ↔️ Hand Movement | Presentation and navigation controls |

*Available actions depend on the active mode and target application.*

## 🔥 Firebase Integration

Firebase is planned as the cloud backend for account and authentication functionality.

### Firebase Services

| Firebase Service | Purpose |
|---|---|
| 🔐 Firebase Authentication | User authentication |
| 📧 Email & Password Authentication | Register and sign in using email |
| 🔵 Google Sign-In | Continue with Google |
| 👤 User Account | Manage authenticated user identity |
| ☁️ Cloud Firestore | Optional cloud storage for profile and user data |
| 🔒 Firebase Security Rules | Protect user information |

### Authentication Workflow

```text
          AIRGESTURE APP
                |
                v
          LOGIN SCREEN
                |
        +-------+-------+
        |               |
        v               v
   EMAIL LOGIN      GOOGLE LOGIN
        |               |
        +-------+-------+
                |
                v
       FIREBASE AUTHENTICATION
                |
                v
        AUTHENTICATION RESULT
                |
         +------+------+
         |             |
         v             v
      SUCCESS        FAILURE
         |             |
         v             v
    USER PROFILE    ERROR MESSAGE
```

### Firebase Setup

1. Open [Firebase Console](https://console.firebase.google.com/).
2. Create a Firebase project.
3. Add an Android application using the correct package name.
4. Download `google-services.json`.
5. Place it inside the Android app module:

```text
AirGesture/
 └── app/
     └── google-services.json
```

6. Configure the Google Services Gradle plugin.
7. Add the required Firebase Authentication dependencies.
8. Enable Email/Password in Firebase Authentication.
9. Configure Google Sign-In and the required SHA fingerprints.
10. Sync Gradle and test authentication.

**Security:** Never upload private service-account credentials, API secrets or sensitive signing files to a public repository.

**Implementation note:** Firebase features should be marked as fully implemented only after successful configuration and testing. The setup above describes the intended integration, not proof that every service is currently active.

## ⚙️ How It Works

```text
             ANDROID CAMERA
                    |
                    v
          MEDIAPIPE HAND LANDMARKS
                    |
                    v
          21 HAND LANDMARK POINTS
                    |
                    v
           GESTURE ENGINE
                    |
          +---------+---------+
          |                   |
          v                   v
     RULE DETECTION       AI CLASSIFIER
          |                   |
          +---------+---------+
                    |
                    v
          GESTURE INTERPRETATION
                    |
                    v
        ACCESSIBILITY SERVICE
                    |
                    v
           PHONE INTERACTION
```

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Kotlin | Android development |
| Android Studio | Development environment |
| Jetpack Compose | User interface |
| MediaPipe Tasks Vision | Hand landmark detection |
| GestureClassifier | AI-assisted gesture recognition |
| CameraX / Camera APIs | Camera processing, depending on implementation |
| Android Accessibility Service | Supported external interactions |
| Firebase Authentication | Account authentication when configured |
| Cloud Firestore | Optional cloud database |
| SharedPreferences | Local settings and preferences |
| Gradle | Build and dependency management |

## 📱 Application Screens

- **Home:** Main dashboard and feature access.
- **Voice:** Voice interaction.
- **Gestures:** Hand tracking and gesture controls.
- **Presentation:** Gesture-based slide navigation.
- **Assistant:** In-app help and assistance.
- **Profile:** User profile and activity information.
- **Settings:** Gesture and application preferences.
- **Help:** Instructions and guidance.

## 🔐 Permissions

| Permission | Purpose |
|---|---|
| CAMERA | Hand tracking |
| RECORD_AUDIO | Voice interaction |
| INTERNET | Network-dependent services and Firebase |
| ACCESS_NETWORK_STATE | Network status |
| READ_CONTACTS | Contact feature, if enabled |
| POST_NOTIFICATIONS | Notifications |
| FOREGROUND_SERVICE | Foreground operations |
| FOREGROUND_SERVICE_CAMERA | Camera foreground operation |
| FOREGROUND_SERVICE_MICROPHONE | Microphone foreground operation |

The Accessibility Service requires explicit user activation in Android Settings.

## 💻 Installation

### Requirements

- Android Studio
- Compatible Android SDK
- Kotlin and Gradle
- Android smartphone
- Camera
- USB debugging for physical-device testing

### Clone Repository

```bash
git clone https://github.com/khansa56/AirGesture.git
```

### Open Project

1. Open Android Studio.
2. Select Open Project.
3. Select the AirGesture folder.
4. Wait for Gradle Sync.
5. Connect an Android device.
6. Press Run ▶.

## 🎯 Getting Started

1. Launch AirGesture.
2. Grant the required permissions.
3. Enable Accessibility Service if required.
4. Open the Gestures screen.
5. Place your hand in front of the camera.
6. Test pointer and hand gestures.
7. Explore Presentation and Voice modes.
8. Explore Assistant and Profile screens.
9. Test Firebase login after Firebase configuration.

## 🔮 Future Enhancements

- More hand gesture combinations.
- Improved AI gesture accuracy.
- Cloud-based profile synchronization.
- Enhanced activity analytics.
- More presentation controls.
- Better accessibility features.
- Improved offline assistant.
- More personalized user settings.

## 👩‍💻 Author

<div align="center">

### 💜 KHANSA JAVEED

**Creator & Developer — AirGesture**

Developed with creativity, dedication and a passion for Artificial Intelligence, Android Development and Computer Vision.

[![GitHub](https://img.shields.io/badge/GitHub-khansa56-181717?style=for-the-badge&logo=github)](https://github.com/khansa56)

[View AirGesture Repository](https://github.com/khansa56/AirGesture)

</div>

---

<div align="center">

### 💜 MADE WITH LOVE BY KHANSA JAVEED 💜

**MOVE YOUR HAND. CONTROL YOUR WORLD.**

<img src="https://capsule-render.vercel.app/api?type=waving&color=gradient&height=120&section=footer" width="100%" alt="Animated footer"/>

</div>
