#!/usr/bin/env bash
#########################
# Made by [MR Ferry™]   #
# on December 2026      #
#########################
set -euo pipefail

if [ $# -ne 4 ]; then
	echo "usage: scaffold.sh <repo-root> <service> <port> <database>" >&2
	exit 2
fi

assets="$(cd "$(dirname "$0")/../assets" && pwd)"
root="$1"
service="$2"
port="$3"
database="$4"

[[ "$service" =~ ^[a-z][a-z0-9]*$ ]] || { echo "service must be one lowercase word: $service" >&2; exit 2; }
[[ "$port" =~ ^[0-9]+$ ]] || { echo "port must be a number: $port" >&2; exit 2; }
[[ "$database" =~ ^[a-z][a-z0-9_]*$ ]] || { echo "database must be snake_case: $database" >&2; exit 2; }

mkdir -p "$root"
root="$(cd "$root" && pwd)"
target="$root/$service-service"
[ ! -e "$target" ] || { echo "already exists: $target" >&2; exit 1; }

if [ -f "$root/pom.xml" ]; then
	project="$(sed -n 's:^\t<artifactId>\(.*\)</artifactId>.*:\1:p' "$root/pom.xml" | head -n 1)"
	[ -n "$project" ] || { echo "no top-level artifactId in $root/pom.xml" >&2; exit 1; }
else
	project="$(basename "$root")"
fi
[[ "$project" =~ ^[A-Za-z0-9._-]+$ ]] || { echo "not a valid artifactId: $project" >&2; exit 2; }

pascal="$(printf '%s' "${service:0:1}" | tr '[:lower:]' '[:upper:]')${service:1}"
today="on $(LC_ALL=C date '+%B %Y')"
java_date="$(printf '%-21s' "$today")"
xml_date="$(printf '%-20s' "$today")"

render(){
	local from="$1" to="$2" file path
	while IFS= read -r -d '' file; do
		path="${file#"$from"/}"
		path="${path//__service__/$service}"
		path="${path//__Service__/$pascal}"
		[ ! -e "$to/$path" ] || continue
		mkdir -p "$(dirname "$to/$path")"
		sed -e "s/__service__/$service/g" -e "s/__Service__/$pascal/g" -e "s/__project__/$project/g" \
			-e "s/__port__/$port/g" -e "s/__database__/$database/g" \
			-e "s/__java_date__/$java_date/g" -e "s/__xml_date__/$xml_date/g" "$file" > "$to/$path"
	done < <(find "$from" -type f -print0)
}

if [ ! -f "$root/pom.xml" ]; then
	render "$assets/root" "$root"
	render "$assets/utils" "$root/utils"
	chmod +x "$root/mvnw"
fi
render "$assets/service" "$target"

for layer in domain core gateway web-service; do
	sed -i "s:^\(\t*\)</modules>:\1\t<module>$service-service/$service-$layer</module>\n\1</modules>:" "$root/pom.xml"
done

echo "created $target"
