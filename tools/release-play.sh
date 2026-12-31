#!/usr/bin/env bash
# Build the signed release: the APK for GitHub and the bundle for Google Play,
# both with the release key.
set -euo pipefail
cd "$(dirname "$0")/.."

# A build stages the core only when its pins move: a release starts from a fresh one.
rm -f app/src/main/cpp-generated/coco/.source-info
roms="${COCO_ROMS:?set COCO_ROMS to a directory with Color Computer ROMs, to look for in the packages}"
[[ -f keystore.properties ]] || { echo "keystore.properties missing (see docs/play-checklist.md)" >&2; exit 1; }
check() {
    [[ -f "$1" ]] || { echo "not built: $1" >&2; exit 1; }
    if unzip -Z1 "$1" | grep -iE '\.rom$|keystore' | grep -v 'assets/roms/fujidos.rom$'; then
        echo "should not ship in $1" >&2; exit 1
    fi
    python3 tools/no_embedded_roms.py "$1" "$roms" app/src/main/assets-generated/roms/fujidos.rom
}
apk=app/build/outputs/apk/release/app-release.apk
aab=app/build/outputs/bundle/release/app-release.aab
tools/build.sh :app:testRigUnitTest :app:assembleRelease :app:bundleRelease
check "$apk"
check "$aab"
keytool -printcert -jarfile "$aab" | head -5
echo "GitHub: $apk"
echo "Play:   $aab"
