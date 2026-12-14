#!/usr/bin/env bash
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
mkdir -p "$1"
cd "$1"
fetch() {
    local file=${1##*/}
    if [[ ! -f $file ]]; then
        curl --fail --location --proto '=https' --proto-redir '=https' --retry 4 -o "$file.part" "$1"
        mv "$file.part" "$file"
    fi
}
fetch https://ffmpeg.org/releases/ffmpeg-7.1.1.tar.xz
fetch https://github.com/madler/zlib/releases/download/v1.4/zlib-1.4.tar.xz
[[ -f lame-3.100.tar.gz ]] || fetch https://deb.debian.org/debian/pool/main/l/lame/lame_3.100.orig.tar.gz
if [[ -f lame_3.100.orig.tar.gz ]]; then mv lame_3.100.orig.tar.gz lame-3.100.tar.gz; fi
fetch https://github.com/openssl/openssl/releases/download/openssl-3.5.10/openssl-3.5.10.tar.gz
sha256sum --strict -c "$here/SHA256SUMS"
