package ghub;

/** ghub set: settings for this Stata session (kept in memory only). */
final class CmdSet {

    private CmdSet() {}

    static void set(Args a) throws ApiException {
        String what = a.get("what", "");
        if (what.equals("server")) {
            if (a.flag("clear")) {
                Config.clearPracticeServer();
                Http.reset();
                Out.line("{txt}ghub now talks to GitHub ({res}" + Config.GITHUB_API + "{txt})");
            } else {
                Config.setPracticeServer(a.get("value", ""));
                Http.reset();
                Out.line("{txt}ghub now talks to the practice server on this computer ({res}"
                        + Out.smclSafe(Config.practiceServer) + "{txt}). Nothing is sent to GitHub until you run"
                        + " {bf:ghub set server, clear}");
            }
        } else if (!what.isEmpty()) {
            throw new ApiException("{bf:ghub set} knows {bf:server} in this version; " + Out.smclSafe(what)
                    + " is not a setting");
        } else {
            Out.title("ghub set", "settings for this Stata session", "");
            Out.row("server", Config.usingPractice()
                    ? "{res}" + Out.smclSafe(Config.practiceServer) + "{txt}  (practice server on this computer)"
                    : "{res}" + Config.GITHUB_API + "{txt}  (GitHub)");
            Out.rule();
        }
        Out.local("_ghub_server", Config.baseUrl());
        Out.local("_ghub_practice", Config.usingPractice() ? 1 : 0);
    }
}
