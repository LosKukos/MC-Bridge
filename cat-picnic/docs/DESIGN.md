# Cat Picnic: how it should work and look

This is the reference for the intended behaviour and appearance. If the game does something different, either the mod or this page is wrong, so fix one of them.
Version described: **0.2.4** (Minecraft 26.3, NeoForge 26.3.0.119). Screenshots are in [`img/`](img/) (taken by the automated test).

## Pictures

Taken by the automated test in a software-rendered client, so they are small and plain. The point is shape and colour, not quality.

| | |
| --- | --- |
| ![All blocks in a row](img/blocks.jpg) | ![Picnic by day](img/picnic.jpg) |
| From the left: cat tree, scratching post, cardboard box, food bowl, cat bed, lantern, basket, blanket. | Two players and a cat on blankets, the basket behind. |
| ![Picnic at dusk](img/night.jpg) | ![Cat furniture](img/furniture.jpg) |
| The same picnic after dark. | A cat in the box, the post and the tree. |

## Idea

A small mod for two players who play together and have cats. It adds a picnic, which gives a short romantic break with a bonus, and a few things for cats. Nothing here changes the game when you do not use it.

## Picnic

### Look
- **Picnic blanket**: a flat tile (16 x 16 px, 1 px high). Red and pink gingham on a cream base, squares of 4 px. The pattern is seamless, so 2x2 or 3x3 tiles look like one big tablecloth. Crafted four at a time.
- **Picnic basket**: wicker box with an open handle, 12 x 8 px base. Placed on a blanket it **stands on the blanket**, so there is no gap under it.
- **Picnic lantern**: pink paper lantern, 6 x 6 px, with a darker frame. Off during the day, light pink glow (light level 14) when lit.

### Behaviour
| Situation | What happens |
| --- | --- |
| Right-click a blanket | You sit on it, a little above the surface. Sneak to stand up. |
| Basket used on a blanket | The blanket is replaced by one combined block, a basket on a blanket. |
| Basket placed anywhere else | Ordinary block. Sneak-click on a blanket also places it on top, as before. |
| Basket broken | Drops the basket, the blanket under it (if there was one) and everything inside. |
| Sit on the basket block | Not possible. Sit on the neighbouring blanket tiles. |
| Two players on blankets, up to 3 blocks apart | After 3 seconds they both get Regeneration and Resistance (refreshed up to a minute after standing up) and hearts. |
| Night and two players sitting together | Fireflies drift around the picnic. |
| Hungry player sitting together, basket within 2 blocks | First bite after about 5 seconds, then every 15 seconds. The food takes its normal effects; crumbs and an eating sound play. Empty bowls and bottles go back into the basket. Chorus fruit is skipped. A player who is not hungry does not eat, nothing is wasted. |
| Dark outside | The lantern lights up on its own and attracts fireflies. |

The effects only work when **both sit on blankets**. Other seats (stairs, other mods) do not count.
The Regeneration and Resistance also apply without any food, so a mob that comes along does not spoil the moment.

## Cats (tamed cats only)

### Look
| Block | Look |
| --- | --- |
| Cat bed | Pink rim, cream cushion, 14 px wide, 4 px high. |
| Food bowl | Small blue bowl, 8 x 4 px. A fish shows when it is full. |
| Cardboard box | Open brown box with a lighter tape stripe, 14 px wide, 8 px high. |
| Scratching post | Rope-wrapped pillar on a grey-purple base. |
| Cat tree | Same base, a rope pillar and a wide platform on top. |
| Bell, yarn, diary | Flat items: golden bell with a red ribbon, pink ball of yarn, brown diary with a paw. |

### Behaviour
| Situation | What happens |
| --- | --- |
| You sit on a blanket | Your cat (not told to sit, within 20 blocks) walks to a **free blanket within 3 blocks of you** and lies down. It does not need to be the same blanket group. After a while it may bring a flower, at most once per game day. |
| Sneak + right-click on a cat, empty hand | Petting, counted in the diary. Hearts. With PatPat installed its pats are used instead (the same gesture). Counted at most once a second. |
| Right-click a bed | The nearest cat (within 8 blocks) is assigned to the bed. One cat per bed. |
| A cat with a bed would die | It does not. It wakes up in the bed with full health, sits there until told to get up, and the owner gets a message. If the bed is gone, the cat dies as usual. |
| Fish in a bowl | A hungry or hurt cat comes, eats it and heals. |
| Cat bell | Calls all your cats to you, even from unloaded chunks. |
| Yarn | Thrown, the cat bats it around; pick it up afterwards. |
| Box, cat tree, post | Cats use them on their own, no setup. |
| Cat diary | One page per cat: pets, meals, gifts, where it last slept. |

There are **no hats or bows** (removed in 0.2.2; they did not sit well on the cat model).

## Recipes
All recipes use ordinary items and show up in the recipe book and in JEI. The list is in the [README](../README.md#recipes). Recipes were chosen not to clash with vanilla ones (for example, the bowl and the yarn).

## Mod interactions
- **PatPat**: its pats count as petting. Cat Picnic's own Shift + right-click is switched off when PatPat is loaded.
- **Server and clients**: the same jar has to be on both.
- Removing the mod removes its blocks and items from the world.

## Not done yet (ideas, not promises)
- A photo (camera) item, a teapot.
- Hats or bows, if there is a good way to place them on the cat.
- A picnic effect that works with other mods' seats.

## Known gaps
- Using the basket on a blanket (the combined block) is **not covered by the automated test**; it only places the blocks directly. Check it by hand.
- The screenshots show the basket next to the blanket, not on it.

## How it is checked
The **Cat Picnic test** workflow runs a dedicated server and two real clients and goes through the features above (`test/e2e.py`). It does not check looks, only that things work. Looks are checked by hand with the screenshots.
