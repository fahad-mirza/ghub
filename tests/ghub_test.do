cls
* ghub_test.do : installs ghub 0.1.2 from this kit and tests it, in one go (Stage 0, groundwork)
* ASCII only.
*
* How to run: start Stata fresh, then
*     cd "C:/path/to/ghub-0.1.2"       (the kit's top folder, or its tests folder: both work)
*     do tests/ghub_test.do            install, offline tests, then live tests against GitHub
*     do tests/ghub_test.do offline    install and offline tests only (no network needed)
* (from the tests folder, type  do ghub_test.do  instead)
*
* It finds the kit by itself, installs ghub from the kit's ado folder, makes a folder
* tests/ghub_test_<date>_<time> inside the kit, writes a log there, and ends with a pass/fail
* table. Send the log file back.
*
* Start Stata fresh first. Stata keeps a jar file loaded until it closes, so if an older ghub
* was used in this session the do-file stops and asks you to restart Stata.
*
* Lines that start with "* TEST:" or "* TESTBAD:" name the command and option a test covers.
* tools/checks.py reads them: every command and option must have both.
*
* The run takes about a minute. One test waits about 30 seconds on purpose (a server that is
* not there).

version 17
args mode
if "`mode'" != "" & "`mode'" != "offline" {
    display as error "ghub_test.do takes nothing or the word offline"
    exit 198
}

* ---------------------------------------------------------------- find the kit
* works from the kit's top folder and from its tests folder
local here "`c(pwd)'"
local kit ""
capture confirm file "ado/ghub.pkg"
if !_rc {
    local kit "`here'"
}
else {
    capture confirm file "../ado/ghub.pkg"
    if !_rc {
        quietly cd ..
        local kit "`c(pwd)'"
        quietly cd "`here'"
    }
}
if "`kit'" == "" {
    display as error "The kit was not found. First cd to the folder you unzipped (the one that holds"
    display as error "the folders ado and tests), then run:  do tests/ghub_test.do"
    exit 601
}
* forward slashes everywhere (char(92) is the backslash)
local kit = subinstr("`kit'", char(92), "/", .)

* ---------------------------------------------------------------- log
local stamp = subinstr("`c(current_date)'", " ", "", .) + "_" + subinstr("`c(current_time)'", ":", "", .)
local dir "`kit'/tests/ghub_test_`stamp'"
capture mkdir "`dir'"
capture log close ghubtest
log using "`dir'/ghub_test.log", text replace name(ghubtest)

display as text "ghub test run: `c(current_date)' `c(current_time)'"
display as text "Stata `c(stata_version)' (`c(flavor)'), `c(os)' `c(machine_type)'"
display as text "kit: `kit'"

* ---------------------------------------------------------------- helper: ghub's entries in Stata's package list
* Stata keeps its list of installed packages (what ado dir shows) in the file stata.trk. Each
* package has one line that starts with "N ". This counts them and returns the positions of the
* ghub entries, highest first, in r(list), and how many there are in r(n).
capture program drop ghubt_entries
program define ghubt_entries, rclass
    local trk "`c(sysdir_plus)'stata.trk"
    local list ""
    local n = 0
    local k = 0
    capture confirm file "`trk'"
    if !_rc {
        tempname fh
        file open `fh' using "`trk'", read text
        file read `fh' line
        while r(eof) == 0 {
            if substr(`"`macval(line)'"', 1, 2) == "N " {
                local ++n
                if trim(`"`macval(line)'"') == "N ghub.pkg" {
                    local list "`n' `list'"
                    local ++k
                }
            }
            file read `fh' line
        }
        file close `fh'
    }
    return local list "`list'"
    return scalar n = `k'
end

* ---------------------------------------------------------------- remove earlier installs of ghub
* Installing from a new folder leaves the old entry in Stata's package list, so ghub would be
* listed once per kit. Each entry is looked at with ado describe first and is removed only if
* Stata itself says it is ghub, so no other package can be touched.
display _n as text "Removing earlier installs of ghub from Stata's package list"
local old ""
capture noisily ghubt_entries
if !_rc local old "`r(list)'"
capture file close _all
foreach i of local old {
    tempfile chk
    capture log close ghubchk
    quietly log using "`chk'", text replace name(ghubchk)
    capture noisily ado describe [`i']
    quietly log close ghubchk
    local isghub = 0
    tempname fh2
    capture file open `fh2' using "`chk'", read text
    if !_rc {
        file read `fh2' line
        while r(eof) == 0 {
            if strpos(`"`macval(line)'"', "package ghub from") > 0 local isghub = 1
            file read `fh2' line
        }
        file close `fh2'
    }
    if `isghub' {
        capture noisily ado uninstall [`i']
    }
    else {
        display as text "  entry `i' was left alone (Stata did not describe it as ghub)"
    }
}
if "`old'" == "" display as text "  none found"

