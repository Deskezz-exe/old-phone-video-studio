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

find /root -name SKILL.md -path '*hyperframes*' | grep . || { echo "The skills are missing"; exit 1; }

cp -r /smoke /tmp/smoke
cd /tmp/smoke
# The same modest settings a phone uses.
time hyperframes render --workers 1 --low-memory-mode --quality draft --output /tmp/smoke.mp4
ffprobe -v error -show_entries stream=codec_name,width,height,nb_frames -of default=nw=1 /tmp/smoke.mp4
ffprobe -v error -select_streams v -show_entries stream=width,height -of csv=p=0 /tmp/smoke.mp4 | grep -qx '1080,1920'
