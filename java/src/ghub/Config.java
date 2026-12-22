package ghub;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Settings for the current Stata session, held only in Java memory.
 * They are gone after -discard- or a restart, and nothing here is written to disk.
 */
final class Config {

    private Config() {}

    /** The only addresses ghub sends requests to. A sign-in token (from Stage 1) goes to these and nowhere else. */
    static final List<String> GITHUB_HOSTS = Arrays.asList("api.github.com", "uploads.github.com", "github.com");

    static final String GITHUB_API = "https://api.github.com";

    /** Set by -ghub set server- to the practice server on this computer; null means the real GitHub. */
    static String practiceServer = null;

    static int timeoutSeconds = 60;

    static String baseUrl() { return practiceServer != null ? practiceServer : GITHUB_API; }

    static boolean usingPractice() { return practiceServer != null; }

    /**
     * Point ghub at the practice server. Only an address on this computer is accepted
     * (http://localhost:port or http://127.0.0.1:port): ghub never sends anything to another server.
     */
    static void setPracticeServer(String s) throws ApiException {
        String t = s == null ? "" : s.trim();
        while (t.endsWith("/")) t = t.substring(0, t.length() - 1);
        URI u;
        try { u = new URI(t); } catch (Exception e) { u = null; }
        String scheme = u == null || u.getScheme() == null ? "" : u.getScheme().toLowerCase(Locale.ROOT);
        String host = u == null || u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
        boolean local = host.equals("localhost") || host.equals("127.0.0.1");
        boolean plain = u != null && u.getRawUserInfo() == null && u.getRawQuery() == null && u.getRawFragment() == null
                && (u.getRawPath() == null || u.getRawPath().isEmpty());
        if (!scheme.equals("http") || !local || !plain || u.getPort() < 1) {
            throw new ApiException("{bf:ghub set server} takes only the practice server on this computer, written as"
                    + " http://localhost:8765 (start it with {bf:ghub_mock start}). ghub talks to GitHub by itself;"
                    + " no other address can be set");
        }
        practiceServer = t;
    }

    static void clearPracticeServer() { practiceServer = null; }

    /** True when ghub may send a request to this address. */
    static boolean allowed(URI u) {
        if (u == null || u.getHost() == null || u.getScheme() == null) return false;
        String host = u.getHost().toLowerCase(Locale.ROOT);
        if (practiceServer != null) {
            URI p = URI.create(practiceServer);
            return u.getScheme().equalsIgnoreCase("http") && host.equals(p.getHost().toLowerCase(Locale.ROOT))
                    && u.getPort() == p.getPort();
        }
        return u.getScheme().equalsIgnoreCase("https") && GITHUB_HOSTS.contains(host)
                && (u.getPort() == -1 || u.getPort() == 443);
    }
}
