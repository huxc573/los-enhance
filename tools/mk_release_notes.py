#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""从 CHANGELOG 生成 GitHub release 正文，保证发版说明与变更日志一致。

用法：
    python tools/mk_release_notes.py 0.8.0            # 输出到标准输出
    python tools/mk_release_notes.py 0.8.0 -o out.md  # 写到文件

正文 = CHANGELOG 中该版本段落（小标题转中文）+ docs/release-template.md。
"""
import io
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HEAD_MAP = {
    "Added": "新增",
    "Changed": "变更",
    "Fixed": "修复",
    "Removed": "移除",
    "Deprecated": "弃用",
    "Security": "安全",
}


def version_code(ver):
    core = ver.split("-")[0].split("+")[0]
    parts = [int(x) for x in core.split(".")]
    while len(parts) < 3:
        parts.append(0)
    return parts[0] * 10000 + parts[1] * 100 + parts[2]


def read(path):
    with io.open(path, encoding="utf-8") as f:
        return f.read()


def main():
    if len(sys.argv) < 2:
        print("用法: python tools/mk_release_notes.py <版本> [-o 输出文件]", file=sys.stderr)
        return 2
    ver = sys.argv[1].lstrip("v")
    out_path = None
    if "-o" in sys.argv:
        out_path = sys.argv[sys.argv.index("-o") + 1]

    changelog = read(os.path.join(ROOT, "CHANGELOG.md"))
    lines = changelog.splitlines()
    start = None
    for i, line in enumerate(lines):
        if line.startswith("## [%s]" % ver):
            start = i
            break
    if start is None:
        print("CHANGELOG 里找不到版本 %s" % ver, file=sys.stderr)
        return 1

    body = []
    prev = None
    for line in lines[start + 1:]:
        if line.startswith("## ["):
            prev = line
            break
        if line.startswith("### "):
            name = line[4:].strip()
            body.append("## " + HEAD_MAP.get(name, name))
            continue
        body.append(line)

    prev_version = "0.0.0"
    if prev:
        m = re.match(r"## \[([^\]]+)\]", prev)
        if m:
            prev_version = m.group(1)

    template_path = os.path.join(ROOT, "docs", "release-template.md")
    tail = ""
    if os.path.exists(template_path):
        tail = read(template_path)
        tail = tail.replace("{{versionCode}}", str(version_code(ver)))
        tail = tail.replace("{{version}}", ver)
        tail = tail.replace("{{prevVersion}}", prev_version)

    text = "\n".join(body).strip() + "\n\n" + tail.strip() + "\n"
    text = re.sub(r"\n{3,}", "\n\n", text)
    if out_path:
        with io.open(out_path, "w", encoding="utf-8", newline="\n") as f:
            f.write(text)
        print("written: " + out_path)
    else:
        sys.stdout.write(text)
    return 0


if __name__ == "__main__":
    sys.exit(main())
