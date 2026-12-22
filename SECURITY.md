# Security

## Reporting a problem

Please do not open a public issue for a security problem. Use GitHub's private reporting instead:
on https://github.com/fahad-mirza/ghub open the **Security** tab and choose **Report a vulnerability**.
Say what you did, what happened, and which version (`ghub version`) and Stata you used.

Never include a real sign-in token in a report.

## What ghub does

- Connections to GitHub are always encrypted (TLS 1.3 or 1.2) and the certificate is checked.
  There is no option to switch this off. ghub refuses to run if Java has been set to skip the
  server-name check.
- Requests go only to api.github.com, uploads.github.com and github.com. A redirect anywhere else
  stops the command.
- No usage statistics and no other servers.
- Text from GitHub is shown as plain text, so it cannot act as Stata markup.
- Replies larger than 50 MB are refused rather than read into memory; JSON nested more than 200
  levels deep is refused.
- The only other address ghub accepts is the practice server on the same computer
  (`http://localhost:#`), set by hand with `ghub set server`.

## What ghub cannot protect

- A network that inspects encrypted traffic can read what is sent and received. `ghub doctor`
  says when it sees this.
- Anything stored on GitHub can be read by GitHub and by everyone with access to that repo.
- A computer that is already compromised.

## Checking your copy

`ghub version` compares `ghub.jar` with the fingerprint that came with the package.
`SHA256SUMS.txt` lists every file in `ado/`.
