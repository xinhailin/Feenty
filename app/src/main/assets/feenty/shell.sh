# Feenty shell setup, sourced at the end of bash.bashrc.
# This file is rewritten each time Feenty starts. Put your own settings in ~/.bashrc.
case $- in
	*i*) ;;
	*) return 0 ;;
esac

# Prompt colors follow the style chosen with "fdx visual", from the next prompt on.
__feenty_colors() {
	local status=$? style=dusk
	[ -r "$HOME/.termux/feenty-style" ] && read -r style < "$HOME/.termux/feenty-style"
	if [ -s "$HOME/.termux/colors.properties" ]; then
		# A color scheme chosen by the user wins.
		__feenty_path=$'\e[34m' __feenty_mark=$'\e[33m'
		return $status
	fi
	case $style in
		contour) __feenty_path=$'\e[38;2;146;190;176m' __feenty_mark=$'\e[38;2;219;192;140m' ;;
		silk)    __feenty_path=$'\e[38;2;155;182;255m' __feenty_mark=$'\e[38;2;143;224;210m' ;;
		*)       __feenty_path=$'\e[38;2;169;184;240m' __feenty_mark=$'\e[38;2;242;180;140m' ;;
	esac
	return $status
}
__feenty_colors
case ${PROMPT_COMMAND-} in
	*__feenty_colors*) ;;
	*) PROMPT_COMMAND="__feenty_colors${PROMPT_COMMAND:+;$PROMPT_COMMAND}" ;;
esac
PS1='\[${__feenty_path}\]\w \[${__feenty_mark}\]❯\[\e[0m\] '
