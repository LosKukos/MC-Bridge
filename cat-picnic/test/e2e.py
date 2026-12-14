#!/usr/bin/env python3
"""End-to-end test: a dedicated server and two real clients. Drives them with server commands and mouse clicks."""
import base64
import glob
import hashlib
import os
import re
import shutil
import struct
import subprocess
import sys
import time
import uuid
from pathlib import Path

NEO = os.environ["NEO"]
ROOT = Path.cwd()
JAR = glob.glob(sys.argv[1] + "/catpicnic*.jar")[0]
results, shots = [], []


def offline_uuid(name):
    digest = bytearray(hashlib.md5(f"OfflinePlayer:{name}".encode()).digest())
    digest[6] = digest[6] & 0x0F | 0x30
    digest[8] = digest[8] & 0x3F | 0x80
    return uuid.UUID(bytes=bytes(digest))


OWNER = "[I;%d,%d,%d,%d]" % struct.unpack(">4i", offline_uuid("Test").bytes)

# ---- PatPat, to check that its pats are picked up
extra = ROOT / "extra"
extra.mkdir(exist_ok=True)
(ROOT / "extra.txt").write_text("patpat\n")
subprocess.run([sys.executable, "-I", str(Path(__file__).resolve().parents[2] / "scripts" / "get_mods.py"),
                str(ROOT / "extra.txt"), str(extra)], check=True)
EXTRA = list(extra.glob("*.jar"))

