package ghub;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** The fingerprint (SHA-256) of ghub.jar, to compare with the published one. */
final class Safety {

    private Safety() {}

    /** Where ghub.jar was loaded from, or null. */
    static Path jar() {
        try {
            java.net.URL u = Safety.class.getProtectionDomain().getCodeSource().getLocation();
            Path p = Paths.get(u.toURI());
            return Files.isRegularFile(p) ? p : null;
        } catch (Exception e) {
            return null;
        }
    }

    static String sha256(Path p) throws IOException {
        try (InputStream in = Files.newInputStream(p)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            int k;
            while ((k = in.read(buf)) > 0) md.update(buf, 0, k);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 not available");
        }
    }

    /** Java's main version number: 11, 17, 21, ... */
    static int javaMajor() {
        String v = System.getProperty("java.specification.version", "0");
        try { return Integer.parseInt(v.startsWith("1.") ? v.substring(2) : v); }
        catch (NumberFormatException e) { return 0; }
    }

    /** The Git commands (Stage 4, in ghub_git.jar) need Java 17 or newer. */
    static final int GIT_NEEDS_JAVA = 17;

    static void version(Args a) {
        Out.local("_ghub_version", Version.VERSION);
        Out.local("_ghub_date", Version.DATE);
        Out.local("_ghub_api_version", Version.API_VERSION);
        Out.local("_ghub_java", Tls.javaVersion());
        Out.local("_ghub_tls_allowed", String.join(" ", Tls.allowed()));
        Path j = jar();
        Out.local("_ghub_jar", j == null ? "" : j.toString().replace('\\', '/'));
        String h = "";
        if (j != null) try { h = sha256(j); } catch (IOException e) { h = ""; }
        Out.local("_ghub_sha256", h);
    }
}
