#!/data/data/com.termux/files/usr/bin/bash
# Feenty welcome message. This file is yours: edit it, or run "touch ~/.hushlogin" to hide it.
style=dusk
[ -r "$HOME/.termux/feenty-style" ] && read -r style < "$HOME/.termux/feenty-style"
case $style in
	contour) A=$'\e[38;2;219;192;140m' ;;
	silk)    A=$'\e[38;2;143;224;210m' ;;
	*)       A=$'\e[38;2;242;180;140m' ;;
esac
[ -s "$HOME/.termux/colors.properties" ] && A=$'\e[33m'
B=$'\e[1;97m'; D=$'\e[90m'; O=$'\e[0m'
printf '%s\n' \
"" \
"  ${A}█▀▀▀${O}  ${B}Feenty${O}" \
"  ${A}█▀▀${O}   ${D}terminal for Android${O}" \
"  ${A}▀${O}" \
"  ${A}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${O}" \
"" \
"  pkg search <name>    ${D}find a package${O}" \
"  pkg install <name>   ${D}install a package${O}" \
"  pkg upgrade          ${D}upgrade everything${O}" \
"" \
"  fdx visual           ${D}change the look${O}" \
""
