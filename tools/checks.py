#!/usr/bin/env python3
"""Checks that run in every build and on GitHub Actions. Any failure stops the build.

  1. versions      one version number and date everywhere
  2. syntax        every command and option is in docs/inventory.csv, in the help file, and has
                   a correct-use test and a wrong-use test; no shortened option names
  3. ascii         ado-files, help file and test do-file are ASCII only
  4. stata17       no command known to be newer than Stata 17 (a short list, not a proof)
  5. secrets       nothing that looks like a GitHub sign-in token in the kit

Usage: python3 tools/checks.py      (from the kit's top folder)
"""
import csv, glob, io, os, re, sys, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
problems = []

def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()

def bad(check, msg):
    problems.append((check, msg))

# ------------------------------------------------------------------ 1. versions
java = read("java/src/ghub/Version.java")
ver = re.search(r'VERSION = "([^"]+)"', java).group(1)
date = re.search(r'DATE = "([^"]+)"', java).group(1)
for p in sorted(glob.glob("ado/*.ado")):
    m = re.match(r"\*! \S+ (\S+)\s+(\S+)\s+Fahad Mirza", read(p))
    if not m or m.group(1) != ver or m.group(2) != date:
        bad("versions", f"{p}: first line must read '*! <name> {ver}  {date}  Fahad Mirza'")
if f"{{* *! version {ver}  {date}}}" not in read("ado/ghub.sthlp"):
    bad("versions", f"ado/ghub.sthlp: version line must be {ver}  {date}")
months = dict(jan=1, feb=2, mar=3, apr=4, may=5, jun=6, jul=7, aug=8, sep=9, oct=10, nov=11, dec=12)
ymd = f"{date[5:]}{months[date[2:5]]:02d}{date[:2]}"
if f"Distribution-Date: {ymd}" not in read("ado/ghub.pkg"):
    bad("versions", f"ado/ghub.pkg: Distribution-Date must be {ymd}")
for p, needle in [("CHANGELOG.md", f"## {ver}"), ("project_memory.md", f"Current version: {ver}"),
                  ("tests/ghub_test.do", f"ghub {ver}"), ("ado/ghub.ado", f"This is ghub {ver}"),
                  ("ado/ghub.sthlp", f"This is version {ver}"), ("README.md", f"Version {ver}")]:
    if needle not in read(p):
        bad("versions", f"{p}: does not mention '{needle}'")

# ------------------------------------------------------------------ 2. syntax coverage
# which command each ado-file's -syntax- line belongs to
OWNER = {"ghub_version.ado": "version", "ghub_doctor.ado": "doctor",
         "ghub_set.ado": "set server", "ghub_mock.ado": "ghub_mock"}
inventory = set()
with open("docs/inventory.csv", encoding="utf-8") as f:
    for row in csv.DictReader(f):
        inventory.add((row["command"].strip(), row["option"].strip()))

found = set()
for p in sorted(glob.glob("ado/*.ado")):
    name = os.path.basename(p)
    text = re.sub(r"///\s*\n", " ", read(p))
    for line in text.split("\n"):
        line = line.strip()
        if not re.match(r"syntax\b", line):
            continue
        if name not in OWNER:
            bad("syntax", f"{name}: has a -syntax- line but is not listed in tools/checks.py (OWNER)")
            continue
        found.add((OWNER[name], ""))
        opts = line.split(",", 1)[1] if "," in line else ""
        for o in re.findall(r"([A-Za-z_]+)(?:\(|\b)", opts.replace("[", " ").replace("]", " ")):
            if o in ("integer", "string", "real", "numlist", "varlist", "name", "asis", "passthru"):
                continue
            if re.fullmatch(r"\d+", o):
                continue
            if o != o.upper():
                bad("syntax", f"{name}: option '{o}' can be shortened; write it in capitals so it must be typed in full")
            found.add((OWNER[name], o.lower()))
found.add(("ghub", ""))
found.add(("set", ""))
for c, o in sorted(found - inventory):
    bad("syntax", f"'{(c + ' ' + o).strip()}' is in the code but not in docs/inventory.csv")
for c, o in sorted(inventory - found):
    bad("syntax", f"'{(c + ' ' + o).strip()}' is in docs/inventory.csv but not in the code")

