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

The first compile attempt reached Box86 source compilation and exposed a
Bionic portability issue: upstream `src/emu/x86run0f.c` calls `isinff()`,
which is not declared by the Android NDK math headers used in this probe.
The workflow applies a narrowly scoped, CI-local source adjustment: it removes
the upstream `extern int isinff(float)` declaration and changes all three
`isinff()` calls to `isinf()`. It verifies the expected declaration and
exactly three call sites before writing the modified source. The generic
`isinf` interface accepts the float argument through the standard arithmetic
conversion and preserves the infinity check.

This is a probe workaround only: it does not modify the upstream repository
or commit a patch to the vendored source. The next build must verify whether
additional Bionic incompatibilities remain.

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
