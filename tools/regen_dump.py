#!/usr/bin/env python3
"""임시: 다시 만든 프롬프트 골든·스냅샷을 CI 로그로 내보낸다(로컬에 남겨 두고 쓰고 나면 지운다)."""
import base64
import subprocess

paths = subprocess.run(["git", "status", "--porcelain", "--", "core/src/test/resources"],
                       capture_output=True, text=True).stdout.split("\n")
for line in paths:
    line = line.strip()
    if not line:
        continue
    path = line[3:]
    try:
        data = open(path, "rb").read()
    except OSError:
        continue
    print("===GOLDEN FILE: %s===" % path)
    encoded = base64.b64encode(data).decode()
    for i in range(0, len(encoded), 120):
        print(encoded[i:i + 120])
    print("===END GOLDEN FILE===")
