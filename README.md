<p align="center">
  <img src="docs/icon.png" alt="" width="112">
</p>

<h1 align="center">KorgNote</h1>

<p align="center">
  The power of <a href="https://orgmode.org">Org mode</a> on your phone.<br>
  Text editing, agenda and calendar views.
</p>

<p align="center">
  <a href="https://github.com/jglouis/korgnote/releases/latest"><b>Download the Android app</b></a>
  <br>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/jglouis/korgnote"><img src="docs/obtainium-badge.png" alt="Get it on Obtainium" width="161"></a>
</p>

![KorgNote on a phone: a note with a table and tasks, then the agenda, the week and the month](docs/screenshots/overview.png)

## Features

In Emacs, Org Agenda turns the dates in your notes into a calendar. KorgNote brings that to your
phone: your notes are your calendar, and there is no separate one to keep in sync.

- **Notes and calendar, linked.** Tap a `SCHEDULED` or `DEADLINE` date to open that day in the
  calendar; tap a calendar entry to jump to its heading.
- **Fast.** Optimized syncing, indexing and searching of your notes, even on a large corpus.
- **Notifications.** A reminder before each timed entry, and an optional morning digest of the
  day's agenda.
- **Home-screen widgets** on Android: agenda and month.
- **Your files are the source of truth.** The app reads and writes plain `.org` files and nothing else.
- **Org Syntax support.** Headings, TODO keywords, priorities, tags, checkboxes, tables, drawers and
  code blocks.
- **Easy editing.** Tap a heading to edit it, with org syntax suggestions (TODO, timestamp, checkboxes, etc.).
- **Handle tasks.** Toggle TODO state by tapping the keyword in file view, to long press in
  agenda/calendar view.
- **Clocking.** Clock in and out as in Emacs: `CLOCK:` lines in `:LOGBOOK:`, totals against `:Effort:`.
- **Tables.** Edit them as a grid. `#+TBLFM` formulas are computed the same way as in Emacs.
- **Links.** `id:`, `file:`, `doi:`, headings, custom IDs and `#+LINK:` abbreviations, with backlinks.
  New notes and daily notes have org-roam ids.
- **Capture.** Share a link, selected text or a Google Maps place from any app to KorgNote, or pick
  an event from your phone's calendar, Google Calendar's included.
- **Search** by words and tags, save searches by name, and pin the notes you use most.
- **Works offline.** Take notes and schedule tasks anywhere; they sync when the app can reach your
  notes again. Reminders, the digest and the widgets come from the phone itself, so they work with
  no network.
