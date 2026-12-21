#!/usr/bin/env bash
set -euo pipefail

bundle="$PWD/bundle.zip"
cd "${1:?Expected the Gradle staging repository}"
# Central manages repository indexes. Include only versioned files and their checksums.
files="$(mktemp)"
trap 'rm -f "$files"' EXIT
find . -type f ! -name 'maven-metadata.xml*' | sed 's|^\./||' > "$files"
grep -q '\.pom$' "$files"
while IFS= read -r file; do
    case "$file" in *.md5|*.sha1|*.sha256|*.sha512) continue ;; esac
    test -s "$file.md5"
    test -s "$file.sha1"
    printf '%s\n' "$SIGNING_PASSWORD" | gpg --batch --pinentry-mode loopback \
        --passphrase-fd 0 --armor --detach-sign "$file"
done < "$files"
find . -name '*.asc' | sed 's|^\./||' >> "$files"
jar --create --no-manifest --file "$bundle" "@$files"
