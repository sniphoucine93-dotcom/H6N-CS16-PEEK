# H6N CS16 feature plan

This repository is the isolated development target. The original CS16-ANDROID-ALGERIA repository must remain untouched.

## Required features
1. Restore the original dedicated zoom touch button using the exact Xash3D FWGS command:
   touch_addbutton "zoom" "gfx/touch/alt_fire.png" "+attack2" 0.8 0.0416667 1 0.25 255 255 255 150 4097
   Preserve the final flag 4097. Keep the existing attack2 button separate. Verify that the referenced texture exists and that the correct touch configuration is loaded. Zoom behavior remains weapon-dependent (e.g. scoped weapons).

2. H6N Peek: temporary left/right lateral camera peek while remaining in first-person with weapon visible. Must collision-trace against world geometry, smoothly return to center, and never change player origin or grant visibility through walls. Preserve gyro and current touch bindings.

3. Prone: a true prone stance with crawl movement, collision hull and eye-height changes, clearance checks, player animation and multiplayer state synchronization. Keep crouch as a separate stance. Do not implement as a client-only camera trick.

## Safety and compatibility
- Keep all features disabled by default until individually tested.
- Do not alter the original repository.
- Preserve gyro settings and current touch configuration except for the dedicated zoom restoration.
- Do not claim APK completion until Android builds and in-game tests pass.

## Current development status
Development branch created: h6n-peek-development.
This document is a scope/acceptance specification, not an implementation of the features.
