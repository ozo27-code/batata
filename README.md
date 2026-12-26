# Batata
An animated pixel cat that lives on top of your phone. She sits, wanders, sleeps, plays with a ball, chases your finger, reacts to music and games, and dangles when you pick her up.

The animated cat is drawn in code, with no sprite sheets or third-party media. The launcher icon is generated from a script, and the meow is synthesised.

- Android 7 (API 24) and up. The app targets Android 16 (API 36).
- English and Arabic. The language follows the phone and can be changed in the app.
- Four coats: orange, white, calico, and black. The calico coat is based on Batata, the real cat, with its colors sampled from her photos.

![All 88 states](docs/states.png)

## What she does
The renderer has 88 states. In the ordinary routine, she moves through a shuffled bag of poses, with some quiet poses appearing more often. A routine pose lasts about 20 to 30 seconds; short reactions play over it, and sleep lasts longer. After the routine bag, she dozes, sleeps in one of five positions, wakes, and starts a newly shuffled routine.

- **With you.** Tap to pet her: she shows hearts and may purr or meow. Drag her and she dangles, gets annoyed if you keep holding her, then falls, lands, and shakes it off. She looks toward your touch; sometimes she crouches, wiggles, springs after your finger, misses, and looks around.
- **With the phone.** When audio is playing, she can bob, sway, paw along, or sing. In a recognized game she can hold a joystick, focus, lean, and react to a win or loss. In recognized social apps she may glance at the screen; scrolling can trigger a brief reaction and, after sustained scrolling, a stop-scrolling sign. App and scroll reactions need the optional accessibility service.
- **Her own routine.** She sits, walks, runs, grooms, stretches, plays, bats or carries a ball, dozes, sleeps, and wakes. She also blinks, breathes, glances around, flicks an ear or tail, and occasionally meows on her own.

## How it works
```text
app/src/main/java/com/ozzo/pixelcat/
  MainActivity.java             preview, permissions, settings
  CatService.java               floating window, routine and reactions
  CatView.java                  drawing, touch, drag and drop
  CatRenderer.java              88 states, drawn from code
  CatSkin.java                  orange, white, calico and black coats
  Scene.java                    app category from package name/category
  CatAccessibilityService.java  optional app-change and scroll events
  ScrollBus.java                recent scroll timestamps
  CatApp.java, PixelCanvas.java, Prefs.java
app/src/main/res/values/        English copy
app/src/main/res/values-ar/     Arabic copy
app/src/main/res/               launcher icons, theme, meow sound
tools/icon_gen.py               generates launcher icon assets
tools/StateSheet.java           renders docs/states.png from the app renderer
tools/make_meow.py              generates meow.wav
.github/workflows/build.yml     builds and uploads the debug APK
```

**The overlay.** `CatService` is a foreground service. It asks the window manager for a small always-on-top window (`TYPE_APPLICATION_OVERLAY`), draws the cat into a 44x40 pixel buffer, and scales it with nearest-neighbour so the art stays sharp. Movement uses the window's x/y position.

**The drawing.** The renderer draws each pose from shapes and small frame offsets. The animated cat does not use a sprite sheet. The current 88-state sheet appears above; this is the current launcher icon:

![Current launcher icon](docs/icon.png)

## Permissions, and exactly what each one is for
| Permission or declaration | Required? | What it is used for |
| --- | --- | --- |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | **Required** | Lets the floating cat appear over other apps. |
| Foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`) | Required by Android for the persistent overlay service | Keeps the cat running with a visible foreground-service notification. |
| Notifications (`POST_NOTIFICATIONS`) | Requested on Android 13+ | The Batata notification has Open app and Stop actions. |
| Ignore battery optimisations (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) | Optional, recommended on devices that stop background apps | Requested only when you tap the battery card. |
| Accessibility service (`BIND_ACCESSIBILITY_SERVICE`) | **Optional, off by default** | Enables app-change and scroll reactions. It does not retrieve window content. |

The manifest's `<queries>` entry makes launcher apps visible to package lookups so Batata can use their app category to recognize some games. It is not a broad `QUERY_ALL_PACKAGES` permission.

### What the accessibility service reads

It handles two Android event types:

1. `TYPE_WINDOW_STATE_CHANGED`: the package name of the app that came to the front.
2. `TYPE_VIEW_SCROLLED`: the package name when available and the fact and time of a scroll event.

The service does not retrieve window content (`canRetrieveWindowContent` is false). It does not read text, images, passwords, keystrokes, or what is displayed in a window. It sends nothing anywhere. Without it, the ordinary routine, touch and drag reactions, and music playback reactions still work; app-category and scroll reactions are unavailable.

## Privacy, in plain words
- **No internet permission.** The app has no network permission and cannot send app data over the network.
- **No analytics, ads, accounts, or third-party SDKs.** The app is built from Android framework code.
- **Settings stay on the phone.** The app stores settings (coat, size, touch-through mode, sound, and language) and small local service-status and restart-counter values in its private preferences.
- **Accessibility is optional.** When enabled, it uses only the package name and scroll events described above. Leave it off if you do not want app and scroll reactions.

## Build it from source
You need JDK 17 and the Android SDK with platform 36 and build-tools 35.0.0, matching the checked-in Gradle configuration and the GitHub Actions workflow.

**Build with Gradle** (the same build used by GitHub Actions):

```bash
chmod +x gradlew
./gradlew assembleDebug
```

The APK is `app/build/outputs/apk/debug/app-debug.apk`.

**Build with the standalone script:**

```bash
./build.sh
```

The script uses `aapt2`, `javac`, `d8`, `zipalign`, and `apksigner` from the installed Android SDK/JDK. It selects the highest installed SDK platform and build-tools version. It defaults to `/workspace/toolchain/sdk`; set `ANDROID_SDK_ROOT` if your SDK is elsewhere. If Java is not on `PATH`, set `JAVA_HOME`. The signed debug APK is `build/batata-1.6.apk`.

### The GitHub Actions workflow

`.github/workflows/build.yml` runs on pushes to `main` or `master`, or when started manually with **Run workflow** in the Actions tab. It runs on Ubuntu, sets up JDK 17, installs Android platform 36 and build-tools 35.0.0, runs `./gradlew assembleDebug --no-daemon --stacktrace`, and uploads `app/build/outputs/apk/debug/app-debug.apk` as the `pixel-cat-debug-apk` artifact. Download the artifact ZIP and extract `app-debug.apk`.

For the upload and release steps, see [RELEASING.md](RELEASING.md).

## Known limits

- **Touch under the cat:** Android 12 and up blocks touches in the area an overlay covers.
  Some apps (banking, payment screens) may refuse a tap if the cat is over the button. Drag
  her away.
- **Battery:** Samsung and Xiaomi close background services on their own. Set the app to
  Unrestricted, or she will disappear.
- **The notification** cannot be hidden. Android requires it for any app that runs in the
  background.
- **After a restart** she does not come back by itself. Open the app and press start.
- **Games** are recognised from the store category and a list of known package names, so
  not every game will be noticed.
- **Music** is detected from "is any audio playing", so a video call counts as music too.
- **The APK is debug-signed.** If you install a build from GitHub Actions over one built on
  another machine, uninstall the old one first: the signing keys differ and Android refuses
  the update.

## Licence

MIT. See [LICENSE](LICENSE).

## Notes

- Made by Omar Emara.
- The cat, the icon and the sound are all generated by code in this repository. No sprite
  sheets, no stock art, no sample packs, no third-party libraries.
