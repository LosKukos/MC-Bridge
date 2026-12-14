#!/usr/bin/env python3
"""Generates every texture, model, recipe, loot table and translation of the mod. Run from cat-picnic/."""
import json
import random
import shutil
from pathlib import Path

from PIL import Image, ImageDraw

ID = "catpicnic"
RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = RES / "assets" / ID
DATA = RES / "data" / ID


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n")


def save(img, kind, name):
    path = ASSETS / "textures" / kind / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def noise(base, spread=10, seed=0):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = rnd.randint(-spread, spread)
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in base) + (255,))
    return img


def pixels(rows, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


# ---------------------------------------------------------------- textures
def textures():
    blanket = noise((236, 228, 214), 6, 1)
    for x in range(16):
        for y in range(16):
            a, b = (x // 4) % 2, (y // 4) % 2
            if a and b:
                blanket.putpixel((x, y), (184, 52, 58, 255))
            elif a or b:
                blanket.putpixel((x, y), (214, 128, 126, 255))
    save(blanket, "block", "picnic_blanket")

    wicker = noise((170, 118, 62), 8, 2)
    for x in range(16):
        for y in range(16):
            if y % 4 == 3 or (x + (y // 4) * 2) % 4 == 0:
                wicker.putpixel((x, y), (122, 80, 40, 255))
    save(wicker, "block", "picnic_basket")

    for name, glow in (("picnic_lantern", (150, 140, 118)), ("picnic_lantern_lit", (255, 214, 120))):
        img = noise(glow, 8, 3)
        draw = ImageDraw.Draw(img)
        for x in (0, 5, 10, 15):
            draw.line([(x, 0), (x, 15)], fill=(62, 52, 48, 255))
        for y in (0, 15):
            draw.line([(0, y), (15, y)], fill=(62, 52, 48, 255))
        save(img, "block", name)

    save(noise((214, 126, 158), 9, 4), "block", "cat_bed")
    save(noise((244, 232, 214), 6, 5), "block", "cat_bed_cushion")
    save(noise((92, 140, 196), 7, 6), "block", "food_bowl")
    save(noise((56, 84, 124), 6, 7), "block", "food_bowl_inside")

    fish = noise((56, 84, 124), 6, 7)
    draw = ImageDraw.Draw(fish)
    draw.ellipse([4, 5, 10, 10], fill=(232, 138, 100, 255))
    draw.polygon([(10, 7), (13, 4), (13, 11)], fill=(206, 110, 78, 255))
    draw.point((6, 7), fill=(30, 30, 30, 255))
    save(fish, "block", "food_bowl_fish")

    card = noise((188, 146, 96), 7, 8)
    draw = ImageDraw.Draw(card)
    draw.rectangle([0, 6, 15, 8], fill=(214, 184, 136, 255))
    save(card, "block", "cardboard_box")

    rope = noise((206, 176, 124), 7, 9)
    for y in range(0, 16, 2):
        ImageDraw.Draw(rope).line([(0, y), (15, y)], fill=(170, 138, 90, 255))
    save(rope, "block", "scratching_rope")
    save(noise((150, 134, 160), 12, 10), "block", "cat_carpet")

    gold, dark, red = (240, 196, 70, 255), (166, 122, 34, 255), (184, 52, 58, 255)
    save(pixels([
        "", "", "      rrrr", "     r    r", "      dggd", "     dggggd", "     gwgggd", "    dgwgggdd",
        "    dggggggd", "    dggggggd", "   dddddddddd", "       dd", "       dd",
    ], {"r": red, "g": gold, "d": dark, "w": (255, 244, 190, 255)}), "item", "cat_bell")

    yarn = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(yarn)
    draw.ellipse([2, 2, 12, 12], fill=(222, 96, 130, 255), outline=(150, 50, 84, 255))
    for box, start, end in (([0, 3, 10, 14], 290, 40), ([4, 0, 15, 11], 100, 200), ([3, 4, 14, 13], 180, 280)):
        draw.arc(box, start, end, fill=(250, 170, 190, 255))
    draw.line([(10, 11), (12, 13), (15, 13)], fill=(150, 50, 84, 255))
    save(yarn, "item", "yarn_ball")

    save(pixels([
        "", "   bbbbbbbbbb", "  bccccccccccb", "  bcccccccccwb", "  bccpcccpccwb", "  bcpccpccpcwb",
        "  bcccccccccwb", "  bccccpppccwb", "  bcccpppppcwb", "  bcccpppppcwb", "  bccccpcpccwb",
        "  bcccccccccwb", "  bccccccccccb", "   bbbbbbbbbb",
    ], {"b": (92, 58, 40, 255), "c": (150, 98, 66, 255), "w": (244, 236, 220, 255), "p": (250, 214, 196, 255)}),
        "item", "cat_diary")

    for name, color in (("bow_pink", (240, 128, 170)), ("bow_red", (200, 48, 56)), ("bow_blue", (78, 140, 222))):
        save(noise(color, 8, 11), "item", name)
    save(noise((226, 192, 108), 14, 12), "item", "hat_straw")
    save(noise((110, 160, 140), 10, 13), "item", "hat_beanie")
    save(noise((244, 200, 62), 9, 14), "item", "hat_crown")


# ---------------------------------------------------------------- models
def box(a, b, tex):
    return {"from": a, "to": b, "faces": {f: {"texture": f"#{tex}"} for f in ("north", "south", "east", "west", "up", "down")}}


def block_model(name, textures_, elements, particle):
    tex = {k: f"{ID}:block/{v}" for k, v in textures_.items()}
    tex["particle"] = f"{ID}:block/{particle}"
    write(ASSETS / "models/block" / f"{name}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": elements})


def item_definition(name):
    write(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{ID}:item/{name}"}})


def blocks():
    block_model("picnic_blanket", {"a": "picnic_blanket"}, [box([0, 0, 0], [16, 1, 16], "a")], "picnic_blanket")
    block_model("picnic_basket", {"a": "picnic_basket"}, [
        box([2, 0, 3], [14, 7, 13], "a"), box([2, 7, 3], [14, 8, 13], "a"),
        box([2, 8, 7], [3, 12, 9], "a"), box([13, 8, 7], [14, 12, 9], "a"), box([2, 12, 7], [14, 13, 9], "a")], "picnic_basket")
    for name, tex in (("picnic_lantern", "picnic_lantern"), ("picnic_lantern_lit", "picnic_lantern_lit")):
        block_model(name, {"a": tex, "f": "picnic_lantern"}, [
            box([5, 0, 5], [11, 7, 11], "a"), box([6, 7, 6], [10, 9, 10], "f"), box([7, 9, 7], [9, 10, 9], "f")], tex)
    block_model("cat_bed", {"a": "cat_bed", "c": "cat_bed_cushion"}, [
        box([2, 0, 2], [14, 2, 14], "c"), box([1, 0, 1], [15, 4, 3], "a"), box([1, 0, 13], [15, 4, 15], "a"),
        box([1, 0, 3], [3, 4, 13], "a"), box([13, 0, 3], [15, 4, 13], "a")], "cat_bed")
    for name, inside, level in (("food_bowl", "food_bowl_inside", 1), ("food_bowl_full", "food_bowl_fish", 2.5)):
        block_model(name, {"a": "food_bowl", "i": inside}, [
            box([5, 0, 5], [11, level, 11], "i"), box([4, 0, 4], [12, 4, 5], "a"), box([4, 0, 11], [12, 4, 12], "a"),
            box([4, 0, 5], [5, 4, 11], "a"), box([11, 0, 5], [12, 4, 11], "a")], "food_bowl")
    block_model("cardboard_box", {"a": "cardboard_box"}, [
        box([1, 0, 1], [15, 1, 15], "a"), box([1, 1, 1], [15, 8, 2], "a"), box([1, 1, 14], [15, 8, 15], "a"),
        box([1, 1, 2], [2, 8, 14], "a"), box([14, 1, 2], [15, 8, 14], "a")], "cardboard_box")
    block_model("scratching_post", {"a": "cat_carpet", "r": "scratching_rope"}, [
        box([3, 0, 3], [13, 2, 13], "a"), box([6, 2, 6], [10, 15, 10], "r"), box([5, 15, 5], [11, 16, 11], "a")], "scratching_rope")
    block_model("cat_tree", {"a": "cat_carpet", "r": "scratching_rope"}, [
        box([2, 0, 2], [14, 2, 14], "a"), box([6, 2, 6], [10, 14, 10], "r"), box([1, 14, 1], [15, 16, 15], "a")], "cat_carpet")

    simple = ["picnic_blanket", "picnic_basket", "cat_bed", "cardboard_box", "scratching_post", "cat_tree"]
    for name in simple:
        write(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": {"model": f"{ID}:block/{name}"}}})
    write(ASSETS / "blockstates/food_bowl.json", {"variants": {
        "full=false": {"model": f"{ID}:block/food_bowl"}, "full=true": {"model": f"{ID}:block/food_bowl_full"}}})
    write(ASSETS / "blockstates/picnic_lantern.json", {"variants": {
        "lit=false": {"model": f"{ID}:block/picnic_lantern"}, "lit=true": {"model": f"{ID}:block/picnic_lantern_lit"}}})
    for name in simple + ["food_bowl", "picnic_lantern"]:
        write(ASSETS / "models/item" / f"{name}.json", {"parent": f"{ID}:block/{name}"})
        item_definition(name)
        write(DATA / "loot_table/blocks" / f"{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": f"{ID}:{name}"}]}]})


