#!/usr/bin/env python3
"""임시: 다시 만든 프롬프트 골든·스냅샷을 CI 로그로 내보낸다(로컬에 남겨 두고 쓰고 나면 지운다)."""
import base64
import subprocess

status = subprocess.run(["git", "status", "--porcelain"], capture_output=True, text=True)
print("== git status rc=%d" % status.returncode)
print(status.stdout[:4000] or "(empty)")
print(status.stderr[:1000])
print("== changed resource files")

paths = [l[3:] for l in status.stdout.split("\n") if l.strip().startswith(" M") or l.strip().startswith("??") or l.strip().startswith("M ")]
for path in paths:
    if not path.startswith("core/src/test/resources/"):
        continue
    try:
        data = open(path, "rb").read()
    except OSError:
        continue
    print("===GOLDEN FILE: %s===" % path)
    encoded = base64.b64encode(data).decode()
    for i in range(0, len(encoded), 120):
        print(encoded[i:i + 120])
    print("===END GOLDEN FILE===")
