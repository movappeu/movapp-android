If you want to contribute just take some issue here on github. If you want to ge deeper into project planning or get social get access to [Slack](https://cesko-digital.slack.com/archives/C036GLKL7ME)

- App is aiming to be in sync with features from [Web](https://github.com/cesko-digital/movapp) and [iOS](https://github.com/cesko-digital/movapp-apple)

# App Architecture
 Techstack: Kotlin, XML layouts, Jetpack (Navigation, DataStore, Room, Material.io), Kotlin coroutines, Mockito
 MVVM, Repo
- feature based packaging

# Git Branching
- always use 'rebase'
- 'main' - development branch
- use 'feat/featureName','dev/developerName','bugfix/fixDesc' ...

# Links
We communicate thru slack, google meet, github issues and rarely trello (Mostly in czech language but it won't be problem to switch to english. It is used mainly for ideas kickoff, UX, QA)
[Trello](https://trello.com/b/XumGa4K8/movapp-backlog)
[Slack](https://cesko-digital.slack.com/archives/C036GLKL7ME) search for channels 'movapp'

# CI

The Test workflow runs on pull requests to `main`, pushes to `main`, and manual runs.
It builds the debug APK and runs unit tests without release credentials.
On pull requests and manual runs, it also runs release lint and builds an unsigned release bundle.
R8 fails the build if the no-argument Gson TypeToken constructor remains in the release.
Run `./gradlew -PunsignedRelease :app:lintVitalRelease :app:bundleRelease` to check the release locally.

## Install a debug update

Sign in to GitHub with read access. Open the PR and use **Download Movapp.D update**.
Open the APK on Android and select **Update**. The download link expires after 14 days.
Use a newer Test run to update across branches. Android can reject a lower version code.
Movapp.D uses a separate package from the Play Store app.

The Test artifact and fork PR links use temporary keys. A local build also uses a different key.
If Android rejects the first update because the key changed, uninstall only Movapp.D.
This deletes its local data. Later updates with the same key keep the data.

## Configure debug signing

In GitHub **Settings → Environments**, create `debug-signing`.
Allow deployments from the `main` branch only. Leave reviewers and timers off for automatic updates.
Add these environment secrets.

- `DEBUG_KEYSTORE_BASE64` contains the Base64 encoding of the dedicated PKCS12 debug keystore.
- `DEBUG_KEYSTORE_PASSWORD` contains the password for the store and the `movapp-debug` key.

Keep a backup. The certificate digest in `pr-apk.yml` identifies this key.
Never use the Play key. Anyone who can push a branch here can submit a debug update.
Install builds only from PRs you trust.

After a successful Test run, Link debug APK runs from the default branch.
It signs only current PRs from this repository to `main`. It never runs code from the PR.
A separate job updates the PR description between the hidden APK markers.
Fork PRs keep a link to the original Test artifact.

## Bump the Android version

In GitHub Actions, select **Bump Android version** and **Run workflow**.
Select `main` and choose the increment.

- `patch` changes 1.7.7 to 1.7.8.
- `minor` changes 1.7.7 to 1.8.0.

The workflow commits only `versionName` in `app/build.gradle` directly to `main`.
Gradle still derives `versionCode` from the commit count.
The workflow starts Test and Deploy in parallel. Deploy runs the device tests before
it uploads the app to Google Play internal testing.

If another push blocks the commit, start a new run from the latest `main`.
If the commit succeeded but a workflow failed to start, run that workflow manually
on `main` to avoid another version increment.

## Release checks

Pull requests to `main` and manual Test runs also run Release device tests.
Make the `release_device / smoke` check required in the branch rules for `main` to block failed merges.
Test runs on every push to `main`. Deploy starts automatically only when the push changes
app sources, resources, assets, release rules, or Gradle build files listed in `release.yml`.
Changes limited to tests, documentation, or CI workflows skip automatic deployment.
To retry an upload without changing the app, run Deploy manually on `main`.
Deploy runs the same device tests before the signing and upload job can start.
A manual Deploy run must pass the same tests.
Each new deployment cancels the previous run. Cancellation cannot undo a completed upload.
The Deploy workflow uses the `google-play` environment. Allow only the `main` branch in its deployment rules.
Store the Base64 files in `ANDROID_KEYSTORE_FILE` and `PLAY_CONFIG_JSON`.
Store the signing values in `KEYSTORE_KEY_ALIAS`, `KEYSTORE_STORE_PASSWORD`, and `KEYSTORE_KEY_PASSWORD`.
Keep these five secrets only in the environment.

# Headless development with agents

Use a dedicated Android 15 emulator (API 35). The build uses SDK Platform 36.
You can run these commands from the repository root without Android Studio.

## Dependencies

- Install GNU Make, Bash, GNU coreutils (including `timeout`), grep, Git and JDK 21.
  Use the Gradle wrapper in this repository.
- Install Android SDK Platform 36, Build Tools 35.0.0 and Platform Tools.
  Set `ANDROID_HOME` to the SDK directory. Make defaults to `$HOME/Android/Sdk`.
  On Linux ARM64, the x86-64 SDK binaries need translation support.
  The shared guest uses QEMU with binfmt_misc.
- The shared ARM64 Linux guest has `movapp-emulator` in `~/.local/bin`.
  This local launcher needs a systemd user session, unzip, native ARM64 ADB,
  the ARM64 emulator and the API 35 default ARM64 image in `~/.cache/movapp-android`.
  Keep this directory separate from the build SDK.

## Shared Linux guest

```sh
make emulator-status
make emulator-start
make release-apks
```

An inactive status means the service is stopped. The start target reuses an active
emulator or starts `Movapp35` on `emulator-5578`. It waits up to 20 minutes for boot
and checks the API level. Use `movapp-emulator adb shell getprop sys.boot_completed`
to check for `1`. Read startup logs with `journalctl --user -u movapp-clock`.
Leave the shared emulator running between sessions. Use `make emulator-stop`
only when no session needs it.

The launcher uses QEMU software emulation directly on nested Linux guests.
During boot it temporarily restarts ADB as root. It restricts reads of
`/proc/pagetypeinfo` to prevent a kernel panic and sets `ro.hw_timeout_multiplier`
to `10` to allow slow framework startup. It restores normal ADB access.
Check timing failures on a device with standard Android timeouts.

## Run the release tests

Run `make release-smoke` on the shared guest. This builds and installs both APKs.
**Each test clears Movapp data on the selected emulator.** Use the device exclusively
during the run. The target checks for all three tests and saves the output in
`app/build/release-smoke/results.txt`.

On other machines, install the Android Emulator and an API 35 image for your host.
Start a dedicated virtual device with `emulator -avd NAME -no-window -no-audio`.
Find its serial with `"$ANDROID_HOME/platform-tools/adb" devices`.
Pass that serial to Make to use SDK ADB directly without the shared launcher.

```sh
make emulator-status SERIAL=emulator-5554
make release-smoke SERIAL=emulator-5554
```

# Release device tests

Use a dedicated Android 15 emulator. Disconnect other devices before running the Gradle task.
The tests clear all Movapp data on the emulator before each journey.

```sh
./gradlew -PtestReleaseApk :releaseSmoke:connectedReleaseAndroidTest
```

The `releaseSmoke` module runs AndroidX UI Automator in a separate test APK.
The app uses the release build with R8 and resource shrinking. A local debug key signs it.
Do not use the test flag for Play uploads.
Each test starts at onboarding and selects Czech.
The discovery test opens a dictionary section and starts an exercise.
It checks for answers, opens the alphabet, children’s vocabulary and settings, then returns to the dictionary.
The memory test taps two cards and starts a new game.
The story test opens the first story, checks that playback time advances, pauses and returns to the list.
On failure, download the `release-smoke` artifact from Actions. It includes the test output,
a screenshot, device logs and the R8 mapping when available.

# Screenshot tests

Run `./gradlew :app:testDebugUnitTest --tests '*PagePreviewTest' --rerun` to compare
22 screens each in English (360 × 720 dp) and Ukrainian (320 × 568 dp) with the PNGs
in `app/src/test/screenshots/`. A missing image, a size change or a single changed pixel
fails the test. The tests use a fixed exercise seed, build label and animation frame.

Inspect `app/build/screenshots/` locally or download the `page-previews` artifact from
the Test workflow. For a changed page, compare the actual PNG with `-expected.png`.
The `-diff.png` image highlights changed pixels in magenta when the dimensions match.

For an intentional change, review both profiles. Copy only the approved actual PNGs
to the matching baseline paths, run the tests again and commit the updated images
with the UI change. For example, to accept the English player image, run
`cp app/build/screenshots/en-360x720/20-story-player.png app/src/test/screenshots/en-360x720/`.

These Android 14 Robolectric previews use a software canvas, which omits system bars
and elevation shadows. Linux ARM64 lacks the required native graphics library, so
Gradle excludes these two preview suites there.

For device captures and the shadow check, run `./scripts/screenshots.sh` with an unlocked Android 8+ test device and `adb` on your PATH.
Use a clean debug install in light mode with animations disabled. Set `ANDROID_SERIAL` if multiple devices are connected.
The script installs both debug APKs and writes 22 app window PNGs and a test log to a new directory under `app/build/`.
The tests check visible content, alphabet spacing and Settings card shadows. Review the PNGs for other layout changes.
Device captures are for manual review because screen sizes and system rendering vary.

# Versioning
We use x.y.z versioning, where increasing x is reserved for major changes, y should be increased for public release, and z for internal testing. Always add a tag with version increasing.

# Release Process
1. in `app/build.gradle` increase `versionName`
2. After the change lands on `main`, check the automatic upload to Google Play internal testing in Actions → Deploy.
   To retry a failed upload, select Run workflow and choose `main`.
3. add git tag with version ie. `1.2.3` from `versionName`, tag message should be `Version 1.2.3` (just for info, no automation relates to it)
4. manage testing requirements thru [Movapp-Gdrive/Testovani](https://drive.google.com/drive/folders/1hthF_hLV7QykVr4M2iNrZeaNjvkCF2Wf?usp=sharing)
5. contact QA thru slack to start testing
6. once the version is ready for public release, log into [google console](https://play.google.com/console) and move the version from internal testing to production

members having release signing keys and access to Gplay console: [zoul](https://github.com/zoul), [vchlum](https://github.com/vchlum), [OndrejMalek](https://github.com/OndrejMalek)