def items():
    for name in ("cat_bell", "yarn_ball", "cat_diary"):
        write(ASSETS / "models/item" / f"{name}.json", {"parent": "minecraft:item/generated",
              "textures": {"layer0": f"{ID}:item/{name}"}})
        item_definition(name)
    # accessories are 3D models centred on (8, 8, 8); the same model is drawn on the cat's head
    bow = [box([4.8, 6.8, 7.5], [7.2, 9.2, 8.5], "t"), box([8.8, 6.8, 7.5], [11.2, 9.2, 8.5], "t"),
           box([7.2, 7.2, 7.2], [8.8, 8.8, 8.8], "t")]
    shapes = {
        "bow_pink": bow, "bow_red": bow, "bow_blue": bow,
        "hat_straw": [box([4, 8, 4], [12, 8.8, 12], "t"), box([5.5, 8.8, 5.5], [10.5, 11, 10.5], "t")],
        "hat_beanie": [box([5.5, 8, 5.5], [10.5, 11, 10.5], "t"), box([7, 11, 7], [9, 13, 9], "t")],
        "hat_crown": [box([5.5, 8, 5.5], [10.5, 9.5, 6.2], "t"), box([5.5, 8, 9.8], [10.5, 9.5, 10.5], "t"),
                      box([5.5, 8, 6.2], [6.2, 9.5, 9.8], "t"), box([9.8, 8, 6.2], [10.5, 9.5, 9.8], "t")]
                     + [box([x, 9.5, z], [x + 1, 11, z + 0.7], "t") for x in (5.5, 9.5) for z in (5.5, 9.8)]
                     + [box([7.5, 9.5, 5.5], [8.5, 11.5, 6.2], "t")],
    }
    for name, elements in shapes.items():
        hat = name.startswith("hat")
        write(ASSETS / "models/item" / f"{name}.json", {
            "textures": {"t": f"{ID}:item/{name}", "particle": f"{ID}:item/{name}"},
            "elements": elements,
            "display": {
                "gui": {"rotation": [30, 225, 0], "translation": [0, -2.5 if hat else 0, 0], "scale": [1.6, 1.6, 1.6]},
                "ground": {"translation": [0, 2, 0], "scale": [0.8, 0.8, 0.8]},
                "thirdperson_righthand": {"translation": [0, 1, 0], "scale": [0.8, 0.8, 0.8]},
                "firstperson_righthand": {"scale": [0.9, 0.9, 0.9]},
            }})
        item_definition(name)


