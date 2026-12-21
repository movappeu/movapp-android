# Local Android emulator

On Linux with nested virtualization, select software emulation directly in QEMU.
The Android emulator can still use nested KVM with `-accel off` alone.
This can slow startup enough for the Android watchdog to restart the system.

For an ARM64 Android image on an ARM64 Linux guest, put these options last
in the emulator command. All options after `-qemu` go directly to QEMU.

```sh
-cores 4 -accel off -qemu -machine gic-version=3 -accel tcg,thread=multi -cpu cortex-a57
```

These CPU and interrupt controller settings are specific to ARM64.
Use the normal emulator settings on x86_64 GitHub runners.
Wait for `adb shell getprop sys.boot_completed` to return `1` before installing the APK.
