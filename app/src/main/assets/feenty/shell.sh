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

# Set the prompt colors, and in the Quest look the level, for the style chosen with "fdx visual".
__feenty_theme() {
	__feenty_style=quest
	if [ -r "$HOME/.termux/feenty-style" ]; then
		read -r __feenty_style < "$HOME/.termux/feenty-style" || :
	fi
	case $__feenty_style in
		dusk)    __feenty_path=$'\e[38;2;169;184;240m' __feenty_mark=$'\e[38;2;242;180;140m' ;;
		contour) __feenty_path=$'\e[38;2;146;190;176m' __feenty_mark=$'\e[38;2;219;192;140m' ;;
		silk)    __feenty_path=$'\e[38;2;155;182;255m' __feenty_mark=$'\e[38;2;143;224;210m' ;;
		*)       __feenty_style=quest
		         __feenty_path=$'\e[38;2;169;187;255m' __feenty_mark=$'\e[38;2;240;202;116m' ;;
	esac
	# A color scheme chosen by the user wins.
	if [ -s "$HOME/.termux/colors.properties" ]; then
		__feenty_path=$'\e[34m' __feenty_mark=$'\e[33m'
	fi
	__feenty_load_xp
	__feenty_rank=
	if [ "$__feenty_style" = quest ]; then __feenty_rank="Lv$__feenty_level "; fi
}

# Runs before each prompt. Gives experience for the command that just succeeded.
__feenty_prompt() {
	local status=$? entry words i points=10 before
	__feenty_theme

	# A new history entry means that a command was run since the last prompt.
	entry=$(HISTTIMEFORMAT= builtin history 1)
	if [ -n "${__feenty_seen+set}" ] && [ "$entry" != "$__feenty_seen" ] && ((status == 0)); then
		# The entry is the history number, the command and its arguments
		read -ra words <<< "$entry"
		case ${words[1]-} in
			pkg | fdx | apt | apt-get)
				for ((i = 2; i < ${#words[@]}; i++)); do
					case ${words[i]} in
						-*) continue ;;
						add | in | ins | inst | insta | instal | install | i) points=50 ;;
					esac
					break
				done
				;;
		esac
		before=$__feenty_level
		[ -d "$HOME/.termux" ] || mkdir -p "$HOME/.termux"
		printf '%s\n' "$((__feenty_total + points))" > "$__feenty_xp_file"
		__feenty_theme
		if [ "$__feenty_style" = quest ]; then
			((points == 50)) && printf '%s✦ Quest complete: +50 XP\e[0m\n' "$__feenty_mark"
			((__feenty_level > before)) &&
				printf '\e[1m%s★ Level up! You reached level %s\e[0m\n' "$__feenty_mark" "$__feenty_level"
		fi
	fi
	__feenty_seen=$entry
	return $status
}

__feenty_theme
case ${PROMPT_COMMAND-} in
	*__feenty_prompt*) ;;
	*) PROMPT_COMMAND="__feenty_prompt${PROMPT_COMMAND:+;$PROMPT_COMMAND}" ;;
esac
PS1='\[${__feenty_mark}\e[1m\]${__feenty_rank}\[\e[22m${__feenty_path}\]\w \[${__feenty_mark}\]❯\[\e[0m\] '
