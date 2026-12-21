# Feenty shell setup, sourced at the end of bash.bashrc.
# This file is rewritten each time Feenty starts. Put your own settings in ~/.bashrc.
case $- in
	*i*) ;;
	*) return 0 ;;
esac

# Typing "pkg" is an error in Feenty. The function is not exported, so install
# scripts that call pkg internally keep working.
pkg() {
	printf '\e[38;5;197m[Feenty] Error:\e[0m "pkg" is not available in Feenty.\n' >&2
	if [ "$#" -gt 0 ]; then
		printf 'Use \e[38;5;51mfdx %s\e[0m instead.\n' "$*" >&2
	else
		printf 'Use \e[38;5;51mfdx\e[0m instead. Run \e[38;5;51mfdx help\e[0m for the command list.\n' >&2
	fi
	return 127
}

# Missing-command suggestions should mention fdx, not pkg.
if [ -x /data/data/com.termux/files/usr/libexec/termux/command-not-found ]; then
	command_not_found_handle() {
		/data/data/com.termux/files/usr/libexec/termux/command-not-found "$1" 2>&1 |
			sed -e 's/pkg install /fdx install /g' >&2
		return 127
	}
fi

PS1='\[\e[38;5;201m\]feenty\[\e[38;5;141m\]@\[\e[38;5;51m\]cyber \[\e[38;5;141m\]\w \[\e[38;5;84m\]»\[\e[0m\] '
