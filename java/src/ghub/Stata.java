package ghub;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The only class that talks to Stata's Java interface (com.stata.sfi).
 *
 * The functions are looked up by name when ghub runs, not when it is compiled. So ghub.jar can be
 * built on any computer without Stata's own sfi-api.jar, and the build gives the same file everywhere.
 * Outside Stata (the self-test without stand-ins) text goes to the console instead.
 */
final class Stata {

    private Stata() {}

    private static final Map<String, Method> found = new HashMap<>();
    private static final List<String> missing = new ArrayList<>();

    private static Method find(String cls, String name, Class<?>... types) {
        String key = cls + "." + name;
        if (found.containsKey(key)) return found.get(key);
        Method m = null;
        try {
            m = Class.forName("com.stata.sfi." + cls).getMethod(name, types);
        } catch (Throwable t) {
            if (!missing.contains(key)) missing.add(key);
        }
        found.put(key, m);
        return m;
    }

    private static Object call(Method m, Object... args) {
        if (m == null) return null;
        try { return m.invoke(null, args); }
        catch (Throwable t) { return null; }
    }

    static void display(String smcl) {
        Method m = find("SFIToolkit", "displayln", String.class);
        if (m == null) System.out.println(smcl); else call(m, smcl);
    }

    static void error(String smcl) {
        Method m = find("SFIToolkit", "errorln", String.class);
        if (m == null) System.out.println("ERR " + smcl); else call(m, smcl);
    }

    /** True when the user pressed Break. */
    static boolean breakPressed() {
        Object r = call(find("SFIToolkit", "pollnow"));
        return r instanceof Integer && ((Integer) r) != 0;
    }

    /** Hands Stata's proxy settings (set httpproxy ...) to Java. */
    static void loadProxySettings() {
        call(find("SFIToolkit", "loadStataProxySettings"));
    }

    static void setLocal(String name, String value) {
        call(find("Macro", "setLocal", String.class, String.class), name, value == null ? "" : value);
    }

    /** For ghub doctor: looks up every Stata function ghub uses; returns the ones not found ("" when all are there). */
    static String check() {
        find("SFIToolkit", "displayln", String.class);
        find("SFIToolkit", "errorln", String.class);
        find("SFIToolkit", "pollnow");
        find("SFIToolkit", "loadStataProxySettings");
        find("Macro", "setLocal", String.class, String.class);
        return String.join(" ", missing);
    }

    /** How many Stata functions ghub uses (kept in step with check()). */
    static final int USED = 5;
}
