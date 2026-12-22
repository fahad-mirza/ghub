*! _ghub_jcall 0.1.2  22dec2026  Fahad Mirza
*! Calls a ghub Java entry point and passes its results back as r()
program define _ghub_jcall, rclass
    version 17
    gettoken method 0 : 0

    * Java shows its own error message and returns the Stata error code
    javacall ghub.Main `method', jar(ghub.jar) args(`macval(0)')

    * Results Java left in local macros _ghub_*. Each name has one fixed type across all of ghub:
    * the names listed here are numbers, every other name is text.
    local numbers ok practice javamajor gitready zen_status rate_limit rate_remaining ///
                  api_supported http
    local names `"`_ghub__names'"'
    foreach s of local names {
        * copied as it is: text from GitHub that holds a $ or a left quote must not be read as a macro
        local v : copy local _ghub_`s'
        if `"`macval(v)'"' == "" continue
        if `: list s in numbers' {
            capture confirm number `macval(v)'
            if !_rc {
                return scalar `s' = `macval(v)'
                continue
            }
        }
        return local `s' `"`macval(v)'"'
    }
end
