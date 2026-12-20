FROM ubuntu:24.04
ENV ANDROID_HOME=/opt/android LC_ALL=C TZ=UTC
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
    ca-certificates curl unzip build-essential pkg-config perl xz-utils file && rm -rf /var/lib/apt/lists/*
RUN curl --fail --proto '=https' --retry 4 -o /tmp/ndk.zip https://dl.google.com/android/repository/android-ndk-r29-linux.zip && \
    echo '87e2bb7e9be5d6a1c6cdf5ec40dd4e0c6d07c30b  /tmp/ndk.zip' | sha1sum -c - && \
    mkdir -p "$ANDROID_HOME/ndk" && unzip -q /tmp/ndk.zip -d /opt && \
    mv /opt/android-ndk-r29 "$ANDROID_HOME/ndk/29.0.14206865" && rm /tmp/ndk.zip
WORKDIR /work
ENTRYPOINT ["bash","native/build.sh"]
