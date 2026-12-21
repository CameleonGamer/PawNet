# PawNet
A fresh and 100% easy customisable open source browser made with little paws

PawNet is built on the [Chromium Embedded Framework (CEF)](https://bitbucket.org/chromiumembedded/cef):
the rendering engine is Chromium, and PawNet provides the window, the address bar and the tabs.

## Status

Early prototype:

- [x] A main window that loads a page
- [x] Tabs (open, switch, close) and an address bar (URLs, bare hosts and search)
- [x] Fullscreen requested by web pages
- [x] Confirmation of unsaved pages (`beforeunload`) when closing the window
- [x] Configuration file (home page, search engine, colors)
- [x] Home page (`pawnet://home`): search, shortcuts and background, from the configuration
- [x] App icon (paw), in the window and on the home page
- [x] Settings page (`pawnet://settings`): every setting, saved to the configuration file and applied to open home pages
- [x] Downloads: saved to `~/Downloads` without asking, shown in the toolbar
- [x] Download list with progress (`pawnet://downloads`, opened from the toolbar button)
- [x] History (`pawnet://history`): search and clear, can be turned off in the settings
- [x] Paw details: faint paw prints behind internal pages and a paw cursor, can be turned off
- [x] Fox mascot on the home page and in empty lists, can be turned off
- [x] Internal pages share a sidebar (Home, Bookmarks, History, Downloads, Settings)
- [x] Back, forward and reload buttons, and keyboard shortcuts (see below)
- [x] Find in page (Ctrl+F) and page zoom
- [x] Private tabs: cookies and storage kept in memory only, never recorded in history or the session
- [x] Reopen closed tabs (Ctrl+Shift+T), restore the last session at startup (optional)
- [x] Developer tools (F12)
- [x] Dark browser theme by default; text, fields and buttons follow the toolbar colour, with Dark and Light presets in the settings
- [x] Bookmarks: a star in the toolbar adds or removes the current page; `pawnet://bookmarks` lists and removes them
- [ ] Packaging

Known limitations of the prototype:

- Closing a single tab with the `x` button does not show the page's `beforeunload` prompt.
- The tab strip does not scroll: with many tabs, the rightmost ones are clipped.
- The download list only covers the current session, and downloads cannot be cancelled from it yet.
- After a settings save with an error, the address shows `pawnet://settings/save`; reloading that page submits the form again.

## Keyboard shortcuts

| Keys                      | Action                         |
|---------------------------|--------------------------------|
| Ctrl+T / Ctrl+W           | New tab / close tab            |
| Ctrl+Shift+T              | Reopen the last closed tab     |
| Ctrl+Shift+N              | New private tab                |
| Ctrl+Tab / Ctrl+Shift+Tab | Next / previous tab            |
| Ctrl+L                    | Focus the address bar          |
| Alt+Left / Alt+Right      | Back / forward                 |
| Ctrl+R or F5              | Reload                         |
| Ctrl+F, Enter, Shift+Enter, Esc | Find, next, previous, close |
| Ctrl+= / Ctrl+- / Ctrl+0  | Zoom in / out / reset          |
| F12                       | Developer tools                |

## Icon

The app icon lives in `assets/pawnet-256.png`. It is drawn by `tools/make_icon.py`, which needs
only Python 3, and copied next to the executable at build time. The same paw is used on the home page.

```sh
python3 tools/make_icon.py assets/pawnet-256.png
```

## Building (Linux x64)

1. Download a **stable** CEF binary distribution for Linux 64-bit from
   <https://cef-builds.spotifycdn.com/index.html> and unpack it, for example to `~/cef/sdk`.
2. Install the build dependencies (Debian/Ubuntu):

   ```sh
   sudo apt-get install build-essential cmake libgtk-3-dev libnss3-dev libasound2-dev \
     libxss-dev libxtst-dev libgbm-dev libdrm-dev
   ```

3. Configure and build:

   ```sh
   cmake -S . -B build -DCEF_ROOT=$HOME/cef/sdk -DCMAKE_BUILD_TYPE=Release
   cmake --build build -j"$(nproc)"
   ```

The first build also compiles CEF's C++ wrapper and takes a while.

## Configuration

PawNet reads `$XDG_CONFIG_HOME/pawnet/config` (or `~/.config/pawnet/config`) at startup.
Bookmarks and history are stored in `bookmarks.json` and `history.json` in the same folder.
History keeps the newest 2000 visits of web pages (internal pages and files are not recorded).

The same settings can be edited on the `pawnet://settings` page, which writes this file. Comments and
unknown lines in the file are kept when it is saved.
Each line is `key = value`; lines starting with `#` are comments. Missing keys keep their defaults,
and unknown or invalid lines are reported on stderr and skipped.

| Key                  | Default                       | Meaning                                    |
|----------------------|-------------------------------|--------------------------------------------|
| `home_page`          | `pawnet://home`               | Page opened in the first tab and by `+`    |
| `search_url`         | `https://duckduckgo.com/?q=`  | Search query is appended to this address   |
| `home_background`    | `#16181D`                     | Any CSS background for the home page       |
| `accent_color`       | `#FF7F62`                     | `#RRGGBB` accent: logo, focus ring, badges |
| `home_layout`        | `centered`                    | `centered` or `top`                        |
| `home_greeting`      | `on`                          | `on` or `off`: greeting and clock          |
| `paw_details`        | `on`                          | `on` or `off`: paw prints and paw cursor   |
| `mascot`             | `on`                          | `on` or `off`: the fox mascot              |
| `history`            | `on`                          | `on` or `off`: record visited pages        |
| `restore_session`    | `off`                         | `on`: reopen the last tabs at startup      |
| `shortcut`           | Wikipedia and GitHub          | `Name \| https://address`, one per line    |
| `toolbar_color`      | `#1F1B22`                     | Background of the toolbar and tab strip    |
| `active_tab_color`   | `#F4EEE8`                     | Text color of the active tab               |
| `inactive_tab_color` | `#A89F99`                     | Text color of the other tabs               |

The first `shortcut` line replaces the default shortcuts. `shortcut =` with no value leaves none.

Example:

```
home_page = pawnet://home
home_background = linear-gradient(160deg, #1B2A3A, #101318)
accent_color = #7FD1AE
home_layout = top
home_greeting = on
shortcut = Wikipedia | https://www.wikipedia.org/
shortcut = Mail & chat | https://mail.example.org/
search_url = https://example.org/search?q=
toolbar_color = #CCE5FF
```

## Running

```sh
./build/pawnet                      # opens the default start page
./build/pawnet --url=about:blank    # opens a given address instead
```

The CEF binaries are copied next to the executable during the build, so `build/` is self-contained.
The CEF sandbox is disabled by default. Enable it with `-DUSE_SANDBOX=ON`, which also needs
`chrome-sandbox` to be owned by root with the SUID bit set (the build does this).
