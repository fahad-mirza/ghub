*! ghub_version 0.1.2  22dec2026  Fahad Mirza
*! Shows the installed version and checks ghub.jar against the published fingerprint
program define ghub_version, rclass
    version 17
    syntax
    _ghub_jcall version
    return add
    * keep what is shown in locals: the file commands below replace r()
    local ver  `"`return(version)'"'
    local date `"`return(date)'"'
    local jar  `"`return(jar)'"'
    local sha  `"`return(sha256)'"'
    local java `"`return(java)'"'
    local tls  `"`return(tls_allowed)'"'
    local api  `"`return(api_version)'"'
    di as txt "ghub version " as res "`ver'" as txt " (`date')"
    if `"`sha'"' != "" {
        di as txt "  ghub.jar     " as res `"`jar'"'
        di as txt "  SHA-256      " as res "`sha'"
        * The fingerprint that came with the package is in _ghub_sums.ado, which java/build.sh writes.
        * (A .txt list would not do: net install leaves .txt files out.)
        local listed ""
        capture _ghub_sums
        if !_rc local listed `"`r(ghub_jar)'"'
        if "`listed'" == "" {
            di as txt "  (the fingerprint that came with the package was not found; install ghub again)"
            return local sha256_listed "none"
        }
        else if "`listed'" == "`sha'" {
            di as txt "  (the same as the fingerprint that came with the package)"
            return local sha256_listed "match"
        }
        else {
            di as err "  this is NOT the fingerprint that came with the package:"
            di as err "  the jar file was changed, or it comes from another version. Install ghub again."
            return local sha256_listed "differs"
        }
    }
    di as txt "  Java         " as res "`java'" as txt " (allows " subinstr("`tls'", " ", ", ", .) ")"
    di as txt "  GitHub API   " as res "`api'"
end
