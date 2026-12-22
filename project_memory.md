# ghub project memory

Current version: 0.1.2 (22 December 2026). Stage 0 (groundwork) of the roadmap. Not released.

The plan, the decisions and the test rules are in the roadmap document
("GitHub for Stata - Package Roadmap"). This file records the state of the code.

## State

- Built: `ghub version`, `ghub doctor`, `ghub set` (server only), `ghub_mock`.
- `ghub.jar`: package `ghub`, compiled for Java 11, no outside library.
- `ghub_mock.jar`: package `ghubmock`, the practice server.
- Java self-test: 82 checks, all passing (Linux, JDK 21.0.13.1).
- First Stata run (version 0.1.0, work laptop, StataNow 19.5, Java 21.0.13.1): 63 of 64 checks.
  It confirmed the by-name link to Stata (all 5 functions found), the practice server, and a live
  connection to GitHub (TLS 1.3, Sectigo certificate, no inspection, no proxy). Version 0.1.1
  fixed the one failure (the fingerprint list was a .txt file, which net install leaves out).
- Second Stata run (version 0.1.1): 64 of 64. Hand checks then found three faults, fixed in
  0.1.2: Break stopped one check, not the command; doctor showed connection details left over
  from an earlier run; ado dir listed ghub once per kit folder. Version 0.1.2 has NOT been run
  in Stata yet.
- Lesson: any state kept between commands in the Java session (static fields) must be reset at
  the start of the command that reports it.
- Lesson: a command that catches errors to keep going must still let Break through.
- Lesson: viewerjumpto lines only fill the Viewer's "Jump to" menu; users expect links in the
  page, so add a Contents list.
- Lesson: net install leaves .txt files out, so anything ghub needs at run time must be an
  installed file type (.ado, .sthlp, .jar). ctoapi's ctoapi_sha256.txt has the same fault.
- Lesson: Java gives no text for a refused connection; never print an exception message without
  a fallback.

## Waiting on

1. Stata test log from `tests/ghub_test.do`, and the hand checks in `docs/HAND_CHECKS.md`.
2. First GitHub Actions run (nine jobs) after the kit is pushed.
3. Maven Central (repo1.maven.org) is blocked in the Claude build session, so the Git library
   (JGit) could not be fetched. Needed by Stage 4. Options: allow that address in Claude's
   settings, or let GitHub Actions build `ghub_git.jar` and commit it to the repo.
4. The check on JGit's 6.10 line (would let the Git commands run on Stata 17) is not done yet.

## Design notes that differ from ctoapi

- Stata's functions are found by name at run time (`Stata.java`), not at compile time. Reason:
  no `sfi-api.jar` in the build session, and the build then gives the same jar everywhere.
  `ghub doctor` reports whether all were found (`r(bridge)`). For Stage 1, where data is written
  cell by cell, the lookups must be cached (they are) and timed against ctoapi's direct calls.
- `javacall ..., jar(ghub.jar)` as in ctoapi.
- Results: each `r()` name has one fixed type. Numbers are listed in `_ghub_jcall.ado`.
- Option names are written in capitals in `syntax`, so they cannot be shortened.
- `ghub set server` accepts only `http://localhost:#` or `http://127.0.0.1:#`.

## Lessons so far

- The build session's own network blocks most of api.github.com, so live tests cannot run there.
- That network uses an interception certificate that ctoapi's list of inspection products did not
  recognise. Words such as "interception" were added to the list in `Tls.java`. Worth adding to
  ctoapi too.
- `Http.url` refuses any path containing `://`. Stage 1's `ghub api` may need to allow it inside
  a query value; decide then.

## Next (Stage 1)

Sign-in (GitHub App, device flow), `ghub login/logout/status`, `ghub set repo`, `ghub api`,
`ghub ratelimit`, turning replies into Stata data. Start from ctoapi's `CmdLogin`, `Session` and
`StataData`.
