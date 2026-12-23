# KidView playback and security audit

Reviewed the Python home server, web dashboard, Android player, Android parent controls and
in-app update paths. Tests ran on a separate local server with synthetic data and an Android
emulator. The 1.0.0 downloads remain available for comparison.

## Set up personal approvals

1. Update the home server and both Android apps. Open **Kids**, select the child's paired
   device, then open **Restrictions**. Each pairing has its own list. Repeat for a second
   tablet used by the same child.
2. Turn on **Only videos I approve**. The list starts empty. Add individual YouTube links
   under **Approved for** after reviewing them. The Parent app and dashboard can also add
   an individual suggestion from the child's Recommended tab before switching modes.
   All signed-in parents with management access can edit these lists.
3. Set **Allow offline after sync**. Choices are online only, 1 hour, 6 hours, 1 day
   (default), 3 days and 7 days. Use online only if the device should never play a
   downloaded copy without contacting the server.
4. Open KidView on unmetered home Wi-Fi. Check **Last policy sync** in Restrictions. Wait
   for **Up to date**, then check the tablet's Offline tab for the actual downloads.
   The sync status confirms that rules arrived. Downloads may still be in progress.

With personal approvals on, family Picks, channel subscriptions, searches and a sibling's
approvals cannot expand this list. The server automatically queues approved videos for
offline use when enabled. Downloads still depend on available storage, the source video
and the network. A heart, history entry or stored file grants no permission. The same
rules limit manual playback, queue transitions, preparation, media requests and file downloads.
The parent preview gives a reason for each suggestion. Removing the last approval leaves no videos.

Explicit video or channel blocks, age restrictions, live-stream exclusions and additional
child word, duration and Shorts limits still apply. As with family Picks, a personal approval
can override family keyword, length, Shorts and allowed-channel filters. Review the full video
before adding it. An approval identifies a YouTube video ID. It cannot detect later edits
to that video. Turning the switch off restores the regular family and child rules.

## Findings addressed

| Priority | Finding | Change |
| --- | --- | --- |
| High | A direct library file request lacked the restrictions used to build the device's list. | Listing, file access and local playback checks now use the same policy. Watching time gates downloads. The manifest stays available during a pause so a sync can remove blocked files. |
| High | Picks took precedence over explicit blocks and some per-child limits. | Enforce those restrictions before playback and recheck them after slow lookups. A content rule change clears stale queue choices and refreshes suggestions. |
| High | Buffered or downloaded playback could keep going after a parent paused watching. | The player checks at transitions, on returning to the foreground, at completion and every five seconds during playback. The server rechecks access between upstream media requests. |
| High | Devices could submit unlimited incorrect family codes. | The QR landing page and pairing endpoint share a per-client limit of five failed attempts in five minutes. This limit is local to the running server. |
| High | Session tokens appeared in image URLs and were accepted on unrelated routes. | Current clients send authorization headers. The thumbnail route also rejects query credentials. Changing a parent PIN invalidates that parent's other sessions. Local dashboard access requires a loopback client and host. |
| Medium | A device could carry pending offline history into another pairing. | Each new pairing gets its own report file. Uploads are serialized and only acknowledged batches leave the queue. Android backup and transfer rules exclude credentials and offline data. |
| Medium | Watching and schedule changes saved but could return an error. | Fixed all four state responses and tested saving, deleting, pausing and resuming. SQLite connections now close after each transaction. |
| Medium | Update checksums were optional. | Both Android apps and the built-in server updater verify a signed release manifest, a SHA-256 checksum and a download URL under the configured HTTPS site. Protect the signing key and the initial installation. |

