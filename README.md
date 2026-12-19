 
<div align="center">

# 💜 AirGesture

### ✨ Touch-Free Smart Interaction System ✨

<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&size=22&pause=900&color=9B7BFF&center=true&vCenter=true&width=650&lines=Control+your+phone+with+hand+gestures;Experience+the+power+of+AI+gesture+recognition;A+smarter+and+more+accessible+digital+world" alt="Animated AirGesture introduction" />

<br/>

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![MediaPipe](https://img.shields.io/badge/AI-MediaPipe-00A67E?style=for-the-badge)

**Control your Android experience without touching the screen!**

[Features](#-key-features) • [AI Model](#-ai-and-computer-vision) • [How It Works](#-how-it-works) • [Installation](#-installation) • [Author](#-author)

</div>

---

## 🌟 About The Project

**AirGesture** is an innovative Android application designed to make smartphone interaction smarter, easier and more accessible through touch-free hand gestures.

The application uses camera-based hand tracking, gesture recognition and Android accessibility services to let users interact with supported phone functions using natural hand movements.

Instead of depending only on physical screen touches, users can move their hand in front of the camera to control a pointer, perform gesture actions and navigate supported applications.

The main goal is to provide a modern, interactive and accessible mobile experience.

## 🚀 Key Features

| Feature | Description |
|---|---|
| 🖐️ Air Gesture Control | Control supported actions using hand movements. |
| 🎯 Air Pointer | Move an on-screen pointer using the index finger. |
| 👆 Pinch Interaction | Perform tap and drag interactions using pinch gestures. |
| ✋ Open Palm | Trigger next-video navigation after holding the gesture. |
| ✊ Closed Fist | Trigger previous-video navigation after holding the gesture. |
| 🖱️ Dwell Interaction | Support hands-free pointer selection. |
| 🎤 Voice Control | Voice-based interaction features. |
| 📊 Presentation Mode | Navigate presentation slides using hand gestures. |
| 🎮 Hand Game Mode | Gesture-based game interaction. |
| 🤖 AI Gesture Recognition | Optional AI-assisted hand-pose classification. |
| 💬 AI Assistant | In-app assistant interface for help with app features. |
| 👤 User Profile | Profile screen with account information and preferences. |
| 📈 Activity Tracking | Display supported application activity events. |
| ⚙️ Settings | Configure gesture and interaction preferences. |
| 🌙 Theme Support | Light and dark appearance options. |

## 🧠 AI and Computer Vision

AirGesture uses computer vision technology to detect and understand hand movements.

### 1. Google MediaPipe Hand Landmarker

**Technology:** MediaPipe Tasks Vision – Hand Landmarker.

Its role includes:

- Detecting a hand through the camera.
- Identifying 21 hand landmarks.
- Tracking finger positions.
- Providing normalized landmark coordinates.
- Supplying hand-position data to the gesture engine.

### 2. AI Gesture Classifier

The application also contains a `GestureClassifier` component.

It is used when the AI model option is enabled:

- Receives hand landmark information.
- Produces a predicted gesture label.
- Provides a confidence value.
- Helps recognize supported gestures such as palm, fist, point and pinch.

### 3. Rule-Based Gesture Recognition

AirGesture combines geometric hand-position calculations with AI predictions.

This allows the application to use hand-position rules alongside the optional classifier.

**Important:** The exact custom classifier architecture and model asset filename should be confirmed from `GestureClassifier.kt` and the project's model assets before publishing those technical specifications.

## ✋ Gesture Controls

| Hand Gesture | Action |
|---|---|
| ☝️ Index Finger | Move the air pointer |
| 🤏 Pinch | Tap or drag |
| ✋ Open Palm + Hold | Next video |
| ✊ Closed Fist + Hold | Previous video |
| 👆 Two Fingers | Supported scrolling interaction |
| ↔️ Hand Movement | Supported navigation and presentation controls |

*Actions depend on the active application and selected operating mode.*

## ⚙️ How It Works

```text
             ANDROID CAMERA
                    |
                    v
          HAND LANDMARK DETECTION
                    |
                    v
        21 HAND LANDMARK COORDINATES
                    |
                    v
         GESTURE RECOGNITION ENGINE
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
          SUPPORTED PHONE ACTION
```

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Kotlin | Android application development |
| Android Studio | Development environment |
| Jetpack Compose | Modern Android user interface |
| Google MediaPipe | Hand detection and landmark tracking |
| GestureClassifier | AI-assisted gesture prediction |
| CameraX / Camera APIs | Camera-based image processing, depending on project implementation |
| Android Accessibility Service | Supported touch-free screen interactions |
| Kotlin Coroutines | Asynchronous operations where implemented |
| Gradle | Project build and dependency management |
| SharedPreferences | Local preference and activity storage where implemented |

## 📱 Application Modules

- **Home:** Main application dashboard.
- **Voice:** Voice interaction features.
- **Gestures:** Hand tracking and gesture controls.
- **Presentation:** Gesture-based slide navigation.
- **Assistant:** In-app help and feature guidance.
- **Profile:** User profile and activity information.
- **Settings:** Interaction preferences and configuration.
- **Help:** User guidance and instructions.

## 🔐 Permissions

The application may request the following Android permissions according to the enabled features:

| Permission | Purpose |
|---|---|
| CAMERA | Detect hand movements |
| RECORD_AUDIO | Voice interaction |
| INTERNET | Network-dependent features |
| ACCESS_NETWORK_STATE | Check network availability |
| READ_CONTACTS | Only if a contact-related feature is enabled |
| POST_NOTIFICATIONS | Display notifications on supported Android versions |
| FOREGROUND_SERVICE | Run supported foreground operations |
| FOREGROUND_SERVICE_CAMERA | Camera foreground-service operation |
| FOREGROUND_SERVICE_MICROPHONE | Microphone foreground-service operation |

**Accessibility Service:** The user must explicitly enable the AirGesture accessibility service in Android Settings for supported external screen interactions.

Permissions should only be granted when their associated feature is needed.

## 💻 Installation

### Requirements

- Android Studio
- Android SDK compatible with the project
- Kotlin and Gradle support
- Android phone with a working camera
- USB debugging for physical-device testing

### Steps

**1. Clone the repository**

```bash
git clone https://github.com/khansa56/AirGesture.git
```

**2. Open the project**

Open the cloned `AirGesture` folder in Android Studio.

**3. Sync Gradle**

Allow Android Studio to download and synchronize the required dependencies.

**4. Connect an Android device**

Enable Developer Options and USB Debugging on your Android phone.

**5. Run the application**

Click the green Run ▶ button in Android Studio.

## 🎯 Getting Started

1. Launch AirGesture.
2. Grant the camera permission.
3. Enable the accessibility service if you want supported external app controls.
4. Open the Gestures section.
5. Position your hand in front of the camera.
6. Try the supported hand gestures.
7. Enable the AI model option to use AI-assisted gesture classification.
8. Explore Voice, Presentation, Assistant and Profile features.

## 🌍 Project Goals

AirGesture aims to:

- Promote accessible smartphone interaction.
- Reduce dependence on physical touch.
- Explore practical applications of computer vision.
- Demonstrate AI-assisted gesture recognition.
- Provide an interactive Android user experience.
- Make everyday supported mobile actions easier.

## 🔮 Future Improvements

- Improve gesture recognition accuracy.
- Add more customizable hand gestures.
- Expand activity analytics and history.
- Improve accessibility for users with different mobility needs.
- Add more presentation controls.
- Improve gesture feedback and visual animations.
- Expand offline capabilities.
- Add more intelligent assistant functionality.

## 👩‍💻 Author

<div align="center">

### 💜 Khansa Javeed

**Android Application Developer | AirGesture Project Creator**

Designed and developed with creativity, dedication and a passion for technology.

[![GitHub](https://img.shields.io/badge/GitHub-khansa56-181717?style=for-the-badge&logo=github)](https://github.com/khansa56)

**Project Repository**

[AirGesture on GitHub](https://github.com/khansa56/AirGesture)

</div>

---

<div align="center">

### ✨ Made with 💜 by Khansa Javeed ✨

**AIRGESTURE — MOVE YOUR HAND. CONTROL YOUR WORLD.**

![Footer](https://capsule-render.vercel.app/api?type=waving&color=gradient&height=120&section=footer)

</div>
