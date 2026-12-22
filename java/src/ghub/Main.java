package ghub;

/**
 * javacall entry points. Each takes "key=value" arguments from the ado-file and returns a Stata
 * return code (0 on success). Errors are shown in the Results window here, so the ado-file only
 * has to exit with the code.
 */
public final class Main {

    private Main() {}

    interface Body { void run(Args a) throws Exception; }

    static int run(String[] argv, Body body) {
        Args a = new Args(argv);
        Out.verbose = a.flag("verbose");
        Out.quiet = false;
        Out.setNames.clear();
        try {
            body.run(a);
            Out.publishNames();
            return 0;
        } catch (ApiException.Break e) {
            return 1;
        } catch (ApiException e) {
            Out.error(e.getMessage());
            Out.local("_ghub_http", e.status);
            Out.publishNames();
            return e.rc;
        } catch (OutOfMemoryError e) {
            Out.error("Java ran out of memory; increase it with {bf:set java_heapmax} (for example 4g) and restart Stata");
            return 909;
        } catch (Throwable t) {
            Out.error("ghub internal error: " + Out.smclSafe(String.valueOf(t))
                    + ". Please report it at https://github.com/fahad-mirza/ghub/issues");
            if (Out.verbose) {
                for (StackTraceElement el : t.getStackTrace()) Out.line("{txt}    at " + Out.smclSafe(el.toString()));
            }
            return 9999;
        }
    }

    public static int version(String[] a) { return run(a, Safety::version); }
    public static int doctor(String[] a)  { return run(a, CmdDoctor::doctor); }
    public static int set(String[] a)     { return run(a, CmdSet::set); }
}
