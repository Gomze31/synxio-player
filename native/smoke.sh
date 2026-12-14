#!/usr/bin/env bash
# Isolated Android emulator. CheckNotices separately checks the same digests in the APK.
set -euo pipefail
archive=$1
tmp=$(mktemp -d)
mkdir -p "$tmp/jni/x86_64"
tar -xJf "$archive" -C "$tmp/jni/x86_64" libffmpeg.so libffprobe.so
grep '  jni/x86_64/' native/binaries.sha256 > "$tmp/checksums"
(cd "$tmp" && sha256sum --strict -c checksums)
export ANDROID_USER_HOME="$tmp/android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
trap 'if [[ -n ${emulator_pid:-} ]]; then kill "$emulator_pid" 2>/dev/null || true; fi' EXIT
export ANDROID_SERIAL=emulator-5554
image='system-images;android-35;google_apis;x86_64'
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
sdkmanager "$image" "emulator" >/dev/null
avd="$ANDROID_AVD_HOME/nativecheck.avd"
avdmanager create avd --name nativecheck --path "$avd" --package "$image" --device pixel_6 --force <<< no
test -s "$avd/config.ini"
# Some command-line tools put the index under the XDG directory instead.
printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-35\n' "$avd" > "$ANDROID_AVD_HOME/nativecheck.ini"
emulator -list-avds | grep -Fx nativecheck
emulator -avd nativecheck -port 5554 -no-window -no-snapshot -no-boot-anim -no-audio -gpu swiftshader >"$tmp/emulator.log" 2>&1 &
emulator_pid=$!
for i in {1..120}; do
    if ! kill -0 "$emulator_pid"; then tail -60 "$tmp/emulator.log"; exit 1; fi
    if [[ $(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then break; fi
    sleep 2
done
adb shell getprop sys.boot_completed | tr -d '\r' | grep -x 1
for tool in libffmpeg.so libffprobe.so; do
    adb push "$tmp/jni/x86_64/$tool" "/data/local/tmp/$tool"
done
adb shell 'cd /data/local/tmp && chmod 755 libffmpeg.so libffprobe.so &&
    ./libffmpeg.so -version && ./libffprobe.so -version &&
    dd if=/dev/zero of=silence.pcm bs=88200 count=2 &&
    ./libffmpeg.so -v error -nostdin -y -f s16le -ar 44100 -ac 1 -i silence.pcm -metadata title=Synxio -c:a libmp3lame -q:a 0 sample.mp3 &&
    ./libffmpeg.so -v error -nostdin -y -ss 0.1 -i sample.mp3 -t 0.8 -map 0 -map_metadata 0 -c copy cut.mp3 &&
    ./libffprobe.so -v error -of json -show_entries stream=codec_name:format=duration:format_tags=title cut.mp3 > result.json'
adb pull /data/local/tmp/result.json "$tmp/result.json"
jq -e '.streams[0].codec_name == "mp3" and .format.tags.title == "Synxio" and (.format.duration | tonumber | . > 0.65 and . < 1.0)' "$tmp/result.json"
