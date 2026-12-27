# Smart Forwarder (Call Forwarding App)

An Android app that turns call forwarding on and off without going through the phone's settings. Listed on my CV as "Smart Forwarder".

## Features
- Enable forwarding to a number, disable it, and check the current status
- Uses the standard MMI codes (`*21*number#`, `##21#`, `*#21#`) through `TelephonyManager.sendUssdRequest`
- Validates the phone number (Israeli format) and asks for confirmation before enabling
- Shows the network's answer as a readable status
- Instructions popup on first launch
- Hebrew user interface

## Tech
Java, Android SDK, minimum Android 8.0 (API 26). Requires the `CALL_PHONE` permission.

## Running
Open the project in Android Studio and run it on a physical device with a SIM card. Whether the codes are supported depends on the mobile carrier.
