{smcl}
{* *! version 0.1.2  22dec2026}{...}
{vieweralsosee "javacall" "help javacall"}{...}
{vieweralsosee "set httpproxy" "help netio"}{...}
{viewerjumpto "Syntax" "ghub##syntax"}{...}
{viewerjumpto "Description" "ghub##description"}{...}
{viewerjumpto "What this version has" "ghub##stage"}{...}
{viewerjumpto "Quick start" "ghub##quickstart"}{...}
{viewerjumpto "ghub version" "ghub##version"}{...}
{viewerjumpto "ghub doctor" "ghub##doctor"}{...}
{viewerjumpto "ghub set" "ghub##set"}{...}
{viewerjumpto "Practice server" "ghub##mock"}{...}
{viewerjumpto "Data security" "ghub##security"}{...}
{viewerjumpto "Errors" "ghub##errors"}{...}
{viewerjumpto "Stored results" "ghub##results"}{...}
{viewerjumpto "What has been tested" "ghub##tested"}{...}
{viewerjumpto "Author" "ghub##author"}{...}
{title:Title}

{phang}
{bf:ghub} {hline 2} Work with GitHub from Stata, without installing Git


{title:Contents}

{p2colset 5 30 32 2}{...}
{p2col:{help ghub##syntax:Syntax}}the commands in this version{p_end}
{p2col:{help ghub##description:Description}}what ghub is{p_end}
{p2col:{help ghub##stage:What this version has}}what is built and what is planned{p_end}
{p2col:{help ghub##quickstart:Quick start}}three lines to try{p_end}
{p2col:{help ghub##version:ghub version}}version and fingerprint of the Java file{p_end}
{p2col:{help ghub##doctor:ghub doctor}}check the installation and the connection{p_end}
{p2col:{help ghub##set:ghub set}}settings for this Stata session{p_end}
{p2col:{help ghub##mock:Practice server}}a pretend GitHub on this computer{p_end}
{p2col:{help ghub##security:Data security}}how data is protected{p_end}
{p2col:{help ghub##errors:Errors}}error codes and what they mean{p_end}
{p2col:{help ghub##results:Stored results}}what each command leaves in r(){p_end}
{p2col:{help ghub##tested:What has been tested}}where this version was run{p_end}
{p2col:{help ghub##author:Author}}contact{p_end}
{p2colreset}{...}


{marker syntax}{...}
{title:Syntax}

{p 8 16 2}{cmd:ghub version}

{p 8 16 2}{cmd:ghub doctor} [{cmd:,} {opt verbose}]

{p 8 16 2}{cmd:ghub set}

{p 8 16 2}{cmd:ghub set server} {it:http://localhost:#}

{p 8 16 2}{cmd:ghub set server, clear}

{p 8 16 2}{cmd:ghub_mock} {c -(}{cmd:start}|{cmd:stop}{c )-} [{cmd:,} {opt port(#)}]

{pstd}
Option names are typed in full; ghub does not accept shortened option names.


{marker description}{...}
{title:Description}

{pstd}
{cmd:ghub} connects Stata to GitHub. It needs only Stata 17 or newer. Java comes with Stata, and
ghub does not use Git, curl, Python or R.


{marker stage}{...}
{title:What this version has}

{pstd}
This is version 0.1.2, the groundwork. It checks that ghub installs on your computer, that the
installed files are the published ones, and that Stata can reach GitHub safely through your network.
It does not sign in and does not read or change anything on GitHub yet.

{pstd}
Planned for later versions: signing in, reading issues, commits and releases into Stata, creating
issues and releases, and Git commands (commit, push, pull). Typing one of those commands now gives
a message saying it is not built yet (error 199).


{marker quickstart}{...}
{title:Quick start}

{phang2}{cmd:. ghub version}{p_end}
{phang2}{cmd:. ghub doctor}{p_end}

{pstd}
Without a network or an account, on the practice server:

{phang2}{cmd:. ghub_mock start}{p_end}
{phang2}{cmd:. ghub set server http://localhost:8765}{p_end}
{phang2}{cmd:. ghub doctor}{p_end}
{phang2}{cmd:. ghub set server, clear}{p_end}
{phang2}{cmd:. ghub_mock stop}{p_end}


{marker version}{...}
{title:ghub version}

{pstd}
Shows the version of ghub, where {cmd:ghub.jar} was loaded from, its fingerprint (SHA-256, a short
code computed from the file: if one byte of the file changes, the code changes), the Java version,
and the version of GitHub's API that ghub is built for.

{pstd}
The fingerprint is compared with the one that came with the package. If they
differ, the jar file was changed or comes from another version: install ghub again.

{pstd}
After installing a new version of ghub, restart Stata. Stata keeps the old jar file loaded until then.


{marker doctor}{...}
{title:ghub doctor}

{pstd}
Checks the installation and the connection, and shows how the connection is protected:

{phang2}o  where {cmd:ghub.jar} is, and the Java version;{p_end}
{phang2}o  whether Java is new enough for the Git commands that come later (Java 17);{p_end}
{phang2}o  whether ghub can find the Stata functions it uses;{p_end}
{phang2}o  whether GitHub can be reached, whether a reply can be read, and whether GitHub still
supports the API version ghub is built for;{p_end}
{phang2}o  the encryption version, who issued the server's certificate, the proxy in use, and
whether your network inspects encrypted traffic.{p_end}

{pstd}
{cmd:ghub doctor} sends three requests to GitHub. It does not stop with an error when a check fails:
it reports every check and stores {cmd:r(ok)}, 1 when everything works and 0 otherwise.

{phang}
{opt verbose} also shows each request as it is sent.


{marker set}{...}
{title:ghub set}

{pstd}
Settings for this Stata session. They are kept in memory only and are gone after {cmd:discard} or
when Stata closes.

{phang}
{cmd:ghub set} shows the settings.

{phang}
{cmd:ghub set server} {it:http://localhost:#} points ghub at the practice server on this computer.
Only an address on this computer is accepted ({it:http://localhost:#} or {it:http://127.0.0.1:#}).
Any other address is refused: ghub talks to GitHub by itself and cannot be pointed anywhere else.

{phang}
{cmd:ghub set server, clear} makes ghub talk to GitHub again.


{marker mock}{...}
{title:Practice server}

{pstd}
{cmd:ghub_mock start} starts a pretend GitHub on this computer. It can be reached from this computer
only, needs no network and no account, and holds invented data. It is for trying ghub and for testing
it. {cmd:ghub_mock stop} stops it.

{phang}
{opt port(#)} is the port to listen on, between 1024 and 65535. The default is 8765.


{marker security}{...}
{title:Data security}

{pstd}
What ghub does:

{phang2}o  Every connection to GitHub is encrypted (TLS 1.3 or 1.2). There is no fallback to an
unencrypted connection.{p_end}
{phang2}o  The server's certificate is checked the standard way: it must be valid, in date, and
issued for GitHub. There is no option to switch these checks off, and ghub refuses to run if Java
has been set to skip them.{p_end}
{phang2}o  Requests go only to GitHub's own addresses (api.github.com, uploads.github.com,
github.com). A reply that redirects ghub anywhere else stops the command.{p_end}
{phang2}o  ghub sends no usage statistics and contacts no other server.{p_end}
{phang2}o  Text that comes from GitHub is shown as plain text, so it cannot act as a clickable
Stata command.{p_end}
{phang2}o  A reply larger than 50 MB is refused rather than read into memory.{p_end}
{phang2}o  Stata's own proxy settings are used (see {help netio:set httpproxy}).{p_end}

{pstd}
What ghub cannot protect:

{phang2}o  On a network that inspects encrypted traffic, the organisation's inspection system can
read what is sent and received. {cmd:ghub doctor} tells you when it sees this. ghub cannot prevent it.{p_end}
{phang2}o  Anything stored on GitHub can be read by GitHub and by everyone with access to that repo.{p_end}
{phang2}o  A computer that is already compromised.{p_end}


{marker errors}{...}
{title:Errors}

{synoptset 8}{...}
{synopt:{cmd:198}}a mistake in the command, or an address that ghub does not accept{p_end}
{synopt:{cmd:199}}a subcommand that does not exist, or that is planned but not built yet{p_end}
{synopt:{cmd:601}}not found on GitHub{p_end}
{synopt:{cmd:631}}GitHub could not be reached, did not answer in time, or its certificate was refused{p_end}
{synopt:{cmd:672}}not signed in or not allowed, or a redirect to an address that is not GitHub{p_end}
{synopt:{cmd:677}}GitHub is busy or had a fault, the hourly request limit is used up, or a reply was too large{p_end}
{synopt:{cmd:1}}Break was pressed{p_end}
{synopt:{cmd:909}}Java ran out of memory{p_end}
{synopt:{cmd:9999}}a fault inside ghub; please report it{p_end}


{marker results}{...}
{title:Stored results}

{pstd}
Each name has one type everywhere in ghub.

{pstd}
{cmd:ghub version} stores in {cmd:r()}:

{synoptset 22 tabbed}{...}
{p2col 5 22 26 2: Macros}{p_end}
{synopt:{cmd:r(version)}}version of ghub{p_end}
{synopt:{cmd:r(date)}}date of this version{p_end}
{synopt:{cmd:r(jar)}}where ghub.jar was loaded from{p_end}
{synopt:{cmd:r(sha256)}}fingerprint of ghub.jar{p_end}
{synopt:{cmd:r(sha256_listed)}}{cmd:match}, {cmd:differs} or {cmd:none} (the package's fingerprint was not found){p_end}
{synopt:{cmd:r(java)}}Java version{p_end}
{synopt:{cmd:r(tls_allowed)}}encryption versions ghub allows{p_end}
{synopt:{cmd:r(api_version)}}GitHub API version ghub is built for{p_end}

{pstd}
{cmd:ghub doctor} stores in {cmd:r()}:

{p2col 5 22 26 2: Scalars}{p_end}
{synopt:{cmd:r(ok)}}1 when every check passed, 0 otherwise{p_end}
{synopt:{cmd:r(practice)}}1 when talking to the practice server{p_end}
{synopt:{cmd:r(javamajor)}}main Java version number, for example 21{p_end}
{synopt:{cmd:r(gitready)}}1 when Java is new enough for the Git commands{p_end}
{synopt:{cmd:r(zen_status)}}reply code of the first request (200 when it worked){p_end}
{synopt:{cmd:r(rate_limit)}}requests allowed per hour{p_end}
{synopt:{cmd:r(rate_remaining)}}requests left this hour{p_end}
{synopt:{cmd:r(api_supported)}}1 when GitHub supports ghub's API version{p_end}

{p2col 5 22 26 2: Macros}{p_end}
{synopt:{cmd:r(jar)}}where ghub.jar was loaded from{p_end}
{synopt:{cmd:r(sha256)}}fingerprint of ghub.jar{p_end}
{synopt:{cmd:r(java)}}Java version{p_end}
{synopt:{cmd:r(bridge)}}{cmd:ok}, or the Stata functions ghub could not find{p_end}
{synopt:{cmd:r(server)}}address ghub is talking to{p_end}
{synopt:{cmd:r(tls_allowed)}}encryption versions ghub allows{p_end}
{synopt:{cmd:r(api_version)}}GitHub API version ghub is built for{p_end}
{synopt:{cmd:r(tls)}}encryption version of the connection (empty on the practice server){p_end}
{synopt:{cmd:r(cert_issuer)}}who issued the server's certificate{p_end}
{synopt:{cmd:r(inspection)}}name of a network inspection product, if one was seen{p_end}
{synopt:{cmd:r(proxy)}}proxy used, if any{p_end}

{pstd}
{cmd:ghub set} stores in {cmd:r()}:

{p2col 5 22 26 2: Scalars}{p_end}
{synopt:{cmd:r(practice)}}1 when talking to the practice server{p_end}

{p2col 5 22 26 2: Macros}{p_end}
{synopt:{cmd:r(server)}}address ghub is talking to{p_end}


{marker tested}{...}
{title:What has been tested}

{pstd}
The Java part is tested by a self-test of 82 checks that runs in every build, with no Stata and no
network. The Stata part is tested by {cmd:tests/ghub_test.do}. See CHANGELOG.md for what was tested
in each version and on which Stata.


{marker author}{...}
{title:Author}

{pstd}
Fahad Mirza{break}
{browse "https://github.com/fahad-mirza/ghub"}
