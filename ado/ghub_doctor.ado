*! ghub_doctor 0.1.2  22dec2026  Fahad Mirza
*! Checks the installation and the connection to GitHub; never stops because a check failed
program define ghub_doctor, rclass
    version 17
    syntax [, VERBOSE]
    local args ""
    if "`verbose'" != "" local args `""verbose=1""'
    _ghub_jcall doctor `args'
    return add
end
