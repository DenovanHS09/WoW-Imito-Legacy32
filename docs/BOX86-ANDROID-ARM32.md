# Box86 Android ARM32 Build Probe

## Purpose

Verify whether upstream Box86 can be compiled with the Android NDK for
`armeabi-v7a`, without assuming that a successful native build also means
that the emulator can run on the phone.

## Upstream findings

The upstream `ptitSeb/box86` CMake project contains an `ANDROID` option.
When enabled, its build configuration:

- defines the Android compilation path and sets `NOLOADADDR` and
  `BAD_SIGNAL`;
- includes the Android shared-memory wrapper source
  `wrappedandroidshmem.c`;
- omits the non-Android JPEG wrapper sources;
- links the non-Termux Android executable against the Android math and
  dynamic-loader libraries;
- has a separate ARM dynamic-recompiler path, including ARM assembly sources.

This is stronger evidence than treating Box86 as Linux-only, but it does not
prove that every upstream source file and runtime dependency is compatible
with the Android NDK/Bionic combination used here.

## Reproducible probe

The workflow `.github/workflows/box86-android-arm32-probe.yml` checks out the
upstream Box86 `master` branch and attempts a release build using:

- Android NDK `27.2.12479018`;
- ABI `armeabi-v7a`;
- Android API `26`;
- Android mode enabled;
- ARM dynamic recompiler enabled;
- two parallel build jobs to limit CI memory use.

If compilation succeeds, the workflow checks the output ELF header for
ELF32 and ARM and uploads the executable plus build logs.

## Android Bionic compatibility adjustment

The upstream revision used by this probe places both
`extern int isinff(float)` and `extern int isnanf(float)` declarations inside
a `TERMUX` conditional block, and uses each function at three call sites.
Those Termux-specific declarations are not suitable for the Android NDK/Bionic
target. The workflow now removes that exact conditional declaration block and
maps the three `isinff()` calls to `isinf()` and the three `isnanf()` calls
to `isnan()`. It checks the expected block and exact call counts before
writing the CI-local source adjustment.

The previous attempt failed because the adaptation script encoded newline
characters incorrectly in its matching pattern. The current workflow uses a
multiline regular expression that accepts LF or CRLF line endings and checks
that exactly one declaration block was removed. This was a failure in the
probe's adaptation script, not a compiler result.

This workaround does not modify the upstream repository or commit a patch to
the upstream source. The next build must verify whether additional Bionic
incompatibilities remain.

## Interpretation

A green workflow proves only that the selected upstream revision compiled
into a 32-bit ARM executable with this NDK configuration. It does **not**
prove:

- that the executable can be launched from an Android application sandbox;
- that all required Android/Bionic libraries and system calls work;
- that a Linux ARMhf root filesystem can be used unchanged on Android;
- that Wine i386 can be loaded and run;
- that the WoW 3.3.5a client starts or renders correctly.

The next engineering block after a successful compile is an Android runtime
launcher and a minimal x86 test executable. Only after that should Wine i386
integration begin.

## Project constraints

This probe does not modify upstream Box86, Winlator, or the existing
`legacy32-dev` branch. It does not package proprietary game files and does
not create or publish a complete Android application.
