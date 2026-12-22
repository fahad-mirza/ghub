# Changes in each version

For every version: what was added, changed, fixed and removed, and what was tested. The newest
version is first.

## 0.1.2

22 December 2026. Fixes from the hand checks on 0.1.1. Still Stage 0, not a public release.

**Added**

- The help file has a Contents list near the top; each entry is a link to its section. (Before,
  the links were only in the Viewer's "Jump to" menu.)
- `tests/ghub_test.do` removes earlier installs of ghub from Stata's package list before it
  installs, and checks that ghub is then listed once (65 checks, was 64).

**Fixed**

- Pressing Break during `ghub doctor` stopped only the check that was running; the command went
  on to the next checks. Break now stops the whole command at once. Found by hand check 5.
- `ghub doctor` on the practice server could show "Encrypted with TLSv1.3" and GitHub's
  certificate, left over from an earlier run against GitHub in the same Stata session. Connection
  details now come only from the run that prints them.
- `ado dir` listed ghub once per kit folder it had been installed from.

**Tested**

- Version 0.1.1 in Stata, by Fahad Mirza: StataNow 19.5, Windows, Java 21.0.13.1, World Bank
  network. 64 of 64 checks passed, including the install step and the fingerprint check.
- Version 0.1.2 Java self-test: 82 of 82 checks (Linux, JDK 21.0.13.1), including a pressed Break
  key and the leftover connection details. `tools/checks.py`: all five checks pass. Two builds gave
  the same fingerprints.
- **Not yet tested in Stata: version 0.1.2 itself.** The new step that removes earlier installs is
  the part most likely to need a correction.
- Not yet tested: GitHub Actions, `build_local.bat`, Stata 17 and 18, macOS and Linux Stata.

## 0.1.1

22 December 2026. Fixes from the first run in Stata. Still Stage 0, not a public release.

**Added**

- `tests/ghub_test.do` now installs ghub from the kit before testing, so one command does both.
  It finds the kit from its top folder or its tests folder, writes its log inside the kit, and
  stops with a clear message if an older copy of ghub is still loaded in the Stata session.

**Changed**

- The fingerprint that `ghub version` checks against now travels in `_ghub_sums.ado`, which the
  build writes. Before, it was in `ghub_sha256.txt`.
- `ghub doctor` on the practice server says "Reach the server", not "Reach GitHub".

**Fixed**

- `ghub version` said "no fingerprint list found" after `net install`. Cause: `net install` does
  not install `.txt` files, so `ghub_sha256.txt` never reached the computer. Found by the first
  Stata run (the one failed check of 64).
- A refused connection showed "network problem (null)". It now says the connection was refused.

**Removed**

- `ado/ghub_sha256.txt`.

**Tested**

- Version 0.1.0 in Stata, by Fahad Mirza: StataNow 19.5, Windows, Java 21.0.13.1, World Bank
  network. 63 of 64 checks passed; the one failure is the fingerprint fault fixed above.
  Confirmed there: ghub finds all 5 Stata functions it uses by name; the practice server starts,
  answers and stops; shortened option names are refused; GitHub was reached over TLS 1.3 with a
  certificate issued by Sectigo, no network inspection seen and no proxy.
- Version 0.1.1 Java self-test: 78 of 78 checks (Linux, JDK 21.0.13.1). `tools/checks.py`: all
  five checks pass. Two builds gave the same fingerprints.
- Version 0.1.1 was later run in Stata: see 0.1.2.
- Not yet tested: GitHub Actions, `build_local.bat`, Stata 17 and 18, macOS and Linux Stata.

## 0.1.0

22 December 2026. Groundwork (Stage 0 of the roadmap). Not a public release.

**Added**

- `ghub version`: the installed version, where `ghub.jar` was loaded from, its SHA-256 fingerprint
  checked against `ghub_sha256.txt`, the Java version and the GitHub API version ghub is built for.
- `ghub doctor`: checks the installation and the connection (three requests to GitHub), shows the
  encryption version, who issued the certificate, the proxy, and whether the network inspects
  encrypted traffic. Reports every check and stores `r(ok)`; `verbose` shows each request.
- `ghub set`, `ghub set server http://localhost:#`, `ghub set server, clear`: point ghub at the
  practice server on this computer and back. Any other address is refused.
- `ghub_mock start` / `stop` with `port(#)`: a practice GitHub on this computer. It knows `/zen`,
  `/rate_limit` and `/versions`, and can be told to fail in set ways for tests.
- The Java engine, started from ctoapi 1.5.0's classes: the call wrapper, the HTTP layer, the
  encryption checks, the JSON reader. No outside library.
- `Stata.java`: the one class that talks to Stata. It finds Stata's functions by name when ghub
  runs, so the jar can be built without Stata's `sfi-api.jar`.
- `tools/checks.py`: one version everywhere; every command and option in the inventory, the help
  file, a correct-use test and a wrong-use test; no shortened option names; ASCII only; nothing
  known to be newer than Stata 17; nothing that looks like a sign-in token.
- `java/build.sh` (reproducible build), `.github/workflows/ci.yml` (three systems, Java 11, 17
  and 21), `build_local.bat` (fallback, not yet tested).

**Changed**

- Nothing (first version).

**Fixed**

- Nothing (first version).

**Removed**

- Nothing.

**Tested**

- Java self-test: 77 of 77 checks, on Linux with JDK 21.0.13.1, with no Stata and no network.
  It covers the allowed addresses, refused paths, each command, a made-up sign-in token that must
  never appear in output or results, redirects, server errors, a used-up request limit, replies
  that are not JSON, nested 300 deep or too large, and a server that is not there.
- One run against the real GitHub from the build computer: the encrypted connection and reading a
  real reply worked. Two of the three requests were blocked by that computer's own network rules,
  so this is not a full live test.
- `tools/checks.py`: all five checks pass.
- Reproducible build: two builds from the same source gave the same fingerprints.
- **Not yet tested: anything in Stata.** No Stata was available where this was built. The ado-files,
  the help file and `tests/ghub_test.do` have not been run. That is the purpose of this kit.
- Not yet tested: GitHub Actions (first run happens when the kit is pushed), `build_local.bat`,
  Stata 17 and 18, macOS and Linux Stata.
