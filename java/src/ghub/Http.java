package ghub;

import java.io.IOException;
import java.io.InputStream;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every request ghub sends goes through this class.
 *
 * - Requests go only to GitHub's own addresses (Config.GITHUB_HOSTS), or to the practice server on this
 *   computer when -ghub set server- has been used.
 * - Connections to GitHub are always encrypted (TLS 1.3 or 1.2) with the standard certificate checks.
 *   There is no option to turn these off.
 * - Redirects are never followed automatically. A redirect to an allowed address is followed here;
 *   a redirect anywhere else stops the command.
 * - Replies larger than MAX_BODY are refused rather than read into memory.
 */
public final class Http {

    private Http() {}

    /** Largest reply read into memory (bytes). Larger downloads are streamed to disk from Stage 2. */
    static long MAX_BODY = 50L * 1024 * 1024;

    private static HttpClient client;
    static boolean proxyLoaded = false;
    /** Test hook: multiplier for retry pauses. */
    static double pauseScale = 1.0;
    /** Sign-in token for the session (Stage 1). Held in memory only; never printed, logged or returned to Stata. */
    static String token = null;

    // ------------------------------------------------------------ what the last reply told us
    static Tls.Info tls;
    static String rateLimit = "", rateRemaining = "", rateReset = "";

    public static final class Response {
        public final int status;
        public final byte[] body;
        public final String contentType;
        String location, retryAfter;
        Response(int status, byte[] body, String contentType) {
            this.status = status; this.body = body; this.contentType = contentType;
        }
        public String text() { return body == null ? "" : new String(body, StandardCharsets.UTF_8); }
        public Object json() throws ApiException {
            String t = text().trim();
            if (t.isEmpty()) return Json.NULL;
            try { return Json.parse(t); }
            catch (IllegalArgumentException e) {
                throw new ApiException(status, "GitHub's reply was not valid JSON: "
                        + Out.smclSafe(t.length() > 200 ? t.substring(0, 200) + "..." : t), 198);
            }
        }
    }

    public static final class Req {
        final String method;
        final String path;
        final LinkedHashMap<String, String> query = new LinkedHashMap<>();
        boolean idempotent;
        Req(String method, String path) {
            this.method = method;
            this.path = path;
            this.idempotent = method.equals("GET");
        }
        Req q(String k, String v) { if (v != null && !v.isEmpty()) query.put(k, v); return this; }
    }

    public static Req get(String path) { return new Req("GET", path); }

