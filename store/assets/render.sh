#!/usr/bin/env bash
# 重新渲染 PICO Store 素材。依赖 macOS 自带的 sips 和已安装的 Google Chrome。
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SRC="$ROOT/store/assets"
OUT="$ROOT/store-assets"
CHROME="${CHROME:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"

mkdir -p "$OUT"

render() {
  local name="$1" width="$2" height="$3"
  "$CHROME" --headless=new --disable-gpu --hide-scrollbars \
    --force-device-scale-factor=1 --window-size="$width,$height" \
    --screenshot="$OUT/$name.png" "file://$SRC/$name.html" >/dev/null 2>&1
}

render poster-wide 2560 1440
render poster-square 1024 1024
for n in 01 02 03 04 05 06; do render "detail-$n" 2560 1440; done

sips -s format jpeg -s formatOptions 92 "$OUT/poster-wide.png" \
  --out "$OUT/poster-wide-2560x1440.jpg" >/dev/null
sips -s format jpeg -s formatOptions 92 "$OUT/poster-square.png" \
  --out "$OUT/poster-square-1024x1024.jpg" >/dev/null
for n in 01 02 03 04 05 06; do
  sips -s format jpeg -s formatOptions 92 "$OUT/detail-$n.png" \
    --out "$OUT/detail-$n-2560x1440.jpg" >/dev/null
done

# 应用图标必须和 APK 用的一致，直接取启动图标。
cp "$ROOT/app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png" \
  "$OUT/icon-1024x1024.png"

rm -f "$OUT"/*.png.tmp "$OUT"/poster-wide.png "$OUT"/poster-square.png "$OUT"/detail-0*.png
echo "rendered to $OUT"
