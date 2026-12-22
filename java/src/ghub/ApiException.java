package ghub;

/** An error the user should see: an HTTP error from GitHub, or a usage problem. */
public class ApiException extends Exception {
    private static final long serialVersionUID = 1L;

    /** HTTP status, or 0 for errors that did not come from the server. */
    public final int status;
    /** Stata return code to exit with. */
    public final int rc;

    public ApiException(String message) { this(0, message, 198); }

    public ApiException(int status, String message) { this(status, message, rcFor(status)); }

    public ApiException(int status, String message, int rc) {
        super(message);
        this.status = status;
        this.rc = rc;
    }

    /** HTTP status codes as Stata return codes (the same table as the roadmap's edge case catalogue). */
    static int rcFor(int status) {
        switch (status) {
            case 401: case 403: return 672;              // not signed in, or not allowed
            case 404: return 601;                        // not found (or private)
            case 400: case 422: return 198;              // GitHub refused the content of the request
            case 409: case 410: case 429: return 677;    // conflict, API version retired, asked to slow down
            default: return status >= 500 ? 677 : 198;
        }
    }

    /** Thrown when the user presses Break while ghub is waiting. */
    public static final class Break extends ApiException {
        private static final long serialVersionUID = 1L;
        public Break() { super(0, "--Break--", 1); }
    }
}
