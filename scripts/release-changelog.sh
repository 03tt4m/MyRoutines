#!/usr/bin/env bash
# Unisce i frammenti di changelog.d/ in una nuova sezione di CHANGELOG.md e li cancella.
# Uso: scripts/release-changelog.sh <versione> [data AAAA-MM-GG]
set -euo pipefail

version="${1:?uso: $0 <versione> [data]}"
date="${2:-$(date -u +%F)}"
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"

grep -q "^## \[$version\]" CHANGELOG.md && { echo "CHANGELOG.md ha già la sezione $version" >&2; exit 1; }
shopt -s nullglob
fragments=(changelog.d/*.md)
fragments=("${fragments[@]/changelog.d\/README.md/}")
files=()
for f in "${fragments[@]}"; do [ -n "$f" ] && files+=("$f"); done
[ ${#files[@]} -gt 0 ] || { echo "nessun frammento in changelog.d/" >&2; exit 1; }

section=$(mktemp)
printf '## [%s] - %s\n' "$version" "$date" > "$section"
for entry in "aggiunto:Aggiunto" "modificato:Modificato" "corretto:Corretto" "rimosso:Rimosso"; do
  prefix="${entry%%:*}"; title="${entry##*:}"
  matches=()
  for f in "${files[@]}"; do [[ "$(basename "$f")" == "$prefix"-* ]] && matches+=("$f"); done
  [ ${#matches[@]} -gt 0 ] || continue
  printf '\n### %s\n' "$title" >> "$section"
  for f in "${matches[@]}"; do sed -e '$a\' "$f" >> "$section"; done
done
for f in "${files[@]}"; do
  case "$(basename "$f")" in aggiunto-*|modificato-*|corretto-*|rimosso-*) ;; *) echo "nome non valido: $f" >&2; exit 1 ;; esac
done

out=$(mktemp)
awk -v sec="$section" '
  /^## \[Unreleased\]/ && !done { print; print ""; print "Le novità in corso stanno in `changelog.d/`, un file per PR (vedi `changelog.d/README.md`). Si uniscono qui al rilascio."; print ""; while ((getline l < sec) > 0) print l; done=1; skip=1; next }
  skip && /^## \[/ { skip=0; print ""; }
  skip { next }
  { print }
' CHANGELOG.md > "$out"
mv "$out" CHANGELOG.md
rm -f "${files[@]}" "$section"
echo "CHANGELOG.md aggiornato con la sezione $version"
