#!/usr/bin/env bash
# Linux x86_64. Compile independently for each Android ABI.
set -euo pipefail
export LC_ALL=C TZ=UTC SOURCE_DATE_EPOCH=1740787200
here=$(cd "$(dirname "$0")" && pwd)
abi=$1
case "$abi" in
  arm64-v8a)    target=aarch64-linux-android; arch=aarch64; ssl=android-arm64 ;;
  armeabi-v7a)  target=armv7a-linux-androideabi; arch=arm; ssl=android-arm ;;
  x86)          target=i686-linux-android; arch=x86; ssl=android-x86 ;;
  x86_64)       target=x86_64-linux-android; arch=x86_64; ssl=android-x86_64 ;;
  *) exit 2 ;;
esac
export ANDROID_NDK_ROOT="${ANDROID_HOME:?}/ndk/29.0.14206865"
export ANDROID_NDK_HOME="$ANDROID_NDK_ROOT"
bin=$ANDROID_NDK_ROOT/toolchains/llvm/prebuilt/linux-x86_64/bin
export PATH="$bin:$PATH"
cc="$target"28-clang
command -v "$cc"
out=$(realpath -m "$here/../build/native/$abi")
mkdir -p "$out/sources" "$out/bin"
bash "$here/sources.sh" "$out/sources"
cp "$here"/{SHA256SUMS,build.sh,sources.sh} "$out/sources/"
work=$(mktemp -d)
cd "$work"
prefix="$work/install"
mkdir -p "$prefix/lib/pkgconfig" "$prefix/include/lame"
jobs=${JOBS:-4}
for file in "$out"/sources/*.tar.*; do tar xf "$file"; done
export PKG_CONFIG_LIBDIR="$prefix/lib/pkgconfig" PKG_CONFIG_PATH=
flags="-O2 -fPIC -ffunction-sections -fdata-sections"
(
    cd zlib-1.4
    CC="$cc" AR=llvm-ar RANLIB=llvm-ranlib CFLAGS="$flags" ./configure --static --prefix=/usr
    make -j"$jobs" libz.a
    cp libz.a "$prefix/lib/"
    cp zlib.h zconf.h "$prefix/include/"
)
(
    cd openssl-3.5.10
    ./Configure "$ssl" -D__ANDROID_API__=28 no-shared no-tests no-module no-dso no-engine \
        --prefix=/usr --openssldir=/etc/ssl $flags
    make -j"$jobs" build_libs > "$work/openssl.log"
    cp libssl.a libcrypto.a "$prefix/lib/"
    cp -R include/openssl "$prefix/include/"
    # Do not let pkg-config resolve any host libraries.
    printf 'Name: openssl\nDescription: OpenSSL Android\nVersion: 3.5.10\nLibs: -lssl -lcrypto -ldl\n' > "$prefix/lib/pkgconfig/openssl.pc"
)
(
    cd lame-3.100
    CC="$cc" AR=llvm-ar RANLIB=llvm-ranlib NM=llvm-nm STRIP=llvm-strip \
    CFLAGS="$flags -Wno-error=implicit-function-declaration -Wno-error=incompatible-pointer-types" \
        ./configure --host="$target" --prefix=/usr --disable-shared --enable-static \
        --disable-frontend --disable-decoder --disable-nasm --disable-gtktest > "$work/lame.log"
    # The i686 configure probe injects -mtune=native. Never tune for the CI host.
    if [[ $abi == x86 ]]; then
        find libmp3lame -name Makefile -exec sed -i 's/-mtune=native/-mtune=generic/g;s/-march=native/-march=i686/g' {} +
    fi
    make -j"$jobs" -C libmp3lame >> "$work/lame.log"
    if grep -Eq -- '-m(arch|tune)=native' "$work/lame.log"; then exit 1; fi
    cp libmp3lame/.libs/libmp3lame.a "$prefix/lib/"
    cp include/lame.h "$prefix/include/lame/"
)
cd ffmpeg-7.1.1
asm=()
# The i686 MMX scaler uses absolute relocations that cannot be linked into an Android PIE.
if [[ $abi == x86 ]]; then asm+=(--disable-asm); fi
./configure --prefix=/usr --target-os=android --arch="$arch" --enable-cross-compile \
    --cc="$cc" --cxx="$target"28-clang++ --ld="$cc" --ar=llvm-ar --nm=llvm-nm \
    --ranlib=llvm-ranlib --strip=llvm-strip --pkg-config=pkg-config --pkg-config-flags=--static \
    "${asm[@]}" --extra-cflags="$flags -I../install/include" \
    --extra-ldflags="-L../install/lib -pie -Wl,--gc-sections,-z,max-page-size=16384,-z,now,-z,relro" \
    --enable-static --disable-shared --enable-pic --enable-gpl --enable-version3 \
    --disable-autodetect --enable-zlib --enable-openssl --enable-libmp3lame \
    --disable-debug --disable-doc --disable-x86asm --disable-ffplay --disable-avdevice \
    --disable-encoders --enable-encoder=libmp3lame,mjpeg,png,aac,flac,pcm_s16le \
    > "$work/configure.log" || { tail -100 ffbuild/config.log; exit 1; }
cp "$work/configure.log" "$out/configuration.txt"
make -j"$jobs" ffmpeg ffprobe > "$work/ffmpeg.log"
for tool in ffmpeg ffprobe; do
    file="$out/bin/lib$tool.so"
    llvm-strip --strip-all "$tool" -o "$file"
    llvm-readelf -h -l -d "$file" > "$out/$tool.elf"
    grep -E 'Machine:|LOAD |NEEDED|interpreter' "$out/$tool.elf"
    if grep NEEDED "$out/$tool.elf" | grep -Ev '\[lib(c|m|dl|log)\.so\]'; then exit 1; fi
    grep -q 'Requesting program interpreter: /system/bin/linker' "$out/$tool.elf"
    awk '$1=="LOAD" {n++; if ($NF != "0x4000" && $NF != "0x10000") exit 1} END{if (!n) exit 1}' "$out/$tool.elf"
done
cd "$out"
sha256sum bin/* > binaries.sha256
tar --mtime="@$SOURCE_DATE_EPOCH" --sort=name --owner=0 --group=0 -cf - -C bin libffmpeg.so libffprobe.so | \
    xz -T1 -6 --lzma2=dict=64MiB > "$abi.tar.xz"
ls -lh bin "$abi.tar.xz"
