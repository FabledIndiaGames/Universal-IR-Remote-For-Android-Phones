# USER GUIDE — Universal Remote v1 (for the person holding the phone)

## 1. What you need

- An Android phone **with an IR blaster** (e.g. Redmi Note 10 Pro — the
  little dark window on the top edge). Phones without one show `NO IR`
  and can't send signals.
- Android 5.0 or newer. Nothing else — no account, no internet, no
  permissions to grant.

## 2. Install the app

1. Get `vetted-ir.apk` onto the phone: USB cable from your computer,
   Bluetooth, email-it-to-yourself, or any cloud drive — any way works.
2. Open **Files** (or your Downloads) and tap the APK.
3. The phone will stop you the first time — this is normal for apps that
   didn't come from the Play Store:
   - **MIUI (Redmi/Xiaomi):** the prompt opens
     `Settings → Passwords & security → Special app access →
     Install unknown apps`. Pick the app you tapped the file from
     (e.g. **File Manager** or **Chrome**) and switch **Allow** on.
     Then go back and tap the APK again.
   - **Other Androids:** `Settings → Apps → Special app access →
     Install unknown apps` — same thing, allow it for your file manager
     or browser.
4. **Play Protect warning?** Self-installed apps sometimes trigger
   `Blocked by Play Protect`. This app is offline and sends nothing
   anywhere — tap **More details → Install anyway**. (It appears because
   the app isn't registered with Google, not because anything was found.)
5. Tap **Install**, then **Open**. The launcher icon reads
   **Universal Remote v1**.

## 3. First run (30 seconds)

- Top line says **IR READY** → your blaster works, continue.
- Top line says **NO IR** → this phone has no IR emitter. Stop here;
  nothing else in the app can work on it.

## 4. Remote tab — control your TV

1. First dropdown = type: TV, Box, AC, Fan/Light, DVD/Projector.
2. Second dropdown = brand: Samsung, LG, TCL clone, TCL (new),
   Xiaomi, Sony, Panasonic, Philips, Sharp, Haier.
   (2019+ TCL sets usually answer to **TCL (new)**; older ones to **TCL clone**.)
3. Point the **top edge** of the phone at the device (IR needs line of
   sight, ~5 m max, no obstructions) and tap **POWER**.
4. Working? Good — VOL, numbers, SOURCE and the rest follow.
   Not working? Don't guess brands — use the sweep (next section).

Button map: **1–9, 0** direct channel entry · **LAST** previous channel ·
**SOURCE** cycles inputs (TV → HDMI1 → …); **HD1–HD4** jump straight there ·
**D-pad + OK** menus · **MENU/EXIT/BACK/HOME/GUIDE/INFO** ·
**Play/Pause/Stop/Rew/FF/Rec** · **R/G/Y/B** color keys (full set on LG).
A button your brand has no code for answers `No code for <brand>` — that's
information, not an error.

## 5. Sweep tab flow (device unknown / brand unsure)

1. Tap **START SWEEP**. The app fires 25 power signals one by one,
   showing `7/25 TV Sony PWR` and so on, ~1.3 s apart.
2. Watch the device — TV off/on, LED blink, anything. **STOP** the moment
   you see a reaction and note the number.
3. Go to **Saved → Save last**. From now on **Send saved** fires the
   winner instantly. Setup tab changes the sweep speed if your device
   reacts slowly (try 2000 ms).

## 6. The other tabs

- **Saved:** one stored device. Save last / Send saved / Clear saved.
- **History:** last 20 signals you fired, newest first. Clear history wipes it.
- **Setup:** sweep delay (800/1300/2000 ms), keep-screen-on toggle
  (stays on during sweeps so the phone doesn't sleep mid-test).
- **Info:** version and the one-paragraph manual.

## 7. Two things that confuse everyone

- **Channel buttons do nothing on HDMI inputs.** No tuner is running, so
  there's nothing to change — the physical remote behaves identically.
  Switch the TV to antenna/cable input first, or tune directly with the
  number pad. Same for LAST.
- **Sony Bravia channel keys** use a different encoding than the rest of
  the Sony set — number-pad entry is the reliable path there.

## 8. Troubleshooting

| Problem | Fix |
|---|---|
| `Can't install` / parse error | Re-download the APK (partial downloads corrupt it); if it persists the APK was misbuilt — tell the sender |
| Install blocked, no allow button | Enable per Step 3 for the exact app opening the file (manager vs browser matters) |
| Play Protect blocks it | More details → Install anyway (offline app, nothing to scan home about) |
| `NO IR` on open | Phone has no emitter; app can't help that model |
| POWER works, nothing else does | Wrong brand picked — run the sweep, save the winner |
| Nothing works at all | Distance/obstruction; another remote's signal interfering; device is Bluetooth/RF-only (Fire Stick, Apple TV, some soundbars have no IR) |
| Buttons lag / double-fire | Move closer; keep the top edge aimed during the whole press |

## 9. Updating & uninstalling

- New version? Install the new APK over the old one — saved device and
  history are kept (same signature).
- Remove: long-press the icon → Uninstall. Your key (if you built it
  yourself) is yours to keep offline.

## 10. 3.5 mm audio-jack IR mod (phones WITHOUT a blaster)

Our app drives the mod with a 19 kHz carrier in stereo anti-phase at max
volume (left channel = inverted right channel), so the LEDs wire BETWEEN
the left and right poles — not to ground. Learning back uses the mic pin.
Jack support lives in the full (Gradle) edition of the app; the minimal
blaster build does not include it yet.

Parts: 2x 940 nm IR LEDs (e.g. TSAL6400), 2x 47-100 ohm resistors
(47 = stronger, 100 = gentler on the phone amp), one 4-pole (TRRS) 3.5 mm
plug, short cable, heat-shrink.

Wiring (CTIA pinout — standard Android: tip = left, first ring = right,
second ring = ground, sleeve = mic):
- Solder the two LEDs antiparallel (anode of one to cathode of the other,
both ends), one resistor on each end.
- One end goes to tip (LEFT), the other to ring-1 (RIGHT). Ground and mic
pins stay empty for send-only.
- Insulate everything; the LEDs must point at the device, ~3 m max range.

Use: plug in, set media volume to MAX (the app also forces max), pick
brand, send. Anti-phase drive means one LED fires on each half-wave.

Learn-back (optional, advanced): a VS1838B/TSOP4838 receiver module on
separate 3 V power (2x AA), its output through a 10 uF capacitor and a
10k/2.2k divider into the mic pin (sleeve) + ground. Point the target
remote at the module, tap Learn in the app.

Video build guide: I can't verify a specific link from here, so search
YouTube for `DIY IR blaster 3.5mm jack two LEDs` — pick a video that
shows TWO infrared LEDs wired between left and right (not to ground),
driven by a phone playing a signal at full volume. That is the circuit
above; single-LED-to-ground builds are weaker and won't match this app.
Paste any candidate link back here and I will vet it against our wiring
before you solder.