* ---------------------------------------------------------------- install from the kit
display _n as text "Installing ghub from `kit'/ado"
foreach p in ghub ghub_version ghub_doctor ghub_set ghub_mock _ghub_jcall _ghub_sums {
    capture program drop `p'
}
capture noisily net install ghub, from("`kit'/ado") replace
local rc = _rc
if `rc' != 0 {
    display as error "ghub could not be installed (error `rc')."
    display as error "If ghub was used earlier in this Stata session, close Stata, open it again,"
    display as error "and run this do-file before anything else."
    log close ghubtest
    exit `rc'
}
* the copy Stata has loaded must be this kit's version
capture noisily ghub version
local rc = _rc
local loaded `"`r(version)'"'
if `rc' != 0 | "`loaded'" != "0.1.2" {
    display as error "An older copy of ghub is still loaded in this Stata session (version `loaded')."
    display as error "Close Stata, open it again, and run this do-file before anything else."
    log close ghubtest
    exit 9
}
display as text "ghub 0.1.2 is installed and loaded"

global GHUBT_N = 0
global GHUBT_PASS = 0
global GHUBT_FAILED ""

capture program drop ghubt_check
program define ghubt_check
    args label ok
    global GHUBT_N = $GHUBT_N + 1
    if `ok' == 1 {
        global GHUBT_PASS = $GHUBT_PASS + 1
        display as text "  pass  " `"`label'"'
    }
    else {
        global GHUBT_FAILED `"$GHUBT_FAILED | `label'"'
        display as error "  FAIL  " `"`label'"'
    }
end

local port 8765
local practice "http://localhost:`port'"

* ================================================================ A. installation
display _n as text "A. Installation"

capture noisily which ghub
ghubt_check "A1 ghub is installed (which ghub)" `=_rc == 0'

* TEST: version
capture noisily ghub version
local rc = _rc
local v_version `"`r(version)'"'
local v_sha     `"`r(sha256)'"'
local v_listed  `"`r(sha256_listed)'"'
local v_java    `"`r(java)'"'
local v_api     `"`r(api_version)'"'
local v_tls     `"`r(tls_allowed)'"'
local v_jar     `"`r(jar)'"'
ghubt_check "A2 ghub version runs" `=`rc' == 0'
ghubt_check "A3 r(version) is 0.1.2" `="`v_version'" == "0.1.2"'
ghubt_check "A4 r(sha256) is a 64-character fingerprint" `=strlen("`v_sha'") == 64'
ghubt_check "A5 fingerprint is the one that came with the package (r(sha256_listed) is match)" `="`v_listed'" == "match"'
ghubt_check "A6 r(java) is set" `="`v_java'" != ""'
ghubt_check "A7 r(api_version) is set" `="`v_api'" != ""'
ghubt_check "A8 only TLS 1.3 and 1.2 are allowed" `="`v_tls'" == "TLSv1.3 TLSv1.2" | "`v_tls'" == "TLSv1.2"'
ghubt_check "A9 r(jar) ends in ghub.jar" `=substr("`v_jar'", -8, .) == "ghub.jar"'
display as text "  (Java `v_java'; jar `v_jar')"

capture noisily ghubt_entries
local e_n = r(n)
ghubt_check "A10 ghub is listed once in Stata's package list (found `e_n')" `=`e_n' == 1'

* ================================================================ B. wrong use
display _n as text "B. Wrong use: each must stop with the right error and change nothing"

* TESTBAD: ghub
capture noisily ghub
ghubt_check "B1 ghub alone: error 198" `=_rc == 198'

capture noisily ghub nonsense
ghubt_check "B2 unknown subcommand: error 199" `=_rc == 199'

capture noisily ghub login
ghubt_check "B3 planned subcommand (login): error 199" `=_rc == 199'

capture noisily ghub git status
ghubt_check "B4 planned subcommand (git): error 199" `=_rc == 199'

* TESTBAD: version
capture noisily ghub version, nonsense
local rc = _rc
ghubt_check "B5 ghub version with an option: refused (101 or 198; got `rc')" `=inlist(`rc', 101, 198)'

