# Test report: version 0.1.1 (demo)

Everything below was run in a Linux container on the source of this version.

## Automatic checks

| Check | Result |
|---|---|
| Unit tests for the connection, orders, account, server ranking, retry, calendar, numbers, addresses and fast typing | 38 of 38 passed |
| Flow tests: journeys in the real app window | 7 of 7 passed |
| Widgets and the connection notification: 2 tests | 2 of 2 passed |
| A picture of every screen: Persian and English, dark and light, 393 dp and 320 dp wide | 13 of 13 runs passed, 128 pictures drawn |
| Balloon Buddy: every mood and outfit is drawn | 3 of 3 passed |
| Android Lint | 0 errors, 18 warnings |
| Release build with R8, signature and 16 KB alignment | Built. Signature valid, aligned |

The journeys are:

- First start → sign in → allow → connect → disconnect
- Refusing the VPN permission, reading why it is needed and trying again
- Tapping the part of the power button that hangs below the circle
- Cancelling while connecting: a late result does not switch the app to "connected"
- Offline, and back online
- A payment that fails gives nothing, and the second one activates the plan exactly once
- Changing the language while the app is open, and signing out

What the unit tests hold on to:

- "Connected" is said only after the check of the tunnel. Speed is not shown before that.
- Tapping many times leaves one connection. Retries wait longer each time and end.
- The same order sent twice makes one order. A bank that answers twice delivers once.
- An unknown payment result is never called a failure.
- A subscription link opens that subscription only: no wallet, no orders, no account.

## On virtual phones

The signed APK of 0.1.0 was installed on an Android 8.0 emulator (720 × 1280) and an Android 16 emulator (720 × 1560), both without hardware acceleration, and used by hand.

On Android 8.0:

first start → introduction → sign in with `09120000000` → connect → allow → connected, with the notification → servers, store, club and account → the globe → buy a plan on the simulated bank page → close and reopen the app. The account, the new order's coins and the settings were still there, and the crash log stayed empty.

On Android 16: first start → sign in → connect → Android's own question about notifications → the live notification → another tab and the back button. The frosted glass, which needs Android 12 or newer, was drawn. The crash log stayed empty.

Version 0.1.1 was then installed over 0.1.0 on Android 16: the account was still there. The introduction, sign-in and the globe were looked at again on a fresh start. It was not opened again on Android 8.0.

This found eight problems that the automatic checks had missed. All are fixed:

| Problem | Fix |
|---|---|
| The release build stopped at its first start: R8 had removed constructors that Room, WorkManager and Glance call by name | Rules in `app/proguard-rules.pro` |
| Fast typing lost digits | Fields keep the typed text themselves (`rememberTyped`), with a test |
| The part of the power button below the circle did not answer | It is part of the target now, with a test |
| Android 8 wrote 100000 instead of 100,000 | The app groups the digits itself, with a test |
| The keyboard covered the sign-in button on a short phone | Buddy makes himself small while typing |
| The introduction's title lay over the globe on a short phone | The globe takes the height into account |
| In Persian, a piece of the introduction's next page showed at the edge | Pictures move in the reading direction |
| Faint stray lines around the globe on Android 16 | The gradient reaches beyond the circle it fills |

## Not tested

- **No real phone.** Smoothness of the animations, vibration, fingerprint, battery use and the makers' own Android versions need one.
- **No real connection, payment, message or sign-in.** They do not exist in this version.
- Android's Always-on VPN and Kill Switch. The app explains them and opens the right settings page, but there is no VPN service to switch on yet.
- TalkBack was not used by hand. Buttons have names, and the texts were checked in the flow tests.
