# Feenty's level and experience points, shared by the prompt, the welcome message and "fdx xp".
# Each login (a new session) is worth 2 XP, and each package installed or removed 1 XP. Going
# from level L to the next one takes L x 10 XP. This file is rewritten each time Feenty starts.
__feenty_xp_file=$HOME/.termux/feenty-xp
# How many bytes of apt's history have been counted already
__feenty_counted_file=$HOME/.termux/feenty-apt-counted
__feenty_apt_log=${PREFIX:-/data/data/com.termux/files/usr}/var/log/apt/history.log

# Sets __feenty_total, __feenty_level, __feenty_into (XP inside this level) and __feenty_need.
__feenty_load_xp() {
	local total=0 level=1
	if [ -r "$__feenty_xp_file" ]; then
		read -r total < "$__feenty_xp_file" || :
	fi
	[[ $total =~ ^[0-9]{1,9}$ ]] || total=0
	total=$((10#$total))
	__feenty_total=$total
	while ((total >= level * 10)); do
		total=$((total - level * 10)) level=$((level + 1))
	done
	__feenty_level=$level __feenty_into=$total __feenty_need=$((level * 10))
}

__feenty_add_xp() { # points
	__feenty_load_xp
	[ -d "$HOME/.termux" ] || mkdir -p "$HOME/.termux"
	printf '%s\n' "$((__feenty_total + $1))" > "$__feenty_xp_file"
	__feenty_load_xp
}

# Packages are counted from the first shell on, not those installed before it.
__feenty_count_start() {
	local size=0
	[ -e "$__feenty_counted_file" ] && return 0
	[ -r "$__feenty_apt_log" ] && size=$(($(wc -c < "$__feenty_apt_log")))
	[ -d "$HOME/.termux" ] || mkdir -p "$HOME/.termux"
	printf '%s\n' "$size" > "$__feenty_counted_file"
}

# Sets __feenty_packages to the number of packages installed or removed since the last call.
# apt's history says what really changed, whichever command did it: a failed install changes
# nothing, and dependencies that come along are marked "automatic" and do not count.
__feenty_count_packages() {
	__feenty_packages=0
	if [ ! -e "$__feenty_counted_file" ]; then
		__feenty_count_start
		return 0
	fi
	[ "$__feenty_apt_log" -nt "$__feenty_counted_file" ] || return 0

	local offset=0 size count=0 used=0
	read -r offset < "$__feenty_counted_file" || :
	[[ $offset =~ ^[0-9]{1,12}$ ]] || offset=0
	size=$(($(wc -c < "$__feenty_apt_log")))
	# The log was cleared or rotated
	((size < offset)) && offset=0
	# Only entries that have ended are counted, one still being written waits for the next call
	read -r count used < <(tail -c +$((offset + 1)) "$__feenty_apt_log" | LC_ALL=C awk '
		{ bytes += length($0) + 1 }
		/^Start-Date:/ { n = 0; failed = 0 }
		/^Install:/ { items = split($0, item, /\), /); for (i = 1; i <= items; i++) if (item[i] !~ /, automatic/) n++ }
		/^(Remove|Purge):/ { n += split($0, item, /\), /) }
		/^Error:/ { failed = 1 }
		/^End-Date:/ { if (!failed) total += n; n = 0; used = bytes }
		END { print total + 0, used + 0 }')
	((used > 0)) || return 0
	printf '%s\n' "$((offset + used))" > "$__feenty_counted_file"
	__feenty_packages=$count
}

# The bar towards the next level. Arguments: color of the filled part, of the rest, and reset.
__feenty_xp_bar() {
	local i filled=$((__feenty_into * 20 / __feenty_need))
	printf '%s' "$1"
	for ((i = 0; i < filled; i++)); do printf '█'; done
	printf '%s' "$2"
	for ((; i < 20; i++)); do printf '░'; done
	printf '  %s/%s XP%s\n' "$__feenty_into" "$__feenty_need" "$3"
}
