#!/usr/bin/env bash
#########################
# Made by [MR Ferry™]   #
# on December 2026      #
#########################
set -euo pipefail

if [ $# -ne 3 ]; then
	echo "usage: scaffold.sh <project-root> <app> <port>" >&2
	exit 2
fi

assets="$(cd "$(dirname "$0")/../assets" && pwd)"
root="$1"
app="$2"
port="$3"

[[ "$app" =~ ^[a-z][a-z0-9]*(-[a-z0-9]+)*$ ]] || { echo "app must be lowercase words joined by hyphens: $app" >&2; exit 2; }
[[ "$port" =~ ^[0-9]+$ ]] || { echo "port must be a number: $port" >&2; exit 2; }

mkdir -p "$root"
root="$(cd "$root" && pwd)"
for existing in pom.xml src; do
	[ ! -e "$root/$existing" ] || { echo "already exists: $root/$existing" >&2; exit 1; }
done

package="${app//-/}"
today="on $(LC_ALL=C date '+%B %Y')"
java_date="$(printf '%-21s' "$today")"
xml_date="$(printf '%-20s' "$today")"

while IFS= read -r -d '' file; do
	path="${file#"$assets"/}"
	path="${path//__package__/$package}"
	[ ! -e "$root/$path" ] || { echo "kept existing: $root/$path"; continue; }
	mkdir -p "$(dirname "$root/$path")"
	if [[ "$path" == mvnw* ]]; then
		cp "$file" "$root/$path"
		continue
	fi
	sed -e "s/__app__/$app/g" -e "s/__package__/$package/g" -e "s/__port__/$port/g" \
		-e "s/__java_date__/$java_date/g" -e "s/__xml_date__/$xml_date/g" "$file" > "$root/$path"
done < <(find "$assets" -type f -print0)
chmod +x "$root/mvnw"

echo "created $app in $root"
