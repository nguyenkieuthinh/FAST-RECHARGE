#!/usr/bin/env bash
# Trich anh tu video demo tai cac moc thoi gian.
#
#   ./scripts/video-frames.sh docs/review/demo.mp4 00:00:03 00:00:12 00:00:25
#
# Ket qua: docs/review/frames/01_00-00-03.png, ...
#
# Neu video quay ca man hinh desktop (khong phai chi app), dat CROP:
#   CROP="720:1280:180:0" ./scripts/video-frames.sh docs/review/demo.mp4 00:00:05
#   (crop=rong:cao:x:y, tinh tren khung video goc)
#
# Bien moi truong: OUT_DIR (mac dinh <repo>/docs/review/frames), CROP.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VIDEO="${1:?Dung: ./scripts/video-frames.sh video.mp4 00:00:03 ...}"
shift

OUT_DIR="${OUT_DIR:-$ROOT/docs/review/frames}"
mkdir -p "$OUT_DIR"

VF="scale=560:-2"
if [ -n "${CROP:-}" ]; then
  VF="crop=${CROP},${VF}"
fi

i=1
for t in "$@"; do
  NAME="$(printf '%02d' "$i")_$(echo "$t" | tr ':' '-')"
  OUT="$OUT_DIR/${NAME}.png"
  ffmpeg -y -loglevel error -ss "$t" -i "$VIDEO" -frames:v 1 -vf "$VF" "$OUT"
  echo "$OUT"
  i=$((i + 1))
done
