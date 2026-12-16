# Reproducible headless Android emulator image for the real-device journey.
#
# Build on a Linux host with KVM (see docs/EMULATOR.md):
#   docker build -f docker/emulator/Dockerfile -t originos-emulator .
#   docker run --rm --device /dev/kvm -v "$PWD":/workspace originos-emulator
#
# The project is mounted at /workspace so the image always tests the checkout
# you pass to it; the pinned command-line tools, SDK packages and system image
# below are what make the run reproducible across machines.
FROM ubuntu:24.04

ARG CMDLINE_TOOLS_VERSION=11076708
ARG ANDROID_API=35
ARG EMULATOR_API=34
ARG BUILD_TOOLS=35.0.0
ENV DEBIAN_FRONTEND=noninteractive
ENV ANDROID_HOME=/opt/android-sdk
ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
ENV PATH=/opt/android-sdk/emulator:/opt/android-sdk/platform-tools:/opt/android-sdk/cmdline-tools/latest/bin:${PATH}

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        ca-certificates \
        curl \
        git \
        openjdk-17-jdk-headless \
        unzip \
        libasound2t64 \
        libgbm1 \
        libgl1 \
        libnss3 \
        libpulse0 \
        libvulkan1 \
        libx11-6 \
        libxcomposite1 \
        libxcursor1 \
        libxdamage1 \
        libxrandr2 \
    && rm -rf /var/lib/apt/lists/*

RUN mkdir -p "${ANDROID_HOME}/cmdline-tools" \
    && curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_VERSION}_latest.zip" -o /tmp/cmdline-tools.zip \
    && unzip -q /tmp/cmdline-tools.zip -d /tmp \
    && mv /tmp/cmdline-tools "${ANDROID_HOME}/cmdline-tools/latest" \
    && rm /tmp/cmdline-tools.zip

RUN yes | sdkmanager --licenses > /dev/null 2>&1 || true
RUN sdkmanager \
        "platform-tools" \
        "emulator" \
        "platforms;android-${ANDROID_API}" \
        "build-tools;${BUILD_TOOLS}" \
        "system-images;android-${EMULATOR_API};google_apis;x86_64"
RUN echo "no" | avdmanager create avd \
        --name journey \
        --package "system-images;android-${EMULATOR_API};google_apis;x86_64" \
        --device pixel_5 \
        --force

COPY docker/emulator/entrypoint.sh /usr/local/bin/entrypoint.sh
RUN chmod +x /usr/local/bin/entrypoint.sh

WORKDIR /workspace
ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]
