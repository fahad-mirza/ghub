*! ghub 0.1.2  22dec2026  Fahad Mirza
*! GitHub from Stata, through Java (no Git, curl or Python needed)
program define ghub, rclass
    version 17

    gettoken sub 0 : 0, parse(" ,")
    local sub = lower(`"`sub'"')

    if `"`sub'"' == "" | `"`sub'"' == "," {
        di as err "subcommand required; see {help ghub}"
        exit 198
    }

    * built in this version, and planned for later versions (see the roadmap)
    local built version doctor set
    local later login logout status ratelimit api repo issue pr commit release ///
                contributor actions search file gist git publish stamp replicate
    if `: list sub in later' {
        di as err "{p 0 4 2}{bf:ghub `sub'} is planned but not built yet. This is ghub 0.1.2, " ///
            "which has {bf:ghub version}, {bf:ghub doctor} and {bf:ghub set}; see {help ghub}{p_end}"
        exit 199
    }
    if !`: list sub in built' {
        di as err `"unknown subcommand {bf:`sub'}; see {help ghub}"'
        exit 199
    }

    * A backslash just before a macro (C:\data\ then a macro) makes Stata drop the backslash and leave
    * the macro unfilled, before ghub sees the line. The leftover macro is found here, in the text
    * as typed, and explained. The pieces are built with char() so this file holds no macro marks
    * of its own: char(96) is the left quote, char(39) the apostrophe, char(36) the dollar sign.
    mata: st_local("rest", st_local("0"))
    mata: st_local("unfilled", ustrregexm(st_local("rest"), char(96) + "([A-Za-z_][A-Za-z0-9_]*)" + char(39)) ? ustrregexs(1) : "")
    if "`unfilled'" != "" {
        di as err "{p 0 4 2}the command still contains the macro {bf:{c 96}`unfilled'{c 39}}, which Stata did not fill in. " ///
            "This happens when a backslash comes just before a macro, as in {bf:C:{c 92}data{c 92}{c 96}`unfilled'{c 39}}: " ///
            "Stata drops that backslash and leaves the macro as it is. Write a forward slash or two backslashes there: " ///
            "{bf:C:/data/{c 96}`unfilled'{c 39}} or {bf:C:{c 92}data{c 92}{c 92}{c 96}`unfilled'{c 39}}{p_end}"
        exit 198
    }
    mata: st_local("unfilled", ustrregexm(st_local("rest"), "[" + char(36) + "][{]?([A-Za-z_][A-Za-z0-9_]*)") ? ustrregexs(1) : "")
    if "`unfilled'" != "" {
        di as txt "{p 0 6 2}note: the command contains {bf:{c 36}`unfilled'} right after a backslash, so Stata dropped the backslash. " ///
            "Stata fills {c 36}`unfilled' in a moment later and joins it to the text before it, with no slash between them. " ///
            "If this is part of a path, write {bf:/{c 36}`unfilled'} or {bf:{c 92}{c 92}{c 36}`unfilled'}{p_end}"
    }

    * macval() hands the text over exactly as typed (nothing in it is read as a macro again)
    ghub_`sub' `macval(0)'
    return add
end
