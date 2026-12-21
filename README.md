# Feenty

A cyberpunk-styled Android terminal built on [Termux](https://github.com/termux/termux-app).

![Design preview](docs/preview.png)

*The picture is a design mock-up, not a screenshot.*

## What is different from Termux

- Neon color scheme, synthwave backdrop, colored extra keys, drawer, dialogs and icon.
- Packages are managed with `fdx` (`fdx install git`). Typing `pkg` shows an error.
- Packages still come from the official Termux repositories.

## Install

Download an APK from [Releases](https://github.com/xinhailin/Feenty/releases). Most phones need `arm64-v8a`; use `universal` if unsure.

**Uninstall Termux first.** Feenty must keep the package name `com.termux`, because Termux packages are
compiled for that path. Uninstalling deletes Termux's files. To keep your home folder, run
`termux-setup-storage`, then `tar -czf /sdcard/termux-home.tar.gz -C $HOME .` (`termux-backup` alone does not include it).
Termux add-ons (Termux:API, Termux:Boot and others) do not work with Feenty, because they are signed with another key.

## Notes

- The `pkg` block applies to interactive bash, the default shell. Scripts that call `pkg` keep working.
- Builds are debug builds signed with Termux's public test key. Use a private key before sharing Feenty widely.

## Licence

GPL-3.0, like Termux. See [LICENSE](LICENSE) and [LICENSE.md](LICENSE.md) for the exceptions that apply to parts of the code.
Based on termux-app commit `e61a5be`. Feenty is not affiliated with or endorsed by the Termux project.