# ---------------------------------------------------------------- recipes
def recipes():
    def shaped(name, pattern, key, count=1):
        write(DATA / "recipe" / f"{name}.json", {"type": "minecraft:crafting_shaped", "key": key, "pattern": pattern,
              "result": {"id": f"{ID}:{name}", "count": count}})

    wool, planks, stick, string = "#minecraft:wool", "#minecraft:planks", "minecraft:stick", "minecraft:string"
    shaped("picnic_blanket", ["RW", "WR"], {"R": "minecraft:red_wool", "W": "minecraft:white_wool"}, 4)
    shaped("picnic_basket", [" S ", "P P", "PPP"], {"S": stick, "P": planks})
    shaped("picnic_lantern", [" I ", "PTP", " P "], {"I": "minecraft:iron_nugget", "P": "minecraft:paper", "T": "minecraft:torch"}, 2)
    shaped("cat_bed", ["W W", "WWW"], {"W": wool})
    shaped("food_bowl", ["BFB", " B "], {"B": "minecraft:brick", "F": "minecraft:cod"})
    shaped("cardboard_box", ["P P", "PPP"], {"P": "minecraft:paper"})
    shaped("scratching_post", ["SIS", "SIS", "PPP"], {"S": string, "I": stick, "P": planks})
    shaped("cat_tree", ["WWW", " I ", "PIP"], {"W": wool, "I": stick, "P": planks})
    shaped("cat_bell", [" S ", "GNG"], {"S": string, "G": "minecraft:gold_nugget", "N": "minecraft:gold_ingot"})
    shaped("yarn_ball", ["SS", "SD"], {"S": string, "D": "minecraft:pink_dye"}, 2)
    shaped("cat_diary", ["BF"], {"B": "minecraft:book", "F": "minecraft:cod"})
    for colour in ("pink", "red", "blue"):
        shaped(f"bow_{colour}", ["WSW"], {"W": f"minecraft:{colour}_wool", "S": string})
    shaped("hat_straw", [" W ", "WWW"], {"W": "minecraft:wheat"})
    shaped("hat_beanie", [" S ", "W W"], {"S": string, "W": wool})
    shaped("hat_crown", ["G G", "GGG"], {"G": "minecraft:gold_nugget"})


