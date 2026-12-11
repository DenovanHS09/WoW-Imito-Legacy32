# Box86 Android ARM32 Runtime Probe

## Purpose

Build a small installable Android diagnostic APK that attempts to start the
Box86 ARM32 executable from the application's private native-library
directory. The probe targets the confirmed Android 13 device and
armeabi-v7a ABI. It does not require Termux.

## Input artifact

The workflow downloads the successful Box86 build artifact from GitHub
Actions run 48716976626 and expects the file named box86-arm32. It packages
that ELF executable as lib/armeabi-v7a/libbox86.so in the APK. The executable
is not rebuilt or modified by this workflow.

## App behavior

After installation, open "Box86 ARM32 Probe" and tap "Probar inicio de
Box86". The app:

- checks that the packaged native executable exists;
- attempts to start it using Android's process API;
- captures standard output and errors;
- records the exit code or timeout;
- displays the result on screen.

The no-argument invocation is a startup probe only. A nonzero exit code may
be normal if Box86 prints usage information when no guest program is
provided. A successful ProcessBuilder.start() is evidence that Android
accepted the process launch; it does not establish x86 guest compatibility.

## Build

The workflow uses Android Gradle Plugin 8.7.3, Gradle 8.9, Java 17,
compile SDK 35, minimum/target SDK 28, and packages only armeabi-v7a.
The workflow audits the executable ELF header and verifies that the APK
contains lib/armeabi-v7a/libbox86.so.

## Limits

This APK does not include Wine, a Linux root filesystem, game files, or a
Windows x86 test program. It does not test graphics, audio, controls,
performance, or WoW. It is a first runtime-launch experiment, not a playable
port.

Android may reject execution of a packaged native executable even when it is
present in the app's native-library directory. The on-device result is the
authoritative test; a successful APK build alone does not prove launchability.

## Safety and project boundaries

- No proprietary game files are included.
- No root access or Termux is required.
- The probe does not modify legacy32-dev.
- The PR is not merged automatically.