* TESTBAD: doctor
capture noisily ghub doctor, nonsense
ghubt_check "B6 ghub doctor with an unknown option: error 198" `=_rc == 198'

* TESTBAD: doctor verbose
capture noisily ghub doctor, verb
ghubt_check "B7 shortened option name (verb) refused: error 198" `=_rc == 198'

* TESTBAD: set
capture noisily ghub set colour blue
ghubt_check "B8 unknown setting: error 198" `=_rc == 198'

capture noisily ghub set repo someone/something
ghubt_check "B9 planned setting (repo): error 199" `=_rc == 199'

* TESTBAD: set server
capture noisily ghub set server
ghubt_check "B10 ghub set server with nothing: error 198" `=_rc == 198'

capture noisily ghub set server https://example.org
ghubt_check "B11 another server refused: error 198" `=_rc == 198'

capture noisily ghub set server http://localhost
ghubt_check "B12 practice address without a port refused: error 198" `=_rc == 198'

capture noisily ghub set server http://localhost.example.org:8765
ghubt_check "B13 look-alike address refused: error 198" `=_rc == 198'

* TESTBAD: set server clear
capture noisily ghub set server `practice', clear
ghubt_check "B14 address and clear together: error 198" `=_rc == 198'

capture noisily ghub set server, cle
ghubt_check "B15 shortened option name (cle) refused: error 198" `=_rc == 198'

capture noisily ghub set
local s_practice = r(practice)
ghubt_check "B16 after the refusals ghub still talks to GitHub (r(practice) is 0)" `=`s_practice' == 0'

* TESTBAD: ghub_mock
capture noisily ghub_mock dance
ghubt_check "B17 ghub_mock with an unknown word: error 198" `=_rc == 198'

* TESTBAD: ghub_mock port
capture noisily ghub_mock start, port(80)
ghubt_check "B18 ghub_mock port below 1024: error 198" `=_rc == 198'

capture noisily ghub_mock start, por(8765)
ghubt_check "B19 shortened option name (por) refused: error 198" `=_rc == 198'

capture noisily ghub_mock start, port(abc)
ghubt_check "B20 ghub_mock port that is not a number: error 198" `=_rc == 198'

* ================================================================ C. offline, on the practice server
display _n as text "C. Offline: the practice server on this computer"

* TEST: ghub_mock
capture noisily ghub_mock start
ghubt_check "C1 ghub_mock start" `=_rc == 0'

capture noisily ghub_mock start
ghubt_check "C2 ghub_mock start a second time is harmless" `=_rc == 0'

* TEST: set server
capture noisily ghub set server `practice'
local rc = _rc
local s_practice = r(practice)
local s_server `"`r(server)'"'
ghubt_check "C3 ghub set server (practice address)" `=`rc' == 0'
ghubt_check "C4 r(practice) is 1" `=`s_practice' == 1'
ghubt_check "C5 r(server) is the practice address" `="`s_server'" == "`practice'"'

* TEST: set
capture noisily ghub set
local rc = _rc
local s_practice = r(practice)
ghubt_check "C6 ghub set shows the settings" `=`rc' == 0 & `s_practice' == 1'

* TEST: doctor
capture noisily ghub doctor
local rc = _rc
local d_ok       = r(ok)
local d_zen      = r(zen_status)
local d_limit    = r(rate_limit)
local d_left     = r(rate_remaining)
local d_api      = r(api_supported)
local d_practice = r(practice)
local d_major    = r(javamajor)
local d_git      = r(gitready)
local d_bridge  `"`r(bridge)'"'
local d_tls     `"`r(tls)'"'
local d_server  `"`r(server)'"'
ghubt_check "C7 ghub doctor runs" `=`rc' == 0'
ghubt_check "C8 r(ok) is 1" `=`d_ok' == 1'
ghubt_check "C9 r(zen_status) is 200" `=`d_zen' == 200'
ghubt_check "C10 r(rate_limit) is 60 on the practice server" `=`d_limit' == 60'
ghubt_check "C11 r(rate_remaining) is a number below 60" `=`d_left' < 60'
ghubt_check "C12 r(api_supported) is 1" `=`d_api' == 1'
ghubt_check "C13 r(practice) is 1" `=`d_practice' == 1'
ghubt_check "C14 r(bridge) is ok (ghub found every Stata function it uses)" `="`d_bridge'" == "ok"'
ghubt_check "C15 r(javamajor) is 11 or more" `=`d_major' >= 11'
ghubt_check "C16 r(gitready) agrees with the Java version" `=`d_git' == (`d_major' >= 17)'
ghubt_check "C17 r(tls) is empty on the practice server (no encryption on this computer)" `="`d_tls'" == ""'
ghubt_check "C18 r(server) is the practice address" `="`d_server'" == "`practice'"'

