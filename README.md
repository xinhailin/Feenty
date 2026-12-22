# Feenty

A calm, professional Android terminal built on [Termux](https://github.com/termux/termux-app).

| Dusk | Contour | Silk | `fdx visual` |
|:---:|:---:|:---:|:---:|
| ![Dusk style](docs/dusk.png) | ![Contour style](docs/contour.png) | ![Silk style](docs/silk.png) | ![Style menu](docs/visual.png) |

*Screenshots from the Android 11 emulator test.*

## What is different from Termux

- Three styles, each with its own artwork, colors and extra keys. JetBrains Mono, a new drawer and icon.
- `pkg` works as in Termux. `fdx` is another name for the same command.
- Packages come from the official Termux repositories.

## Change the style

Type `fdx visual` and pick a number, or name the style directly:

| Command | Style |
|---|---|
| `fdx visual dusk` | Sunset over mountain ridges (default) |
| `fdx visual contour` | Fine map lines |
| `fdx visual silk` | Flowing ribbons of light |

`fdx vsal` works too. The choice is kept after closing the app.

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
JetBrains Mono is included under the [SIL Open Font License](app/src/main/assets/feenty/JetBrainsMono-OFL.txt).
Based on termux-app commit `e61a5be`. Feenty is not affiliated with or endorsed by the Termux project.
