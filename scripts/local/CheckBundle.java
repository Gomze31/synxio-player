import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.jar.JarFile;
import java.io.OutputStream;

// Reading an entry activates the JDK's JAR signature verifier.
class CheckBundle {
    public static void main(String[] args) throws Exception {
        try (var jar = new JarFile(Path.of(args[0]).toFile(), true)) {
            if (jar.getEntry("base/manifest/AndroidManifest.xml") == null)
                throw new SecurityException("Missing base manifest");
            for (var entry : jar.stream().toList()) {
                if (entry.isDirectory() || entry.getName().matches("(?i)META-INF/(MANIFEST.MF|[^/]+\\.(RSA|SF|DSA|EC))")) continue;
                try (var in = jar.getInputStream(entry)) {
                    in.transferTo(OutputStream.nullOutputStream());
                }
                var signers = entry.getCodeSigners();
                if (signers == null || signers.length != 1) throw new SecurityException(entry.getName());
                var cert = signers[0].getSignerCertPath().getCertificates().get(0);
                var digest = MessageDigest.getInstance("SHA-256").digest(cert.getEncoded());
                if (!HexFormat.of().formatHex(digest).equals(args[1])) throw new SecurityException("Signer");
            }
        }
    }
}
