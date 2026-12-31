#!/data/data/com.termux/files/usr/bin/bash
# Feenty welcome message. This file is yours: edit it, or run "touch ~/.hushlogin" to hide it.
style=dusk
[ -r "$HOME/.termux/feenty-style" ] && read -r style < "$HOME/.termux/feenty-style"
case $style in
	contour) rgb='219;192;140' ;;
	silk)    rgb='143;224;210' ;;
	*)       rgb='242;180;140' ;;
esac
# A is the accent as text color, S fills a whole cell with it
A=$'\e[38;2;'"${rgb}m" S=$'\e[48;2;'"${rgb}m"
[ -s "$HOME/.termux/colors.properties" ] && A=$'\e[33m' S=$'\e[43m'
B=$'\e[1;97m'; D=$'\e[90m'; O=$'\e[0m'
printf '%s\n' \
"" \
"  ${S} ${O}${A}▀▀▀${O}  ${B}Feenty${O}" \
"  ${S} ${O}${A}▀▀${O}   ${D}terminal for Android${O}" \
"  ${A}▀${O}" \
"  ${A}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${O}" \
"" \
"  pkg search <name>    ${D}find a package${O}" \
"  pkg install <name>   ${D}install a package${O}" \
"  pkg upgrade          ${D}upgrade everything${O}" \
"" \
"  fdx visual           ${D}change the look${O}" \
"  fdx start off        ${D}no mirror menu at start${O}" \
""
