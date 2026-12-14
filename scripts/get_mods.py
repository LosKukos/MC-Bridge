"""Downloads the mods listed in mods.txt with their required dependencies. Native NeoForge builds win over Fabric ones."""
import json, os, sys, urllib.parse, urllib.request
from pathlib import Path

MC = "26.3"
SKIP = {"P7dR8mSH"}  # Fabric API - replaced by Forgified Fabric API


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "LosKukos/MC-Bridge"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


def main(listfile, outdir):
    out = Path(outdir)
    queue = [l.strip() for l in Path(listfile).read_text().splitlines() if l.strip() and not l.startswith("#")]
    done, failed = set(), []
    while queue:
        name = queue.pop(0)
        project = json.loads(get(f"https://api.modrinth.com/v2/project/{name}"))
        if project["id"] in done or project["id"] in SKIP:
            continue
        done.add(project["id"])
        for loader in os.environ.get("LOADERS", "neoforge,fabric").split(","):
            query = urllib.parse.urlencode({"loaders": json.dumps([loader]), "game_versions": json.dumps([MC])})
            versions = json.loads(get(f"https://api.modrinth.com/v2/project/{project['id']}/version?{query}"))
            if versions:
                break
        else:
            failed.append(project["slug"])
            continue
        files = versions[0]["files"]
        file = next((f for f in files if f["primary"]), files[0])
        (out / file["filename"]).write_bytes(get(file["url"]))
        print(f"{project['slug']:35} {loader:9} {file['filename']}")
        queue += [d["project_id"] for d in versions[0]["dependencies"]
                  if d["dependency_type"] == "required" and d["project_id"]]
    if failed:
        sys.exit(f"No {MC} version of: {', '.join(failed)}")


main(*sys.argv[1:])
