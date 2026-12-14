# 🐱 Cat Picnic

A cozy picnic and cat companion mod for **Minecraft 26.3, NeoForge 26.3.0.119**.
It is a native NeoForge mod, so it does **not** need the bridge from this repository.

## Install

Put [`release/catpicnic-0.2.0.jar`](release/) into the `mods` folder on **the server and on every client**.
Everything is in the **Cat Picnic** creative tab, and can be crafted in survival. The game shows Czech names when set to Czech.

## Picnic

| What | How |
| --- | --- |
| Sit down | Right-click a picnic blanket. Sneak to stand up. |
| Regeneration + Resistance | Two players sit within 3 blocks of each other for 3 seconds. Lasts up to a minute after standing up. |
| Basket | Right-click to open (9 slots). Sneak + empty hand eats straight from it. |
| Shared meal | While you sit together, a hungry player takes a bite from a basket within 2 blocks every 15 seconds, with all the effects of the food. |
| Fireflies | After dark they gather around the picnic. |
| Lantern | Lights up by itself when it gets dark, with fireflies. |

## Cats

These work with ordinary tamed cats. "Your cat" means a cat you tamed.

| What | How |
| --- | --- |
| Pet | Sneak + right-click with an empty hand. With [PatPat](https://modrinth.com/mod/patpat) installed, its pats count. |
| Picnic company | Sit on a blanket and your cat (not told to sit, within 20 blocks) lies down on a free blanket next to you. After a while it may bring a flower, at most once per game day. |
| Dress up | Right-click with a bow or a hat. Shears take them off again. |
| Bed | Right-click the bed to assign your nearest cat (within 8 blocks). One cat per bed. |
| **Respawn** | A cat with a bed does not die: it wakes up in the bed, healthy, and sits there until you tell it to get up. If the bed is broken, this protection is gone. |
| Food bowl | Put a fish in. A hungry or hurt cat comes, eats it and heals. |
| Cat bell | Calls all your cats to you, even from unloaded chunks. |
| Ball of yarn | Throw it, the cat bats it around. Pick it up afterwards. |
| Box, cat tree, scratching post | Just place them; cats use them on their own. |
| Cat diary | One page per cat: pets, meals, gifts and where it last slept. |

## Recipes

| Item | Ingredients |
| --- | --- |
| Picnic Blanket (4) | 2 red wool, 2 white wool (checkerboard) |
| Picnic Basket | stick, 5 planks |
| Picnic Lantern (2) | iron nugget, 3 paper, torch |
| Cat Bed | 5 wool |
| Food Bowl | 3 bricks, raw cod |
| Cardboard Box | 5 paper |
| Scratching Post | 4 string, 2 sticks, 3 planks |
| Cat Tree | 3 wool, 2 sticks, 2 planks |
| Cat Bell | string, 2 gold nuggets, gold ingot |
| Ball of Yarn (2) | 3 string, pink dye |
| Cat Diary | book, cod |
| Bows | 2 wool of the colour, string |
| Straw Hat | 4 wheat |
| Beanie | string, 2 wool |
| Crown | 5 gold nuggets |

The recipe book in game shows the exact shapes.

## Development

- `art/generate.py` generates all textures, models, recipes and translations: `python3 art/generate.py`
- The **Cat Picnic** workflow builds the jar and commits it to `release/`.
- The **Cat Picnic test** workflow runs a dedicated server with two real clients and plays through the features (`test/e2e.py`).
