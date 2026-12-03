# SpendGuard

Weekly spending allowance for Android. Logs UPI payments, protects your minimum balance,
shows what's left when you open a payment app, and has home-screen widgets.

## Run
1. Android Studio (Koala or newer) -> Open this folder -> let Gradle sync.
2. Run on your phone (USB debugging) or Build -> Build APK(s).
3. Finish onboarding and switch on: Notification access, Usage access, Display over other apps.
   If a switch is greyed out: App info -> 3 dots -> Allow restricted settings.

## Google Pay
SpendGuard no longer uses an accessibility service (Google Pay and most banking apps refuse to
work while one is on). If you installed the earlier version, turn SpendGuard off under
Settings -> Accessibility, or just uninstall it before installing this one.
If the pause card stops appearing after a while, set the app's battery usage to Unrestricted.

## Widgets
Long-press the home screen -> Widgets -> SpendGuard. Three sizes: ring (2x2), week chart (4x2), slim bar (4x1).

## Change the colours
`app/src/main/java/com/vamsi/spendguard/ui/Theme.kt` (object `Pal`). App, pause card and widgets all follow it.

## If a payment isn't being logged
Settings -> Test the parser -> paste the notification text.
