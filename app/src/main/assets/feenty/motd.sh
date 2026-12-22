#!/data/data/com.termux/files/usr/bin/bash
# Feenty welcome message. This file is yours: edit it, or run "touch ~/.hushlogin" to hide it.
B=$'\e[1;97m'; D=$'\e[90m'; O=$'\e[0m'
printf '%s\n' \
"" \
"  ${B}Feenty${O}  ${D}terminal for Android${O}" \
"" \
"  pkg search <name>    ${D}find a package${O}" \
"  pkg install <name>   ${D}install a package${O}" \
"  pkg upgrade          ${D}upgrade everything${O}" \
"" \
"  ${D}fdx works the same way as pkg.${O}" \
""
