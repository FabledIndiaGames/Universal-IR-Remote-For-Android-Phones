# Universal Remote v1 (URv1)

Offline Android universal remote for phones with a **built-in IR blaster**.
No accounts, no network, no tracking — one permission (`TRANSMIT_IR`), everything else stays on your device.

> Audio-jack path: the 3.5 mm audio-jack IR mod (send + learn) lives in the
> full Gradle edition of this project. This repo is the lightweight blaster
> edition: pure Java, no Gradle, no Kotlin — build it with bare SDK tools.

## Features

- **25-signal auto-sweep** — points at an unknown device, walks the most
  common power signals (~1.3 s apart), you stop it when the device reacts.
- **Full remote layout** — number pad with direct tuning, D-pad + OK,
  SOURCE, MENU, EXIT, BACK, HOME, GUIDE, INFO, playback keys, color keys,
  HDMI 1–4 direct (where the brand supports them).
- **Brand tables from captured real remotes** (Flipper-IRDB), not guesses:
  Samsung, LG, Sony, Philips (RC6), TCL new (NECext), plus TCL-clone,
  Xiaomi, Sharp, Haier, Mi/STB and DVB boxes, Gree/Midea AC, fans, DVD.
  Buttons with no captured code show `No code` instead of firing a guess.
- **Saved device + history** — keep the winner; resend in one tap. Stored
  locally in SharedPreferences only.
- **Sweep delay setting, keep-screen-on toggle.**

## Supported (verified button codes)

| Brand picker | Protocol | Buttons |
|---|---|---|
| Samsung | Samsung32, custom 0x07 | Power, digits 0–9, vol, ch, nav, source, home, guide, exit, back, playback, HDMI 1–4, last |
| LG | NEC addr 0x04 | Same + menu, info, colors, stop/rec |
| Sony | SIRC 12-bit addr 1 | Same core set + home/input (use number pad for channels on Bravia — its CH uses a different encoding) |
| Philips | RC6 addr 0 | Power, digits, vol, nav, back, input, home |
| TCL (new) | NECext 0xC7EA | Power, vol, nav, OK, home, exit |
| TCL clone / Xiaomi / Sharp / Haier / boxes / AC / fan / DVD | various | Power (+ AC off presets) |

Old sets that predate smart remotes (e.g. Samsung sets answering mute
`0x20`) are kept working: known-good codes are never changed when new
buttons are added.

## Requirements

- Android 5.0+ (API 21) with an IR blaster / Consumer IR. Test device:
  Redmi Note 10 Pro. No-IR phones show `NO IR` and every other feature
  still opens (nothing crashes).
- To build: Linux, JDK 17, Android SDK cmdline-tools with
  `platform-tools`, `platforms;android-34`, `build-tools;35.0.0`
  (or newer — the script auto-picks the newest installed).

## Install (prebuilt APK)

Copy `vetted-ir.apk` (renamed `urv1.apk` per release) to the phone, tap it,
allow unknown apps. Or via USB debugging:

```bash
adb install -r urv1.apk
```

## Build from source

```bash
unzip urv1-repo.zip && cd urv1-repo
chmod +x build.sh
./build.sh                 # ./build.sh /any/other/checkout also works
adb install -r vetted-ir.apk
```

Pipeline: `javac (--release 8)` → `d8` → `aapt2 link` → `zipalign` →
`apksigner` (v1+v2). No Android Studio, no Gradle, no Kotlin compiler.
Details in [BUILD.md](BUILD.md) (setup, troubleshooting, cleanup).

## Usage

1. Open the app — `IR READY` means the blaster answered.
2. Pick category + brand, point the top edge at the device, hit POWER.
3. Wrong brand? START SWEEP, watch the device, STOP on any reaction,
   then Saved → Save last.
4. Channel buttons do nothing on HDMI inputs (no tuner there — true of the
   physical remote too). Switch the TV to antenna/cable input first, or tune
   directly with the number pad.
5. Point-to-use: IR needs line of sight, ~5 m max.

## Privacy

Offline by construction: zero network permissions, zero analytics, zero ads.
Saved devices and history live in the app's private SharedPreferences.
Data-safety answer for store listings: no data collected, no data shared.

## Project structure

```
AndroidManifest.xml          plain-text manifest (aapt2 compiles it)
com/vetted/ir/IrCore.java    protocol encoders (NEC/NECext/Samsung32/Sony/
                             Panasonic48/RC5/RC6/Gree/Midea) + 25-signal sweep
com/vetted/ir/MainActivity.java  UI + per-brand button tables
build.sh                     universal location-free build script
```

## Contributing

Signal tables must come from captured remotes (Flipper-IRDB, IRremoteESP8266,
or your own captures) or published protocol standards — cite the source in
a code comment. Captures for missing buttons (especially digits/nav for
TCL-clone, Xiaomi, Sharp, Haier) are the most valuable contribution:
brand + model + which sweep number worked.

## License

MIT — see [LICENSE](LICENSE). Replacement remotes for ~100 LG models and the
Samsung/LG/Sony/Philips captures used for the tables come from the
community Flipper-IRDB project (see code comments for exact files).

## Acknowledgments

- [Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB) — captured remote database
- [IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266) — protocol reference
- Xiaomi Mi Remote open-source captures — sweep ordering reference
