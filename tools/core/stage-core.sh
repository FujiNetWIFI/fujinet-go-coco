#!/usr/bin/env bash
#
# Stage the emulator core the app compiles, into
# app/src/main/cpp-generated/coco/:
#
#   core/        the session, the host and the controllers' logic, from
#                fujinet-go-coco-desktop at DESKTOP_COMMIT
#   xroar/       XRoar, the release the desktop pins, with the desktop's own
#                edits to it
#   roms/        FujiDOS, the one ROM that ships (for assets)
#
# with this app's patches (tools/core/patches/) applied. No Tandy ROM is left
# in the staged tree: the user imports their own.
#
#   COCO_DESKTOP_SRC=/path    take that repository from a local checkout
#                             (still at the pinned commit, through git)
#   COCO_XROAR_TARBALL=/path  XRoar's release tarball, instead of a download
#   COCO_NO_PATCHES=/dir      leave the unpatched tree in /dir and stop
#                             (see export-patches.sh)
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"
WORK="${SCRIPT_DIR}/work"
OUT="${REPO_ROOT}/app/src/main/cpp-generated/coco"
ASSETS="${REPO_ROOT}/app/src/main/assets-generated/roms"
PATCHES="${SCRIPT_DIR}/patches"

DESKTOP_URL="https://github.com/FujiNetWIFI/fujinet-go-coco-desktop.git"
DESKTOP_COMMIT="48993f31beedd45d8d1a310d260d12725f7b5803"
FUJIDOS_SHA256="a51cd96c12dc84e74564dc5dd18552cddc5b79434707d586d276bdca50cee14e"

fail() { echo "stage-core.sh: $*" >&2; exit 1; }

mkdir -p "${WORK}"
GIT_DIR_="${WORK}/desktop.git"
if [[ ! -d "${GIT_DIR_}" ]]; then
    git init -q --bare "${GIT_DIR_}"
    git -C "${GIT_DIR_}" remote add origin "${DESKTOP_URL}"
fi
if ! git -C "${GIT_DIR_}" cat-file -e "${DESKTOP_COMMIT}^{commit}" 2>/dev/null; then
    if [[ -n "${COCO_DESKTOP_SRC:-}" ]]; then
        git -C "${GIT_DIR_}" fetch -q "${COCO_DESKTOP_SRC}" "+refs/remotes/origin/main:refs/heads/local"
    else
        git -C "${GIT_DIR_}" fetch -q --depth 1 origin "${DESKTOP_COMMIT}"
    fi
    git -C "${GIT_DIR_}" cat-file -e "${DESKTOP_COMMIT}^{commit}" 2>/dev/null \
        || fail "commit ${DESKTOP_COMMIT} is not in ${COCO_DESKTOP_SRC:-${DESKTOP_URL}}"
fi
DEPS="$(git -C "${GIT_DIR_}" show "${DESKTOP_COMMIT}:cmake/Dependencies.cmake" | tr '\n' ' ')"
dep() { sed -n "s/.*set($1 *\"\([^\"]*\)\").*/\1/p" <<<"${DEPS}"; }
XROAR_VERSION="$(dep XROAR_VERSION)"
XROAR_SHA256="$(dep XROAR_SHA256)"
[[ -n "${XROAR_VERSION}" && "${#XROAR_SHA256}" -eq 64 ]] || fail "no XRoar pin in cmake/Dependencies.cmake"
DESKTOP_VERSION="$(git -C "${GIT_DIR_}" show "${DESKTOP_COMMIT}:CMakeLists.txt" \
    | tr '\n' ' ' | sed -n "s/.*project([^)]*VERSION \([0-9][0-9.]*\).*/\1/p")"

