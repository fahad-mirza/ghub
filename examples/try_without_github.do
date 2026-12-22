* try_without_github.do : try ghub with no network and no GitHub account.
* Need: you have just installed ghub and want to see that it works before going near GitHub.
* It starts the practice server on this computer, runs the checks against it, and puts
* everything back.

version 17

ghub version

ghub_mock start
ghub set server http://localhost:8765

* the same checks ghub doctor makes against GitHub, here against the practice server
ghub doctor
display "Everything works: " r(ok) "   (1 means yes)"

* back to the real GitHub, and stop the practice server
ghub set server, clear
ghub_mock stop
