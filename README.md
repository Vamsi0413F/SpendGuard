# SpendGuard

Weekly spending allowance for Android. Logs UPI payments, protects your minimum balance,
and shows what's left when you open a payment app.

## Run
1. Android Studio (Koala or newer) → Open this folder → let Gradle sync.
2. Run on your phone (USB debugging) or build an APK: Build → Build APK(s).
3. Finish onboarding, then turn on Notification access and Accessibility.
   If the switch is greyed out: App info → ⋮ → Allow restricted settings.

## Change the colours
Everything is in `app/src/main/java/com/vamsi/spendguard/ui/Theme.kt` (object `Pal`).
The pay-app overlay uses the same palette.

## If a payment isn't being logged
Settings → Test the parser → paste the notification text. If it can't read it, send me the text
and I'll extend `logic/Parser.kt`.
