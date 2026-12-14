#!/usr/bin/env bash
# Run only on an isolated CI emulator. Test the actual APK executables, using silence.
set -euo pipefail
apk=$1
tmp=$(mktemp -d)
trap 'if [[ -n ${emulator_pid:-} ]]; then kill "$emulator_pid" 2>/dev/null || true; fi' EXIT
export ANDROID_SERIAL=emulator-5554
image='system-images;android-35;google_apis;x86_64'
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
sdkmanager "$image" "emulator" >/dev/null
echo no | avdmanager create avd --name nativecheck --package "$image" --force
emulator -avd nativecheck -port 5554 -no-window -no-snapshot -no-boot-anim -no-audio -gpu swiftshader_indirect >"$tmp/emulator.log" 2>&1 &
emulator_pid=$!
timeout 240 adb wait-for-device || { tail -60 "$tmp/emulator.log"; exit 1; }
for tool in libffmpeg.so libffprobe.so; do
    unzip -p "$apk" "lib/x86_64/$tool" > "$tmp/$tool"
    adb push "$tmp/$tool" "/data/local/tmp/$tool"
done
adb shell 'cd /data/local/tmp && chmod 755 libffmpeg.so libffprobe.so &&
    ./libffmpeg.so -version && ./libffprobe.so -version &&
    dd if=/dev/zero of=silence.pcm bs=88200 count=2 &&
    ./libffmpeg.so -v error -nostdin -y -f s16le -ar 44100 -ac 1 -i silence.pcm -metadata title=Synxio -c:a libmp3lame -q:a 0 sample.mp3 &&
    ./libffmpeg.so -v error -nostdin -y -ss 0.1 -i sample.mp3 -t 0.8 -map 0 -map_metadata 0 -c copy cut.mp3 &&
    ./libffprobe.so -v error -of json -show_entries stream=codec_name:format=duration:format_tags=title cut.mp3 > result.json'
adb pull /data/local/tmp/result.json "$tmp/result.json"
jq -e '.streams[0].codec_name == "mp3" and .format.tags.title == "Synxio" and (.format.duration | tonumber | . > 0.65 and . < 1.0)' "$tmp/result.json"
