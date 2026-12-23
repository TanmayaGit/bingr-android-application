# FrameTV Android Application release history

## v1.14

- Renamed the Android app to FrameTV and adapted the website’s play icon for Android launchers.
- Opens https://framextv.app/ once on upgrade and by default on new installations. Later custom HTTPS addresses are saved. Choose Reset to FrameTV to return.
- Same package and signing certificate as v1.13. The archive keeps the Bingr-Web filename for compatibility.
- APK signing, alignment and four Java checks passed. Live playback and sign-in on Android remain unverified.

## v1.13

- Opens https://bingr.st/home on first launch after installation or upgrade, resetting the previous site once. Restores automatic Bingr domain recovery. Later custom website choices are saved.
- Drag the fullscreen lock to reposition it. Tap to lock or unlock. The black and white control remembers its relative position and avoids display cutouts.
- Domain, sign-in routing and ad filter tests passed. Device playback and drag gestures are unverified.

## v1.12

- Checks HDPlay4u for gambling promotions that combine casino wording with a call to action, including cards added after page load.
- Tested against simulated promotional text and a regular playback button. Live device behavior is unverified.

## v1.11

- Filters known advertising hosts and common ad resource paths in WebView. Hides common banner and overlay elements.
- Rejects new browser windows and asks before opening ordinary external links. Links that require a new window may also be blocked.
- URL filtering tests passed. Live device playback is unverified. Ads embedded in video may still appear.

## v1.10

- Sets https://hdplay4u.tv/ as the homepage on first launch after installation or upgrade. Later website changes are saved.
- Removes the native header and uses the full window in portrait and landscape.
- Android Back opens app settings at the beginning of browser history. Choose Exit app to close.

## v1.9

- Opens the saved website immediately. Automatic mode starts with the last used domain and checks alternatives if the first address fails.
- Gives Bingr a charcoal header, a mint domain label and a left-side menu with its own space above the website.
- Moves settings into a scrollable bottom sheet and distinguishes the active player lock with a mint icon.
- Android can show its system launch splash. Website loading time depends on the site and connection.

## v1.8

- Moved the full-screen player’s Lock and Unlock control to the middle of the right edge, away from the corners and bottom playback controls.
- Kept the three-dot Options menu on the upper left.

## v1.7

- Moved the three-dot Options menu to the upper left, below the site header, to avoid overlapping controls on the right.
- Kept the full-screen player’s Lock and Unlock control on the upper right, clear of the display cutout.

## v1.6

- Saves WebView session cookies and prefers the last working domain to reduce unexpected sign-outs.
- Keeps email sign-in in the app and uses Bingr’s device approval flow for Google or GitHub sign-in.
- The browser handoff passed simulated tests. Live sign-in on `bingr.st` could not be verified because its authentication endpoint returned HTTP 403 during testing.

## v1.5

- Extends landscape content to the display edges by removing the strip of app padding beside the camera cutout.
- Keeps the Lock control clear of the cutout.

## v1.4

- Rotates full-screen playback to landscape and restores the previous orientation on exit.
- Uses a lock icon that hides after a short delay and reappears on touch.

## v1.3

- Opens the website in immersive full-screen mode.
- Adds a player lock to prevent accidental taps or swipes from interrupting playback.

## v1.2

- Adds **Change website** to the Options menu and website error screen.
- Saves the selected HTTPS address and opens it on subsequent launches.
- Adds a menu option to return to automatic Bingr domain selection.

## v1.1

- Replaces the launcher icon with the enhanced star-and-dot artwork.
- Adds launcher icon variants for adaptive and themed display.

## v1.0

- First Android APK, with live Bingr website content in a WebView.
- Checks the official domain directory, follows verified permanent redirects, and falls back to known Bingr addresses when available.
