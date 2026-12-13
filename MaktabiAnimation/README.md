# Maktabi Animation Prototype

This is a separate project to test the splash screen animation for Maktabi app.

## How to test:
1. Open this folder in Android Studio
2. Let Gradle sync complete
3. Run the app on an emulator or device

## Animation Features:
- Wallpaper background (fixed, full screen)
- Golden glowing light forming the logo
- Particle effects (tiny golden dots floating)
- "Maktabi" text appearing with white glowing light sweep
- 3 second duration, then auto-close

## Files:
- `SplashAnimationView.kt` - Custom view with the animation
- `SplashActivity.kt` - Activity that hosts the animation

## To inject into Maktabi app:
Once satisfied with the animation, copy the animation logic into the Maktabi project's welcome/login flow.
