*! ghub_mock 0.1.2  22dec2026  Fahad Mirza
*! A practice GitHub on this computer, for trying and testing ghub without an account or a network.
*! ghub_mock start [, port(#)]  |  ghub_mock stop [, port(#)]
program define ghub_mock
    version 17
    gettoken sub 0 : 0, parse(" ,")
    syntax [, PORT(integer 8765)]
    if `port' < 1024 | `port' > 65535 {
        di as err "port() must be between 1024 and 65535"
        exit 198
    }
    if "`sub'" == "start" {
        javacall ghubmock.MockServer start, jar(ghub_mock.jar) args("port=`port'")
        di as txt "Practice GitHub running at " as res "http://localhost:`port'" as txt " (reachable from this computer only)"
        di as txt "Point ghub at it with:"
        di as txt `"  {cmd:ghub set server http://localhost:`port'}"'
        di as txt "and go back to the real GitHub with:"
        di as txt `"  {cmd:ghub set server, clear}"'
        exit
    }
    if "`sub'" == "stop" {
        javacall ghubmock.MockServer stop, jar(ghub_mock.jar) args("port=`port'")
        di as txt "Practice server stopped"
        exit
    }
    di as err "ghub_mock takes {bf:start} or {bf:stop}"
    exit 198
end
