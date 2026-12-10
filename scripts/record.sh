#!/usr/bin/env bash
# Quay video demo tu man hinh dien thoai/emulator.
#
#   ./scripts/record.sh                    # -> docs/review/demo.mp4
#   ./scripts/record.sh docs/review/demo2.mp4
#
# Bam Ctrl+C de dung quay. Screenrecord toi da 180 giay/lan.
# Bien moi truong: SIZE (mac dinh 720x1280), BITRATE (mac dinh 4M).

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="${1:-$ROOT/docs/review/demo.mp4}"
SIZE="${SIZE:-720x1280}"
BITRATE="${BITRATE:-4M}"

mkdir -p "$(dirname "$OUT")"
adb shell rm -f /sdcard/fast-demo.mp4 >/dev/null 2>&1 || true

echo "==> Bat dau quay. Bam Ctrl+C de dung."
adb shell screenrecord --size "$SIZE" --bit-rate "$BITRATE" /sdcard/fast-demo.mp4 &
ADB_PID=$!

trap 'kill -INT "$ADB_PID" 2>/dev/null || true; wait "$ADB_PID" 2>/dev/null || true' INT TERM
wait "$ADB_PID" || true

echo "==> Lay video ve may"
adb pull /sdcard/fast-demo.mp4 "$OUT" >/dev/null
adb shell rm -f /sdcard/fast-demo.mp4 >/dev/null 2>&1 || true
echo "$OUT"
