# Contributing

ghub is being built in stages (see the roadmap). Until version 1.0 the commands can still change.

- Report a fault or ask for a feature in an issue. Include the output of `ghub doctor`.
- For a security problem, see `SECURITY.md`. Do not open a public issue.
- Before sending a change, run `sh java/build.sh` and `python3 tools/checks.py`. Both must pass.
- Every new command or option needs a row in `docs/inventory.csv`, an entry in the help file, a
  correct-use test and a wrong-use test. `tools/checks.py` enforces this.
- Option names are written in capitals in `syntax` lines, so they must be typed in full.
