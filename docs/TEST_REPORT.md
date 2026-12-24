# Test report: version 0.1.0 (demo)

Everything below was run in a Linux container on the source of this version.

## Automatic checks

| Check | Result |
|---|---|
| Unit tests: 34 rules for the connection, orders, account, server ranking, retry, calendar and search | @UNIT@ |
| Flow tests: 6 journeys in the real app window | @FLOW@ |
| Widgets and the connection notification: 2 tests | @OUT@ |
| A picture of every screen: Persian and English, dark and light, 393 dp and 320 dp wide | @SHOTS@ |
| Balloon Buddy: every mood and outfit is drawn | @BUDDY@ |
| Android Lint | @LINT@ |
| Release build with R8, signature and 16 KB alignment | @REL@ |

The journeys are:

- First start → sign in → allow → connect → disconnect
- Refusing the VPN permission, reading why it is needed and trying again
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

@EMU@

## Not tested

- **No real phone.** Smoothness of the animations, vibration, fingerprint, battery use and the makers' own Android versions need one.
- **No real connection, payment, message or sign-in.** They do not exist in this version.
- Android's Always-on VPN and Kill Switch. The app explains them and opens the right settings page, but there is no VPN service to switch on yet.
- TalkBack was not used by hand. Buttons have names, and the texts were checked in the flow tests.
