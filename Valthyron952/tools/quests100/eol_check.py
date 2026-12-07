"""Real EOL check for a worktree: for every file changed vs the merge-base (and uncommitted), compare the CRLF share
of the merge-base version (or, for a file new on the branch, its first committed version) with the working tree."""
import subprocess, sys, os
wt = sys.argv[1]
def git(*a, binary=False):
    r = subprocess.run(['git', '-C', wt] + list(a), capture_output=True)
    return r.stdout if binary else r.stdout.decode('utf-8', 'replace')
mb = git('merge-base', 'HEAD', 'master').strip()
files = set(git('diff', '--name-only', mb).split()) | set(git('diff', '--name-only').split())
def style(data):
    lines = data.count(b'\n'); crlf = data.count(b'\r\n')
    return 'none' if lines == 0 else 'CRLF' if crlf > lines / 2 else 'LF' if crlf == 0 else 'mixed(%d/%d)' % (crlf, lines)
bad = 0
for f in sorted(files):
    p = os.path.join(wt, f)
    if not os.path.isfile(p): continue
    base = git('show', '%s:%s' % (mb, f), binary=True)
    origin = 'master'
    if not base:
        first = git('log', '--diff-filter=A', '--format=%H', mb + '..HEAD', '--', f).split()
        base = git('show', '%s:%s' % (first[-1], f), binary=True) if first else b''
        origin = 'first commit' if first else 'untracked'
    now = open(p, 'rb').read()
    b, n = style(base) if base else 'new', style(now)
    flag = base and b != n
    if flag: bad += 1
    print('%-4s %-70s %s: %s -> now %s' % ('BAD' if flag else 'ok', f, origin, b, n))
print('--- %d rewritten file(s) found' % bad)
sys.exit(1 if bad else 0)
