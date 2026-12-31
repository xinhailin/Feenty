#!/usr/bin/env bash
# Installs Feenty and the official Termux add-ons on a running emulator and exercises them.
set -uo pipefail
OUT=device-test-out
mkdir -p "$OUT/addons"
: > "$OUT/summary.txt"
failed=0

result() { # result <name> <exit code>
	local word=PASS
	[ "$2" -eq 0 ] || { word=FAIL; failed=1; }
	echo "$word  $1" | tee -a "$OUT/summary.txt"
}
in_app() { adb shell run-as com.termux "$@"; }
wait_for_file() { # wait_for_file <path relative to app data> <seconds>
	for ((i = 0; i < $2; i += 5)); do
		in_app ls "$1" >/dev/null 2>&1 && return 0
		sleep 5
	done
	return 1
}
shot() { sleep 2; adb exec-out screencap -p > "$OUT/$1.png"; }
type_line() {
	adb shell input text "$(printf '%s' "$1" | sed 's/ /%s/g')"
	adb shell input keyevent 66
}
xp() { in_app cat files/home/.termux/feenty-xp 2>/dev/null | tr -dc 0-9; }
launch() { adb shell am start -W -n com.termux/.app.TermuxActivity >/dev/null; }
tap_node() { # tap_node <attribute="value">
	adb shell uiautomator dump /sdcard/ui.xml >/dev/null && adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null
	local xy
	xy=$(python3 - "$OUT/ui.xml" "$1" <<'PY'
import html, re, sys
# The dump writes characters such as arrows as &#8593;
for node in map(html.unescape, re.findall(r'<node [^>]*>', open(sys.argv[1]).read())):
    if ' ' + sys.argv[2] in node:
        x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
	[ -n "$xy" ] && adb shell input tap $xy
}

adb shell cmd overlay enable com.android.internal.systemui.navbar.threebutton
adb shell settings put global hide_error_dialogs 1

APK=$(ls app/build/outputs/apk/debug/*x86_64.apk)
adb install "$APK"; result "install Feenty" $?

G=https://github.com/termux
for url in \
	"$G/termux-api/releases/download/v0.54.1/termux-api-app_v0.54.1+github.debug.apk" \
	"$G/termux-boot/releases/download/v0.8.1/termux-boot-app_v0.8.1+github.debug.apk" \
	"$G/termux-widget/releases/download/v0.15.0/termux-widget-app_v0.15.0+github.debug.apk" \
	"$G/termux-float/releases/download/v0.17.0/termux-float-app_v0.17.0+github.debug.apk" \
	"$G/termux-styling/releases/download/v0.32.1/termux-styling-app_v0.32.1+github.debug.apk" \
	"$G/termux-tasker/releases/download/v0.9.0/termux-tasker-app_v0.9.0+github.debug.apk" \
	"$G/termux-x11/releases/download/nightly/termux-x11-sharedUid-release.apk"; do
	file="$OUT/addons/${url##*/}"
	curl -fsSL -o "$file" "$url" && adb install "$file"
	result "install ${url##*/}" $?
done

launch
wait_for_file files/usr/bin/fdx 180; result "bootstrap installed" $?
sleep 8
shot 1-welcome

type_line "pkg install -y tree"
wait_for_file files/usr/bin/tree 420; result "typing pkg works" $?
sleep 8
shot 2-pkg
[ "$(xp)" -ge 50 ] 2>/dev/null; result "xp: installing a package earns it" $?
type_line "clear"
type_line "fdx install -y jq"
wait_for_file files/usr/bin/jq 300; result "typing fdx works" $?
sleep 8
shot 3-fdx
before=$(xp)
type_line "false"
sleep 2
adb shell input keyevent 66
sleep 2
[ "$(xp)" = "$before" ]; result "xp: none for a failed command or an empty line" $?
type_line "date"
sleep 3
[ "$(xp)" -eq $((before + 10)) ] 2>/dev/null; result "xp: a command that works earns 10" $?

# Add-on apps are opened once, as a user would, then the Termux side is exercised
adb shell monkey -p com.termux.api -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 3
adb shell monkey -p com.termux.x11 -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 3
launch
sleep 3
adb shell "run-as com.termux sh -c 'cat > files/home/t.sh'" < .github/device-test/inside.sh
type_line "clear"
type_line "bash t.sh"
for ((i = 0; i < 900; i += 10)); do
	in_app cat files/home/result.log 2>/dev/null | grep -q ALLDONE && break
	sleep 10
done
in_app cat files/home/result.log > "$OUT/result.log"
in_app cat files/home/x11.log > "$OUT/x11.log" 2>/dev/null
grep -q '=== rc=0 pkg upgrade' "$OUT/result.log"; result "pkg upgrade" $?
grep -q '=== rc=0 pkg install.*termux-x11-nightly' "$OUT/result.log"; result "install API and X11 packages" $?
grep -q '"percentage"' "$OUT/result.log"; result "Termux:API answers (battery status)" $?
grep -q 'name of display' "$OUT/result.log"; result "Termux:X11 accepts a client" $?
in_app grep -q feenty/shell.sh files/usr/etc/bash.bashrc; result "prompt hook kept after upgrade" $?

adb shell am start -W -n com.termux.x11/.MainActivity >/dev/null
sleep 8
shot 4-x11

adb shell am force-stop com.termux
launch
sleep 8
shot 5-home
tap_node 'text="ctrl"'; result "find ctrl key" $?
shot 6-ctrl-locked
tap_node 'text="ctrl"'
open_drawer() {
	adb shell input swipe 20 1000 900 1000 300
	sleep 2
}
open_drawer
tap_node 'resource-id="com.termux:id/new_session_button"'; result "new session from the drawer" $?
sleep 5
open_drawer
shot 7-drawer
tap_node 'resource-id="com.termux:id/settings_button"'; result "open settings" $?
shot 8-settings
adb shell input keyevent 4
sleep 2
adb shell input keyevent 4
launch
sleep 2
adb shell input swipe 900 2220 150 2220 250
shot 8b-text-input

# The arrow pad works: up brings the last command back
restart() { adb shell am force-stop com.termux; launch; sleep 8; }
# Kept in a script: the device's shell would act on a ">>" typed through adb
in_app sh -c "'echo \"echo pad >> pad.log\" > files/home/pad.sh'"
restart
type_line "bash pad.sh"
sleep 3
tap_node 'text="↑"'
sleep 1
adb shell input keyevent 66
sleep 3
[ "$(in_app cat files/home/pad.log | grep -c pad)" = 2 ]; result "up on the arrow pad recalls the command" $?

# The styles, switched from inside the terminal
style_is() { in_app grep -qx "$1" files/home/.termux/feenty-style; }
welcome() { type_line "clear"; type_line "bash .termux/motd.sh"; }

restart
type_line "clear"
type_line "fdx visual"
sleep 4
shot 10-visual-menu
type_line "3"
sleep 8
style_is contour; result "fdx visual menu switches to Contour" $?
welcome; shot 11-contour
type_line "fdx vsal silk"
sleep 8
style_is silk; result "fdx vsal switches to Silk" $?
welcome; shot 12-silk
restart; shot 12b-silk-after-restart
open_drawer; shot 13-silk-drawer
adb shell input keyevent 4
sleep 2
launch
type_line "fdx visual dusk"
sleep 8
style_is dusk; result "fdx visual dusk switches" $?
welcome; shot 14-dusk
type_line "fdx visual 1"
sleep 8
style_is quest; result "fdx visual 1 switches back to Quest" $?
welcome; shot 14b-quest
type_line "clear"
type_line "fdx xp"
shot 14c-quest-xp
type_line "ls /data/data/com.termux/files/usr/bin"
shot 14d-quest-full-of-text

# The artwork should stay put behind the soft keyboard, and fill a landscape screen
welcome
adb shell settings put secure show_ime_with_hard_keyboard 1
adb shell input tap 540 900
shot 15-quest-keyboard
adb shell settings put secure show_ime_with_hard_keyboard 0
restart
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
sleep 5
shot 16-quest-landscape
adb shell settings put system user_rotation 0
sleep 3

# termux-change-repo runs each time Feenty is opened from its icon
icon() { adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n com.termux/.app.TermuxActivity >/dev/null; }
menu_shown() { # menu_shown <seconds>
	for ((i = 0; i < $1; i++)); do
		adb shell pidof dialog >/dev/null && return 0
		sleep 1
	done
	return 1
}
close_menu() { adb shell input keyevent 111; sleep 5; ! adb shell pidof dialog >/dev/null; }
away_and_back() { adb shell input keyevent 3; sleep 3; icon; }

adb shell am force-stop com.termux
icon
menu_shown 30; result "start: mirror menu opens with the app" $?
shot 18-start-menu
close_menu; result "start: escape closes the menu" $?
away_and_back
menu_shown 15; result "start: opens again after going home" $?
close_menu
adb shell input keyevent 4
sleep 3
icon
menu_shown 15; result "start: opens again after the back button" $?
close_menu
type_line "clear"
type_line "exit"
sleep 5
icon
menu_shown 30; result "start: opens again after exit" $?
close_menu
type_line "clear"
type_line "sleep 25"
sleep 2
away_and_back
! menu_shown 6; result "start: a running program is left alone" $?
sleep 25
adb shell input text "echo%shalf"
away_and_back
! menu_shown 6; result "start: typed text is left alone" $?
shot 19-typed-text
adb shell input keyevent 66
sleep 2
type_line "fdx start off"
sleep 2
away_and_back
! menu_shown 6; result "start: fdx start off turns it off" $?
shot 20-start-off
type_line "fdx start on"
sleep 2

adb logcat -d > "$OUT/logcat.txt"
! grep -A8 'FATAL EXCEPTION' "$OUT/logcat.txt" | grep -q 'Process: com.termux'; result "no crashes" $?

# An existing official Termux must be replaceable in place, keeping its files
for p in com.termux.api com.termux.boot com.termux.widget com.termux.window com.termux.styling com.termux.tasker com.termux.x11 com.termux; do
	adb uninstall "$p" >/dev/null 2>&1
done
curl -fsSL -o "$OUT/addons/termux.apk" "$G/termux-app/releases/download/v0.118.3/termux-app_v0.118.3+github-debug_universal.apk"
adb install "$OUT/addons/termux.apk" && launch && wait_for_file files/usr/bin/pkg 240
result "official Termux set up" $?
in_app sh -c "'echo keep-me > files/home/marker'"
adb install -r "$APK"; result "Feenty installs over official Termux" $?
launch
wait_for_file files/usr/bin/fdx 60; result "fdx added to existing install" $?
in_app grep -q keep-me files/home/marker; result "files kept" $?
sleep 5
shot 9-upgraded

# Updating from the previous Feenty release brings the new welcome message and the Quest look
adb uninstall com.termux >/dev/null 2>&1
curl -fsSL -o "$OUT/addons/previous.apk" https://github.com/xinhailin/Feenty/releases/download/build-3/feenty_build-3_x86_64.apk
adb install "$OUT/addons/previous.apk" && launch && wait_for_file files/usr/bin/fdx 240
result "previous Feenty set up" $?
sleep 5
in_app sh -c "'echo silk > files/home/.termux/feenty-style'"
adb install -r "$APK"; result "update over previous Feenty" $?
launch
sleep 8
in_app grep -q 'fdx xp' files/home/.termux/motd.sh; result "welcome message updated" $?
! in_app ls files/home/.termux/feenty-style >/dev/null 2>&1; result "update switches to the Quest look" $?
shot 17-updated
in_app sh -c "'echo silk > files/home/.termux/feenty-style'"
adb shell am force-stop com.termux
launch
sleep 8
style_is silk; result "a style chosen afterwards is kept" $?

rm -rf "$OUT/addons" "$OUT/ui.xml"
echo "----- summary"; cat "$OUT/summary.txt"
echo "----- result.log"; tail -n 150 "$OUT/result.log"
echo "----- crashes"; grep -A20 'FATAL EXCEPTION' "$OUT/logcat.txt" | head -60
exit $failed
