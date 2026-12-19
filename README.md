# AirGesture+

**Control your Android phone without touching it.** Move your hand in front of the front camera, or speak, and the phone taps, scrolls, goes back, opens apps and changes videos or slides for you.

AirGesture+ is made for people who find touch screens hard to use (tremors, limited hand movement, injuries, older age) and for anyone whose hands are busy or dirty (cooking, workshops, presentations).

> Everything runs **on the phone**. Camera images are never saved or uploaded.

---

## Table of contents

1. [What the app can do](#1-what-the-app-can-do)
2. [How it works (the big picture)](#2-how-it-works-the-big-picture)
3. [The AI model](#3-the-ai-model)
4. [Gestures](#4-gestures)
5. [Voice control](#5-voice-control)
6. [Offline assistant (chatbot)](#6-offline-assistant-chatbot)
7. [Accounts and Firebase](#7-accounts-and-firebase)
8. [Profile, activity and comfort profiles](#8-profile-activity-and-comfort-profiles)
9. [All screens](#9-all-screens)
10. [Settings](#10-settings)
11. [Permissions and privacy](#11-permissions-and-privacy)
12. [Project structure](#12-project-structure)
13. [Tech stack](#13-tech-stack)
14. [How to build and run](#14-how-to-build-and-run)
15. [Firebase setup, step by step](#15-firebase-setup-step-by-step)
16. [How to use the app](#16-how-to-use-the-app)
17. [Limitations](#17-limitations)
18. [Future work](#18-future-work)
19. [Credits](#19-credits)

---

## 1. What the app can do

| Area | Feature |
|---|---|
| **Hand control** | A pointer dot follows your index finger. Pinch to tap, pinch and move to scroll. |
| **Hold-still tap (Dwell click)** | Keep the pointer still and a ring fills up, then it taps for you. Good for shaky hands. |
| **Video control** | Open palm = next video. Fist = previous video (YouTube Shorts, Reels, TikTok). |
| **Game mode** | Quick hand swipes become screen swipes (for games like Subway Surfers). |
| **Presentation mode** | Wave an open hand to change slides. Raise only your index finger for a laser pointer. |
| **Voice control** | Say commands in **English or Urdu**: open apps, go back, scroll, volume, screenshot, send WhatsApp messages. |
| **Offline assistant** | A chatbot that answers help questions, runs commands you type, and changes settings. Works without internet. |
| **Own gestures** | Record your own hand data. The app saves it as a CSV file, which was used to train the AI model. |
| **Live preview** | See the 21 hand points and the gesture name, from both the rules and the AI model, in real time. |
| **Accessibility settings** | Tremor mode, pointer size, smoothness, hold time, dwell time. Ready-made comfort profiles. |
| **Accounts** | Email sign up and sign in, **Continue with Google**, forgot password, guest mode, delete account (Firebase). |
| **Profile** | Name, email, activity numbers (taps, scrolls, voice commands, time used), comfort profiles. |
| **Support screens** | Help center with FAQ, Send feedback (saved in Firestore), Privacy policy, Terms, About. |
| **Themes** | System default, Light and Dark. Every screen follows the theme. |

---

## 2. How it works (the big picture)

```mermaid
flowchart LR
    A[Front camera<br/>CameraX] --> B[MediaPipe<br/>Hand Landmarker<br/>21 points]
    B --> C[Rules<br/>finger straight or bent,<br/>pinch distance]
    B --> D[AI model<br/>TensorFlow Lite<br/>5 gestures]
    C --> E[Gesture Engine<br/>decides what the hand means]
    D --> E
    E --> F[Accessibility Service<br/>tap, swipe, back, home]
    E --> G[Pointer overlay<br/>dot, pinch, dwell ring]
    H[Microphone<br/>Speech recognition] --> I[Command parser<br/>English + Urdu]
    I --> J[Command executor]
    J --> F
```

1. **Camera**: `ControllerService` (a foreground service) opens the front camera with CameraX and sends each frame to the hand tracker. Because it is a foreground service, it keeps working while you use other apps.
2. **Hand tracking**: Google **MediaPipe Hand Landmarker** finds the hand and returns **21 landmark points** (wrist, finger joints, fingertips).
3. **Understanding the hand**: the **Gesture Engine** combines two sources:
   - **Simple rules** (for example, "a finger is straight when its tip is farther from the wrist than its middle joint", and "pinch = thumb tip close to index tip").
   - **A small AI model** trained on our own hand data. It is believed only when it is at least **80% sure**.
4. **Doing the action**: `AirAccessibilityService` uses Android's Accessibility API (`dispatchGesture` and global actions) to tap, swipe, press Back or Home, and it draws the pointer on top of every app.
5. **Voice**: `VoiceService` listens with Android speech recognition, `CommandParser` turns the sentence into a command, and `CommandExecutor` runs it.

### Making the pointer smooth and accurate

- The pointer uses the **index fingertip** (landmark 8). Only the middle part of the camera view (about 70% wide and 60% tall) is mapped to the whole screen, so you do not have to reach the edges of the camera.
- A **One Euro filter** removes shaking: smooth when the hand is slow, fast when the hand moves quickly. Its strength depends on the settings (Responsive, Balanced, Steady, or Tremor mode).
- **Pinch** uses the thumb-to-index distance divided by palm size, so it works at any distance from the camera. It has two limits (start at 0.30, release at 0.45), which prevents flickering on and off.
- When you pinch, the fingertip slides, so the tap is sent to where the pointer was **250 ms before** the pinch started. This makes taps land on the icon you were pointing at.
- Letting go of a pinch is decided only by finger distance (not by the AI), and a pinch held for more than 2 seconds without moving is cancelled, so the pointer cannot get stuck.
- If the camera loses the hand while the fingers touch (they hide each other), a short pinch still counts as a tap.

---

## 3. The AI model

| Item | Detail |
|---|---|
| **Task** | Recognise the hand shape: `fist`, `other`, `palm`, `pinch`, `point` (5 classes) |
| **Hand points** | Google MediaPipe Hand Landmarker (`hand_landmarker.task`, about 7.8 MB), 21 points per hand, live-stream mode, detection, presence and tracking confidence all 0.6 |
| **Our model** | A small **neural network (MLP)** built in Keras and exported to **TensorFlow Lite** (`gesture_model.tflite`, about 22 KB) |
| **Input** | 42 numbers: the x and y of the 21 points |
| **Layers** | `Dense(64, ReLU)` → `Dense(32, ReLU)` → `Dense(5, Softmax)` |
| **Output** | A probability for each of the 5 gestures |
| **Runs on** | The phone, with the TensorFlow Lite / LiteRT interpreter. No internet. |
| **Labels** | `labels.txt` in the app assets |

### Input preparation (normalisation)

Raw points depend on where the hand is and how close it is. To teach the model only the **shape** of the hand, every point is changed like this, both when recording data and when predicting:

```
x' = (x - wrist.x) / handSize
y' = (y - wrist.y) / handSize
handSize = distance from the wrist (point 0) to the middle-finger base (point 9)
```

So the model does not care about position or size, only about the finger shape.

### How the model was made

1. **Record data**: in the app, open **Tools → Record gestures**, choose a gesture name, and hold the gesture. The app saves about 10 samples per second into `gesture_data.csv` (a label followed by 42 numbers per line).
2. **Export the CSV** from the phone and train the network on a computer (Keras / TensorFlow), with the normalised points as input and the gesture name as output.
3. **Convert** the trained model to `gesture_model.tflite` and put it, with `labels.txt`, into `app/src/main/assets/`.

> **Results to add for your report:** number of samples per gesture, train/test split, accuracy, and a confusion matrix.
> Example table to fill in:
>
> | Gesture | Samples | Test accuracy |
> |---|---|---|
> | fist | | |
> | other | | |
> | palm | | |
> | pinch | | |
> | point | | |

### Why rules and AI together?

- **Rules** are fast, need no training, and work for everyone, but can be fooled (a pinch with curled fingers looks like a fist).
- **The AI model** understands the whole hand shape and is better at tricky poses, but can be wrong on a hand it has not seen.
- Using both (the model only when ≥ 80% sure, and the rules as a safety net) makes the control more reliable than either alone. The **Live preview** screen shows both answers side by side so they can be compared.

---

## 4. Gestures

| Gesture | What it does |
|---|---|
| ☝️ **Index finger up** | Moves the pointer |
| 🤏 **Pinch and release** | Tap (at the pointer) |
| 🤏 **Pinch, move the hand, release** | Scroll |
| ✋ **Open palm, hold half a second** | Next video |
| ✊ **Fist, hold half a second** | Previous video |
| **Hold the pointer still** (Dwell click on) | Tap, with a ring that fills up |
| **Game mode: quick hand swipe** | Left, right, up, down swipe on the screen |
| **Presentation mode: wave an open hand** | Next or previous slide |
| **Presentation mode: index finger up** | Laser pointer (no taps) |

Safety details: a pose must be seen steady for 250 ms before it counts, and there is a 1.5 second pause between video changes, so nothing fires by accident.

---

## 5. Voice control

- Uses Android **SpeechRecognizer** with **English (en-US)** or **Urdu (ur-PK)**.
- If there is no internet, it asks for offline speech recognition (when the language pack is installed).
- `CommandParser` understands the sentence and `CommandExecutor` runs it.

| Say | Result |
|---|---|
| "Open YouTube / WhatsApp / Instagram / TikTok / Chrome / Camera / Settings / Gallery" | Opens the app (any installed app can be opened by name) |
| "Go back", "Go home", "Recent apps", "Open notifications" | Navigation |
| "Scroll down", "Scroll up", "Swipe left / right" | Scrolling and swiping |
| "Next video", "Previous video" | Video change |
| "Volume up", "Volume down", "Pause / Play" | Sound and media |
| "Take screenshot" | Screenshot |
| "Click *name*" | Presses a button or text on the screen by its label |
| "Send WhatsApp message" | A short conversation: *who* (name or number) → *which one* (if there are several) → *message* → "send" to confirm |
| "Game mode" then "left / right / jump / roll" | Voice commands for games |

Contact names are searched on the phone only (needs the contacts permission, which is optional).

---

## 6. Offline assistant (chatbot)

A chat screen with message bubbles and quick-reply buttons. It needs **no internet and no API key**.

It does four things:

1. **Answers help questions** from a built-in knowledge list (for example "How do I scroll?", "Pointer not moving", "What is tremor mode?").
2. **Runs commands** you type, using the same parser as voice ("open YouTube", "go back", "send WhatsApp message").
3. **Changes settings** ("dark mode", "light mode", "tremor mode on", "presentation mode on").
4. **Tells your activity** ("how many taps today?").

Questions are answered, not executed: "how do I scroll?" explains scrolling instead of scrolling the screen. Voice input can be used for the chat too.

---

## 7. Accounts and Firebase

- **Firebase Authentication**
  - Email and password: sign up, sign in, forgot password (reset email)
  - **Continue with Google** (Android Credential Manager, "Sign in with Google" button flow)
  - Guest mode (no account needed)
  - Sign out and **Delete account**
- **Cloud Firestore**: the Send feedback screen saves rating, category, message, email, app version and phone model in a `feedback` collection. If there is no internet, the user can send the same feedback by email.
- If Firebase is not set up yet, the app still works: accounts are then kept only on the phone (password stored as a salted SHA-256 hash).

---

## 8. Profile, activity and comfort profiles

- **Profile card**: avatar, name, email (or "Guest mode"), edit name.
- **Your activity**: taps, scrolls, video changes, slide changes, voice commands, time with the controller on, days used, and a 7-day chart. These numbers are counted **on the phone** and can be reset.
- **Comfort profiles** (one tap sets many settings):

| Profile | For | What it sets |
|---|---|---|
| **Normal** | Most people | Standard pointer and timing |
| **Tremor** | Shaky hands | Steady pointer, bigger dot, hold-still tap |
| **Elderly** | Older users | Biggest dot, slow and forgiving timing |

- Links to Settings, Help, Feedback, Privacy policy, Terms, About, Sign out, Delete account.

---

## 9. All screens

| Screen | Purpose |
|---|---|
| Splash | Logo and start-up |
| Onboarding | Short introduction to the app |
| Login / Sign up | Email, Google, guest, forgot password |
| Permissions | Camera and Accessibility, with explanations |
| **Home** (tab) | Choose a mode and start the controller |
| **Tools** (tab) | Live preview, Voice control, Record gestures, Developer tools |
| **Assistant** (tab) | The offline chatbot |
| **Profile** (tab) | Account, activity, comfort profiles, menu |
| Controller | Controller on/off, Game mode, Presentation mode, hand-sign reminders |
| Live preview | Camera with the hand skeleton and gesture names |
| Voice control | Speak commands, see replies |
| Record gestures | Collect data for the AI model |
| Settings | Theme and all control options |
| Help center | Guides, voice commands, FAQ |
| Send feedback | Stars, category, message |
| Privacy policy / Terms / About | Information |

---

## 10. Settings

| Setting | Options |
|---|---|
| Theme | System default, Light, Dark |
| Pointer size | 32 to 80 dp |
| Smoothness | Responsive, Balanced, Steady |
| Tremor mode | Extra steady pointer and bigger tolerance |
| Hold time (palm and fist) | 0.3 to 1.0 s |
| Dwell click | On/off, and wait time 0.8 to 2.5 s |
| Use AI model | On/off (rules only when off) |
| Reset to defaults | Restores everything |

---

## 11. Permissions and privacy

| Permission | Why |
|---|---|
| Camera | Find your hand. Frames are processed on the phone and thrown away. |
| Accessibility service | The only way for an app to tap, scroll and press Back or Home for you. It does not read or store what is on your screen. |
| Microphone | Voice commands |
| Contacts (optional) | Find a person's number when you say their name. Searched on the phone only. |
| Internet | Firebase sign-in and feedback, and speech recognition on most phones |
| Notifications / Foreground service | Shows that the controller or voice is running, and lets you stop it |

**Privacy in short**

- Camera images are **never saved, shared or uploaded**.
- The AI model runs **on the phone**.
- Account data (name, email) is kept by Firebase Authentication. Feedback is kept in Firestore.
- Activity numbers stay on the phone.
- The user can delete the account and the activity data at any time.

Banking apps and password screens block accessibility actions for security, so they cannot be controlled. This is normal Android behaviour.

---

## 12. Project structure

```
app/src/main/
├── assets/
│   ├── hand_landmarker.task      MediaPipe hand tracking model
│   ├── gesture_model.tflite      our gesture model (5 classes)
│   └── labels.txt                fist, other, palm, pinch, point
├── java/com/example/airgesture/
│   ├── MainActivity.kt           screen flow, back button, login gate
│   ├── AppInfo.kt                app name, support email, policy date
│   ├── auth/                     AuthManager, FirebaseConfig
│   ├── feedback/                 FeedbackManager (Firestore)
│   ├── gesture/                  GestureEngine, GestureClassifier, GestureRecorder,
│   │                             OneEuroFilter, HandState, AppSettings, GameSettings,
│   │                             UsageStats, ComfortProfile
│   ├── vision/                   HandTracker (MediaPipe), HandViewModel
│   ├── voice/                    CommandParser, CommandExecutor, VoiceAssistant,
│   │                             VoiceRecognizer, ContactLookup, InstalledApps
│   ├── service/                  ControllerService (camera), VoiceService (microphone),
│   │                             AirAccessibilityService, PointerView (the dot)
│   ├── assistant/                Offline chatbot
│   └── ui/                       All Compose screens, Theme, shared components
└── res/                          Icons, themes (day and night), accessibility config
```

---

## 13. Tech stack

| Part | Technology |
|---|---|
| Language and UI | Kotlin, Jetpack Compose, Material 3 |
| Camera | CameraX 1.3.4 |
| Hand tracking | MediaPipe Tasks Vision 0.10.14 (Hand Landmarker) |
| Gesture AI | TensorFlow Lite / LiteRT 1.0.1, model made with Keras |
| Phone control | Android AccessibilityService (`dispatchGesture`, global actions, overlay) |
| Voice | Android SpeechRecognizer, English and Urdu |
| Accounts and data | Firebase Authentication, Cloud Firestore, Credential Manager (Google sign-in) |
| Background work | Foreground services (camera and microphone types) |
| Build | Gradle (Kotlin DSL), Android Gradle Plugin 9, Java 11 |
| Android versions | minSdk 26 (Android 8.0), targetSdk 37 |

---

## 14. How to build and run

**You need:** Android Studio (latest), a real Android phone with a front camera (Android 8.0 or newer), and a USB cable. The emulator is not good for camera and hand tests.

1. Clone or download the project and open the folder in Android Studio (**File → Open**).
2. Wait for **Gradle sync** to finish.
3. Connect your phone (USB debugging on) and press **Run ▶**.
4. On first start, allow the **camera**, then turn on **AirGesture+** in **Phone Settings → Accessibility**.

The app works at once. Sign-in is saved on the phone until you finish the Firebase setup below.

---

## 15. Firebase setup, step by step

1. Go to the [Firebase console](https://console.firebase.google.com) → **Add project**.
2. **Add app → Android**. Package name: `com.khansa.airgesture`.
3. In Android Studio's Terminal run `gradlew signingReport`. Copy the **SHA-1** and **SHA-256** of the `debug` variant and add them in **Project settings → Your apps → Add fingerprint**.
4. **Authentication → Sign-in method**: enable **Email/Password** and **Google**.
5. Download `google-services.json` again (after steps 3 and 4) and put it in the `app/` folder, **or** copy the 4 values (`API_KEY`, `APP_ID`, `PROJECT_ID`, `WEB_CLIENT_ID`) into `auth/FirebaseConfig.kt`.
6. **Firestore Database → Create database**, then set these rules so feedback can be saved:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /feedback/{doc} {
      allow create: if request.resource.data.message is string
                    && request.resource.data.message.size() < 2000;
      allow read, update, delete: if false;
    }
  }
}
```

**Do not make the repository public with real keys inside.** Use a private repository, or keep `google-services.json` out of Git.

If Google sign-in shows `16: [28439]`, add both SHA fingerprints, download `google-services.json` again, and use the "Sign in with Google" button flow (already used in this project).

---

## 16. How to use the app

1. Sign in (or continue as guest).
2. **Home → Start Controller**. Choose **Hand**, **Voice** or **Combined** mode first.
3. Hold the phone upright. Keep your hand **30 to 50 cm** from the front camera, in good light.
4. Raise your **index finger** and move it. The dot follows.
5. **Pinch** to tap. **Pinch and move** to scroll.
6. **Open palm** or **fist** for next and previous video.
7. For slides: turn on **Presentation mode** in the Controller screen, open your slides, then wave your hand.
8. For help any time: **Assistant** tab or **Profile → Help center**.

**Tips**

- If the pointer shakes, turn on **Tremor mode** or pick the Tremor profile.
- If taps miss, hold the pointer still for a moment before pinching.
- Good, even light on your hand makes a big difference.

---

## 17. Limitations

- Needs good light and a clear view of the hand.
- Some apps (banking, password screens) block accessibility actions.
- Voice recognition needs internet on most phones, unless an offline language pack is installed.
- The AI model was trained on a small dataset, so it can be less sure on very different hands. The rules act as a backup.
- Only one hand is tracked.
- The controller uses the camera, so it uses battery while running.

## 18. Future work

- Train the model on more people, more lighting and more gestures.
- Optional online AI assistant (Gemini or Claude) through a safe backend, so no key is kept in the app.
- Calibration screen to fit the pointer area to each user's hand.
- Emergency SOS gesture or phrase that sends a message and location to a trusted contact.
- Urdu interface and text-to-speech feedback for low-vision users.
- Pointer accuracy test (targets to hit) to measure and show improvement.

---

## 19. Credits

- [MediaPipe Hand Landmarker](https://ai.google.dev/edge/mediapipe/solutions/vision/hand_landmarker) by Google
- TensorFlow Lite / LiteRT and Keras by Google
- One Euro Filter: Casiez, Roussel and Vogel, *"1€ Filter: A Simple Speed-based Low-pass Filter for Noisy Input in Interactive Systems"*, CHI 2012
- Firebase and Jetpack Compose by Google

**Developer:** *(your name)* · **Supervisor:** *(sir's name)* · **Contact:** *(your email)*