tests = read("tests/ghub_test.do")
good = set(re.findall(r"^\* TEST: (.+?)\s*$", tests, re.M))
wrong = set(re.findall(r"^\* TESTBAD: (.+?)\s*$", tests, re.M))
help_text = read("ado/ghub.sthlp")
for c, o in sorted(inventory):
    tag = (c + " " + o).strip()
    if c != "ghub" and tag not in good:
        bad("syntax", f"no correct-use test tagged '* TEST: {tag}' in tests/ghub_test.do")
    if tag not in wrong:
        bad("syntax", f"no wrong-use test tagged '* TESTBAD: {tag}' in tests/ghub_test.do")
    shown = c if c.startswith("ghub") else "ghub " + c
    if shown not in help_text:
        bad("syntax", f"the help file does not mention '{shown}'")
    if o and not re.search(r"\{opt " + o + r"\b|\b" + o + r"\}", help_text):
        bad("syntax", f"the help file does not document option '{o}' of '{shown}'")
for tag in sorted((good | wrong) - {(c + " " + o).strip() for c, o in inventory}):
    bad("syntax", f"test tag '{tag}' names nothing in docs/inventory.csv")

# ------------------------------------------------------------------ 3. ASCII only
for p in sorted(glob.glob("ado/*.ado") + glob.glob("ado/*.sthlp") + glob.glob("tests/*.do") + glob.glob("examples/*.do")):
    for n, line in enumerate(open(p, "rb").read().split(b"\n"), 1):
        if any(b > 127 for b in line):
            bad("ascii", f"{p}:{n} has a character that is not plain ASCII")
            break

# ------------------------------------------------------------------ 4. commands newer than Stata 17
NEWER = ["dtable", "fralias", "frames save", "frames use", "lpstat", "ivqregress", "bayesselect",
         "h2oml", "putdocx findreplace", "collect composite", "framesave", "xtvar"]
for p in sorted(glob.glob("ado/*.ado") + glob.glob("tests/*.do") + glob.glob("examples/*.do")):
    code = "\n".join(l for l in read(p).split("\n") if not l.strip().startswith("*"))
    for w in NEWER:
        if re.search(r"(^|\s)" + re.escape(w) + r"(\s|,|$)", code, re.M):
            bad("stata17", f"{p}: uses '{w}', which is newer than Stata 17")
    if p.endswith(".ado") and not re.search(r"^\s*version 17\s*$", read(p), re.M):
        bad("stata17", f"{p}: has no 'version 17' line")

# ------------------------------------------------------------------ 5. secrets
TOKEN = re.compile(rb"(gh[pousr]_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,})")
ALLOWED = {b"ghu_SELFTESTsecretTOKEN0123456789"}      # the made-up token the self-test uses
def scan(label, data):
    for m in TOKEN.findall(data):
        if m not in ALLOWED:
            bad("secrets", f"{label}: holds something that looks like a GitHub token ({m[:8].decode()}...)")
for base, dirs, files in os.walk("."):
    dirs[:] = [d for d in dirs if d not in (".git", "build", "dist") and not d.startswith("ghub_test_")]
    for fn in files:
        p = os.path.join(base, fn)
        data = open(p, "rb").read()
        scan(p, data)
        if fn.endswith(".jar"):
            with zipfile.ZipFile(io.BytesIO(data)) as z:
                for n in z.namelist():
                    scan(p + "!" + n, z.read(n))
jar_names = zipfile.ZipFile("ado/ghub.jar").namelist() if os.path.exists("ado/ghub.jar") else []
if any("SelfTest" in n or n.startswith("com/stata") for n in jar_names):
    bad("secrets", "ado/ghub.jar holds test code; only ghub's own classes belong in it")

# ------------------------------------------------------------------ result
names = ["versions", "syntax", "ascii", "stata17", "secrets"]
for n in names:
    mine = [m for c, m in problems if c == n]
    print(f"{n:9s} {'ok' if not mine else 'FAILED'}")
    for m in mine:
        print("   - " + m)
print(f"inventory: {len(inventory)} command and option rows; tests tagged: {len(good)} correct-use, {len(wrong)} wrong-use")
sys.exit(1 if problems else 0)
