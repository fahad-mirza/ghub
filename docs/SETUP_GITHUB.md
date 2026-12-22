# One-time GitHub set-up

Do this once, on github.com, signed in to your personal account. It takes a few minutes.

## Now (for Stage 0)

1. **Create the ghub repo.** Name: `ghub`. Public. No README, no licence, no .gitignore
   (the kit brings its own).
2. **Put the kit in it.** In GitHub Desktop: clone the empty repo, copy everything from the
   unzipped kit folder into it (including the `.github` folder and the two files whose names
   start with a dot), commit, and push.
3. **Watch the automatic tests.** On github.com open the repo's **Actions** tab. One run starts
   after the push, with nine jobs (three systems, three Java versions). Tell me whether each shows
   a green tick or a red cross. If one is red, open it and copy the lines around the failure.
4. **Turn on the safety settings** (repo **Settings**):
   - **Code security**: turn on private vulnerability reporting, Dependabot alerts, secret
     scanning and push protection.
   - **Branches**: add a rule for `main` that blocks force pushes and deletion.
   - Your account: check that two-factor sign-in is on (**Settings > Password and authentication**).

## Later (before Stage 1)

These are needed only when signing in is built. Verified step-by-step instructions come with the
Stage 1 kit:

- two throwaway test repos (one private, one public);
- registering ghub's GitHub App and installing it on the two test repos;
- one test token limited to the two test repos, kept in a file outside OneDrive.

Never paste a token into a chat or an issue.
