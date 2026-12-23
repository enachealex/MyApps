# KidView

A YouTube player for kids' Android tablets and phones that parents control, from a dashboard in
any browser or the KidView Parent app. Each family runs the KidView server on a computer in their
own home. Your website only hands out the downloads and announces new versions. It never sees
any family's rules, activity or videos.

```
 Kids' tablets / phones          A computer at each family's home          YouTube
 ┌──────────────────┐  Wi-Fi   ┌──────────────────────────────┐          ┌─────────┐
 │  KidView app     │ ───────▶ │  KidView server              │ ───────▶ │         │
 │                  │ ◀─────── │  applies the rules, streams   │ ◀─────── │         │
 └──────────────────┘          │  video, keeps the library     │          └─────────┘
 ┌──────────────────┐          │  dashboard in the browser     │
 │  KidView Parent  │ ───────▶ │                               │      Your website
 │  (parent phone)  │ ◀─────── └──────────────────────────────┘      ┌──────────────┐
 └──────────────────┘   apps and servers check latest.json ───────▶ │ downloads +  │
                                                                     │ latest.json  │
                                                                     └──────────────┘
```

## What's here

| Folder | What it is |
|---|---|
| `server/` | The server (Python, FastAPI, yt-dlp) and the dashboard (`admin.html`). `kidview_tray.py` is the Windows tray app. |
| `android/` | Both apps (Kotlin, Jetpack Compose): `app` is the kids' app, `parent` is KidView Parent. |
| `windows/` | The Windows installer (`Install KidView.cmd`) and uninstaller. |
| `docker/install.sh` | The Docker installer and updater families run on a home server, NAS or Raspberry Pi. |
| `site/index.html` | The download page and setup guide for families, filled in when you publish. |
| `downloads/` | What families download, published at https://myapps.thejumpvault.com/kidview/ by the MyApps site. Only the release scripts change it. |
| `scripts/` | `release.ps1` and `publish.ps1`, and `site.json` (the downloads address and how to publish). |
| `deploy/` | Notes for your own home server. Private: it's in `.gitignore`. |

## Running it while you work on it

- Server: double-click **Start KidView Server.bat** (Windows), or `python app.py` in `server/`.
  Dashboard at http://localhost:8765/admin.
- Apps: open `android/` in Android Studio, or `gradlew assembleRelease` there.

## Shipping a new version

See [RELEASING.md](RELEASING.md). In short: `.\scripts\release.ps1 1.1.0` builds everything and puts a
draft on your website that nobody is told about. Try it, then `.\scripts\publish.ps1 1.1.0` sends it to
every family, who each choose when to install it.

## What KidView does

- **Watching** on/off, with "allow for 30 minutes / 1 hour / 2 hours / until the schedule ends" during a schedule.
- **Schedules** when watching is off or only allowed, for every device or just some, enforced even offline.
- **Rules**: blocked topics (Roblox, scary games, brainrot memes, pranks), blocked words (tricks like
  "sk1bidi" are caught), **Filtered** (anything not blocked) or **Approved** (only allowed channels and
  Picks), allowed and blocked channels, blocked videos.
- **Personal approvals**. In **Kids → select a device → Restrictions**, turn on **Only videos
  I approve**. Paste reviewed video links into **Approved for**. An empty list allows nothing.
  Family Picks, approved channels and other children's approvals do not carry over.
- **Offline access** defaults to a day after sync. Select online only or a limit of up to
  seven days. Approved videos download on unmetered Wi-Fi. Check **Last policy sync** and
  the device's Offline tab before leaving home. Changes reach disconnected devices on reconnect.
- **Startup** checks for signed updates while loading Home, prefetching thumbnails and
  preparing the first available online lookup. A newer verified version offers Update or Later.
- **Activity** for 7 days by default (older is deleted), filterable by device, type, date and text.
- **Offline library**: channels and videos downloaded by the server and copied to devices on home Wi-Fi
  (the kids' **Offline** tab).
- **Kids' app**: Home, Saved and Offline tabs. Kids save videos with the heart in the player; Saved also
  has their **History**. Anything blocked since it was saved or watched drops out of both.
- **Playback queue**. Tap the picture to show Previous, Next and your position in the list.
  When a video finishes, **More to watch** slides up. Swipe sideways and tap a thumbnail to play it.
- **Autoplay** starts off. Switch it on under **Home → Watching** on the dashboard or
  **Settings → Kids' app** in KidView Parent. Override it for one device in **Kids → Restrictions**.
  The five-second countdown offers **Play now** and **Stop autoplay**. Picking a thumbnail cancels
  the countdown. Autoplay stops at the end of the queue.
- **Parent accounts** with PINs, and a log of who changed what.
- **Setup by QR code**, live refresh when rules change, and update prompts that the parent accepts.
- **On iPhone**, the dashboard installs as an app from Safari (Add to Home Screen), with tabs along the
  bottom like the Android parent app. It's served by each family's own server, so it updates with it.

## Good to know

- Update the server first, then both apps. Create a parent account and leave local sign-in enabled.
  Pairing codes work once and expire in ten minutes. Manage active sign-ins under **Security**.
- [Set up HTTPS and review offline behavior](AUDIT.md). Until configured, the server uses
  unencrypted HTTP on the home network. Keep it private.
- KidView uses [yt-dlp](https://github.com/yt-dlp/yt-dlp) for personal, at-home use.
  Its version is pinned in the server requirements. Test changes to the pin before publishing.
- Protect the signing key in android/signing and keep a secure backup. See [RELEASING.md](RELEASING.md).
