# BalloonVPN

The Android app for BalloonVPN, in Kotlin and Jetpack Compose. *Freedom Feels Lighter.*

![Home, servers, store and club](docs/pictures/persian.png)

> **This version is a demo.** Every screen works, but the data is made up. It creates no real VPN connection, takes no payment and signs in to no real account. A label in the app says so.

## Install

Open the APK on a phone with Android 8.0 or newer. Build it as shown below, or take it from [Releases](https://github.com/NextGen-Clouds/BalloonVPN/releases) once one is published there. Android asks once for permission to install apps from outside a store.

## Try it

| To see | Do this |
|---|---|
| An existing customer | Sign in with `09120000000`, code `12345` |
| A new account | Any other mobile number, code `12345` |
| A subscription link | Any link that starts with `https://` |
| A discount | Code `BALLOON20` at checkout |
| A gift | Code `HEDIYE` in the wallet |
| Offline, failed or dropped connections, an expired plan | Account → Demo panel |
| A failed payment | Choose it on the simulated bank page |

## Build

You need JDK 21 and the Android SDK with platform 37.

```sh
./gradlew :app:assembleDemoDebug
```

The APK is written to `app/build/outputs/apk/demo/debug/`.

For a signed release, put a `keystore.properties` file in the project folder. Git ignores it. Then run `./gradlew :app:assembleDemoRelease`.

```properties
storeFile=/path/to/your.jks
storePassword=…
keyAlias=…
keyPassword=…
```

## Check

```sh
./gradlew test                 # rules, flows and a picture of every screen
./gradlew :app:lintDemoDebug
```

The pictures are written to `app/build/pictures/`.

## Read more

- [Architecture](docs/ARCHITECTURE.md): the modules, and how to connect a real backend, PasarGuard and Xray without touching the interface
- [Test report](docs/TEST_REPORT.md): what was checked, and what was not
- [Changelog](CHANGELOG.md)

<div dir="rtl">

## فارسی

برنامه‌ی اندروید BalloonVPN با Kotlin و Jetpack Compose.

**این نسخه نمایشی است.** همه‌ی صفحه‌ها کار می‌کنند، ولی اطلاعات ساختگی است. اتصال VPN واقعی، پرداخت واقعی و ورود به حساب واقعی در آن وجود ندارد و این موضوع داخل برنامه هم نوشته شده.

### نصب

فایل APK را روی گوشی با اندروید ۸ یا بالاتر باز کنید. نسخه‌هایی که منتشر شوند در [Releases](https://github.com/NextGen-Clouds/BalloonVPN/releases) قرار می‌گیرند. اندروید یک بار برای نصب برنامه از بیرون فروشگاه اجازه می‌گیرد.

### امتحان کردن

- مشتری قدیمی: شماره‌ی `09120000000` و کد `12345`
- حساب تازه: هر شماره‌ی دیگر با همان کد
- لینک اشتراک: هر لینکی که با `https://` شروع شود
- کد تخفیف `BALLOON20` و کد هدیه‌ی `HEDIYE`
- آفلاین، قطع اتصال و سرویس منقضی: حساب من ← پنل نسخه‌ی نمایشی
- پرداخت ناموفق: در صفحه‌ی شبیه‌سازی‌شده‌ی بانک

</div>
