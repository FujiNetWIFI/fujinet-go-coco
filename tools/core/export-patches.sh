#!/usr/bin/env bash
# Writes the patches from an edited git copy of the staged tree (one commit
# "base", the edits uncommitted):
#   COCO_NO_PATCHES=/path/to/tree tools/core/stage-core.sh
#   tools/core/export-patches.sh /path/to/tree
set -euo pipefail
out="$(cd "$(dirname "$0")" && pwd)/patches"
cd "$1"
git add -AN
covered=()
one() { local f="$1"; shift; covered+=("$@"); git diff --no-color --src-prefix=a/ --dst-prefix=b/ -- "$@" | sed "/^index /d" > "${out}/${f}"; }
one 0001-platform-audio-and-pacing.patch core/src/platform.h core/xroar core/src/session.c core/include/cocosession.h
one 0002-fujinet-runtime.patch core/src/fujinet_runtime.c
one 0003-becker-connect.patch xroar/src/becker.c xroar/src/rsdos.c
one 0004-keyboard.patch core/src/input.c
left="$(git diff --name-only -- . $(printf ' :!%s' "${covered[@]}"))"
[[ -z "${left}" ]] || { echo "edited, but in no patch: ${left}" >&2; exit 1; }
find "${out}" -size 0 -delete
