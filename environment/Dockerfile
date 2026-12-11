# The Linux system that the app unpacks on the phone. Built for linux/arm64 only; see build.sh.
ARG DEBIAN_IMAGE
FROM ${DEBIAN_IMAGE}

ARG NODE_VERSION
ARG NODE_SHA256
ARG OPENCODE_VERSION
ARG HYPERFRAMES_VERSION

SHELL ["/bin/bash", "-euo", "pipefail", "-c"]
ENV DEBIAN_FRONTEND=noninteractive

RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      ca-certificates curl git procps python3 xz-utils \
      chromium-headless-shell ffmpeg \
      fontconfig fonts-liberation fonts-noto-color-emoji fonts-noto-core fonts-noto-mono \
 && apt-get clean \
 && rm -rf /var/lib/apt/lists/* /var/log/apt /var/log/dpkg.log

RUN curl -fsSL --retry 5 -o /tmp/node.tar.xz \
      "https://nodejs.org/dist/v${NODE_VERSION}/node-v${NODE_VERSION}-linux-arm64.tar.xz" \
 && echo "${NODE_SHA256}  /tmp/node.tar.xz" | sha256sum --check \
 && tar -xJf /tmp/node.tar.xz -C /usr/local --strip-components=1 --no-same-owner \
      --exclude='*/include' --exclude='*/share' --exclude='*.md' \
 && rm /tmp/node.tar.xz

COPY studio.sh /etc/profile.d/studio.sh
ENV BASH_ENV=/etc/profile.d/studio.sh

# HyperFrames recognises the browser that can hand over frames quickly by this name.
RUN ln -s chromium-headless-shell /usr/lib/chromium/chrome-headless-shell

# Only the native opencode program: the @opencode/cli package would bring three copies of it.
RUN npm install -g --no-audit --no-fund \
      "@opencode/cli-linux-arm64@${OPENCODE_VERSION}" "hyperframes@${HYPERFRAMES_VERSION}" \
 && ln -s ../lib/node_modules/@opencode/cli-linux-arm64/bin/opencode /usr/local/bin/opencode \
 && npm cache clean --force \
 && rm -rf /root/.npm /tmp/*

# What the agent needs to know to make videos. It reads ~/.agents/skills; the copy for another agent goes.
RUN hyperframes skills update hyperframes hyperframes-cli hyperframes-registry media-use \
 && rm -rf /root/.npm /root/.cache /root/.claude /tmp/*

RUN fc-cache -f
