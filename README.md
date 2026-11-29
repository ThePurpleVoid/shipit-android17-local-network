# Printer Finder: Android 17 local network demo

A small printer-discovery app that shows what happens to LAN code when
an app raises `targetSdk` to 37 (Android 17).

## What breaks

The Android docs say local network protections are enforced for apps
that target Android 17 (API 37) or higher. Until now, the `INTERNET`
permission was enough to reach devices on the LAN. Once you target 37,
traffic to and from local network addresses needs the runtime permission
`android.permission.ACCESS_LOCAL_NETWORK`. That covers TCP, UDP unicast,
multicast and broadcast, mDNS and SSDP.
Source: https://developer.android.com/privacy-and-security/local-network-permission

The docs describe how a missing permission shows up:

- TCP connections "typically result in a timeout error".
- UDP traffic and general permission denials "typically result in an
  EPERM error code".

The app makes the two calls a printer or scanner app makes:

1. **Find printers**: sends an SSDP `M-SEARCH` to the multicast group
   `239.255.255.250:1900` (`LocalNetworkProbe.discoverPrinters`).
2. **Connect to printer**: opens TCP to port 9100 (raw printing) on the
   default gateway of the active network
   (`LocalNetworkProbe.connectToPrinter`).

The result card shows the exception class and message exactly as the
platform returns them, plus how long the call took on that run.

## Flavors

| Flavor | applicationId | Manifest | Runtime check |
|---|---|---|---|
| `broken` | `dev.shipit.android17localnetwork.broken` | `INTERNET` only | none |
| `fixed` | `dev.shipit.android17localnetwork.fixed` | adds `ACCESS_LOCAL_NETWORK` | requests it before LAN calls |

Both target SDK 37. Shared code lives in `app/src/main`. The flavor
differences are `app/src/*/java/dev/shipit/demo/Variant.kt` and
`app/src/fixed/AndroidManifest.xml`.

## Build

```
./gradlew assembleBrokenDebug assembleFixedDebug
```

## Reproduce the break

Use an Android 17 (API 37) emulator or device connected to Wi-Fi or
Ethernet.

```
adb install -r app/build/outputs/apk/broken/debug/app-broken-debug.apk
adb shell am start -n dev.shipit.android17localnetwork.broken/dev.shipit.demo.MainActivity
```

Tap **Find printers**, then **Connect to printer**. Both calls should
fail: per the docs, the UDP send with EPERM and the TCP connect with a
timeout.

## Run the fix

```
adb install -r app/build/outputs/apk/fixed/debug/app-fixed-debug.apk
adb shell am start -n dev.shipit.android17localnetwork.fixed/dev.shipit.demo.MainActivity
```

Tap **Find printers**. The app requests `ACCESS_LOCAL_NETWORK` and the
real system permission dialog appears. Allow it, then tap
**Find printers** again. The send succeeds and the card shows how many
devices answered within 5 seconds. On an emulator that is usually zero,
because nothing on the virtual LAN speaks SSDP.

To run the denied path again, revoke the permission:

```
adb shell pm revoke dev.shipit.android17localnetwork.fixed android.permission.ACCESS_LOCAL_NETWORK
```

### Pointing at a real printer port

Nothing listens on port 9100 at the emulator's virtual gateway, so the
fixed flavor's TCP call reaches the gateway and then fails. That is
expected. To target another LAN host, pass an IP literal:

```
adb shell am start -n dev.shipit.android17localnetwork.fixed/dev.shipit.demo.MainActivity --es printerHost 192.168.1.50
```

## Other ways to fix it

The docs also describe ways to avoid the broad permission, for example
`NsdManager` with `DiscoveryRequest.FLAG_SHOW_PICKER`. That lets the user
pick a single service, and the app can connect to it without
`ACCESS_LOCAL_NETWORK`. This demo does not implement the picker.
On managed devices, an admin can pre-grant the permission with
`DevicePolicyManager.setPermissionGrantState()`.
