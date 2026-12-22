# Checks by hand (version 0.1.2)

These are things a script cannot see. Do them once after the test do-file has run.
Answer each with yes or no.

1. **Install.** After `do tests/ghub_test.do` in a fresh Stata, does `which ghub` show a path?
2. **Help.** Does `help ghub` open and read well? Is there a Contents list near the top, and does
   clicking an entry jump to its section?
3. **Fingerprint.** Does `ghub version` say the fingerprint is "the same as the fingerprint that
   came with the package"?
4. **Doctor, live.** Does `ghub doctor` end with "Result: everything works"?
   Copy the three lines "Encrypted with", "Certificate" and (if shown) "Note" and "Proxy" into
   your reply. They tell us whether the World Bank network inspects the traffic.
5. **Break key.** Stop the practice server (`ghub_mock stop`), run
   `ghub set server http://localhost:8765`, then `ghub doctor`, and press Break while it says
   "trying again". Does the whole command stop within a second or two with `--Break--`, without
   going on to checks 2 and 3? Then run `ghub set server, clear`.
6. **Fresh Stata.** Did you start Stata fresh before running the test do-file? (The do-file stops
   and says so if an older copy of ghub is still loaded.)
7. **Listed once.** Does `ado dir` show ghub exactly once, as the last entry?

Optional:

8. **Clean install.** Point Stata at an empty PLUS folder (`sysdir set PLUS "C:/temp/empty_plus"`),
   restart, install ghub, run `do tests/ghub_test.do offline`. Does it pass, and does the folder
   hold only ghub's files?
