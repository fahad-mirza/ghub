package ghub;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Arguments from the ado-file, passed to javacall as "key=value" strings. */
public final class Args {

    private final LinkedHashMap<String, List<String>> map = new LinkedHashMap<>();

    public Args(String[] args) {
        if (args == null) return;
        for (String a : args) {
            if (a == null) continue;
            int eq = a.indexOf('=');
            String k = eq < 0 ? a : a.substring(0, eq);
            String v = eq < 0 ? "1" : a.substring(eq + 1);
            map.computeIfAbsent(k.trim().toLowerCase(java.util.Locale.ROOT), x -> new ArrayList<>()).add(v);
        }
    }

    public boolean has(String k) {
        List<String> l = map.get(k);
        return l != null && !l.isEmpty() && !l.get(0).isEmpty();
    }

    public String get(String k) { return get(k, null); }

    public String get(String k, String dflt) {
        List<String> l = map.get(k);
        return (l == null || l.isEmpty() || l.get(0).isEmpty()) ? dflt : l.get(0);
    }

    public boolean flag(String k) {
        String v = get(k);
        return v != null && !(v.equals("0") || v.equalsIgnoreCase("false") || v.equalsIgnoreCase("no"));
    }
}
