#!/usr/bin/env bash
# Chup man hinh hien tai -> docs/review/<ten>.png
#
#   ./scripts/shot.sh              # -> docs/review/shot-<gio>.png
#   ./scripts/shot.sh 03_dang-nhap # -> docs/review/03_dang-nhap.png
#
# Anh duoc resize ve rong 560 px (cao tu dong) de moi anh < 1 MP,
# dung quy uoc cua repo ecomer-vku-app va gioi han anh cua GitHub.
#
# Bien moi truong:
#   OUT_DIR  thu muc dau ra (mac dinh: <repo>/docs/review)

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
NAME="${1:-shot-$(date +%H%M%S)}"
OUT_DIR="${OUT_DIR:-$ROOT/docs/review}"

mkdir -p "$OUT_DIR"
OUT="$OUT_DIR/${NAME}.png"
TMP="$(mktemp --suffix=.png)"

adb exec-out screencap -p > "$TMP"
ffmpeg -y -loglevel error -i "$TMP" -vf "scale=560:-2" "$OUT"
rm -f "$TMP"

echo "$OUT"
