#!/bin/bash
# Builds the Linux environment, tests it and packs it into dist/. Needs Docker and pigz on an arm64 machine.
set -euo pipefail
cd "$(dirname "$0")"
set -a
. ./versions.env
set +a

tag="environment:$ENVIRONMENT_VERSION"
repository=${GITHUB_REPOSITORY:-Deskezz-exe/old-phone-video-studio}

docker build --platform linux/arm64 --tag "$tag" \
  --build-arg DEBIAN_IMAGE --build-arg NODE_VERSION --build-arg NODE_SHA256 \
  --build-arg OPENCODE_VERSION --build-arg HYPERFRAMES_VERSION .

docker run --rm --shm-size=1g -v "$PWD/smoke:/smoke:ro" -v "$PWD/smoke.sh:/smoke.sh:ro" "$tag" bash /smoke.sh

version_of() { docker run --rm "$tag" dpkg-query -W -f '${Version}' "$1"; }
browser=$(version_of chromium-headless-shell)
ffmpeg=$(version_of ffmpeg)
debian=$(docker run --rm "$tag" cat /etc/debian_version)

container=$(docker create "$tag")
trap 'docker rm "$container" >/dev/null' EXIT
docker export "$container" | python3 pack.py \
  --version "$ENVIRONMENT_VERSION" \
  --url-base "https://github.com/$repository/releases/download/env-v$ENVIRONMENT_VERSION" \
  --output dist \
  --component "debian=$debian" --component "node=$NODE_VERSION" \
  --component "opencode=$OPENCODE_VERSION" --component "hyperframes=$HYPERFRAMES_VERSION" \
  --component "browser=$browser" --component "ffmpeg=$ffmpeg"
