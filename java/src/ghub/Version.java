package ghub;

/** The one place the version is written in Java. tools/check_versions.py compares it with the ado-files. */
public final class Version {
    private Version() {}
    public static final String VERSION = "0.1.2";
    public static final String DATE = "22dec2026";
    /** GitHub REST API version sent with every request (X-GitHub-Api-Version). */
    public static final String API_VERSION = "2026-03-10";
}
