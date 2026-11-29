# BUILD — Linux Mint, bare SDK tools only

No Android Studio, no Gradle, no Kotlin compiler. ~650 MB total (mostly the JDK).

## One-time setup

```bash
sudo apt update && sudo apt install -y openjdk-17-jdk unzip zip
mkdir -p ~/Android/Sdk/cmdline-tools && cd ~/Android/Sdk/cmdline-tools
wget https://dl.google.com/repository/commandlinetools-linux-11076708_latest.zip
unzip commandlinetools-linux-*.zip && mv cmdline-tools latest
export ANDROID_HOME=~/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-34" "build-tools;35.0.0"
echo 'export ANDROID_HOME=~/Android/Sdk' >> ~/.bashrc
echo 'export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools' >> ~/.bashrc
```

## Every build (any folder, any checkout)

```bash
chmod +x build.sh   # once — unzip drops the exec bit
./build.sh          # or: ./build.sh /path/to/another/checkout
adb install -r vetted-ir.apk
```

The script auto-detects the SDK (`$ANDROID_HOME` else `~/Android/Sdk`) and the
newest installed build-tools/platform. Output APK + `apksigner verify`
fingerprints at the end = success.

## The three flags you must not "fix"

- `javac --release 8 -classpath "$AJAR"` — never `-bootclasspath`
  (android.jar stubs hide `LambdaMetafactory`, lambdas won't compile).
- build-tools **35+** — 34.x `d8` crashes on inner classes from modern javac.
- `apksigner` with `--ks-pass pass:android` (space form) — colon form rejected.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `build.sh: No such file` | `find ~ -name build.sh`, `cd` to its folder (quote spaces) |
| `Permission denied` | `chmod +x build.sh` |
| `metafactory` compile error | javac line must be `--release 8 -classpath` |
| D8 `NullPointerException` | install build-tools 35+, rebuild |
| `apksigner: Unsupported option` | use the space flag form |
| `unable to parse package` on phone | rebuild here; `apksigner verify` must pass |
| `adb: command not found` | reopen terminal (`.bashrc` PATH) |

## Keys

First build creates `key.jks` next to the script — back it up offline, never
commit it (see `.gitignore`). Same key = updates install over old versions.
