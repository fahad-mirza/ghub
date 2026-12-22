# ghub

Work with GitHub from Stata, without installing Git.

**Version 0.1.2 (22 December 2026): groundwork.** This version does not sign in and does not read
or change anything on GitHub yet. It proves three things on your computer: ghub installs, the
installed files are the published ones, and Stata can reach GitHub safely through your network.

ghub needs Stata 17 or newer and nothing else. Java comes with Stata. ghub does not use Git, curl,
Python or R.

## What is in this version

| Command | What it does |
|---|---|
| `ghub version` | Shows the version and checks `ghub.jar` against its published fingerprint |
| `ghub doctor` | Checks the installation and the connection to GitHub, and shows how the connection is protected |
| `ghub set` | Shows the session settings |
| `ghub set server http://localhost:#` | Points ghub at the practice server on this computer |
| `ghub set server, clear` | Makes ghub talk to GitHub again |
| `ghub_mock start` / `stop` | Starts or stops a practice GitHub on this computer |

Signing in, reading issues, commits and releases, creating issues and releases, and Git commands
come in later versions. The plan is in the roadmap.

## Install

The test do-file installs ghub from the kit and then tests it, in one go. Start Stata fresh,
then (replace the path with where you unzipped the kit):

```stata
cd "C:/path/to/ghub-0.1.2"
do tests/ghub_test.do
```

To install without testing:

```stata
net install ghub, from("C:/path/to/ghub-0.1.2/ado") replace
```

If ghub was already used in this Stata session, **restart Stata** after installing. Stata keeps
an old jar file loaded until it restarts.

## Try it

```stata
ghub version
ghub doctor
```

Without a network or an account:

```stata
do examples/try_without_github.do
```

## Test it

```stata
do tests/ghub_test.do            // install, offline tests, then three requests to the real GitHub
do tests/ghub_test.do offline    // install and offline tests only
```

Run it from the kit's top folder or from its `tests` folder; it finds the kit either way.

The run makes a folder `ghub_test_<date>_<time>` with a log. See `docs/HAND_CHECKS.md` for the
few checks done by hand.

## Security

- Every connection to GitHub is encrypted (TLS 1.3 or 1.2) and the certificate is checked.
  There is no option to switch this off.
- Requests go only to GitHub's own addresses. A redirect anywhere else stops the command.
- No usage statistics. No other servers.
- Text from GitHub is shown as plain text, so it cannot act as a clickable Stata command.

`help ghub` has the full list, including what ghub cannot protect. To report a security problem,
see `SECURITY.md`.

## Check that your copy is the published one

`ghub version` compares `ghub.jar` with the fingerprint that came with the package (`_ghub_sums.ado`). `SHA256SUMS.txt` lists the fingerprint
of every file in `ado/`. The jars are built so that the same source and the same Java version give
the same fingerprint (`java/build.sh`).

## Folders

| Folder | What is in it |
|---|---|
| `ado/` | The package: what `net install` installs |
| `java/` | Java source, the practice server, the self-test and the build script |
| `tests/` | The Stata test do-file |
| `examples/` | Runnable examples |
| `docs/` | Set-up notes, hand checks, the command inventory |
| `tools/` | Checks that run in every build |

## Licence

MIT. See `LICENSE`. ghub 0.1.2 includes no code from anyone else (`NOTICE`).

Author: Fahad Mirza
