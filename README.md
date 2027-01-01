# Feenty

An Android terminal that feels like a game, built on [Termux](https://github.com/termux/termux-app).

| Quest | Pixel | Level and XP | Mirror menu at opening |
|:---:|:---:|:---:|:---:|
| ![Quest style](docs/quest.png) | ![Pixel style](docs/pixel.png) | ![Level and experience points](docs/quest-xp.png) | ![termux-change-repo](docs/mirror-menu.png) |

| Dusk | Contour | Silk | `fdx visual` |
|:---:|:---:|:---:|:---:|
| ![Dusk style](docs/dusk.png) | ![Contour style](docs/contour.png) | ![Silk style](docs/silk.png) | ![Style menu](docs/visual.png) |

*Screenshots from the Android 11 emulator test.*

## What is different from Termux

- The Quest look: a moonlit kingdom with gold framed keys and an arrow pad.
- The Pixel look: a live pixel world with an adventurer on the road, and square pixel keys.
- Levels and experience points for logging in and for installing or removing packages.
- Three more styles, each with its own artwork, colors and extra keys. JetBrains Mono, a new drawer and icon.
- `termux-change-repo` opens by itself every time you open the app.
- `pkg` works as in Termux. `fdx` is another name for the same command.
- Packages come from the official Termux repositories.

## Change the style

Type `fdx visual` and pick a number, or name the style directly:

| Command | Style |
|---|---|
| `fdx visual quest` | Moonlit kingdom with levels and XP (default) |
| `fdx visual dusk` | Sunset over mountain ridges |
| `fdx visual contour` | Fine map lines |
| `fdx visual silk` | Flowing ribbons of light |
| `fdx visual pixel` | Live pixel world with levels and XP |

`fdx vsal` works too. The choice is kept after closing the app. The artwork fades while there is text over it, and comes back after `clear`.

## Pixel

![The pixel world: an adventurer with a lantern walks past mountains and a castle under the moon](docs/pixel.gif)

The world moves a few frames a second while Feenty is on screen and stops when it is not. When the keyboard opens, the path moves up with it. It keeps still if animations are turned off in Android's settings. The pixel font on the keys is [Silkscreen](https://github.com/googlefonts/silkscreen).

## Level and XP

| What you do | XP |
|---|---|
| Log in: each new session, also when you open the app again after `exit` | 2 |
| Install a package | 1 |
| Uninstall a package | 1 |

Going from level 1 to 2 takes 10 XP, from 2 to 3 takes 20, and so on. Packages are counted from apt's history, so `pkg`, `fdx` and `apt` all count; the dependencies that come along and failed installs do not. `fdx xp` shows where you are. The level and the messages show in the Quest and Pixel styles; points also add up in the others.

## At every opening

Each time you open Feenty from its icon, including after `exit`, Back or Home, it runs `termux-change-repo`. It waits for an empty prompt, so a running program or a half typed line is left alone. Press Esc to close the menu.

| Command | What it does |
|---|---|
| `fdx start off` | Nothing runs when Feenty opens |
| `fdx start on` | `termux-change-repo` again |
| `fdx start <command>` | Run a command of your own |

## Install

Download an APK from [Releases](https://github.com/xinhailin/Feenty/releases). Most phones need `arm64-v8a`; use `universal` if unsure.

| What is on the phone now | What to do |
|---|---|
| An earlier Feenty, or Termux from GitHub | Install over it. Files are kept. |
| Termux from F-Droid or Google Play | Back up, uninstall Termux, then install Feenty. |

To back up your home folder before uninstalling, run `termux-setup-storage`, then
`tar -czf /sdcard/termux-home.tar.gz -C $HOME .`

If downloads are slow, run `termux-change-repo` and pick a mirror close to you.

## Termux add-ons

The add-ons **from GitHub** work with Feenty. The F-Droid and Google Play builds will not install next to it, because they are signed with other keys.

| Add-on | Also run in Feenty |
|---|---|
| [Termux:API](https://github.com/termux/termux-api/releases) | `pkg install termux-api` |
| [Termux:X11](https://github.com/termux/termux-x11/releases/tag/nightly) (use `sharedUid`) | `pkg install x11-repo`, then `pkg install termux-x11-nightly` |
| [Boot](https://github.com/termux/termux-boot/releases), [Widget](https://github.com/termux/termux-widget/releases), [Float](https://github.com/termux/termux-float/releases), [Styling](https://github.com/termux/termux-styling/releases), [Tasker](https://github.com/termux/termux-tasker/releases) | |

Add-on apps keep their own look. A font or color scheme chosen with Termux:Styling replaces Feenty's, and a scheme with another background color hides the artwork.

The emulator test installs all of these next to Feenty, and also exercises Termux:API and Termux:X11.

## Notes

- Builds are debug builds signed with Termux's public test key, like Termux's own GitHub builds. Only install APKs from a source you trust.

## Licence

GPL-3.0, like Termux. See [LICENSE](LICENSE) and [LICENSE.md](LICENSE.md) for the exceptions that apply to parts of the code.
JetBrains Mono and Silkscreen are included under the SIL Open Font License ([JetBrains Mono](app/src/main/assets/feenty/JetBrainsMono-OFL.txt), [Silkscreen](app/src/main/assets/feenty/Silkscreen-OFL.txt)).
Based on termux-app commit `e61a5be`. Feenty is not affiliated with or endorsed by the Termux project.
