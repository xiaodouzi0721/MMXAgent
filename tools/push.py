#!/usr/bin/env python3
"""Push the MMX Agent tree to GitHub through the Trees API.

The device cannot reliably reach github.com over git+https (SSL resets), but
api.github.com works fine, so we upload blobs and move the branch ourselves.

Usage:  python3 tools/push.py "English summary || 中文说明"
"""
import base64
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request

OWNER = "xiaodouzi0721"
REPO = "MiniMaxAgent"
BRANCH = "main"
TOKEN_FILE = "/data/local/tmp/gh_token"

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

EXCLUDE_DIRS = {".git", "build", ".gradle", ".idea", ".kotlin", "captures", "__pycache__"}
EXCLUDE_NAMES = {"local.properties", ".last-push"}
EXCLUDE_SUFFIX = (".apk", ".aab", ".log", ".jks", ".keystore")


def token() -> str:
    with open(TOKEN_FILE) as fh:
        return fh.read().strip()


def api(method: str, path: str, data=None, allow_missing=False):
    url = "https://api.github.com" + path
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(url, data=body, method=method)
    req.add_header("Authorization", "token " + token())
    req.add_header("Accept", "application/vnd.github+json")
    if body:
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req, timeout=90) as resp:
            raw = resp.read().decode()
            return json.loads(raw) if raw.strip() else {}
    except urllib.error.HTTPError as exc:
        detail = exc.read().decode()[:400]
        if allow_missing and exc.code in (404, 409):
            return None
        raise SystemExit(f"API {method} {path} -> {exc.code}: {detail}")


def collect():
    files = {}
    for dirpath, dirnames, filenames in os.walk(ROOT):
        keep = []
        for d in dirnames:
            if d in EXCLUDE_DIRS:
                continue
            if d.startswith(".") and d not in (".github",):
                continue
            keep.append(d)
        dirnames[:] = keep
        for name in filenames:
            if name in EXCLUDE_NAMES or name.endswith(EXCLUDE_SUFFIX):
                continue
            full = os.path.join(dirpath, name)
            rel = os.path.relpath(full, ROOT).replace(os.sep, "/")
            files[rel] = full
    return files


def blob_sha(data: bytes) -> str:
    header = b"blob %d\0" % len(data)
    return hashlib.sha1(header + data).hexdigest()


def main():
    message = sys.argv[1] if len(sys.argv) > 1 else "update"

    ref = api("GET", f"/repos/{OWNER}/{REPO}/git/ref/heads/{BRANCH}", allow_missing=True)
    if ref:
        parent = ref["object"]["sha"]
        commit = api("GET", f"/repos/{OWNER}/{REPO}/git/commits/{parent}")
        base_tree = commit["tree"]["sha"]
        tree = api("GET", f"/repos/{OWNER}/{REPO}/git/trees/{base_tree}?recursive=1")
        existing = {e["path"]: e["sha"] for e in tree.get("tree", []) if e["type"] == "blob"}
    else:
        parent = None
        base_tree = None
        existing = {}

    files = collect()
    entries = []
    uploaded = 0

    for rel, full in sorted(files.items()):
        with open(full, "rb") as fh:
            data = fh.read()
        sha = blob_sha(data)
        if existing.get(rel) == sha:
            continue
        blob = api("POST", f"/repos/{OWNER}/{REPO}/git/blobs", {
            "content": base64.b64encode(data).decode(),
            "encoding": "base64",
        })
        executable = os.access(full, os.X_OK) or rel.endswith(".sh") or rel == "gradlew"
        mode = "100755" if executable else "100644"
        entries.append({"path": rel, "mode": mode, "type": "blob", "sha": blob["sha"]})
        uploaded += 1

    for rel in existing:
        if rel not in files:
            entries.append({"path": rel, "mode": "100644", "type": "blob", "sha": None})

    if not entries:
        print("nothing to push")
        return

    payload = {"tree": entries}
    if base_tree:
        payload["base_tree"] = base_tree
    new_tree = api("POST", f"/repos/{OWNER}/{REPO}/git/trees", payload)

    commit_payload = {"message": message, "tree": new_tree["sha"]}
    if parent:
        commit_payload["parents"] = [parent]
    new_commit = api("POST", f"/repos/{OWNER}/{REPO}/git/commits", commit_payload)

    if parent:
        api("PATCH", f"/repos/{OWNER}/{REPO}/git/refs/heads/{BRANCH}", {"sha": new_commit["sha"]})
    else:
        api("POST", f"/repos/{OWNER}/{REPO}/git/refs", {
            "ref": f"refs/heads/{BRANCH}",
            "sha": new_commit["sha"],
        })

    with open(os.path.join(ROOT, ".last-push"), "w") as fh:
        fh.write(new_commit["sha"])

    print(f"pushed: OK {new_commit['sha'][:10]} files={uploaded} entries={len(entries)}")


if __name__ == "__main__":
    main()
