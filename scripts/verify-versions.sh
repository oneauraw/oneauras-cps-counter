#!/usr/bin/env bash
# Proves the one jar runs on every supported Minecraft version: each adapter ships compiled against the oldest
# version of its range; this rebuilds it against every other version of that range and checks the classes come
# out byte-identical (same members, same descriptors, so nothing can be missing at runtime).
set -uo pipefail
cd "$(dirname "$0")/.."

declare -A RANGE=(
	[mc1210]="1.21.1 1.21.2 1.21.3 1.21.4 1.21.5"
	[mc1216]="1.21.7 1.21.8"
	[mc1219]="1.21.10 1.21.11"
	[mc261]="26.1.1 26.1.2"
)
version=$(grep '^version=' gradle.properties | cut -d= -f2)
work=build/verify
rm -rf "$work"

snapshot() { # module dest
	mkdir -p "$2" && unzip -qo "$1/build/libs/$1-$version.jar" 'lol/*' -d "$2"
}

./gradlew -q assemble || exit 1
for m in "${!RANGE[@]}"; do snapshot "$m" "$work/base/$m"; done

fail=0
for i in 0 1 2 3 4; do
	args=() mods=()
	for m in "${!RANGE[@]}"; do
		read -ra vs <<<"${RANGE[$m]}"
		if ((i < ${#vs[@]})); then
			args+=("-P$m.mc=${vs[$i]}" ":$m:assemble")
			mods+=("$m:${vs[$i]}")
		fi
	done
	((${#mods[@]})) || break
	if ! ./gradlew -q "${args[@]}"; then
		echo "BUILD FAILED: ${mods[*]}"
		fail=1
		continue
	fi
	for mv in "${mods[@]}"; do
		m=${mv%%:*} v=${mv#*:}
		snapshot "$m" "$work/$m-$v"
		if diff -rq "$work/base/$m" "$work/$m-$v" >/dev/null; then echo "OK    $m on $v"; else echo "DIFF  $m on $v"; fail=1; fi
	done
done

./gradlew -q assemble # put the shipped build back
exit $fail