* TEST: doctor verbose
capture noisily ghub doctor, verbose
local rc = _rc
local d_ok = r(ok)
ghubt_check "C19 ghub doctor, verbose" `=`rc' == 0 & `d_ok' == 1'

* TEST: ghub_mock port
capture noisily ghub_mock start, port(8799)
ghubt_check "C20 a second practice server on port(8799)" `=_rc == 0'
capture noisily ghub_mock stop, port(8799)
ghubt_check "C21 ghub_mock stop, port(8799)" `=_rc == 0'

capture noisily ghub_mock stop
ghubt_check "C22 ghub_mock stop" `=_rc == 0'

display as text "  (the next test waits about 30 seconds: the practice server is stopped on purpose)"
capture noisily ghub doctor
local rc = _rc
local d_ok = r(ok)
ghubt_check "C23 server not there: ghub doctor still finishes (no error)" `=`rc' == 0'
ghubt_check "C24 server not there: r(ok) is 0" `=`d_ok' == 0'

* TEST: set server clear
capture noisily ghub set server, clear
local rc = _rc
local s_practice = r(practice)
local s_server `"`r(server)'"'
ghubt_check "C25 ghub set server, clear" `=`rc' == 0'
ghubt_check "C26 r(practice) is 0 again" `=`s_practice' == 0'
ghubt_check "C27 r(server) is GitHub" `="`s_server'" == "https://api.github.com"'

* ================================================================ D. live, against GitHub
if "`mode'" == "offline" {
    display _n as text "D. Live tests skipped (offline was asked for)"
}
else {
    display _n as text "D. Live: the real GitHub (three requests, no sign-in)"

    capture noisily ghub doctor
    local rc = _rc
    local d_ok       = r(ok)
    local d_zen      = r(zen_status)
    local d_limit    = r(rate_limit)
    local d_api      = r(api_supported)
    local d_practice = r(practice)
    local d_tls     `"`r(tls)'"'
    local d_issuer  `"`r(cert_issuer)'"'
    local d_insp    `"`r(inspection)'"'
    local d_proxy   `"`r(proxy)'"'
    ghubt_check "D1 ghub doctor runs" `=`rc' == 0'
    ghubt_check "D2 GitHub reached (r(zen_status) is 200)" `=`d_zen' == 200'
    ghubt_check "D3 a reply was read (r(rate_limit) is 60 or more)" `=`d_limit' >= 60 & `d_limit' < .'
    ghubt_check "D4 GitHub supports ghub's API version" `=`d_api' == 1'
    ghubt_check "D5 connection encrypted with TLS 1.3 or 1.2" `="`d_tls'" == "TLSv1.3" | "`d_tls'" == "TLSv1.2"'
    ghubt_check "D6 certificate issuer reported" `="`d_issuer'" != ""'
    ghubt_check "D7 r(practice) is 0" `=`d_practice' == 0'
    ghubt_check "D8 r(ok) is 1" `=`d_ok' == 1'
    if "`d_insp'" == "" local d_insp "none"
    if "`d_proxy'" == "" local d_proxy "none"
    display as text "  certificate issued by: `d_issuer'"
    display as text "  network inspection seen: `d_insp'"
    display as text "  proxy: `d_proxy'"
}

* ================================================================ summary
display _n as text "{hline 60}"
display as text "ghub 0.1.2 test summary"
display as text "  checks run:    " as result $GHUBT_N
display as text "  checks passed: " as result $GHUBT_PASS
local nfail = $GHUBT_N - $GHUBT_PASS
if `nfail' == 0 {
    display as result "  ALL PASSED"
}
else {
    display as error "  FAILED: `nfail'"
    display as error `"  $GHUBT_FAILED"'
}
display as text "  log: `dir'/ghub_test.log"
display as text "{hline 60}"

capture program drop ghubt_check
capture program drop ghubt_entries
macro drop GHUBT_N GHUBT_PASS GHUBT_FAILED
log close ghubtest
if `nfail' > 0 exit 9
