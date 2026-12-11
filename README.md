Scam Call Detector app - Capstone project for ICSI 499

# Introduction
Android app using Java through Android Studio.

The app provide a free scam call detection solution without requiring users to create an account. Users can receive alerts about suspicious incoming calls, report phone numbers, view their call history, and use a contact filter to manage blocked and starred numbers.

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Android](https://img.shields.io/badge/Platform-Android-green?style=for-the-badge&logo=android)

# About
The app provides several features to help users protect themselves from unwanted calls:

## User Features
- **Scam Call Blocking:** Using both user-inputted phone numbers, our verification, and verification from a global scam database, incoming numbers are scanned for potential harm.
- **Reporting numbers:** Phone numbers can be reported by users to submit to our database.
- **Contact Filter:** Allows users to manage blocked and starred phone numbers.
- **Call Logs and Contacts:** Call logs and contacts are pulled from your phone, allowing you to report specific numbers with ease and prevent others from calling you without reporting.
- **Information:** The app contains information on types of scams and how to keep yourself safe.
- **Contact Admin:** Users can send emails to the admin to ask questions or report issues.

## Admin Features
- **Admin Verification:** Admin can use the html webpage to verify the report numbers manually.

# Usage
## Installation

**Requirements:**
- Android Studio
- Android SDK
- JDK 11
- An Android device or emulator

**Steps:**

1. Clone the repository:

   ```bash
   git clone https://github.com/jdon578/Scam-Call-Detector.git
   ```

2. Open Android Studio.

3. Select **Open** and choose the downloaded `Scam-Call-Detector` folder.

4. Choose one of the following options:

   **Option A: Using an Android Emulator**

   - Open `Device Manager`
   - Create a `Virtual Device`
   - Select the `Google Play Intel x86_64 Atom System Image (API 37)`.
   - Start the Android emulator.

   **Option B: Using an Android Device**

   - On the device, open the Settings app, select Developer options, and enable Wireless debugging.
   - Choose one of the following connection methods:

     **Option A: Using USB**
     - Enable **USB debugging**.
     - Connect your device to your computer using a USB cable.

     **Option B: Using Wi-Fi**
     - Open Android Studio and select **Pair Devices Using Wi-Fi** from the run configurations menu.
     - A pairing dialog will appear in Android Studio.
     - Follow the instructions to pair your device.
     - After pairing, you can deploy your app to your device.
      
5. Select your emulator or connected Android phone in Android Studio.

6. Click the **Run** button in Android Studio to install and launch the app.

# Development
## Pre-Requisites
- Android Studio
- Android SDK
- JDK 11
- An Android device or emulator
- Git
- Firebase account / configuration

## Development Environment

1. Clone the repository:

   ```bash
   git clone https://github.com/jdon578/Scam-Call-Detector.git
   ```

2. Open the project in Android Studio.

3. Make sure the required Android SDK and JDK versions are installed.

4. Configure Firebase and the required API settings.

5. Start your emulator or connect your Android phone to your computer.
      
6. Select your emulator or connected Android phone in Android Studio.

7. Run the program to install and launch the app.

## File Structure
```text
Scam-Call-Detector/
│
├── admin-dashboard/
│   ├── index.html
│   ├── index.css
│   └── index.js
│
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/example/scam_call_detector/
│   │       │       ├── AppSettings.java
│   │       │       ├── MainActivity.java
│   │       │       ├── ContactFilter.java
│   │       │       ├── CallLog.java
│   │       │       ├── ContactAdmin.java
│   │       │       ├── IncomCall.java
│   │       │       ├── InformationCards.java
│   │       │       ├── ReprotPhoneNumber.java
│   │       │       ├── ScamOverlayService.java
│   │       │       └── ViewScamNumbers.java
│   │       │
│   │       ├── res/
│   │       │   ├── drawable/
│   │       │   ├── layout/
│   │       │   ├── mipmap/
│   │       │   └── values/
│   │       │
│   │       └── AndroidManifest.xml
│   │
│   └── build.gradle
│
├── gradle/
├── build.gradle
├── settings.gradle
└── README.md
```

# Resources

This project uses the following external resources:

### External API
- **[ScamSearch API](https://scamsearch.io/)** – Used to search for reported scam phone numbers and retrieve scam types.

### Libraries
- **[Google libphonenumber](https://github.com/google/libphonenumber)** (Version 9.0.40) – Used to validate and process phone numbers.

# Gallery

## Home Page
<img src="screenshots/home.png" width="150">

## Scam Call Alert
<img src="screenshots/scam-alert.png" width="150">

## Information Page
<img src="screenshots/information.png" width="150">

## Settings
<img src="screenshots/settings.png" width="150">

## Contact Admin
<img src="screenshots/contact-admin.png" width="150">

