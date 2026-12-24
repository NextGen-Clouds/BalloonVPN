# Architecture

The interface depends on contracts. Where the data comes from is decided in one place, by a build flavour.

```text
app ─────────────► feature-*  ─────► core-ui ─► core-designsystem
 │                    │                 │
 │                    └────► core-domain (contracts) ─► core-model
 │                                  ▲
 └── demo flavour ─► data-demo ─────┘        core-device (PIN lock, installed apps, network)
```

| Module | What is in it |
|---|---|
| `core-model` | Plain data: server, subscription, order, wallet, club, settings |
| `core-domain` | Contracts (`VpnEngine`, `ServerRepository`, `StoreRepository` …), Smart Connect's ranking, retry rules, traffic forecast |
| `core-device` | What belongs to the phone in every build: PIN lock with the Android Keystore, launchable apps, network state |
| `core-designsystem` | Colours, type, icons, glass, sheets, charts and Balloon Buddy |
| `core-ui` | Words, numbers, the Iranian calendar, routes, language switch, the connection gate and shared cards |
| `feature-*` | One area of the app each. A feature never imports `data-demo` or another feature |
| `feature-widgets` | Home screen widgets, the quick settings tile and notifications |
| `data-demo` | The only module that knows the app is a demo |
| `art` | The Blender scripts that build Balloon Buddy and export his layers |

## One source of truth for the connection

`VpnEngine.state` is read by Home, the widgets, the tile and the notification. An implementation must keep these rules, and `DemoTest` checks the demo against them:

- `Connected` is set only after traffic really passed through the tunnel.
- A result that arrives after `disconnect()` or a newer `connect()` is dropped.
- Retries wait longer each time, stop at the limit, and stop when the user disconnects.
- Speed and ping stay `null` until they are measured. The interface shows a dash for them, never a made-up number.

## Connecting the real backend

Nothing in `feature-*` or `core-*` has to change.

1. Create a module, for example `data-remote`, that implements the interfaces in `core-domain/Repositories.kt` with the real API, and binds them with Hilt.
2. Create a module, for example `vpn-xray`, that implements `VpnEngine` with an Android `VpnService` and Xray-core. It shows `ConnectionNotice.current` with `startForeground`, and it is the service Android's Always-on VPN and Kill Switch start.
3. In `app/build.gradle.kts` add a product flavour next to `demo` and make it depend on the two new modules. `DemoControls` is bound to `NoDemo`, which removes the demo panel, the labels and the imitated VPN permission.
4. The route `Gateway` exists for the demo. A real build opens the bank's page and returns to `OrderResult`, which asks the backend again instead of trusting the return link.

PasarGuard must stay behind the Balloon backend. The app never talks to the panel and never holds its keys. The addresses and data formats of both are not in this repository, so nothing about them was guessed.

### What is still needed for that

- The API of the Telegram bot or the backend: sign-in, linking accounts, plans, orders, subscriptions
- PasarGuard's version, and which backend owns its key
- The payment gateway and its callback rules
- The rules of the club: coins, levels, rewards, referral
- Real server locations with their features
- Legal texts, support addresses, the website and the final font licence

## Left out on purpose

The spec suggests Retrofit, Room, WorkManager and Coil. The demo has no network, no database and no remote pictures, so adding them now would only add weight. They belong in the modules above.

Buddy is not a Rive or Lottie file. He is a 3D model, rendered to layers and moved with Compose, with his eyes drawn live. This keeps the look of the brand pictures and lets outfits be exchanged.
