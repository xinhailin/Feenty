#!/data/data/com.termux/files/usr/bin/bash
# Feenty welcome message. This file is yours: edit it, or run "touch ~/.hushlogin" to hide it.
style=quest
[ -r "$HOME/.termux/feenty-style" ] && read -r style < "$HOME/.termux/feenty-style"
case $style in
	dusk)    rgb='242;180;140' ;;
	contour) rgb='219;192;140' ;;
	silk)    rgb='143;224;210' ;;
	pixel)   rgb='255;209;102' ;;
	*)       style=quest rgb='240;202;116' ;;
esac
# A is the accent as text color, S fills a whole cell with it
A=$'\e[38;2;'"${rgb}m" S=$'\e[48;2;'"${rgb}m"
[ -s "$HOME/.termux/colors.properties" ] && A=$'\e[33m' S=$'\e[43m'
B=$'\e[1;97m'; D=$'\e[90m'; O=$'\e[0m'

xp=/data/data/com.termux/files/usr/etc/feenty/xp.sh
# The game looks, Quest and Pixel, show the level
if { [ "$style" = quest ] || [ "$style" = pixel ]; } && [ -r "$xp" ]; then
	. "$xp"
	__feenty_load_xp
	printf '%s\n' "" "  ${A}◆ ${B}Feenty${O}  ${D}adventurer${O}  ${A}Lv ${__feenty_level}${O}"
	printf '  '
	__feenty_xp_bar "$A" "$D" "$O"
else
	printf '%s\n' \
	"" \
	"  ${S} ${O}${A}▀▀▀${O}  ${B}Feenty${O}" \
	"  ${S} ${O}${A}▀▀${O}   ${D}terminal for Android${O}" \
	"  ${A}▀${O}" \
	"  ${A}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${O}"
fi
printf '%s\n' \
"" \
"  pkg search <name>    ${D}find a package${O}" \
"  pkg install <name>   ${D}install a package${O}" \
"  pkg upgrade          ${D}upgrade everything${O}" \
"" \
"  fdx visual           ${D}change the look${O}" \
"  fdx xp               ${D}your level${O}" \
"  fdx start off        ${D}no menu at start${O}" \
""
