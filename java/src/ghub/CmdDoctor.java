package ghub;

import java.nio.file.Path;
import java.util.List;

/**
 * ghub doctor: checks that ghub is installed properly and can reach GitHub, and shows how the
 * connection is protected. It never stops with an error because a check failed: it reports every
 * check and returns r(ok).
 */
final class CmdDoctor {

    private CmdDoctor() {}

    static void doctor(Args a) throws ApiException {
        boolean ok = true;
        Http.tls = null;      // connection details must come from this run, never from an earlier one
        Out.title("ghub doctor", "installation and connection check", "ghub " + Version.VERSION);

        // ---- installation
        Path j = Safety.jar();
        String sha = "";
        if (j != null) try { sha = Safety.sha256(j); } catch (Exception e) { sha = ""; }
        Out.row("ghub.jar", j == null ? Out.bad("not found on disk") : Out.ok(j.toString().replace('\\', '/')));
        Out.local("_ghub_jar", j == null ? "" : j.toString().replace('\\', '/'));
        Out.local("_ghub_sha256", sha);

        int major = Safety.javaMajor();
        boolean javaOk = major >= 11;
        boolean gitReady = major >= Safety.GIT_NEEDS_JAVA;
        Out.row("Java", (javaOk ? Out.ok(Tls.javaVersion()) : Out.bad(Tls.javaVersion() + " (ghub needs Java 11 or newer)")));
        Out.row("Git commands", gitReady
                ? Out.ok("Java is new enough") + "{txt} (they arrive in a later version)"
                : "{txt}will need Java " + Safety.GIT_NEEDS_JAVA + " or newer; this Stata has Java " + major
                  + ". Everything else works");
        ok &= javaOk;
        Out.local("_ghub_java", Tls.javaVersion());
        Out.local("_ghub_javamajor", major);
        Out.local("_ghub_gitready", gitReady ? 1 : 0);

        String missing = Stata.check();
        Out.row("Link to Stata", missing.isEmpty()
                ? Out.ok("all " + Stata.USED + " Stata functions found")
                : Out.bad("not found: " + missing));
        ok &= missing.isEmpty();
        Out.local("_ghub_bridge", missing.isEmpty() ? "ok" : missing);

        // ---- connection
        Out.row("Talking to", Config.usingPractice()
                ? "{res}" + Out.smclSafe(Config.practiceServer) + "{txt}  (practice server on this computer)"
                : "{res}" + Config.GITHUB_API + "{txt}  (GitHub)");
        Out.local("_ghub_server", Config.baseUrl());
        Out.local("_ghub_practice", Config.usingPractice() ? 1 : 0);
        Out.row("Encryption allowed", "{res}" + String.join(", ", Tls.allowed()) + "{txt} only");
        Out.local("_ghub_tls_allowed", String.join(" ", Tls.allowed()));

        // 1. a plain request
        String reach = Config.usingPractice() ? "1. Reach the server" : "1. Reach GitHub";
        int zen = 0;
        boolean reachable = true;
        try {
            Http.Response r = Http.send(Http.get("/zen"));
            zen = r.status;
            Out.row(reach, Out.ok("yes") + "{txt} (reply " + r.status + ": \"" + Out.smclSafe(clip(r.text(), 40)) + "\")");
        } catch (ApiException e) {
            if (e instanceof ApiException.Break) throw e;      // Break stops the whole command
            ok = false;
            zen = e.status;
            reachable = e.rc != 631;      // 631: no connection at all, so the next two checks cannot work either
            Out.row(reach, Out.bad("no"));
            Out.line("{txt}{p 24 24 2}" + e.getMessage() + "{p_end}");
        }
        Out.local("_ghub_zen_status", zen);

        // 2. a JSON reply: requests left this hour
        if (!reachable) {
            Out.row("2. Read a reply", "{txt}not tried (no connection)");
        } else try {
            Object o = Http.send(Http.get("/rate_limit")).json();
            String limit = Json.getString(o, "resources.core.limit");
            String left = Json.getString(o, "resources.core.remaining");
            if (limit == null || left == null) throw new ApiException("the reply did not hold the request counts");
            Out.row("2. Read a reply", Out.ok("yes") + "{txt} (" + Out.smclSafe(left) + " of " + Out.smclSafe(limit)
                    + " requests left this hour" + (Http.token == null ? ", not signed in" : "") + ")");
            Out.local("_ghub_rate_limit", limit);
            Out.local("_ghub_rate_remaining", left);
        } catch (ApiException e) {
            if (e instanceof ApiException.Break) throw e;      // Break stops the whole command
            ok = false;
            Out.row("2. Read a reply", Out.bad("no"));
            Out.line("{txt}{p 24 24 2}" + e.getMessage() + "{p_end}");
        }

        // 3. the API version ghub is built for is still supported
        boolean supported = false;
        if (!reachable) {
            Out.row("3. API version", "{txt}not tried (no connection)");
        } else try {
            Object o = Http.send(Http.get("/versions")).json();
            List<Object> versions = Json.asArray(o);
            if (versions != null) for (Object v : versions) if (Version.API_VERSION.equals(Json.scalarText(v))) supported = true;
            Out.row("3. API version", supported
                    ? Out.ok(Version.API_VERSION) + "{txt} (supported by GitHub)"
                    : Out.bad(Version.API_VERSION + " is no longer in GitHub's list; update ghub"));
            ok &= supported;
        } catch (ApiException e) {
            if (e instanceof ApiException.Break) throw e;      // Break stops the whole command
            ok = false;
            Out.row("3. API version", Out.bad("could not be checked"));
            Out.line("{txt}{p 24 24 2}" + e.getMessage() + "{p_end}");
        }
        Out.local("_ghub_api_version", Version.API_VERSION);
        Out.local("_ghub_api_supported", supported ? 1 : 0);

        // ---- how the connection is protected
        Tls.Info t = Http.tls;
        if (Config.usingPractice()) {
            Out.row("Encrypted with", "{txt}nothing: this is the practice server on this computer");
        } else if (t == null || !t.encrypted) {
            Out.row("Encrypted with", "{txt}not known (no connection was made)");
        } else {
            Out.row("Encrypted with", Out.ok(t.protocol));
            Out.row("Certificate", "{txt}for {res}" + Out.smclSafe(t.subject) + "{txt}, issued by {res}" + Out.smclSafe(t.issuer));
            if (!t.inspection.isEmpty()) {
                Out.line("{txt}{p 1 24 2}{err}Note{txt}{col 24}your network inspects encrypted traffic with {res}"
                        + Out.smclSafe(t.inspection) + "{txt}. Whoever runs it can read what ghub sends and receives,"
                        + " including a sign-in. ghub cannot prevent this.{p_end}");
            }
        }
        boolean enc = t != null && t.encrypted && !Config.usingPractice();
        if (t != null && !t.proxy.isEmpty()) Out.row("Proxy", "{res}" + Out.smclSafe(t.proxy));
        Out.local("_ghub_tls", enc ? t.protocol : "");
        Out.local("_ghub_cert_issuer", enc ? t.issuer : "");
        Out.local("_ghub_inspection", enc ? t.inspection : "");
        Out.local("_ghub_proxy", t == null ? "" : t.proxy);
        Out.rule();
        Out.line(ok ? "{txt} Result: {res}everything works"
                    : "{txt} Result: {err}something needs attention{txt} (see the lines marked above)");
        Out.local("_ghub_ok", ok ? 1 : 0);
    }

    static String clip(String s, int n) {
        String t = s == null ? "" : s.trim().replace('\n', ' ');
        return t.length() > n ? t.substring(0, n) + "..." : t;
    }
}