- **Conflicts settled by you.** Handle merge conflicts within the app itself.
- **Themes.** Four looks besides the standard one, and your wallpaper's colours if you like: see
  [Themes](#themes).

### What it doesn't do

There are no plans to integrate the following for the moment. KorgNote will never be a perfect
replica of Emacs Org mode. That's not the goal. We won't for instance parse Elisp configs. This is
just not worth the effort.

- **Clock tables and column view.** `#+BEGIN: clocktable` blocks just shows as written.
- **Archiving.**
- **Agenda queries.** Search takes words, tags (with `#+TAGS:` groups), `todo:` and `priority:`.
  Org's match syntax (`+work-boss/NEXT`), property searches and custom agenda views are not there.
- **Diary dates.** `<%%(diary-float t 4 3)>` and other diary expressions don't appear in the agenda.
- **Some structure.** Multi-paragraph footnotes, inline tasks, and `#+STARTUP:` folding
  (`overview`, `content`).
- **Rich text.** Inline images, LaTeX rendering, radio targets, inline footnotes, citations and
  macros show as written. Footnote references can't be tapped.
- **Per-heading logging.** The `:LOGGING:` property, which changes logging for one subtree, isn't
  read; the file's `#+TODO:` and `#+STARTUP:` settings are.
- **Shared settings.** `#+SETUPFILE:`, `#+PROPERTY:` and property inheritance aren't read.
- **Your Emacs configuration.** KorgNote can't read it. Settings → *Org Mode settings* holds the four
  variables that matter most on a phone: `org-todo-keywords`, `org-log-done`,
  `org-deadline-warning-days` and `org-agenda-skip-deadline-prewarning-if-scheduled`.

Out of scope: running code blocks (Babel), export and publishing.

Feature by feature, what is supported and what is not: [Org mode support](docs/org-features.md).

## Get started

1. **Install the app.** On an Android phone (7.0 or later), open the
   [latest release](https://github.com/jglouis/korgnote/releases/latest), download
   `korgnote-X.Y.Z.apk` and open it. Allow your browser to install apps when Android asks.

   Or use [Obtainium](https://github.com/ImranR98/Obtainium): tap the badge above on the phone, or
   in Obtainium tap **Add app** and enter `https://github.com/jglouis/korgnote`.
2. **Open it and choose where your notes are.** There are three ways:

|  | [A folder on the phone](#a-folder-on-the-phone) | [A WebDAV server](#a-webdav-server-experimental) (experimental) | [Your computer, with the KorgNote server](#your-computer-with-the-korgnote-server) |
|---|---|---|---|
| **Pick it if** | you want to try the app, or already sync a folder | you have Nextcloud, a NAS or a hosting service | your notes live on your computer |
| **You need** | nothing else | the server's address, a user name and a password | Docker on the computer, and the phone on its Wi-Fi or a VPN |
| **If a note is edited on two devices** | the syncing app keeps a conflict copy | notes are merged | notes are merged |

All three work offline, and you can change your mind later in **Settings → Change where notes
are**.

### A folder on the phone

Choose **A folder on this device** and pick the folder your `.org` files are in, or an empty one.

- On Android, keep it in sync with Syncthing, or with Dropbox and others through an app like
  FolderSync.
- On an iPhone, the folder can be in iCloud Drive, or in Dropbox and other apps that show in Files.
- Alternatively, you can just keep the notes on your phone.

### A WebDAV server (experimental)

1. On the server, make a folder for your notes, or use the one they are in.
2. In the app, choose **A WebDAV server (experimental)** and fill in:

   | Field | What to enter |
   |---|---|
   | Folder address | The folder's WebDAV address, starting with `https://`. On Nextcloud: `https://your.cloud/remote.php/dav/files/USER/notes`. The start of it is under **Files → Files settings → WebDAV**; add your folder's name. |
   | User name | Your user name on the server. |
   | Password | An app password, if the server offers them. On Nextcloud: **Personal settings → Security → Devices & sessions → Create new app password**. |

3. Tap **Check the server**, then **Use this server**.

The check writes a hidden file, `.korgnote-check`, and deletes it again. It makes sure the server
refuses a write over a newer version of a file, which is what stops one device from overwriting
another's edit. A server that does not, such as `rclone serve webdav`, is refused.

Good to know:

- **Experimental:** tested with Nextcloud and Apache, not yet with NAS or hosting services. Please
  [report](https://github.com/jglouis/korgnote/issues) what works and what does not.
- **HTTPS only**, with a certificate the phone already trusts: not a self-signed one.
- **User name and password only** (Basic sign-in).
- The password is kept in the Android Keystore or the iPhone's Keychain. It won't appear in any backup.
- Changes made elsewhere show up within about 30 seconds while the app is open.

### Your computer, with the KorgNote server

The server runs on the computer that holds your notes folder, such as your laptop or desktop. It
has no database: the source of truth is always the `.org` files themselves. It is meant for a
private network, your home Wi-Fi or a VPN; see [On a server on the internet](#on-a-server-on-the-internet)
otherwise. The phone pairs with the server by QR code, and they talk over TLS. When the computer is
off or out of reach, the phone keeps working and syncs the next time it can reach it.

1. **Start the server.** Replace `~/notes` with your notes folder:

   ```shell
   mkdir -p ~/.korgnote-server
   docker run -d --name korgnote --restart unless-stopped \
     --user "$(id -u):$(id -g)" \
     -v ~/notes:/notes -v ~/.korgnote-server:/state \
     -p 8443:8443 -p 127.0.0.1:8080:8080 \
     ghcr.io/jglouis/korgnote-server:latest
   ```

   It works on Intel and ARM computers, runs as your user so new notes belong to you, and keeps its
   certificate and paired devices in `~/.korgnote-server`.

2. **Open <http://localhost:8080/devices>.** Under *Addresses the phone can reach this computer at*,
   enter this computer's address, for example `192.168.1.20` (run `ipconfig getifaddr en0` on a Mac,
   `hostname -I` on Linux), or its VPN address. Then click **Show a pairing code**.
3. **In the app,** choose **My computer, with the KorgNote server** and scan the code.
4. **Back on the Devices page,** the phone asks to pair: press **Allow**. Allow only a device you
   are pairing yourself, right then. A code alone pairs nothing, so another app on the phone that
   reads the QR code in KorgNote's place cannot pair with it.

The server also gives you the **web app**, at <http://localhost:8080/>, and the **desktop app**
(built from source, see [Development](#development)) on the same computer.

To give the address at startup rather than on the Devices page, add
`-e KORGNOTE_ADVERTISED_ADDRESSES=192.168.1.20` to the `docker run` command.

**If the computer moves to another network,** a laptop taken on holiday say, it has another
address there. In the app, open *Settings → Server → Change address* and type the new one; several
addresses, separated by commas, are tried in turn, so the one at home can stay. The pairing stays
as it is: nothing to scan or allow again. A VPN such as Tailscale, or a name such as
`my-laptop.local`, gives the computer one address that works everywhere.

**If the phone doesn't show an edit made on the computer,** open the Devices page. Under *Notes
folder* it says whether the server is watching your notes, and warns when it isn't. The details are
in the server's log: `docker logs korgnote`.

#### On a server on the internet

The best way is to keep the server off the internet: run it on your computer or on a machine at
home, and reach it from outside through a VPN such as Tailscale or WireGuard. The server is a
personal project and has not been hardened for the open internet. Behind a VPN, nobody else can
even reach it.

You can still run it on a machine with a public address, such as a VPS:

1. **Start it there** with the same `docker run` command, using the notes folder on that machine,
   and add the address the phone will use, a domain name or a public IP:
   `-e KORGNOTE_ADVERTISED_ADDRESSES=notes.example.com`. Open port 8443 in the firewall. Leave 8080
   bound to `127.0.0.1`, as it is in the command (see [Security](#security)).
2. **Pair from the command line.** The Devices page is on port 8080, which only that machine can
   reach, so ask it for a pairing code over SSH:

   ```shell
   ssh you@notes.example.com \
     'curl -s -X POST "http://localhost:8080/api/local/pairing?addresses=notes.example.com"'
   ```

   This prints the QR code in the terminal, with a `korgnote://pair` link under it. Within 10
   minutes, scan the code in the app, or paste the link there. The code works only once, and the
   phone waits for you to press **Allow** on the Devices page, which you reach through the SSH
   tunnel below.

   To list or revoke devices, open the Devices page through an SSH tunnel:

   ```shell
   ssh -L 8080:localhost:8080 you@notes.example.com
   ```

   Then open <http://localhost:8080/devices> on your own computer.

**Do not put it behind a reverse proxy.** The app connects to the server over TLS itself, and it
accepts the server's own certificate and no other: it learns that certificate's fingerprint from the
QR code. A reverse proxy that handles TLS, such as nginx, Caddy, Traefik or Cloudflare, shows the app
its own certificate instead, so the app refuses to connect. The server needs no Let's Encrypt
certificate either. Forwarding the port without decrypting it is fine, for example with your router's
port forwarding or a proxy in TCP passthrough mode.

## Updating

- **The app:** download the new APK from the [release page](https://github.com/jglouis/korgnote/releases/latest)
  and install it over the old one, or let Obtainium do it. Your notes are kept.
- **The server:** get the new image, then run the same `docker run` command again:

  ```shell
  docker pull ghcr.io/jglouis/korgnote-server:latest
  docker rm -f korgnote
  ```

  Your notes and paired devices are kept. To stay on one version, use its number instead of
  `latest`, for example `ghcr.io/jglouis/korgnote-server:1.1.0`.

## Themes

The app looks as at the top of this page unless you choose otherwise, in **Settings → Appearance**.
There are four other themes. Each has its own bars, buttons, menus and dialogs, and draws your notes
and your calendar its own way; the choice is kept on the device. Every theme has a light and a dark
side: **Light or dark**, in the same place, says which, or leaves it to the system. The pictures
show each as it was first drawn.

**Terminal** — green on black in a monospaced font, your notes as Org writes them; ink on paper
when light.

![The Terminal theme: a note, the agenda, the week and the month, green on black](docs/screenshots/theme-terminal.png)

**Glass** — frosted panes floating over soft colour; smoked ones over deep colour when dark.

![The Glass theme: a note, the agenda, the week and the month, on frosted panes](docs/screenshots/theme-glass.png)

**Millennium** — blue title bars, tabs and a taskbar, after desktops around 2000; the same bars over
dark windows at night.

![The Millennium theme: a note, the agenda, the week and the month, in blue-framed windows](docs/screenshots/theme-millennium.png)

**Classic** — grey bevelled windows and buttons, after desktops of the 90s; charcoal ones when dark.

![The Classic theme: a note, the agenda, the week and the month, in grey bevelled windows](docs/screenshots/theme-classic.png)

On Android 12 and later, **Colours from the wallpaper** gives the standard theme the colours Android
picks from your wallpaper, and the other themes its accent. TODO keywords, tags and links keep their
own colours in every theme, so they read the same whatever the wallpaper.

## Security

**Sync is not a backup.** Sync gives every device the same notes, so a note you delete or empty on
one device is deleted or emptied on all of them. When a note is deleted, the KorgNote server moves it
to `.korgnote-trash/` in the notes folder instead of erasing it. But it keeps no older versions of a
note you edited. Back up the notes folder itself, with git, Time Machine, restic or the like.

The app's copy of the notes is left out of phone backups on purpose, so it does not move to a new
phone: there, choose where your notes are again and they sync.

**The server has two ports.**

- **8443 (HTTPS)** faces the network. On this port the server answers only sync requests, and only
  from a paired device's token. The one exception is pairing, which needs a one-time code and
  your **Allow** on the Devices page. A connection that has not shown a paired device's token within
  30 seconds is closed, and when too many such connections are open the oldest go first, so a
  stranger on the network cannot tie the port up or keep your phones out.
- **8080 (HTTP)**, unencrypted, is for this computer only: the web app, the desktop app and the
  Devices page. It has no password, so whoever can reach it can read and change every note, and pair
  a device of their own. That is why it listens on `127.0.0.1` only (the `-p 127.0.0.1:8080:8080`
  in the Docker command), and why the server refuses connections to it from anywhere but that
  computer. Never make it reachable from outside: do not publish it on the network, and do not
  forward it through a proxy or a tunnel other people can use. On a computer you share, every
  account on it can reach it.

**What goes over the network.**

- Between a device and the KorgNote server, everything goes over TLS on port 8443: the text and
  names of your notes, the device's token with every request, and the device's name when it pairs.
  The server makes its own certificate the first time it starts. The app accepts that certificate
  and no other, which it checks by the SHA-256 fingerprint in the QR code. So nobody between them can
  read or change what they send, even on public Wi-Fi.
- The pairing QR code, and the `korgnote://pair` link, hold the server's name, ID, addresses and
  port, its certificate's fingerprint, and a one-time code that lasts 10 minutes. Anyone who scans
  it within that time can pair, so show it only to the device you are pairing.
- With WebDAV, the app talks HTTPS to your WebDAV server and checks its certificate the way the
  phone checks any website's. It sends your user name and password with every request.
- Reminders, the morning digest and the widgets never use the network. The app sends nothing to
  anyone else: no analytics, no crash reports.

**Secrets, and where they are kept.**

| Secret | Where it is kept |
|---|---|
| A paired device's token, which identifies it to the server | On the phone, in the app's settings, sealed with a key that never leaves the Android Keystore. On an iPhone, in the Keychain, for this device only. If the settings are restored on another phone, the token cannot be opened there, and the app asks you to pair again. The desktop app seals it with a key in the system's keyring. The server keeps only a SHA-256 hash of each token, in `devices.json`. |
| The WebDAV password | Sealed with the same key in the Android Keystore, or in the iPhone's Keychain. |
| The server's TLS private key | In `tls.jks`, with its password in `tls.password`, in the server's state folder (`~/.korgnote-server`), readable by its owner only. Anyone who can read that folder can pretend to be your server: keep it private. If you delete it, the server makes a new certificate, and every device must pair again. |

**Notes on disk.** KorgNote does not encrypt your notes: they are plain `.org` files. On the
computer they are in your notes folder. On the phone they are in the app's private storage, which
other apps cannot read, and which any recent phone encrypts along with the rest of its storage.

**A lost phone.** Revoke it on the Devices page. Its token stops working at once, and the change
stream it has open is closed, but the copy of the notes already on it stays there.

## Status

| Platform | Status |
|---|---|
| Android | Used every day. The APK is on each [release](https://github.com/jglouis/korgnote/releases/latest). |
| Server | Used every day (macOS, Docker). The image is `ghcr.io/jglouis/korgnote-server`. |
| Desktop | Works, on the same computer as the server. Built from source. |
| Web | Works, on the same computer as the server. |
| iOS | Builds and passes tests; not much tested on a real iPhone. Built from source. |

There is no app store release yet.

## About

I keep my notes and tasks in Org files. On my phone, I tried Orgzly and Orgro, but they did not do
what I needed: one app where my notes and my calendar are the same thing, as they are in Emacs with
Org Agenda. This is a personal project that I use every day. Issues and pull requests are welcome,
but I make no promises about feature requests.

## How it's built

I started KorgNote by hand in 2025, to learn Compose Multiplatform. Since September 2026, most of
the code has been written with [Claude Code](https://claude.com/claude-code), an AI coding agent,
and it has rewritten much of the earlier code too. I decide what gets built, and I use it every day
on my own notes. The parser, sync and editor are covered by automated tests. Commits written with
Claude say so in a `Co-Authored-By` line.

I've been a professional Android developer for more than ten years. Working with Claude let me try
several designs quickly and end up with a tool I use every day, in the time I have outside my job.
I wouldn't have the time or energy for a fully hand-written project.

I know AI-written code is controversial, in open source and in the Emacs community especially, and
that for some people it's reason enough to pass on this project. That's a fair choice. If you do try
it, constructive feedback is welcome.

## License

KorgNote is licensed under the [GNU General Public License v3.0](LICENSE) or later.

The Terminal theme's font, [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono), is bundled
under the [SIL Open Font License 1.1](docs/licenses/JetBrainsMono-OFL.txt).

---

## Development

KorgNote is a [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
project with a Compose Multiplatform UI, and a sync server in Rust. Design notes are in [docs/](docs/README.md).

| Module | Contents |
|---|---|
| [shared/](shared/src) | Org parser, agenda and table formulas; the replica, `SyncEngine` and merge |
| [composeApp/](composeApp/src) | The app UI and the clients for the sync API and WebDAV, for all platforms |
| [androidApp/](androidApp) | Android app |
| [iosApp/](iosApp/iosApp) | iOS app (open in Xcode) |
| [server/](server) | Sync server, also serves the web app (Rust, built with Cargo, not Gradle) |

| To build | You need |
|---|---|
| The Android app | The Android SDK ([Android Studio](https://developer.android.com/studio) is the easiest way to get it) |
| The server | [Rust](https://rustup.rs), or Docker |
| The iOS app | A Mac with Xcode |
| The desktop app | JDK 25 |

On Windows, use `gradlew.bat` instead of `./gradlew`.

### Run it from your checkout

1. Start the server on the computer that has your notes:

   ```shell
   scripts/run-server-container.sh ~/notes                                 # with Docker, built from your checkout
   NOTES_DIR=~/notes cargo run --release --manifest-path server/Cargo.toml  # with Rust
   ```

2. Open <http://localhost:8080/devices> and click **Show a pairing code**.
3. Connect your phone by USB, with USB debugging turned on, and install the app:

   ```shell
   ./gradlew :androidApp:installDebug
   ```

   This installs *KorgNote Debug*, a separate app from the one on the release page.

4. Open the app, choose **My computer, with the KorgNote server**, and scan the code. Then press
   **Allow** on the Devices page when the phone asks.

To use the desktop app instead of a phone, run `./gradlew :composeApp:run` on the same computer as
the server. No pairing is needed.

### Android

```shell
./gradlew :androidApp:assembleDebug
```

The debug build installs as a separate app, *KorgNote Debug* (`com.korgnote.androidapp.debug`).

#### Release build

The signing key is stored in KeePassXC. The script asks for the database password, builds a signed
APK and prints the certificate's SHA-256:

```shell
scripts/release.sh ~/path/to/database.kdbx      # or set KORGNOTE_KDBX
adb -s <serial> install -r androidApp/build/outputs/apk/release/androidApp-release.apk
```

By default, the keystore is the attachment `korgnote-release.jks` on the entry *Korgnote keystore*.
The entry's username is the key alias and its password is the keystore password. To change this,
set `KORGNOTE_KDBX_ENTRY` and `KORGNOTE_KDBX_ATTACHMENT`. If the database also needs a key file, set
`KORGNOTE_KDBX_KEYFILE`.

#### Release build without KeePassXC

Create a keystore once, and keep it and its password safe. Every update must be signed with the
same key:

```shell
keytool -genkeypair -v -keystore ~/korgnote-release.jks -alias korgnote \
  -keyalg RSA -keysize 4096 -validity 10000
```

Then build, giving Gradle the keystore and its password:

```shell
read -rs "pw?Keystore password: "; echo      # in bash: read -rsp "Keystore password: " pw
ORG_GRADLE_PROJECT_KORGNOTE_STORE_FILE=~/korgnote-release.jks \
ORG_GRADLE_PROJECT_KORGNOTE_STORE_PASSWORD="$pw" \
ORG_GRADLE_PROJECT_KORGNOTE_KEY_ALIAS=korgnote \
ORG_GRADLE_PROJECT_KORGNOTE_KEY_PASSWORD="$pw" \
  ./gradlew :androidApp:assembleRelease --no-configuration-cache
```

The APK is at `androidApp/build/outputs/apk/release/androidApp-release.apk`. Keep
`--no-configuration-cache`, or Gradle saves the passwords in its cache. Without a keystore, the build
makes an unsigned APK that Android will not install.

An APK signed with a different key cannot update an installed app. You must uninstall it first,
which deletes the notes stored in the app, so sync before you do.

Each release needs a higher `versionCode` in `androidApp/build.gradle.kts`. `scripts/publish.sh`
raises it with the version; raise it yourself only when you build a release by hand, or before you
release with `current`.

To do all of a release in one go, use `scripts/publish.sh`. It raises the version (in the iOS
project too, though the iOS app is not released), runs the tests, builds the signed APK with
`scripts/release.sh`, commits and tags the new version, and pushes them. The tag makes GitHub build
the server's Docker image for amd64 and arm64. The script puts the APK on a draft GitHub release,
waits for the image, and then publishes the release. It shows you the plan, with the release notes,
before it changes anything:

```shell
scripts/publish.sh --dry-run minor ~/Passwords.kdbx   # see the plan, change nothing
scripts/publish.sh minor ~/Passwords.kdbx             # patch, minor, major, or a version like 1.4.0
scripts/publish.sh current ~/Passwords.kdbx           # the version is already raised by hand
```

Before a release, write what changed for the people using the app in `docs/releases/X.Y.Z.md`
(see [1.1.0](docs/releases/1.1.0.md)), one line per paragraph or item, since GitHub shows each line
break. The script uses it as the release notes; without it, the notes are the titles of the commits
since the last release.

Also write a short version, at most 500 characters, in
`fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`. With the description, icon and
screenshots beside it, this folder is the store listing, in the layout fastlane's `supply` uploads to
the Play Store.

`--no-push` stops before the push, `--draft` leaves the release a draft for you to publish,
`--no-wait` publishes it without waiting for the image, `--edit-notes` lets you edit the notes
first, and `--skip-tests` builds without running the tests. The script will not publish an APK
signed with a key other than the release key, which could not update the app. The release key is
the 1.0.0 one unless `KORGNOTE_CERT_SHA256` gives another certificate's SHA-256. If the image build fails, the release stays a draft and the script tells you how
to retry. It needs the GitHub CLI, logged in with `gh auth login`.

### iOS

Open [iosApp/](iosApp) in Xcode and run it.

### Web

Build the web app, then start the server. The server serves it at <http://localhost:8080/>.

```shell
./gradlew :composeApp:wasmJsBrowserDistribution
```

### Server

[Run it from your checkout](#run-it-from-your-checkout) starts it. What its two ports are for is under
[Security](#security), and where it keeps its certificate and paired devices under
[Your computer, with the KorgNote server](#your-computer-with-the-korgnote-server). A device pairs on its
first start or later under **Settings → Pair with a computer**; `scripts/pair.sh` shows the same code as
the Devices page, in the terminal.

| Variable | Meaning |
|---|---|
| `NOTES_DIR` | Folder with your `.org` files. A `-Dnotes.dir=…` argument wins over it. Without either, the server uses `notes` in its working directory. With no such folder it serves an empty, read-only library, and says so in the log and on the Devices page. |
| `WASM_DIR` | Folder of the built web app. A `-Dwasm.dir=…` argument wins over it. Without either, the server looks in `composeApp/build/dist/wasmJs/` from the repository root or from `server/`. |
| `KORGNOTE_PORT` | HTTP port. Default: 8080. |
| `KORGNOTE_HTTP_HOST` | Address the HTTP port listens on. Default: `127.0.0.1`. |
| `KORGNOTE_HTTPS_PORT` | HTTPS port for paired devices. Default: 8443. |
| `KORGNOTE_ADVERTISED_PORT` | HTTPS port put in pairing codes, if different from the real one. |
| `KORGNOTE_ADVERTISED_ADDRESSES` | Addresses put in pairing codes, separated by commas. Found automatically outside Docker. |
| `KORGNOTE_SERVER_NAME` | Name shown to paired devices. |
| `KORGNOTE_STATE_DIR` | Where the certificate and devices are stored. Default: `~/.korgnote-server`. |
| `KORGNOTE_DISABLE_WEB` | Set to `1` to not serve the web app. |
| `KORGNOTE_REQUIRE_NOTES_DIR` | Set to `1` to stop if `NOTES_DIR` is missing or not writable. |

#### Docker

```shell
scripts/run-server-container.sh ~/notes     # add -d to run in the background
```

The script saves the notes folder in `.env` and passes your computer's name and addresses to the
container. Port 8443 is open to the network; port 8080 is only open on `127.0.0.1`. The container
stops if the notes folder is missing, and runs as your user so new notes belong to you. To change
the ports, set `KORGNOTE_HOST_PORT` and `KORGNOTE_HTTPS_HOST_PORT`.

The script builds the image from your checkout. Each release also publishes one, for amd64 and
arm64, at `ghcr.io/jglouis/korgnote-server` (tagged `latest`, and by version, such as `1.1.0`); see
[Your computer, with the KorgNote server](#your-computer-with-the-korgnote-server) to run it.

Changes you make to the notes on the computer, for example in Emacs, show up in the app right away.

### WebDAV test servers

`scripts/webdav-test-servers.sh` starts the servers the WebDAV sync is tested against, in Docker:
Apache, rclone and Nextcloud. It prints the line that runs the tests against them:

```shell
eval "$(scripts/webdav-test-servers.sh)"
./gradlew :composeApp:jvmTest --tests '*WebDavServersTest*'
scripts/webdav-test-servers.sh stop
```

### Tests

Run all tests:

```shell
./gradlew allTests --continue
cargo test --manifest-path server/Cargo.toml
```

Run one part only:

```shell
./gradlew :shared:jvmTest
./gradlew :composeApp:jvmTest
./gradlew :shared:iosSimulatorArm64Test
./gradlew :shared:wasmJsTest
cargo test --manifest-path server/Cargo.toml --test store
```

Reports are in `<module>/build/reports/tests/`.

The app's own sync code against the real server, as CI runs it:

```shell
cargo build --release --manifest-path server/Cargo.toml
KORGNOTE_SERVER_UNDER_TEST=server/target/release/korgnote-server ./gradlew :composeApp:jvmTest --tests '*ExternalServerSyncTest*'
```

To run tests again even if nothing changed:

```shell
./gradlew :shared:jvmTest --rerun                                        # one task
./gradlew cleanAllTests allTests --no-build-cache --continue             # all tests
```

On macOS, the iOS tests need the full Xcode. If they fail with `unable to find utility "simctl"`,
run:

```shell
sudo xcode-select -s /Applications/Xcode.app/Contents/Developer
```
