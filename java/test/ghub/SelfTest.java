package ghub;

import com.stata.sfi.Macro;
import com.stata.sfi.SFIToolkit;
import ghubmock.MockServer;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs every ghub command against the practice server, with stand-ins for Stata.
 * Needs no Stata, no network and no GitHub account. Run by build.sh in every build.
 */
public final class SelfTest {

    static int pass = 0, fail = 0;
    static String base;
    static final List<String> failures = new ArrayList<>();

    static void check(String what, boolean ok) {
        if (ok) pass++; else { fail++; failures.add(what); System.out.println("  FAIL: " + what); }
    }

    static int call(String method, String... args) throws Exception {
        Macro.locals.clear();
        SFIToolkit.log.setLength(0);
        return (int) Main.class.getMethod(method, String[].class).invoke(null, (Object) args);
    }

    static String L(String n) { String v = Macro.locals.get("_ghub_" + n); return v == null ? "" : v; }
    static String log() { return SFIToolkit.log.toString(); }

    static String mock(String method, String path) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
        c.setRequestMethod(method);
        String out = new String(c.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        c.disconnect();
        return out;
    }
    static void post(String path) throws Exception { mock("POST", path); }
    static Object state() throws Exception { return Json.parse(mock("GET", "/mock/state")); }

    static boolean refused(String server) {
        try { Config.setPracticeServer(server); return false; } catch (ApiException e) { return e.rc == 198; }
    }

    static int sendRc(String path) {
        try { Http.send(Http.get(path)); return 0; } catch (ApiException e) { return e.rc; }
    }

