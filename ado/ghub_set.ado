*! ghub_set 0.1.2  22dec2026  Fahad Mirza
*! Settings for this Stata session (kept in memory only)
*! ghub set  |  ghub set server http://localhost:#  |  ghub set server, clear
program define ghub_set, rclass
    version 17
    gettoken what 0 : 0, parse(" ,")
    local what = lower(`"`what'"')

    if `"`what'"' == "" {
        _ghub_jcall set
        return add
        exit
    }
    if `"`what'"' == "repo" {
        di as err "{p 0 4 2}{bf:ghub set repo} is planned but not built yet; this version has {bf:ghub set server}{p_end}"
        exit 199
    }
    if `"`what'"' != "server" {
        di as err `"{p 0 4 2}{bf:ghub set} takes {bf:server} in this version, not {bf:`what'}; see {help ghub}{p_end}"'
        exit 198
    }

    syntax [anything(name=address)] [, CLEAR]
    if `"`address'"' == "" & "`clear'" == "" {
        di as err "{p 0 4 2}give the practice server's address, as in {bf:ghub set server http://localhost:8765}, " ///
            "or {bf:ghub set server, clear} to talk to GitHub again{p_end}"
        exit 198
    }
    if `"`address'"' != "" & "`clear'" != "" {
        di as err "give an address or {bf:clear}, not both"
        exit 198
    }
    if "`clear'" != "" {
        _ghub_jcall set "what=server" "clear=1"
    }
    else {
        * quotes around the address are allowed
        local address `address'
        _ghub_jcall set "what=server" `"value=`address'"'
    }
    return add
end
