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
- Android API `28`;
- Android mode enabled;
- ARM dynamic recompiler enabled;
- two parallel build jobs to limit CI memory use.

If compilation succeeds, the workflow checks the output ELF header for
ELF32 and ARM and uploads the executable plus build logs.

## Android Bionic compatibility adjustment

The upstream revision used by this probe places both
`extern int isinff(float)` and `extern int isnanf(float)` declarations inside
a `TERMUX` conditional block in `x86run0f.c`. It also uses these
Termux-specific math names in other interpreter source files, including
`x86run660f.c` and `x86runf30f.c`. Android NDK/Bionic does not declare these
names. The workflow removes the exact conditional declaration block, scans
all C source and header files under upstream `src/`, maps every
`isinff()`/`isnanf()` call to `isinf()`/`isnan()`, and fails if any such
call remains. This is a CI-local compatibility adjustment; upstream source is
checked out into the runner and is not modified in the user's repository.

Execution 13 passed the compatibility step, NDK installation and CMake
configuration, then exposed remaining calls in `x86run660f.c`. Execution 15
failed because the first count guard expected one occurrence per function
there, while the source contained two. Execution 17 then passed the
compatibility step and reached compilation, which exposed another call in
`x86runf30f.c`. The workflow was consequently changed from per-file fixed
counts to a recursive source scan with a final no-remnants check. The next
run must validate that broader adjustment and determine whether other
Android/Bionic build issues remain.

Execution 20 passed the recursive math compatibility adjustment, NDK
installation and CMake configuration. Compilation then stopped in
`src/elfs/elfload_dump.c` because the Android NDK's `elf.h` does not expose
`SHT_CHECKSUM`. Box86 uses that constant only in its section-name diagnostic
switch. The workflow now supplies a guarded fallback definition
(`0x6ffffff8`) only when the platform headers do not define it; this matches
the ELF constant documented by glibc and is not a change to ELF loading
behavior. A new build must validate this adjustment.

Execution 23 passed the recursive math adjustment and the guarded ELF
constant fallback. Compilation then reached `wrappedlibc.c` and reported
`posix_spawnp` as undeclared because the probe targeted API 26. Android
Bionic provides `<spawn.h>` and its POSIX spawn interfaces from API 28, so
the workflow's native API target was raised to 28. This remains compatible
with the confirmed Android 13/API 33 device.

Execution 25 completed successfully. The resulting `box86` executable was
audited as ELF32, little-endian, ARM, EABI5, dynamically linked with Android's
`/system/bin/linker` interpreter. The workflow also confirmed the
`armeabi-v7a` target and ARM dynarec build. The artifact contains the
executable and build/audit reports.

This is a successful cross-compilation and ELF audit only. Box86 has not yet
been launched on the phone, and no x86 guest program, Wine i386, or WoW client
has been tested.

This workaround does not modify the upstream repository or commit a patch to
the upstream source.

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