    public static void main(String[] argv) throws Exception {
        int port = 18765;
        MockServer.startServer(port);
        base = "http://localhost:" + port;
        Http.pauseScale = 0.001;

        // ---------------------------------------------------------------- text handling
        System.out.println("JSON and text");
        Object o = Json.parse("{\"a\":{\"b\":[1,\"two\",null,true]},\"id\":12345678901234567890}");
        check("JSON: nested value read", "two".equals(Json.scalarText(Json.asArray(Json.get(o, "a.b")).get(1))));
        check("JSON: long number keeps every digit", "12345678901234567890".equals(Json.getString(o, "id")));
        check("JSON: written and read back the same", Json.write(Json.parse(Json.write(o))).equals(Json.write(o)));
        boolean deepRefused = false;
        StringBuilder deep = new StringBuilder();
        for (int i = 0; i < 300; i++) deep.append('[');
        for (int i = 0; i < 300; i++) deep.append(']');
        try { Json.parse(deep.toString()); } catch (IllegalArgumentException e) { deepRefused = true; }
        check("JSON: 300 levels of nesting refused", deepRefused);
        boolean badRefused = false;
        try { Json.parse("{\"a\":1,}"); } catch (IllegalArgumentException e) { badRefused = true; }
        check("JSON: malformed text refused", badRefused);
        check("markup: braces made harmless", Out.smclSafe("{stata \"erase data.dta\":click}").indexOf("{stata") < 0);
        check("markup: control characters removed", Out.smclSafe("a\u0007b\nc").equals("a b c"));
        check("markup: ordinary text unchanged", Out.smclSafe("Cost in $US, 50% off").equals("Cost in $US, 50% off"));

        // ---------------------------------------------------------------- where ghub may send requests
        System.out.println("allowed addresses");
        check("GitHub API address allowed", Config.allowed(URI.create("https://api.github.com/zen")));
        check("GitHub upload address allowed", Config.allowed(URI.create("https://uploads.github.com/x")));
        check("unencrypted GitHub address refused", !Config.allowed(URI.create("http://api.github.com/zen")));
        check("look-alike address refused", !Config.allowed(URI.create("https://api.github.com.evil.example/zen")));
        check("address hidden behind @ refused", !Config.allowed(URI.create("https://api.github.com@evil.example/zen")));
        check("GitHub on an odd port refused", !Config.allowed(URI.create("https://api.github.com:8443/zen")));
        check("another server refused", !Config.allowed(URI.create("https://example.org/")));
        check("this computer refused while talking to GitHub", !Config.allowed(URI.create(base + "/zen")));
        check("set server: another server refused", refused("https://evil.example"));
        check("set server: encrypted address refused (practice server is http on this computer)", refused("https://localhost:8765"));
        check("set server: no port refused", refused("http://localhost"));
        check("set server: path refused", refused("http://localhost:8765/api"));
        check("set server: look-alike refused", refused("http://localhost.evil.example:8765"));
        check("set server: address behind @ refused", refused("http://localhost@evil.example:8765"));
        check("set server: nothing was set by the refusals", !Config.usingPractice());

        // ---------------------------------------------------------------- ghub set
        System.out.println("ghub set");
        check("set: unknown setting refused (198)", call("set", "what=colour", "value=blue") == 198);
        check("set server: refused address gives 198", call("set", "what=server", "value=https://evil.example") == 198);
        check("set server: practice server accepted", call("set", "what=server", "value=" + base) == 0);
        check("set server: r(practice) is 1", L("practice").equals("1") && L("server").equals(base));
        check("set: shows the settings", call("set") == 0 && log().contains("practice server"));
        check("GitHub refused while talking to the practice server", !Config.allowed(URI.create("https://api.github.com/zen")));
        check("another port on this computer refused", !Config.allowed(URI.create("http://localhost:" + (port + 1) + "/zen")));

        // ---------------------------------------------------------------- paths
        System.out.println("paths");
        check("path without a leading slash refused", sendRc("rate_limit") == 198);
        check("path with two leading slashes refused", sendRc("//evil.example/x") == 198);
        check("path with a full address refused", sendRc("/x?u=https://evil.example") == 198);
        check("path with .. refused", sendRc("/repos/../../x") == 198);
        check("path with a line break refused", sendRc("/zen\nHost: evil.example") == 198);
        check("path with a backslash refused", sendRc("/zen\\x") == 198);

        // ---------------------------------------------------------------- ghub version
        System.out.println("ghub version");
        check("version: runs", call("version") == 0);
        check("version: r(version)", L("version").equals(Version.VERSION));
        check("version: r(api_version)", L("api_version").equals(Version.API_VERSION));
        check("version: r(java) set", !L("java").isEmpty());
        check("version: only TLS 1.3 and 1.2 allowed", L("tls_allowed").matches("(TLSv1\\.3 )?TLSv1\\.2"));

        // ---------------------------------------------------------------- ghub doctor, all well
        System.out.println("ghub doctor");
        post("/mock/reset");
        check("doctor: runs", call("doctor") == 0);
        check("doctor: r(ok) is 1", L("ok").equals("1"));
        check("doctor: reached the server (200)", L("zen_status").equals("200"));
        check("doctor: read the request counts", L("rate_limit").equals("60") && !L("rate_remaining").isEmpty());
        check("doctor: API version supported", L("api_supported").equals("1"));
        check("doctor: link to Stata complete", L("bridge").equals("ok"));
        check("doctor: says it is the practice server", L("practice").equals("1") && log().contains("practice server"));
        check("doctor: r(javamajor) is a number", L("javamajor").matches("\\d+"));
        check("doctor: r(gitready) matches Java", L("gitready").equals(Safety.javaMajor() >= 17 ? "1" : "0"));
        Object st = state();
        check("request: names ghub and its version", ("ghub-stata/" + Version.VERSION).equals(Json.getString(st, "userAgent")));
        check("request: carries the pinned API version", Version.API_VERSION.equals(Json.getString(st, "apiVersion")));
        check("request: asks for GitHub's JSON", "application/vnd.github+json".equals(Json.getString(st, "accept")));
        check("request: no sign-in sent when not signed in", "".equals(Json.getString(st, "authorization")));
        check("doctor: exactly 3 requests sent", "3".equals(Json.getString(st, "apiRequests")));

        // ---------------------------------------------------------------- the sign-in token never leaks
        System.out.println("sign-in token");
        String secret = "ghu_SELFTESTsecretTOKEN0123456789";
        Http.token = secret;
        post("/mock/reset");
        call("doctor", "verbose=1");
        check("token: sent to the allowed server", ("Bearer " + secret).equals(Json.getString(state(), "authorization")));
        check("token: not in anything shown, even with verbose", !log().contains(secret));
        boolean inLocals = false;
        for (String v : Macro.locals.values()) if (v != null && v.contains(secret)) inLocals = true;
        check("token: not in anything returned to Stata", !inLocals);
        post("/mock/redirect?to=" + Http.enc("http://localhost:" + (port + 1) + "/steal"));
        int rc = sendRc("/zen");
        check("token: redirect to another address stops the command (672)", rc == 672);
        Http.token = null;

        // ---------------------------------------------------------------- failures
        System.out.println("failures");
        post("/mock/reset"); post("/mock/fail?n=1&status=500");
        check("server error once: retried and succeeded", sendRc("/zen") == 0);
        post("/mock/reset"); post("/mock/fail?n=9&status=503");
        check("server error that stays: stops with 677", sendRc("/zen") == 677);
        post("/mock/reset"); post("/mock/slow?secs=1");
        check("asked to slow down: waited and succeeded", sendRc("/zen") == 0);
        post("/mock/reset"); post("/mock/ratelimit");
        check("requests used up: stops with 677", sendRc("/zen") == 677);
        call("doctor");
        check("requests used up: doctor reports it without stopping", L("ok").equals("0") && log().contains("used up"));
        post("/mock/reset"); post("/mock/redirect?to=" + Http.enc(base + "/zen"));
        check("redirect inside the server: followed", sendRc("/versions") == 0);
        post("/mock/reset");
        check("not found: 601", sendRc("/no/such/place") == 601);
        post("/mock/reset"); post("/mock/garbage");
        check("reply that is not JSON: doctor reports it, no crash", call("doctor") == 0 && L("ok").equals("0"));
        post("/mock/reset"); post("/mock/deep");
        check("reply nested 300 deep: doctor reports it, no crash", call("doctor") == 0 && L("ok").equals("0"));
        post("/mock/reset"); post("/mock/big?mb=3");
        long keep = Http.MAX_BODY;
        Http.MAX_BODY = 1024 * 1024;
        check("oversized reply: refused, not read into memory (677)", sendRc("/rate_limit") == 677);
        Http.MAX_BODY = keep;
        check("no Java error text shown to the user", !log().contains("Exception") && !log().contains("\tat "));

        // ---------------------------------------------------------------- server not there
        System.out.println("server unreachable");
        post("/mock/reset");
        MockServer.stopServer();
        check("unreachable: doctor still finishes", call("doctor") == 0);
        check("unreachable: r(ok) is 0", L("ok").equals("0"));
        check("unreachable: plain message, no Java error text", log().contains("could not reach") && !log().contains("Exception"));
        check("unreachable: the reason is in plain words, never the word null", !log().contains("null") && log().contains("refused"));
        check("unreachable: a single request stops with 631", sendRc("/zen") == 631);
        check("unreachable: no certificate line from an earlier connection", !log().contains("Certificate"));
        check("unreachable: the practice server is still named as not encrypted", log().contains("nothing: this is the practice server"));
        SFIToolkit.log.setLength(0);
        SFIToolkit.breakDown = true;
        int brk = call("doctor");
        SFIToolkit.breakDown = false;
        check("Break: ghub doctor stops with return code 1", brk == 1);
        check("Break: the later checks are not run", !log().contains("2. Read a reply") && !log().contains("Result:"));

        // ---------------------------------------------------------------- back to GitHub
        check("set server, clear: runs", call("set", "what=server", "clear=1") == 0);
        check("set server, clear: talking to GitHub again", L("practice").equals("0") && L("server").equals(Config.GITHUB_API));
        check("link to Stata: all functions found", Stata.check().isEmpty());

        System.out.println();
        System.out.println(pass + " of " + (pass + fail) + " checks passed");
        if (fail > 0) { for (String f : failures) System.out.println("  failed: " + f); System.exit(1); }
    }
}
