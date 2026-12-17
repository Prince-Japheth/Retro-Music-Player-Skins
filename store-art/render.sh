#!/bin/zsh
# Renders the Play Store art to store-art/out/.
#   phone_01..08.png  1620x2880 (9:16)   feature_graphic.png  1024x500
# Needs Playwright's cached headless Chromium (npx playwright install chromium-headless-shell) and ImageMagick.
set -e
cd "${0:A:h}"
CHROME=$(ls -d ~/Library/Caches/ms-playwright/chromium_headless_shell-*/chrome-headless-shell-mac-arm64/chrome-headless-shell | tail -1)
shot() { # file width height scale out
  "$CHROME" --headless --hide-scrollbars --allow-file-access-from-files --force-gpu-mem-available-mb=6144 --force-gpu-mem-discardable-limit-mb=2048 \
    --force-device-scale-factor=$4 --window-size=$2,$3 --virtual-time-budget=15000 \
    --screenshot="$5" "file://${PWD// /%20}/$1" 2>/dev/null
}
mkdir -p out
for i in ${=FRAMES:-1 2 3 4 5 6 7 8}; do
  shot "screenshots.html?f=$i" 1080 1920 1.5 "out/_f$i.png"
  magick "out/_f$i.png" -crop 1620x2880+0+0 +repage -strip "out/phone_0$i.png" && rm "out/_f$i.png"
done
[[ -f feature.html ]] && { shot feature.html 1024 500 2 out/_feat.png; magick out/_feat.png -resize 1024x500! -strip out/feature_graphic.png; rm out/_feat.png; }
ls -la out
