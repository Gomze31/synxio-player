import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

// Run from the repository root with JDK 21. Accepts APKs and Android App Bundles.
class CheckNotices {
    static void require(boolean valid, String reason) {
        if (!valid) throw new IllegalStateException(reason);
    }

    static String digest(InputStream input) throws Exception {
        try (input) {
            var hash = MessageDigest.getInstance("SHA-256");
            input.transferTo(new DigestOutputStream(OutputStream.nullOutputStream(), hash));
            return HexFormat.of().formatHex(hash.digest());
        }
    }

    static void check(Path file, boolean github) throws Exception {
        try (var zip = new ZipFile(file.toFile())) {
            String prefix = (file.toString().endsWith(".aab") ? "base/" : "") + "assets/licenses/";
            for (String flavor : List.of("main", "github")) {
                Path dir = Path.of("app/src", flavor, "assets/licenses");
                try (var stream = Files.list(dir)) {
                    for (Path asset : stream.filter(Files::isRegularFile).toList()) {
                        var entry = zip.getEntry(prefix + asset.getFileName());
                        boolean required = github || flavor.equals("main");
                        require(required == (entry != null), "Wrong variant or missing notice " + asset);
                        if (required) require(digest(Files.newInputStream(asset)).equals(digest(zip.getInputStream(entry))),
                                "Modified notice " + asset);
                    }
                }
            }
            // Les APK par architecture ne doivent contenir que les paires de leurs ABI.
            var entries = zip.stream().filter(e -> e.getName().matches(
                    "(base/)?lib/[^/]+/lib(ffmpeg(\\.zip)?|ffprobe)\\.so")).toList();
            require(github == !entries.isEmpty(), "Unexpected FFmpeg packaging in " + file);
            if (github) {
                var expected = new HashMap<String, String>();
                for (String line : Files.readAllLines(Path.of("native/binaries.sha256"))) {
                    var fields = line.split("  ", 2);
                    require(fields.length == 2 && fields[0].matches("[0-9a-f]{64}"), "Invalid checksum");
                    expected.put(fields[1].replaceFirst("^jni/", "lib/"), fields[0]);
                }
                require(expected.size() == 8, "Invalid native inventory");
                if (file.getFileName().toString().contains("universal") || file.getFileName().toString().contains("debug")) {
                    require(entries.size() == 8, "Missing ABI in universal APK");
                }
                for (String line : Files.readAllLines(Path.of("native/runtime.sha256"))) {
                    var fields = line.split("  ", 2);
                    require(fields.length == 2 && fields[0].matches("[0-9a-f]{64}"), "Invalid runtime checksum");
                    expected.put(fields[1], fields[0]);
                }
                require(expected.size() == 20, "Invalid runtime inventory");
                boolean ytDlp = false;
                for (var item : zip.stream().filter(e -> e.getSize() == 3170726L).toList()) {
                    if (digest(zip.getInputStream(item)).equals(
                            "89a0d9058ea9018e380b7771898ff46e393a1986dcd13fef331693c87ce1fca4")) ytDlp = true;
                }
                require(ytDlp, "Missing or changed yt-dlp");
                var names = new HashSet<String>();
                for (var entry : entries) {
                    var name = entry.getName().replaceFirst("^base/", "");
                    require(names.add(name) && digest(zip.getInputStream(entry)).equals(expected.get(name)),
                            "Unknown or changed FFmpeg binary " + name);
                }
                var dirs = new HashSet<String>();
                for (String name : names) dirs.add(name.substring(0, name.lastIndexOf('/') + 1));
                for (String dir : dirs) {
                    require(names.contains(dir + "libffmpeg.so") && names.contains(dir + "libffprobe.so"),
                            "Missing FFmpeg or FFprobe in " + dir);
                    for (String part : List.of("libpython.so", "libpython.zip.so", "libqjs.so")) {
                        var item = zip.getEntry(dir + part);
                        require(item != null && digest(zip.getInputStream(item)).equals(expected.get(dir + part)),
                                "Missing or changed " + dir + part);
                    }
                }
            }
            System.out.println("OK " + file.getFileName());
        }
    }

    public static void main(String[] args) throws Exception {
        require(args.length >= 2 && Set.of("github", "play").contains(args[0]),
                "Usage: java scripts/CheckNotices.java github|play file.apk ...");
        for (int i = 1; i < args.length; i++) check(Path.of(args[i]), args[0].equals("github"));
    }
}
