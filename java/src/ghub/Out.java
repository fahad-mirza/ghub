package ghub;

/** Output to the Stata Results window, and values handed back to the ado-file. */
public final class Out {

    private Out() {}

    static boolean verbose = false;
    static boolean quiet = false;

    public static void line(String smcl) { if (!quiet) Stata.display(smcl); }

    public static void note(String msg) { if (!quiet) Stata.display("{txt}note: " + msg); }

    /** Shown only with the verbose option. Callers must never pass a sign-in token here. */
    public static void debug(String msg) {
        if (verbose) Stata.display("{txt}{p 2 4 2}[ghub] " + smclSafe(msg) + "{p_end}");
    }

    public static void error(String msg) { Stata.error("{err}{p 0 4 2}" + msg + "{p_end}"); }

    /** Pass a value back to the calling ado-file as a local macro. */
    public static void local(String name, String value) {
        Stata.setLocal(name, value == null ? "" : value);
        if (name.startsWith("_ghub_")) setNames.add(name.substring(6));
    }

    public static void local(String name, long value) { local(name, Long.toString(value)); }

    /** Names of the results set during this call, passed back as local _ghub__names. */
    static final java.util.LinkedHashSet<String> setNames = new java.util.LinkedHashSet<>();

    static void publishNames() { Stata.setLocal("_ghub__names", String.join(" ", setNames)); }

    /**
     * Escape braces so text from GitHub cannot be read as Stata markup (SMCL).
     * Every piece of text that comes from outside ghub goes through this before it is shown.
     */
    public static String smclSafe(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{') b.append("{c -(}");
            else if (c == '}') b.append("{c )-}");
            else if (c < 32 && c != '\t') b.append(' ');     // no control characters in the Results window
            else b.append(c);
        }
        return b.toString();
    }

    // ------------------------------------------------------------------ shared table layout
    static final int W = 78;

    static void rule() { line("{txt}{hline " + W + "}"); }

    static void title(String cmd, String subject, String right) {
        line("");
        rule();
        String r = right == null ? "" : right;
        line("{txt} {bf:" + cmd + "}  {res}" + smclSafe(subject)
                + (r.isEmpty() ? "" : "{txt}{col " + (W - r.length()) + "}" + smclSafe(r)));
        rule();
    }

    /** One row: label at column 2, value (SMCL allowed) from column 24. */
    static void row(String label, String valueSmcl) {
        line("{txt} " + smclSafe(label) + "{col 24}" + valueSmcl);
    }

    static String ok(String text) { return "{res}" + smclSafe(text); }
    static String bad(String text) { return "{err}" + smclSafe(text); }
}
