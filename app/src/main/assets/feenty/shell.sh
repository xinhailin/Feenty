# Feenty shell setup, sourced at the end of bash.bashrc.
# This file is rewritten each time Feenty starts. Put your own settings in ~/.bashrc.
case $- in
	*i*) ;;
	*) return 0 ;;
esac

. "${BASH_SOURCE%/*}/xp.sh"

# Menus drawn with dialog, such as termux-change-repo, follow the look unless you have your own setup.
if [ -z "${DIALOGRC-}" ] && [ ! -e "$HOME/.dialogrc" ] && [ -r "${BASH_SOURCE%/*}/dialogrc" ]; then
	export DIALOGRC=${BASH_SOURCE%/*}/dialogrc
fi

# Set the prompt colors, and in the game looks the level, for the style chosen with "fdx visual".
__feenty_theme() {
	__feenty_style=quest
	if [ -r "$HOME/.termux/feenty-style" ]; then
		read -r __feenty_style < "$HOME/.termux/feenty-style" || :
	fi
	case $__feenty_style in
		dusk)    __feenty_path=$'\e[38;2;169;184;240m' __feenty_mark=$'\e[38;2;242;180;140m' ;;
		contour) __feenty_path=$'\e[38;2;146;190;176m' __feenty_mark=$'\e[38;2;219;192;140m' ;;
		silk)    __feenty_path=$'\e[38;2;155;182;255m' __feenty_mark=$'\e[38;2;143;224;210m' ;;
		pixel)   __feenty_path=$'\e[38;2;139;233;253m' __feenty_mark=$'\e[38;2;255;209;102m' ;;
		*)       __feenty_style=quest
		         __feenty_path=$'\e[38;2;169;187;255m' __feenty_mark=$'\e[38;2;240;202;116m' ;;
	esac
	# A color scheme chosen by the user wins.
	if [ -s "$HOME/.termux/colors.properties" ]; then
		__feenty_path=$'\e[34m' __feenty_mark=$'\e[33m'
	fi
	__feenty_load_xp
	__feenty_rank=
	case $__feenty_style in
		quest | pixel) __feenty_rank="Lv$__feenty_level " ;;
	esac
}

# Adds experience points and, in the game looks, says what they were for.
__feenty_reward() { # points reason
	local before
	__feenty_load_xp
	before=$__feenty_level
	__feenty_add_xp "$1"
	__feenty_theme
	[ -n "$__feenty_rank" ] || return 0
	printf '%s✦ %s: +%s XP\e[0m  (%s/%s)\n' "$__feenty_mark" "$2" "$1" "$__feenty_into" "$__feenty_need"
	if ((__feenty_level > before)); then
		printf '\e[1m%s★ Level up! You reached level %s\e[0m\n' "$__feenty_mark" "$__feenty_level"
	fi
}

# Runs before each prompt. Packages installed or removed since the last one earn experience.
__feenty_prompt() {
	local status=$? packages
	__feenty_count_packages
	if ((__feenty_packages == 0)); then
		__feenty_theme
	else
		packages="$__feenty_packages packages"
		((__feenty_packages == 1)) && packages="1 package"
		__feenty_reward "$__feenty_packages" "$packages"
	fi
	return $status
}

__feenty_count_start
__feenty_theme
# A login is a new session. Shells started inside one (bash, bash -l, tmux) are not.
if shopt -q login_shell && ((SHLVL <= 1)) && [ -z "${__feenty_logged_in-}" ]; then
	__feenty_logged_in=1
	__feenty_reward 2 Login
fi
case ${PROMPT_COMMAND-} in
	*__feenty_prompt*) ;;
	*) PROMPT_COMMAND="__feenty_prompt${PROMPT_COMMAND:+;$PROMPT_COMMAND}" ;;
esac
PS1='\[${__feenty_mark}\e[1m\]${__feenty_rank}\[\e[22m${__feenty_path}\]\w \[${__feenty_mark}\]❯\[\e[0m\] '
