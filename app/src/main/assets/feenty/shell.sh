# Feenty shell setup, sourced at the end of bash.bashrc.
# This file is rewritten each time Feenty starts. Put your own settings in ~/.bashrc.
case $- in
	*i*) ;;
	*) return 0 ;;
esac

PS1='\[\e[34m\]\w \[\e[33m\]❯\[\e[0m\] '
