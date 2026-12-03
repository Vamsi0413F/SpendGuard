<div align="center">

# SpendGuard

### Spend less, on purpose.
**One number every week: what you can still spend.**

<br>

![Android](https://img.shields.io/badge/Android-8.0%2B-5EBE97?style=for-the-badge&logo=android&logoColor=071D16&labelColor=071D16)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-5EBE97?style=for-the-badge&logo=kotlin&logoColor=071D16&labelColor=071D16)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-5EBE97?style=for-the-badge&logo=jetpackcompose&logoColor=071D16&labelColor=071D16)
![Offline](https://img.shields.io/badge/Data-stays%20on%20your%20phone-D6F7E8?style=for-the-badge&labelColor=071D16)

<br>

![v1.1](https://img.shields.io/badge/version-1.1-174D38?style=flat-square)
![Palette](https://img.shields.io/badge/palette-Midnight%20Emerald-174D38?style=flat-square)
![No accessibility](https://img.shields.io/badge/accessibility%20service-none-174D38?style=flat-square)

</div>

---

## The idea

It started with a UPI history full of ₹20 payments. Each one felt tiny. Together they were the whole problem.

SpendGuard turns your balance into a **weekly allowance** you can feel. Tell it your balance, the minimum you have to keep, and the day money arrives. It does the maths, logs every payment on its own, and gently asks "sure?" right before you open a payment app.

```
 ┌───────────────────────────────┐
 │  SPENDGUARD                   │
 │                               │
 │  ₹142 left                    │   ← the pause card, shown when
 │  this week · ₹158 of ₹300     │     you open Google Pay
 │  ▓▓▓▓▓▓▓▓▓░░░░░░░░░░░░░░░░░░  │
 │  ₹1,576 above your minimum    │
 │                               │
 │  [        Not now          ]  │
 │  [     Pay anyway (5)      ]  │
 └───────────────────────────────┘
```

---

## What it does

| | |
|---|---|
| 🎯 **Weekly allowance** | Balance above your minimum, spread over the weeks until money arrives. Resets every Monday. Or set your own amount. |
| 🛡️ **Minimum balance guard** | The allowance can never dip below the balance you must keep. If the minimum is the limit, the app tells you. |
| 🧾 **Automatic logging** | Reads UPI notifications and bank SMS. Duplicates are merged and balances stay exact. |
| ⏸️ **The pause card** | Opens when you launch a payment app. Gentle mode waits 5 seconds. Strict mode locks you out once the week is spent, with a 15 second emergency unlock. |
| 🏷️ **Payee limits** | Cap a habit, like *Go Grab: ₹100 a week*. It turns red when you pass it. |
| 📊 **Home screen** | A draining ring, a Monday to Sunday chart, per-day pace, and your top payees. |
| 🧩 **Widgets** | Three home-screen widgets in the same style. See below. |
| 🔔 **Status notification** | Quietly shows "₹142 left this week" from your notification shade. |

---

## Widgets

Long-press your home screen, open **Widgets**, pick **SpendGuard**.

| Widget | Size | Shows |
|---|---|---|
| **Ring** | 2 × 2 | A gauge with the amount left in the middle. Turns amber, then red as you spend. |
| **Week** | 4 × 2 | Amount left, status, days to reset and a Monday to Sunday spending chart. |
| **Slim bar** | 4 × 1 | One line: what's left, your balance above the minimum, and a progress bar. |

They refresh the moment a payment is logged. Tap any of them to open the app.

---

## Google Pay friendly

Version 1.0 spotted payment apps with an **accessibility service**. Google Pay and many banking apps refuse to run while one is switched on.

**v1.1 doesn't use accessibility at all.** It asks Android which app is in front using *Usage Access*, then opens its own pause card on top. Nothing reads your screen, and banking apps carry on as normal.

```mermaid
flowchart LR
    A["UPI notification<br/>or bank SMS"] --> B["Parser"]
    B --> C[("Local store")]
    C --> D["Weekly budget<br/>engine"]
    D --> E["Home ring<br/>and chart"]
    D --> F["Widgets"]
    G["You open<br/>Google Pay"] --> H["Usage Access<br/>notices it"]
    H --> I["Pause card"]
    D --> I
```

---

## Permissions, and why

| Permission | Why it's needed |
|---|---|
| **Notification access** | Reads payment alerts like "Paid ₹20 to Go Grab" so spending logs itself. |
| **Usage access** | Notices *which app is in front*. It can't see what's on the screen. |
| **Display over other apps** | Lets the pause card open on top of a payment app. |
| **Bank SMS** *(optional)* | Reads bank texts so your balance stays exact. |
| **Notifications** | Shows the "₹X left" status in the shade. |

> **Private by design.** Everything lives in files on your phone. SpendGuard doesn't even request the Internet permission, so it cannot send your data anywhere.

---

## Getting started

1. Open this folder in **Android Studio** (Koala or newer) and let Gradle sync.
2. Run it on your phone, or use **Build → Build APK(s)**.
3. Walk through the four-step setup: balance, minimum balance, pay day, permissions.
4. Switch on **Notification access**, **Usage access** and **Display over other apps**.

<details>
<summary><b>A switch is greyed out?</b></summary>

Android restricts some permissions for apps installed outside the Play Store.
Go to **Settings → Apps → SpendGuard → ⋮ → Allow restricted settings**, then try again.

</details>

<details>
<summary><b>Upgrading from v1.0?</b></summary>

Turn SpendGuard off under **Settings → Accessibility**, or uninstall v1.0 first. Your Google Pay will thank you.

</details>

<details>
<summary><b>The pause card stopped appearing after a while?</b></summary>

Some phones stop background apps to save battery. Set SpendGuard's battery usage to **Unrestricted**.

</details>

<details>
<summary><b>A payment isn't being logged?</b></summary>

Open **Settings → Test the parser**, paste the notification text, and see how it's read.
If it can't be read, open an issue with the text (remove any private details first) and the parser can be taught.

</details>

---

## The look

**Midnight Emerald**, with two borrowed colours for warnings.

| | Colour | Used for |
|---|---|---|
| ![](https://img.shields.io/badge/-%20%20%20%20-071D16?style=flat-square) | `#071D16` | Background |
| ![](https://img.shields.io/badge/-%20%20%20%20-0E3B2E?style=flat-square) | `#0E3B2E` | Cards |
| ![](https://img.shields.io/badge/-%20%20%20%20-174D38?style=flat-square) | `#174D38` | Borders |
| ![](https://img.shields.io/badge/-%20%20%20%20-5EBE97?style=flat-square) | `#5EBE97` | On track |
| ![](https://img.shields.io/badge/-%20%20%20%20-D1A450?style=flat-square) | `#D1A450` | Careful |
| ![](https://img.shields.io/badge/-%20%20%20%20-E25454?style=flat-square) | `#E25454` | Over the limit |
| ![](https://img.shields.io/badge/-%20%20%20%20-D6F7E8?style=flat-square) | `#D6F7E8` | Text |

Want a different mood? Every colour lives in one place: `ui/Theme.kt`. The app, the pause card and all three widgets follow it.

---

## Under the hood

```
app/src/main/java/com/vamsi/spendguard/
├── data/      models, local store (settings + transactions)
├── logic/     weekly budget engine, notification / SMS parser
├── service/   background watcher, pause card, notification + SMS readers
├── widget/    ring, week and slim-bar widgets
└── ui/        Compose screens, components, theme, onboarding
```

Built with Kotlin, Jetpack Compose and Material 3. No third-party libraries beyond AndroidX and Kotlin.

---

## Ideas for later

- Per-category limits beyond single payees
- Export your history to CSV
- A weekly recap card
- A Monday "fresh start" notification

---

<div align="center">

Made to stop the ₹20 leaks.

</div>
