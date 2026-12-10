#!/usr/bin/env bash
# Quan ly emulator gon nhe cho may 16 GB RAM.
#
#   ./scripts/emu.sh start    # khoi dong AVD voi 2 GB RAM
#   ./scripts/emu.sh stop     # tat emulator
#   ./scripts/emu.sh status   # xem thiet bi + RAM
#
# Bien moi truong: AVD (mac dinh Phone_Play), MEM (mac dinh 2048).

set -euo pipefail

AVD="${AVD:-Phone_Play}"
MEM="${MEM:-2048}"
ACTION="${1:-status}"
EMULATOR="${ANDROID_HOME:-$HOME/Android/Sdk}/emulator/emulator"
LOG="/tmp/opencode/emu-${AVD}.log"

case "$ACTION" in
  start)
    if adb devices | grep -q "emulator-"; then
      echo "Emulator dang chay."
      adb devices
      exit 0
    fi
    mkdir -p /tmp/opencode
    nohup "$EMULATOR" -avd "$AVD" \
      -no-window -no-audio -no-boot-anim \
      -gpu swiftshader_indirect -no-snapshot -memory "$MEM" \
      > "$LOG" 2>&1 &
    echo "Dang khoi dong $AVD (${MEM} MB)..."
    adb wait-for-device
    for _ in $(seq 1 120); do
      if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then
        echo "San sang."
        break
      fi
      sleep 2
    done
    adb devices
    ;;
  stop)
    adb -s emulator-5554 emu kill 2>/dev/null || true
    echo "Da tat emulator."
    ;;
  status)
    adb devices
    echo
    free -h
    ;;
  *)
    echo "Dung: $0 {start|stop|status}" >&2
    exit 1
    ;;
esac
