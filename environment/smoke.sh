#!/bin/bash
# Runs inside the environment: starts every tool and renders one second of video.
set -euo pipefail

echo "node         $(node --version)"
echo "opencode     $(opencode --version)"
echo "hyperframes  $(hyperframes --version)"
echo "browser      $("$HYPERFRAMES_BROWSER_PATH" --version)"
ffmpeg -hide_banner -version | head -n 1
git --version
python3 --version

for skill in hyperframes hyperframes-cli hyperframes-registry media-use; do
  test -f "/root/.agents/skills/$skill/SKILL.md" || { echo "The skill $skill is missing"; exit 1; }
done

cp -r /smoke /tmp/smoke
cd /tmp/smoke
for mode in --no-low-memory-mode --low-memory-mode; do
  echo "== $mode"
  time hyperframes render --workers 1 "$mode" --quality draft --output /tmp/smoke.mp4 | grep -v -e '█' -e '@hf-progress'
done
ffprobe -v error -show_entries stream=codec_name,width,height,nb_frames -of default=nw=1 /tmp/smoke.mp4
ffprobe -v error -select_streams v -show_entries stream=width,height -of csv=p=0 /tmp/smoke.mp4 | grep -qx '1080,1920'
