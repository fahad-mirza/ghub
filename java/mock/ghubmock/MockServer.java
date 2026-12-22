package ghubmock;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * A practice GitHub on this computer, for trying and testing ghub without an account or a network.
 *
 * It listens only on this computer (127.0.0.1) and answers a small part of GitHub's REST API with
 * invented data. This first version knows /zen, /rate_limit and /versions; later stages add repos,
 * issues, releases and the rest.
 *
 * Start from Stata:  ghub_mock start [, port(#)]
 * Control addresses, for tests (all POST):
 *   /mock/reset                 back to the starting state
 *   /mock/fail?n=2&status=500   the next n API requests answer with that error
 *   /mock/ratelimit             API requests answer "rate limit used up" until reset
 *   /mock/slow?secs=1           the next API request answers "slow down, retry after secs"
 *   /mock/redirect?to=URL       the next API request is redirected to URL
 *   /mock/garbage               /rate_limit answers with text that is not JSON, until reset
 *   /mock/deep                  /rate_limit answers with JSON nested 300 levels deep, until reset
 *   /mock/big?mb=2              /rate_limit answers with that many megabytes, until reset
 *   /mock/stop                  stop the server
 * GET /mock/state               what the server saw: request count and the last request's headers
 */
public final class MockServer {

    private MockServer() {}

    private static HttpServer server;
    static final Object LOCK = new Object();

    static int failNext, failStatus, slowSecs, bigMb, apiRequests;
    static boolean outOfRequests, garbage, deep;
    static String redirectTo, lastUserAgent, lastApiVersion, lastAccept, lastAuth, lastPath;

    static void resetState() {
        failNext = 0; failStatus = 500; slowSecs = 0; bigMb = 0; apiRequests = 0;
        outOfRequests = false; garbage = false; deep = false;
        redirectTo = null; lastUserAgent = ""; lastApiVersion = ""; lastAccept = ""; lastAuth = ""; lastPath = "";
    }

    // ------------------------------------------------------------ javacall entry points

    public static int start(String[] args) {
        int p = 8765;
        for (String a : args) if (a.startsWith("port=")) p = Integer.parseInt(a.substring(5).trim());
        try {
            startServer(p);
            return 0;
        } catch (java.net.BindException e) {
            if (ping(p, "/mock/reset")) return 0;     // already running from an earlier call
            System.err.println("port " + p + " is in use by another program; choose another with port()");
            return 692;
        } catch (IOException e) {
            System.err.println("the practice server could not start on port " + p + ": " + e.getMessage());
            return 692;
        }
    }

    public static int stop(String[] args) {
        int p = 8765;
        for (String a : args) if (a.startsWith("port=")) p = Integer.parseInt(a.substring(5).trim());
        if (server != null) { server.stop(0); server = null; return 0; }
        ping(p, "/mock/stop");      // started by another class loader: ask it to stop
        return 0;
    }

    static boolean ping(int p, String path) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                    new java.net.URL("http://127.0.0.1:" + p + path).openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(2000);
            c.setReadTimeout(2000);
            int code = c.getResponseCode();
            c.disconnect();
            return code == 200;
        } catch (Exception e) {
            return false;
        }
    }

    public static synchronized void startServer(int p) throws IOException {
        if (server != null) { server.stop(0); server = null; }
        resetState();
        // 127.0.0.1 only: the practice server cannot be reached from another computer
        HttpServer s = HttpServer.create(new InetSocketAddress(java.net.InetAddress.getByName("127.0.0.1"), p), 0);
        s.createContext("/", MockServer::handle);
        s.setExecutor(Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "ghub-mock"); t.setDaemon(true); return t; }));
        s.start();
        server = s;
    }

    public static synchronized void stopServer() { if (server != null) { server.stop(0); server = null; } }

    // ------------------------------------------------------------ requests

    static void handle(HttpExchange x) throws IOException {
        try {
            synchronized (LOCK) { route(x); }
        } catch (Exception e) {
            send(x, 500, "application/json", "{\"message\":\"practice server fault: " + esc(String.valueOf(e)) + "\"}");
        } finally {
            x.close();
        }
    }

    static void route(HttpExchange x) throws IOException {
        String path = x.getRequestURI().getPath();
        String query = x.getRequestURI().getRawQuery();
        String method = x.getRequestMethod();
        x.getRequestBody().readAllBytes();

        if (path.startsWith("/mock/")) { control(x, method, path, query); return; }

        apiRequests++;
        lastPath = path;
        lastUserAgent = header(x, "User-Agent");
        lastApiVersion = header(x, "X-GitHub-Api-Version");
        lastAccept = header(x, "Accept");
        lastAuth = header(x, "Authorization");
        long reset = System.currentTimeMillis() / 1000 + 3600;
        int left = outOfRequests ? 0 : Math.max(0, 60 - apiRequests);
        x.getResponseHeaders().set("x-ratelimit-limit", "60");
        x.getResponseHeaders().set("x-ratelimit-remaining", Integer.toString(left));
        x.getResponseHeaders().set("x-ratelimit-reset", Long.toString(reset));
        x.getResponseHeaders().set("x-github-api-version-selected", lastApiVersion);

        if (failNext > 0) { failNext--; send(x, failStatus, "application/json", "{\"message\":\"Server Error\"}"); return; }
        if (outOfRequests) {
            send(x, 403, "application/json", "{\"message\":\"API rate limit exceeded for 127.0.0.1.\","
                    + "\"documentation_url\":\"https://docs.github.com/rest/overview/rate-limits-for-the-rest-api\"}");
            return;
        }
        if (slowSecs > 0) {
            x.getResponseHeaders().set("Retry-After", Integer.toString(slowSecs));
            slowSecs = 0;
            send(x, 429, "application/json", "{\"message\":\"You have exceeded a secondary rate limit.\"}");
            return;
        }
        if (redirectTo != null) {
            x.getResponseHeaders().set("Location", redirectTo);
            redirectTo = null;
            send(x, 302, "text/plain", "");
            return;
        }
        if (!method.equals("GET")) { send(x, 404, "application/json", notFound()); return; }

        if (path.equals("/zen")) { send(x, 200, "text/plain;charset=utf-8", "Practice makes progress."); return; }
        if (path.equals("/versions")) { send(x, 200, "application/json", "[\"2022-11-28\",\"2026-03-10\"]"); return; }
        if (path.equals("/rate_limit")) {
            if (garbage) { send(x, 200, "application/json", "<html>this is not JSON</html>"); return; }
            if (deep) {
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < 300; i++) b.append('[');
                for (int i = 0; i < 300; i++) b.append(']');
                send(x, 200, "application/json", b.toString());
                return;
            }
            if (bigMb > 0) {
                byte[] chunk = new byte[1024 * 1024];
                java.util.Arrays.fill(chunk, (byte) ' ');
                x.getResponseHeaders().set("Content-Type", "application/json");
                x.sendResponseHeaders(200, 0);
                try (OutputStream o = x.getResponseBody()) {
                    for (int i = 0; i < bigMb; i++) o.write(chunk);
                } catch (IOException e) { /* the reader stopped, as it should */ }
                return;
            }
            int used = 60 - left;
            String core = "{\"limit\":60,\"remaining\":" + left + ",\"reset\":" + reset + ",\"used\":" + used + ",\"resource\":\"core\"}";
            send(x, 200, "application/json", "{\"resources\":{\"core\":" + core + "},\"rate\":" + core + "}");
            return;
        }
        send(x, 404, "application/json", notFound());
    }

    static void control(HttpExchange x, String method, String path, String query) throws IOException {
        if (path.equals("/mock/state") && method.equals("GET")) {
            send(x, 200, "application/json", "{\"apiRequests\":" + apiRequests
                    + ",\"lastPath\":\"" + esc(lastPath) + "\",\"userAgent\":\"" + esc(lastUserAgent)
                    + "\",\"apiVersion\":\"" + esc(lastApiVersion) + "\",\"accept\":\"" + esc(lastAccept)
                    + "\",\"authorization\":\"" + esc(lastAuth) + "\"}");
            return;
        }
        if (!method.equals("POST")) { send(x, 405, "application/json", "{\"message\":\"use POST\"}"); return; }
        switch (path) {
            case "/mock/reset": resetState(); break;
            case "/mock/fail": failNext = num(query, "n", 1); failStatus = num(query, "status", 500); break;
            case "/mock/ratelimit": outOfRequests = true; break;
            case "/mock/slow": slowSecs = num(query, "secs", 1); break;
            case "/mock/redirect": redirectTo = text(query, "to"); break;
            case "/mock/garbage": garbage = true; break;
            case "/mock/deep": deep = true; break;
            case "/mock/big": bigMb = num(query, "mb", 2); break;
            case "/mock/stop":
                send(x, 200, "application/json", "{\"ok\":true}");
                final HttpServer s = server;
                server = null;
                if (s != null) new Thread(() -> s.stop(0)).start();
                return;
            default: send(x, 404, "application/json", notFound()); return;
        }
        send(x, 200, "application/json", "{\"ok\":true}");
    }

    // ------------------------------------------------------------ helpers

    static String notFound() {
        return "{\"message\":\"Not Found\",\"documentation_url\":\"https://docs.github.com/rest\",\"status\":\"404\"}";
    }

    static String header(HttpExchange x, String name) {
        String v = x.getRequestHeaders().getFirst(name);
        return v == null ? "" : v;
    }

    static String text(String query, String key) {
        if (query == null) return null;
        for (String part : query.split("&")) {
            int eq = part.indexOf('=');
            if (eq > 0 && part.substring(0, eq).equals(key)) {
                return java.net.URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    static int num(String query, String key, int dflt) {
        String v = text(query, key);
        try { return v == null ? dflt : Integer.parseInt(v.trim()); } catch (NumberFormatException e) { return dflt; }
    }

    static String esc(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : (s == null ? "" : s).toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 32) b.append(' ');
            else b.append(c);
        }
        return b.toString();
    }

    static void send(HttpExchange x, int status, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type", type);
        x.sendResponseHeaders(status, b.length == 0 ? -1 : b.length);
        if (b.length > 0) try (OutputStream o = x.getResponseBody()) { o.write(b); }
    }
}