    static synchronized HttpClient client() {
        if (client == null) {
            if (!proxyLoaded) { Stata.loadProxySettings(); proxyLoaded = true; }
            client = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(30))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .sslParameters(Tls.parameters())
                    .proxy(ProxySelector.getDefault())
                    .build();
        }
        return client;
    }

    /** Drop the client so proxy settings are read again on the next request. */
    static synchronized void reset() { client = null; proxyLoaded = false; }

    /** The full address of a request. The path must be a plain path on the GitHub API. */
    static URI url(Req r) throws ApiException {
        String p = r.path == null ? "" : r.path.trim();
        if (!p.startsWith("/") || p.startsWith("//") || p.contains("://") || p.contains("\\")
                || p.contains("..") || p.indexOf('\n') >= 0 || p.indexOf('\r') >= 0) {
            throw new ApiException("a GitHub API path starts with one slash and names a place on GitHub, as in /rate_limit; "
                    + Out.smclSafe(p) + " is not such a path");
        }
        StringBuilder url = new StringBuilder(Config.baseUrl()).append(p);
        boolean first = !p.contains("?");
        for (Map.Entry<String, String> e : r.query.entrySet()) {
            url.append(first ? '?' : '&');
            first = false;
            url.append(enc(e.getKey())).append('=').append(enc(e.getValue()));
        }
        URI u;
        try { u = URI.create(url.toString()); }
        catch (IllegalArgumentException e) { throw new ApiException("the path " + Out.smclSafe(p) + " is not a valid address"); }
        if (!Config.allowed(u)) throw new ApiException(0, "ghub sends requests only to GitHub; it will not contact "
                + Out.smclSafe(String.valueOf(u.getHost())), 672);
        return u;
    }

    public static Response send(Req r) throws ApiException {
        Tls.guard();
        URI target = url(r);
        int attempt = 0, hops = 0;
        while (true) {
            attempt++;
            Response resp;
            try {
                resp = once(r, target);
            } catch (java.net.http.HttpTimeoutException e) {
                if (r.idempotent && attempt <= 2) { Out.note("no reply within " + Config.timeoutSeconds + " seconds; trying again"); continue; }
                throw new ApiException(0, "no reply from " + target.getHost() + " within " + Config.timeoutSeconds
                        + " seconds (" + r.method + " " + Out.smclSafe(r.path) + ")", 631);
            } catch (IOException e) {
                String why = Tls.failure(e);
                if (why != null) {
                    // never retried and never worked around: nothing is sent over a connection that failed these checks
                    throw new ApiException(0, "the secure connection to " + Out.smclSafe(target.getHost()) + " was refused: "
                            + Out.smclSafe(why) + ". ghub only connects when the server's certificate is valid and belongs to"
                            + " the server. If your network replaces certificates, ask your IT team; ghub cannot switch this"
                            + " check off", 631);
                }
                if (r.idempotent && attempt <= 3) {
                    Out.note("network problem (" + Out.smclSafe(why(e)) + "); trying again in "
                            + (5 * attempt) + " seconds");
                    sleep((long) (5000L * attempt * pauseScale));
                    continue;
                }
                throw new ApiException(0, "could not reach " + Out.smclSafe(target.getHost()) + ": "
                        + Out.smclSafe(why(e)) + ". Check your internet or proxy settings"
                        + " (Stata's {bf:set httpproxy} settings are used)", 631);
            } catch (InterruptedException e) {
                throw new ApiException.Break();
            }

            int st = resp.status;
            if (st >= 200 && st < 300) return resp;
            if (st == 301 || st == 302 || st == 303 || st == 307 || st == 308) {
                URI to = null;
                try { if (resp.location != null) to = target.resolve(resp.location.trim()); }
                catch (IllegalArgumentException e) { to = null; }
                if (to == null || !Config.allowed(to)) {
                    throw new ApiException(st, "GitHub asked to send this request to another address ("
                            + Out.smclSafe(to == null ? "no address given" : String.valueOf(to.getHost()))
                            + "); ghub sends requests only to GitHub, so it stopped", 672);
                }
                if (++hops > 5) throw new ApiException(st, "the request was redirected more than 5 times", 672);
                Out.debug("redirect within GitHub to " + to.getRawPath());
                target = to;
                attempt--;
                continue;
            }
            String msg = Out.smclSafe(errorMessage(resp));
            boolean outOfRequests = (st == 403 || st == 429) && "0".equals(rateRemaining);
            if (outOfRequests) {
                throw new ApiException(st, "GitHub's limit of " + Out.smclSafe(rateLimit) + " requests an hour is used up"
                        + resetText() + ". Signing in raises the limit (from Stage 1)", 677);
            }
            if ((st == 429 || st == 403) && resp.retryAfter != null && attempt <= 3) {
                long secs = seconds(resp.retryAfter);
                if (secs > 0 && secs <= 120) {
                    Out.note("GitHub asked ghub to slow down; waiting " + secs + " seconds");
                    sleep((long) (secs * 1000L * pauseScale));
                    continue;
                }
            }
            if (st >= 500 && r.idempotent && attempt <= 2) {
                Out.note("GitHub had a problem on its side (error " + st + "); trying again in 5 seconds");
                sleep((long) (5000 * pauseScale));
                continue;
            }
            throw new ApiException(st, describe(st, msg));
        }
    }

    private static Response once(Req r, URI uri) throws IOException, InterruptedException, ApiException {
        HttpRequest.Builder b = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(Config.timeoutSeconds))
                .header("User-Agent", "ghub-stata/" + Version.VERSION)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", Version.API_VERSION);
        // the sign-in token goes only to an allowed address (checked again here, also after a redirect)
        if (token != null && Config.allowed(uri)) b.header("Authorization", "Bearer " + token);
        b.method(r.method, HttpRequest.BodyPublishers.noBody());
        Out.debug(r.method + " " + uri);
        HttpResponse<InputStream> hr = client().send(b.build(), HttpResponse.BodyHandlers.ofInputStream());
        tls = hr.sslSession().isPresent() ? Tls.of(hr.sslSession().get(), uri) : Tls.plain(uri);
        rateLimit = hr.headers().firstValue("x-ratelimit-limit").orElse(rateLimit);
        rateRemaining = hr.headers().firstValue("x-ratelimit-remaining").orElse("");
        rateReset = hr.headers().firstValue("x-ratelimit-reset").orElse(rateReset);
        try (InputStream in = hr.body()) {
            byte[] body = readCapped(in);
            Response resp = new Response(hr.statusCode(), body, hr.headers().firstValue("Content-Type").orElse(""));
            resp.location = hr.headers().firstValue("Location").orElse(null);
            resp.retryAfter = hr.headers().firstValue("Retry-After").orElse(null);
            return resp;
        }
    }

    /** Reads a reply into memory, stopping with an error at MAX_BODY so a hostile reply cannot use up memory. */
    static byte[] readCapped(InputStream in) throws IOException, ApiException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        long total = 0;
        int k;
        while ((k = in.read(buf)) > 0) {
            total += k;
            if (total > MAX_BODY) throw new ApiException(0, "the reply is larger than " + (MAX_BODY / (1024 * 1024))
                    + " MB, more than ghub reads into memory; it was not read", 677);
            out.write(buf, 0, k);
            if (Stata.breakPressed()) throw new ApiException.Break();
        }
        return out.toByteArray();
    }

    /** A network error in plain words (Java often gives no text for a refused connection). */
    static String why(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.net.ConnectException) return "the connection was refused or nothing is listening there";
            if (t instanceof java.net.UnknownHostException) return "the address could not be found (no internet, or a name-lookup problem)";
            if (t instanceof java.nio.channels.UnresolvedAddressException) return "the address could not be found (no internet, or a name-lookup problem)";
        }
        String m = e.getMessage();
        return (m == null || m.isEmpty() || m.equals("null")) ? "no connection could be made" : m;
    }

    /** Sleep in small steps so the Break key still works. */
    static void sleep(long ms) throws ApiException {
        long end = System.currentTimeMillis() + ms;
        while (true) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return;
            try { Thread.sleep(Math.min(left, 250)); }
            catch (InterruptedException e) { throw new ApiException.Break(); }
            if (Stata.breakPressed()) throw new ApiException.Break();
        }
    }

    /** GitHub's error text: {"message": "..."}; an HTML page says nothing useful. */
    static String errorMessage(Response resp) {
        String t = resp.text().trim();
        if (t.startsWith("{")) {
            try {
                String m = Json.getString(Json.parse(t), "message");
                if (m != null && !m.isEmpty()) return m;
            } catch (IllegalArgumentException ignore) { /* fall through */ }
        }
        if (t.startsWith("<")) return "";
        return t.length() > 300 ? t.substring(0, 300) + "..." : t;
    }

    static String describe(int st, String msg) {
        String base;
        switch (st) {
            case 400: case 422: base = "GitHub could not accept the request (error " + st + ")"; break;
            case 401: base = "not signed in, or the sign-in is no longer valid (error 401)"; break;
            case 403: base = "not allowed (error 403)"; break;
            case 404: base = "not found (error 404). GitHub also answers this for a private repo you are not signed in to"; break;
            case 410: base = "GitHub no longer supports the API version ghub uses (error 410); update ghub"; break;
            default: base = "GitHub answered with error " + st;
        }
        return (msg == null || msg.isEmpty()) ? base : base + ": " + msg;
    }

    static long seconds(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0; }
    }

    /** ", until 14:05 UTC" from the reset time GitHub sends (seconds since 1970), or "". */
    static String resetText() {
        long t = seconds(rateReset);
        if (t <= 0) return "";
        java.time.ZonedDateTime z = java.time.Instant.ofEpochSecond(t).atZone(java.time.ZoneOffset.UTC);
        return "; it starts again at " + z.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) + " UTC";
    }

    static String enc(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