Header use and throttling follow the [OWASP REST security guidance](https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html)
and [authentication guidance](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html).
Android backup exclusions follow the [Android backup configuration guide](https://developer.android.com/identity/data/autobackup).

## Playback results

The player keeps one ExoPlayer and a snapshot of the list that was opened. Duplicate video IDs
are removed. A window of up to 500 items around the selection limits the size of Android activity
data. Previous and Next stop at the ends. A thumbnail tap puts the selection after the current
video so Previous returns to the video just left. New recommendations require a tap to join the
queue. Offline queues stay on the device.

The [Media3 playback buffer](https://developer.android.com/reference/androidx/media3/exoplayer/DefaultLoadControl.Builder)
starts at 500 ms instead of the project's 1,000 ms default. Recovery after a stall still requires
2,000 ms. The server forwards available bytes, bounds the lookup caches and shares concurrent
lookups for the same video and quality. When autoplay is enabled, the player prepares just the
next stream lookup. Preparation sends no media to the device, records no watch and grants no
playback permission. Playback still respects upstream availability times.

| Local measurement | Observed result |
| --- | --- |
| First play requests with a simulated 1,200 ms lookup | 1,207 and 1,210 ms |
| Automatic play requests after preparation | 5.9 and 6.0 ms |
| Returning to the previous cached stream | 11 ms |

These are server response times for a controlled test of the lookup path. They do not measure
tap-to-first-frame latency on YouTube. Real results depend on the home computer, Wi-Fi, video
format and upstream delays. Check slow networks for extra stalls after the smaller initial buffer.

## Additional protections implemented

- Each pairing code expires in ten minutes and is consumed by one successful pairing.
  The manual code and QR code rotate together. The setup link authorizes pairing only.
- Parent sessions expire after seven inactive days or thirty total days. Inspect active
  sessions and sign out a device under **Security** on Home or in Parent Settings.
  Browser sessions use tab storage. An HTTPS address change requires a fresh browser sign-in. Creating
  the first parent enables local sign-in. Keep **Require parent sign-in on this computer**
  turned on. Removing the last parent is disabled.
- A paired tablet needs a current server-issued list of permitted download IDs and schedule.
  The player checks the deadline on transitions, resume and during playback. An empty,
  missing or expired grant prevents offline playback. A new pairing discards old grants.
  The app uses elapsed time during a boot and the device clock across reboots.
- Android and server update checks verify a signed release manifest against the public key
  packaged in the project, then verify the downloaded file checksum. Older releases are
  refused. Server requirements pin direct dependencies. Windows and Docker no longer
  upgrade yt-dlp on every launch. Refresh pins and rerun the tests before a release.
- Non-Latin text is preserved when checking blocked words. The server rechecks permissions
  after slow lookups. Last-minute changes can suppress a pending result.

Session limits are KidView defaults. See the [OWASP session guidance](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html)
for background on idle and absolute timeouts.

## HTTPS setup

KidView supports direct HTTPS with a certificate chain trusted by the device and a matching
hostname. Keep the server private. Configure these three environment variables for the server
process and restart it. Use paths inside the container for Docker and mount certificates
read-only. For a Windows tray installation, supply the variables to the tray process.

| Setting | Example |
| --- | --- |
| KIDVIEW_HTTPS_ORIGIN | https://kidview.example.org:8765 |
| KIDVIEW_TLS_CERT | C:/KidView/tls/fullchain.pem |
| KIDVIEW_TLS_KEY | C:/KidView/tls/privkey.pem |

The example hostname must be replaced with your own name resolving to the private server.
The default listening port is 8765. Set KIDVIEW_PORT if necessary. The server refuses partial
TLS configuration. With all three set, the listener uses TLS and the QR codes use the HTTPS
origin. The Android clients use normal hostname and certificate validation as described in
[Android's network security guidance](https://developer.android.com/privacy-and-security/security-ssl).
Keep the private key outside the project and the web root.

Open the HTTPS dashboard at the configured origin followed by /admin. For a new account,
the initial setup code is in the server log or the Windows tray's **First parent setup code**
menu. Change any PIN previously used on an untrusted connection.

### Upgrade existing HTTP pairings

1. Back up the data directory. Keep it mounted when updating the server. Give HTTPS a new
   port such as 8766 in both `KIDVIEW_PORT` and `KIDVIEW_HTTPS_ORIGIN`.
2. Set `KIDVIEW_MIGRATION_PORT` to the original HTTP port, usually 8765. Publish both
   ports on the private network at the original address. If the hostname only resolves on
   a VPN, set `KIDVIEW_LAN_IP` to the server's home IPv4 address for Android's fallback.
   The old listener offers address discovery and a dashboard redirect. APIs require HTTPS.
3. Install both Android updates over the existing apps. Open each on its usual network.
   The app checks proof of the saved pairing before changing its address. Keep the old
   listener until all devices have switched. Sign into Parent again if its session expired.
4. Check the device list, restrictions and last sync before handing a tablet back. Avoid
   clearing app data or creating replacement pairings. A new pairing gets a new device ID.

## Remaining limitations and release checks

- Without a certificate and hostname, the existing LAN listener still uses HTTP. Anyone able
  to observe that traffic may read credentials. Avoid public exposure and untrusted networks.
- A disconnected device cannot receive a new approval, block, pause or sign-out until it
  reconnects. Previously granted access can last until the offline deadline. Device management
  should restrict clock changes, clearing app data and installing alternate players. This app
  cannot control other apps, a rooted device or deliberate clock changes across boots.
- Releases before 1.1.0 predate these changes. Upgrading from an older version requires a
  trusted initial install. Earlier clients do not verify the new manifest signature or enforce
  offline expiry. The signing key and the initial installer distribution still need protection.
- Further checks include upgrades on physical tablets and Windows installations, real
  streams and prolonged network loss. Measure first-frame latency and
  stalls under typical household Wi-Fi conditions.

## Verification

- 26 isolated server tests and 10 Android unit tests passed. Both signed APKs built.
  Android lint reported zero errors, 36 warnings in the kids' app and 16 in Parent.
- The signed 1.1.0 apps installed over their 1.0.0 counterparts on an Android emulator.
  Both reconnected over trusted HTTPS with their original pairing or parent session.
- The emulator played local streams and downloads, navigated the queue, canceled autoplay,
  opened a suggestion and honored a late parent pause.
- In a second test, only one of four synthetic videos was approved. The tablet downloaded it,
  opened it offline after a cold start, stopped it when a withdrawal arrived on reconnect,
  and removed the video and thumbnail. The dashboard showed the next approval pending sync.
- A separate test build trusted a temporary local certificate and test signing key. Both apps
  prompted for the signed newer version. The kids' app checked again after Later and ignored
  a modified manifest. HTTPS pairing, thumbnails and a download succeeded. No production
  signing key, system trust setting or published release was changed.
- The dashboard JavaScript syntax check passed. Python dependency checks and pip-audit
  found no known advisories in the tested environment. Installed versions on other servers
  may differ.

Run the checks from the project folder with the server requirements, pip-audit, JDK and Android SDK installed.

```powershell
python -m unittest discover -s server/tests -v
python -m pip_audit --local
Set-Location android
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :parent:assembleDebug :app:lintDebug :parent:lintDebug
```
