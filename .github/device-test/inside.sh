# Runs inside the Feenty terminal on the emulator.
exec > "$HOME/result.log" 2>&1
export DEBIAN_FRONTEND=noninteractive
APT="-y -o Dpkg::Options::=--force-confdef -o Dpkg::Options::=--force-confold"
step() { echo "=== run: $*"; "$@"; echo "=== rc=$? $*"; }

step pkg upgrade $APT
step pkg install $APT termux-api x11-repo
step pkg install $APT termux-x11-nightly xorg-xdpyinfo xorg-xclock
step fdx list-installed
step timeout 60 termux-battery-status
step timeout 30 termux-toast "Feenty API test"

termux-x11 :1 > "$HOME/x11.log" 2>&1 &
sleep 25
echo "=== run: xdpyinfo"
DISPLAY=:1 timeout 30 xdpyinfo > "$HOME/xdpy.log" 2>&1
echo "=== rc=$? xdpyinfo"
head -12 "$HOME/xdpy.log"
DISPLAY=:1 xclock -geometry 500x500+60+60 > /dev/null 2>&1 &
echo ALLDONE