# ---------------------------------------------------------------- translations
NAMES = {
    # key: (English, Czech)
    "itemGroup.catpicnic": ("Cat Picnic", "Kočičí piknik"),
    "block.catpicnic.picnic_blanket": ("Picnic Blanket", "Pikniková deka"),
    "block.catpicnic.picnic_basket": ("Picnic Basket", "Piknikový košík"),
    "block.catpicnic.picnic_lantern": ("Picnic Lantern", "Piknikový lampion"),
    "block.catpicnic.cat_bed": ("Cat Bed", "Kočičí pelíšek"),
    "block.catpicnic.food_bowl": ("Food Bowl", "Miska na jídlo"),
    "block.catpicnic.cardboard_box": ("Cardboard Box", "Krabice"),
    "block.catpicnic.scratching_post": ("Scratching Post", "Škrabadlo"),
    "block.catpicnic.cat_tree": ("Cat Tree", "Kočičí strom"),
    "item.catpicnic.cat_bell": ("Cat Bell", "Rolnička"),
    "item.catpicnic.yarn_ball": ("Ball of Yarn", "Klubíčko vlny"),
    "item.catpicnic.cat_diary": ("Cat Diary", "Kočičí deníček"),
    "item.catpicnic.bow_pink": ("Pink Bow", "Růžová mašle"),
    "item.catpicnic.bow_red": ("Red Bow", "Červená mašle"),
    "item.catpicnic.bow_blue": ("Blue Bow", "Modrá mašle"),
    "item.catpicnic.hat_straw": ("Tiny Straw Hat", "Slamáček"),
    "item.catpicnic.hat_beanie": ("Tiny Beanie", "Čepička s bambulí"),
    "item.catpicnic.hat_crown": ("Tiny Crown", "Korunka"),
    "entity.catpicnic.seat": ("Seat", "Sedátko"),
    "entity.catpicnic.yarn_ball": ("Ball of Yarn", "Klubíčko vlny"),
    "message.catpicnic.bed_assigned": ("%s now sleeps here", "%s teď spí tady"),
    "message.catpicnic.bed_no_cat": ("None of your cats is nearby", "Žádná tvoje kočka není poblíž"),
    "message.catpicnic.respawned": ("%s woke up safe in bed", "%s se probudila v pořádku v pelíšku"),
    "message.catpicnic.gift": ("%s brought you a flower", "%s ti přinesla kytičku"),
    "message.catpicnic.called": ("Calling your cats (%s)", "Voláš svoje kočky (%s)"),
    "message.catpicnic.no_cats": ("You have no cats yet", "Zatím nemáš žádnou kočku"),
    "diary.catpicnic.pets": ("Petted: %s×", "Pohlazení: %s×"),
    "diary.catpicnic.meals": ("Fish eaten: %s", "Snědené rybky: %s"),
    "diary.catpicnic.gifts": ("Flowers brought: %s", "Přinesené kytky: %s"),
    "diary.catpicnic.slept": ("Last nap: %s %s %s", "Naposledy spala: %s %s %s"),
    "diary.catpicnic.never_slept": ("Has not tried the bed yet", "V pelíšku ještě nespala"),
}


def languages():
    for index, code in enumerate(("en_us", "cs_cz")):
        write(ASSETS / "lang" / f"{code}.json", {k: v[index] for k, v in NAMES.items()})


if __name__ == "__main__":
    for folder in (ASSETS, DATA):
        shutil.rmtree(folder, ignore_errors=True)
    textures()
    blocks()
    items()
    recipes()
    languages()
    print(sum(1 for p in RES.rglob("*") if p.is_file()), "resource files")