# ---- server
subprocess.run(["curl", "-sfLo", "installer.jar",
                f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{NEO}/neoforge-{NEO}-installer.jar"], check=True)
subprocess.run(["java", "-jar", "installer.jar", "--installServer", "server"], check=True, stdout=subprocess.DEVNULL)
server_dir = ROOT / "server"
(server_dir / "mods").mkdir(exist_ok=True)
for jar in [JAR, *EXTRA]:
    shutil.copy(jar, server_dir / "mods")
(server_dir / "server.properties").write_text(
    "online-mode=false\nwhite-list=false\nlevel-type=minecraft\\:flat\ngamemode=creative\nspawn-protection=0\n"
    "difficulty=peaceful\nallow-flight=true\nview-distance=6\n")
(server_dir / "eula.txt").write_text("eula=true\n")
log_path = ROOT / "server.log"
server = subprocess.Popen(["./run.sh", "nogui"], cwd=server_dir, stdin=subprocess.PIPE, stdout=log_path.open("w"),
                          stderr=subprocess.STDOUT, text=True)


def log():
    return log_path.read_text(errors="replace")


def wait_for(pattern, seconds):
    end = time.time() + seconds
    while time.time() < end:
        if re.search(pattern, log()):
            return True
        time.sleep(2)
    return False


def cmd(line, pause=1.0):
    """Runs a server command and returns what the server printed."""
    before = len(log())
    server.stdin.write(line + "\n")
    server.stdin.flush()
    time.sleep(pause)
    return log()[before:]


def check(name, ok, detail=""):
    results.append((name, bool(ok), detail))
    print(("PASS " if ok else "FAIL ") + name, detail.strip()[-300:] if not ok else "", flush=True)


def shot(name):
    subprocess.run(["import", "-window", "root", "-crop", "854x480+0+0", "-resize", "640x360", "-quality", "70", f"{name}.jpg"])
    shots.append(name)


def xdo(*args, pause=0.6):
    subprocess.run(["xdotool", *args])
    time.sleep(pause)


def right_click(sneak=False):
    xdo("mousemove", "427", "240", pause=0.3)
    if sneak:
        xdo("keydown", "Shift_L", pause=0.8)
    xdo("mousedown", "3", pause=0.15)
    xdo("mouseup", "3", pause=0.8)
    if sneak:
        xdo("keyup", "Shift_L")


def windows():
    out = subprocess.run(["xwininfo", "-root", "-tree"], capture_output=True, text=True).stdout
    print("INFO tree", [l.strip()[:90] for l in out.splitlines() if "x" in l and "0x" in l][:12])
    return {l.split()[0] for l in out.splitlines() if " 854x480+" in l}


def client(name):
    game = ROOT / f"game-{name}"
    (game / "mods").mkdir(parents=True, exist_ok=True)
    for jar in [JAR, *EXTRA]:
        shutil.copy(jar, game / "mods")
    (game / "options.txt").write_text("onboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\n"
                                      "renderDistance:6\nmaxFps:30\ntutorialStep:none\n")
    return subprocess.Popen(["portablemc", "--main-dir", str(ROOT / "mc"), "start", "--mc-dir", str(game), "--jvm",
                             os.environ["JAVA_HOME"] + "/bin/java", "-u", name, "--join-server", "127.0.0.1",
                             f"neoforge::{NEO}"], stdout=(ROOT / f"client-{name}.log").open("w"), stderr=subprocess.STDOUT)


def held(item):
    cmd(f"item replace entity Test weapon.mainhand with {item}", 1.5)


def stand(x, z, yaw, pitch):
    cmd(f"tp Test {x} -60 {z} {yaw} {pitch}", 2)


def cat_data(path=""):
    return cmd(f"data get entity @e[type=cat,limit=1] {path}".strip())


def cat_pos():
    found = re.search(r"\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]", cat_data("Pos"))
    return tuple(float(v) for v in found.groups()) if found else (1e9, 0, 0)


try:
    assert wait_for(r"Done \(", 420), "server did not start"
    subprocess.Popen(["Xvfb", ":99", "-screen", "0", "1760x480x24", "+extension", "GLX"], stdout=subprocess.DEVNULL,
                     stderr=subprocess.DEVNULL)
    os.environ["DISPLAY"] = ":99"
    time.sleep(2)
    first = client("Test")
    check("first client joins", wait_for(r"Test joined the game", 600))
    time.sleep(10)
    mine = windows()
    second = client("Venda")
    check("second client joins", wait_for(r"Venda joined the game", 600))
    time.sleep(25)
    # both windows open centred and on top of each other: open Venda's menu to release the mouse, then pull them apart
    other = windows() - mine
    xdo("key", "Escape", pause=1)
    for w in other:
        xdo("windowmove", w, "900", "0")
    for w in mine:
        xdo("windowmove", w, "0", "0")
        xdo("mousemove", "427", "240")
        xdo("windowraise", w)
        xdo("windowfocus", w)
    # the first click only grabs the mouse
    xdo("mousedown", "1", pause=0.15)
    xdo("mouseup", "1", pause=1)
    shot("start")
    print("INFO windows", mine, other)

    for rule in ("advance_time false", "spawn_mobs false", "advance_weather false"):
        cmd(f"gamerule {rule}")
    cmd("time set day")
    cmd("fill -8 -61 -8 8 -61 8 minecraft:grass_block", 2)
    cmd("fill -8 -60 -8 8 -56 8 minecraft:air", 2)
    cmd("tp Venda 6 -60 -6 0 0")

    # ---- every block and item exists
    blocks = ["picnic_blanket", "picnic_basket", "picnic_lantern", "cat_bed", "food_bowl", "cardboard_box",
              "scratching_post", "cat_tree"]
    for i, name in enumerate(blocks):
        out = cmd(f"setblock {-4 + i} -60 3 catpicnic:{name}", 0.6)
        check(f"place {name}", "Changed the block" in out, out)
    stand(0, -1.5, 0, 28)
    held("minecraft:air")
    time.sleep(4)
    shot("blocks")

    items = ["cat_bell", "yarn_ball", "cat_diary", "bow_pink", "bow_red", "bow_blue", "hat_straw", "hat_beanie", "hat_crown"]
    for i, name in enumerate(items):
        where = f"hotbar.{i}"
        out = cmd(f"item replace entity Test {where} with catpicnic:{name}", 0.5)
        check(f"give {name}", "Replaced 1 slot" in out, out)
    for i, name in enumerate(blocks):
        cmd(f"item replace entity Test inventory.{i} with catpicnic:{name}", 0.4)
    cmd("gamemode survival Test")
    xdo("key", "e", pause=3)
    shot("inventory")
    xdo("key", "e", pause=1)
    cmd("gamemode creative Test")
    cmd("clear Test")
    cmd("fill -8 -60 -8 8 -56 8 minecraft:air", 2)

    # ---- picnic
    cmd("setblock 0 -60 2 catpicnic:picnic_blanket")
    cmd("setblock 1 -60 2 catpicnic:picnic_blanket")
    cmd("setblock 0 -60 1 catpicnic:picnic_blanket")
    cmd("setblock 1 -60 1 catpicnic:picnic_blanket")
    cmd("setblock -1 -60 2 catpicnic:picnic_basket")
    cmd("setblock 2 -60 2 catpicnic:picnic_lantern")
    cmd(f'summon minecraft:cat 3 -60 0 {{Owner:{OWNER},CustomName:"Micka",variant:"minecraft:calico"}}', 2)
    stand(0.5, 0.4, 0, 50)
    held("minecraft:air")
    right_click()
    vehicle = cmd("data get entity Test RootVehicle")
    check("sitting down by right click", "catpicnic:seat" in vehicle or "Pos" in vehicle, vehicle)
    cmd("ride Test dismount")
    cmd("tp Test 0.5 -60 2.5 180 20")
    cmd("tp Venda 1.5 -60 2.5 180 0")
    cmd("execute positioned 0.5 -59.93 2.5 summon catpicnic:seat run ride Test mount @s", 0.3)
    cmd("execute positioned 1.5 -59.93 2.5 summon catpicnic:seat run ride Venda mount @s", 8)
    print("INFO riding", cmd("data get entity Test RootVehicle.Entity.id").strip()[-200:])
    effects = cmd("data get entity Test active_effects")
    check("regeneration when sitting together", "regeneration" in effects, effects)
    check("resistance when sitting together", "resistance" in effects, effects)

    # a hungry player eats from the basket on their own
    cmd("item replace block -1 -60 2 container.0 with minecraft:golden_apple 3")
    cmd("gamemode survival Test")
    cmd("difficulty easy")
    cmd("effect give Test minecraft:hunger 8 255", 9)
    cmd("effect clear Test minecraft:hunger", 7)
    shot("meal")
    time.sleep(8)
    contents = cmd("data get block -1 -60 2 Items")
    check("food disappears from the basket", "golden_apple" not in contents or "count: 3" not in contents, contents)
    eaten = cmd("data get entity Test active_effects")
    check("the food gives its bonuses", "absorption" in eaten, eaten)
    cmd("gamemode creative Test")
    cmd("difficulty peaceful")
    x, y, z = cat_pos()
    check("cat joins the picnic", 0 <= x <= 2 and 1 <= z <= 3, f"cat at {x} {y} {z}")
    xdo("key", "F5", pause=1)
    xdo("key", "F5", pause=3)
    shot("picnic")
    cmd("time set night", 8)
    lit = cmd("execute if block 2 -60 2 catpicnic:picnic_lantern[lit=true]")
    check("lantern lights up at night", "Test passed" in lit, lit)
    shot("night")
    time.sleep(10)
    memory = cat_data('"neoforge:attachments"')
    check("cat brings a flower during the picnic", "gifts: 1" in memory, memory)
    xdo("key", "F5", pause=1)
    cmd("time set day")
    cmd("ride Test dismount")
    cmd("ride Venda dismount")
    cmd("tp Venda 6 -60 -6 0 0")

    # ---- basket
    cmd("item replace block -1 -60 2 container.0 with minecraft:bread 3")
    cmd("item replace block -1 -60 2 container.1 with minecraft:apple 5")
    stand(-0.5, 0.4, 0, 35)
    held("minecraft:air")
    right_click()
    time.sleep(2)
    shot("basket")
    # removing the block closes its screen without risking the pause menu
    cmd("setblock -1 -60 2 minecraft:air", 2)
    cmd("setblock -1 -60 2 catpicnic:picnic_basket")
    cmd("item replace block -1 -60 2 container.0 with minecraft:bread 3")
    cmd("kill @e[type=item]")
    cmd("gamemode survival Test")
    # nobody gets hungry on peaceful
    cmd("difficulty easy")
    cmd("effect give Test minecraft:hunger 8 255", 10)
    # sneaking lowers the eyes, so aim a little higher
    stand(-0.5, 0.4, 0, 27)
    held("minecraft:air")
    right_click(sneak=True)
    contents = cmd("data get block -1 -60 2 Items")
    check("sneaking eats from the basket", "count: 2" in contents, contents)
    cmd("gamemode creative Test")
    cmd("difficulty peaceful")

    # ---- food bowl
    cmd("fill -8 -60 -8 8 -56 8 minecraft:air", 2)
    cmd("tp @e[type=cat] 0.5 -60 0.5")
    cmd("damage @e[type=cat,limit=1] 5")
    cmd("setblock 3 -60 3 catpicnic:food_bowl")
    stand(3.5, 1.4, 0, 38)
    held("minecraft:cod")
    right_click()
    full = cmd("execute if block 3 -60 3 catpicnic:food_bowl[full=true]", 0.3)
    check("fish goes into the bowl", "Test passed" in full, full)
    time.sleep(30)
    empty = cmd("execute if block 3 -60 3 catpicnic:food_bowl[full=false]")
    check("cat eats from the bowl", "Test passed" in empty, empty)
    health = cat_data("Health")
    check("eating heals the cat", "10.0f" in health, health)

    # ---- petting and dressing up
    cmd("fill -8 -60 -8 8 -56 8 minecraft:air", 2)
    cmd("data merge entity @e[type=cat,limit=1] {NoAI:1b,Sitting:1b,Rotation:[180f,0f]}")
    cmd("tp @e[type=cat] 0.5 -60 2.5 180 0")
    stand(0.5, 0.9, 0, 40)
    held("minecraft:air")
    right_click(sneak=True)
    time.sleep(2)
    memory = cat_data('"neoforge:attachments"')
    check("a PatPat pat is counted as petting", "pets: 1" in memory, memory)
    sitting = cat_data("Sitting")
    check("patting does not make the cat stand up", "1b" in sitting, sitting)
    held("catpicnic:hat_straw")
    right_click()
    held("catpicnic:bow_pink")
    right_click()
    worn = cat_data('"neoforge:attachments"')
    check("cat wears a hat", "hat_straw" in worn, worn)
    check("cat wears a bow", "bow_pink" in worn, worn)
    held("minecraft:air")
    stand(0.5, 1.2, 0, 47)
    time.sleep(3)
    shot("dressed")
    cmd("tp @e[type=cat] 0.5 -60 2.5 135 0")
    cmd("data merge entity @e[type=cat,limit=1] {Rotation:[135f,0f]}", 3)
    shot("dressed_side")

    # ---- bed and respawn
    cmd("setblock 3 -60 3 catpicnic:cat_bed")
    stand(3.5, 1.4, 0, 36)
    held("minecraft:air")
    right_click()
    memory = cat_data('"neoforge:attachments"')
    check("bed is assigned by right click", "bed" in memory, memory)
    cmd("data merge entity @e[type=cat,limit=1] {NoAI:0b,Sitting:0b}")
    cmd("kill @e[type=cat]", 3)
    health = cat_data("Health")
    x, y, z = cat_pos()
    check("cat survives death", "10.0f" in health, health)
    check("cat wakes up in its bed", abs(x - 3.5) < 1 and abs(z - 3.5) < 1, f"cat at {x} {y} {z}")
    check("cat keeps its accessories", "hat_straw" in cat_data('"neoforge:attachments"'))
    shot("respawn")
    cmd("tp @e[type=cat] 3.5 -60 -2.5")
    # a cat that has just woken up sits and waits; tell it to get up
    cmd("data merge entity @e[type=cat,limit=1] {Sitting:0b}")
    cmd("time set night", 20)
    x, y, z = cat_pos()
    check("cat walks to its bed at night", abs(x - 3.5) < 0.6 and abs(z - 3.5) < 0.6, f"cat at {x} {y} {z}")
    cmd("time set day")

    # ---- bell, also for a cat in unloaded chunks
    cmd("tp @e[type=cat] 900 -60 900", 8)
    far = cmd("execute if entity @e[type=cat]")
    check("cat is out of reach before ringing", "Test failed" in far, far)
    stand(0.5, 0.5, 0, 20)
    held("catpicnic:cat_bell")
    right_click()
    time.sleep(8)
    x, y, z = cat_pos()
    check("bell brings the cat back", abs(x) < 6 and abs(z) < 6, f"cat at {x} {y} {z}")

    # ---- yarn, box, tree
    cmd("fill -8 -60 -8 8 -56 8 minecraft:air", 2)
    cmd("data merge entity @e[type=cat,limit=1] {Sitting:0b}")
    # keep the cat behind the player while clicking, or the click lands on the cat
    stand(0.5, -0.5, 0, 25)
    held("catpicnic:yarn_ball")
    cmd("tp @e[type=cat] 0.5 -60 -5.5")
    right_click()
    held("minecraft:air")
    time.sleep(3)
    yarn = cmd('execute if entity @e[type=item,nbt={Item:{id:"catpicnic:yarn_ball"}}]')
    check("thrown yarn lands as an item", "Test passed" in yarn, yarn)
    played = False
    for _ in range(8):
        time.sleep(1)
        out = cmd('execute at @e[type=cat,limit=1] if entity @e[type=item,distance=..1.8]', 0.3)
        played = played or "Test passed" in out
    check("cat plays with the yarn", played)
    shot("yarn")
    cmd("kill @e[type=item]")
    cmd("setblock 2 -60 3 catpicnic:cardboard_box")
    cmd("setblock -2 -60 3 catpicnic:cat_tree")
    cmd("setblock 0 -60 5 catpicnic:scratching_post")
    cmd("tp @e[type=cat] 1.5 -60 3.5")
    stand(0.5, -1.0, 0, 30)
    used = []
    for _ in range(20):
        time.sleep(3)
        x, y, z = cat_pos()
        if any(abs(x - fx) < 0.6 and abs(z - fz) < 0.6 for fx, fz in ((2.5, 3.5), (-1.5, 3.5))):
            used.append((x, y, z))
    check("cat uses the box or the cat tree", bool(used), f"last seen at {x} {y} {z}")
    shot("furniture")

    # ---- diary
    held("catpicnic:cat_diary")
    right_click()
    time.sleep(2)
    shot("diary")
    book = cmd("data get entity Test SelectedItem")
    check("diary has a page about the cat", "Micka" in book and "diary.catpicnic.pets" in book, book)

    for recipe in ("food_bowl", "yarn_ball"):
        out = cmd(f"recipe give Test catpicnic:{recipe}", 0.6)
        check(f"recipe {recipe} is loaded", "Unlocked" in out, out)

    check("both clients still connected", "lost connection" not in log())
except Exception as error:  # still report what was collected
    check("test run", False, repr(error))
finally:
    try:
        cmd("stop", 8)
    except Exception:
        pass
    subprocess.run(["pkill", "-f", "java"])

print("=== ERRORS")
noise = re.compile("Realms|authlib|narrator|flite|OpenAL|SoundSystem|user properties|backend OpenGL|HttpException|ALSA")
for name in ["server.log"] + glob.glob("client-*.log"):
    lines = [l for l in Path(name).read_text(errors="replace").splitlines()
             if re.search(r"/(ERROR|FATAL)\]|^Caused by|^\tat io\.github|catpicnic.*(WARN|Missing|Unable|missing)|(WARN).*catpicnic|Missing (model|texture)", l)
             and not noise.search(l)]
    print(name, len(lines))
    print("\n".join(l[:400] for l in lines[:25]))
print("=== RESULTS")
print(sum(ok for _, ok, _ in results), "of", len(results), "passed")
for name, ok, detail in results:
    print("PASS" if ok else "FAIL", name, "" if ok else detail.strip().replace("\n", " | ")[-400:])
for name in shots:
    if Path(f"{name}.jpg").exists():
        print(f"=== SHOT {name}")
        data = base64.b64encode(Path(f"{name}.jpg").read_bytes()).decode()
        print("\n".join(data[i:i + 2000] for i in range(0, len(data), 2000)))
print("=== END SHOT")
sys.exit(0 if all(ok for _, ok, _ in results) else 1)