shopt -s nullglob
patches=("${PATCHES}"/*.patch)
script_hash="$(cat "${BASH_SOURCE[0]}" "${patches[@]}" | sha256sum | cut -c1-16)"
want="desktop_commit=${DESKTOP_COMMIT}
desktop_version=${DESKTOP_VERSION}
xroar_version=${XROAR_VERSION}
script=${script_hash}"
if [[ -z "${COCO_NO_PATCHES:-}" && -f "${ASSETS}/fujidos.rom" && -f "${OUT}/.source-info" \
      && "$(cat "${OUT}/.source-info")" == "${want}" ]]; then
    exit 0
fi

sha_ok() { [[ -f "$1" && "$(sha256sum "$1" | cut -d' ' -f1)" == "$2" ]]; }
TARBALL="${WORK}/xroar-${XROAR_VERSION}.tar.gz"
if ! sha_ok "${TARBALL}" "${XROAR_SHA256}"; then
    [[ -z "${COCO_XROAR_TARBALL:-}" ]] || cp "${COCO_XROAR_TARBALL}" "${TARBALL}"
    for url in "https://www.6809.org.uk/xroar/dl/xroar-${XROAR_VERSION}.tar.gz" \
               "https://web.archive.org/web/2026id_/https://www.6809.org.uk/xroar/dl/xroar-${XROAR_VERSION}.tar.gz"; do
        sha_ok "${TARBALL}" "${XROAR_SHA256}" && break
        curl -fsSL --retry 3 -o "${TARBALL}" "${url}" || true
    done
    sha_ok "${TARBALL}" "${XROAR_SHA256}" || fail "XRoar ${XROAR_VERSION} could not be downloaded with the pinned checksum"
fi

# As cmake/StageXRoar.cmake does.
TMP="${WORK}/tree"
rm -rf "${TMP}" "${WORK}/xroar-src"
mkdir -p "${TMP}/xroar" "${TMP}/roms" "${WORK}/xroar-src"
git -C "${GIT_DIR_}" archive "${DESKTOP_COMMIT}" core tools/xroar | tar -x -C "${TMP}"
tar -xzf "${TARBALL}" -C "${WORK}/xroar-src" --strip-components=1
cp -r "${WORK}/xroar-src/src" "${WORK}/xroar-src/portalib" "${WORK}/xroar-src/top-config.h" "${TMP}/xroar/"
rm -rf "${WORK}/xroar-src"
cp "${TMP}/tools/xroar/support/becker.c" "${TMP}/tools/xroar/support/machine_debug.h" "${TMP}/xroar/src/"
python3 -I "${TMP}/tools/xroar/patch-staged-tree.py" "${TMP}/xroar" "${XROAR_VERSION}" > "${WORK}/patch-xroar.log"
cp "${TMP}/tools/xroar/roms/fujidos.rom" "${TMP}/roms/"
sha_ok "${TMP}/roms/fujidos.rom" "${FUJIDOS_SHA256}" || fail "fujidos.rom is not the pinned one"
rm -rf "${TMP}/tools" "${TMP}/core/tests" "${TMP}/core/src/audio_sdl.c" "${TMP}/core/src"/help* \
    "${TMP}/core/include/cocohelp.h"

if [[ -n "${COCO_NO_PATCHES:-}" ]]; then
    mkdir -p "${COCO_NO_PATCHES}"
    rsync -a --delete --exclude=.git "${TMP}/" "${COCO_NO_PATCHES}/"
    exit 0
fi
for p in "${patches[@]}"; do
    patch -s -p1 --fuzz=0 --no-backup-if-mismatch -d "${TMP}" < "${p}" || fail "$(basename "${p}") does not apply"
done
[[ "$(find "${TMP}" -iname '*.rom')" == "${TMP}/roms/fujidos.rom" ]] || fail "another ROM image is left in the staged tree"

printf "%s\n" "${want}" > "${TMP}/.source-info"
# rsync keeps the times of unchanged files, so a re-stage rebuilds only what moved.
mkdir -p "${OUT}" "${ASSETS}"
rsync -a --checksum --no-times --delete "${TMP}/" "${OUT}/"
rsync -a --checksum --no-times --delete "${TMP}/roms/" "${ASSETS}/"
rm -rf "${TMP}"
echo "core staged: desktop ${DESKTOP_VERSION} (${DESKTOP_COMMIT:0:9}), XRoar ${XROAR_VERSION}"
