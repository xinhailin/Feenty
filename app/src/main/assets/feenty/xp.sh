# Feenty's level and experience points, shared by the prompt, the welcome message and "fdx xp".
# A new command that succeeds is worth 10 XP and installing packages 50. Going from level L to
# the next one takes L x 50 XP. This file is rewritten each time Feenty starts.
__feenty_xp_file=$HOME/.termux/feenty-xp

# Sets __feenty_total, __feenty_level, __feenty_into (XP inside this level) and __feenty_need.
__feenty_load_xp() {
	local total=0 level=1
	if [ -r "$__feenty_xp_file" ]; then
		read -r total < "$__feenty_xp_file" || :
	fi
	[[ $total =~ ^[0-9]{1,9}$ ]] || total=0
	total=$((10#$total))
	__feenty_total=$total
	while ((total >= level * 50)); do
		total=$((total - level * 50)) level=$((level + 1))
	done
	__feenty_level=$level __feenty_into=$total __feenty_need=$((level * 50))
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
