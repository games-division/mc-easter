# Easter Burrow: design

Name: **Easter Burrow** (**owner**, 2026-12-29: "Let's go with Easter Burrow"; it was called the Easter mod until 0.11.0). The id stays `easter`, as worlds already use it. A separate Fabric mod, not an add-on: Christmas Eaves isn't needed to play it. Licence: MPL-2.0.

Status: 0.11.2, an alpha. Section 12 says what's built.

Status key: **owner** = the owner's call, with the date; **proposed** = waiting for the owner; **open** = still to decide.

## 1. Goals

- The same sorts of elements as Christmas Eaves: extras, a themed character and destination, items, and something to build. (**owner**, 2026-12-28)
- Ready in time for **Easter 2027: Good Friday 26 March, Easter Sunday 28 March**. (**owner**: "in time for Easter")
- Everything can be crafted, placed and kept all year; only the events wait for the date. (**proposed**, as for Christmas)
- Client and server mod, original assets only, minimal block states, and asks claims before building anything. (**proposed**, as for Christmas)
- Minecraft **26.3 first**, because The Farm runs it; 26.4 afterwards. (**proposed**)

## 2. The calendar

Owner: "We'll need to have the mod able to adjust for the calendar properly some how."

- **Worked out, not looked up:** Easter Sunday comes from the standard Gregorian formula, so any year is right with no list to keep up to date and no internet. It always falls between 22 March and 25 April.
- Everything else counts from that Sunday:

| Day | From Sunday | 2027 | 2028 | 2029 |
|---|---|---|---|---|
| Good Friday | -2 | 26 March | 14 April | 30 March |
| Easter Saturday | -1 | 27 March | 15 April | 31 March |
| Easter Sunday | 0 | 28 March | 16 April | 1 April |
| Easter Monday | +1 | 29 March | 17 April | 2 April |

- "Easter Friday" is taken to mean **Good Friday**.
- The date is the **server's**, in its time zone; in single player, the computer's.
- **Orthodox Easter** as a server setting, for other people's servers. Western is the default. (**proposed**)
- **Testing:** `/easter date friday|saturday|sunday|monday`, or `YYYY-MM-DD`, or `real`. Whole server, forgotten on restart, ops only. (**proposed**)

## 3. The Easter Bunny

- Leaves **chocolate eggs on Easter Sunday**. (**owner**)
- **How** (**proposed**):
  - Eggs are hidden outdoors around where each player lives: in grass, by flowers, beside fences, on window sills. Never inside a closed room, and never replacing a block.
  - **Leave a basket out** and it's filled as well. Leave a **carrot** beside it and he takes it, and leaves something better.
  - A player who's away on the Sunday gets theirs when they next log in.
  - An egg hidden for one player can only be picked up by them for the first day, so nobody clears the whole server before breakfast.
- **Seeing him** (**proposed**): now and then on Easter Sunday he's glimpsed at a distance, bigger than a rabbit, with a basket on his back. He bolts if you get close, leaving a trail of pawprints and an egg or two.
- He can't be hurt. (**proposed**)

## 4. The Easter Bunny's home: the Warren

**Owner, 2026-12-28:** "an entire underground biome large enough to hold his easter egg factory/production line, with a lush green atmosphere. It needs to be well lit, so perhaps the ceiling is lined with some form of glowing block that lets it light up like the day time." From the owner's two photos: a huge cave mouth with daylight pouring down a mossy, boulder-strewn slope onto a flat floor (Yangzi Cave), and a tall show cave with towering stone pillars, coloured lights and a lit path winding through (Tianxing Cave). This replaces the small burrow. "The Warren" is a working name. Everything below is **proposed**.

### The cavern

- **One vast room**, about 140 x 100 blocks and 45 high, deep under the hills, with pillars reaching the roof. Rounded and uneven, not a box.
- **Lush:** grass, moss, ferns, flowers, vines, blossom trees, a stream with a waterfall and pond. Boulders and mossy slopes at the edges.
- **Its own biome:** its own green, music and creatures. Rabbits and chickens live here; monsters never spawn.
- **Way in:** a mound and a long winding path; see below.
- **Lit paths** wind between the pillars, with pastel lights on the stone, as in the second photo.

### The mound and the path down

**Owner, 2026-12-28:** "The entrance to the easter bunny's cavern needs to be a mound with an entrance, and there needs to be a decent path that is followed down to the cavern, long (ish) and winding." This replaces the sinkhole. The details are **proposed**:

- **The mound:** a grassy hill of its own in a meadow, flower forest, cherry grove or plains, about 20 blocks across and 8 high, covered in flowers, with a round doorway framed in wood and roots. Easy to notice, but it doesn't give away what's below.
- **The path:** about 250 to 300 blocks, a bit over a minute's walk. It has to drop about 100 blocks, so it's a gentle slope with the odd few steps, walkable all the way with no jumping or ladders. 4 to 5 blocks wide and high.
- **Winding:** bends and loops rather than a regular spiral, so you never see far ahead. It's shaped to stay within the 128 blocks a structure can reach.
- **It changes on the way down:** earth and roots by the door, then stone, then moss, ferns and flowers as the cavern gets near. Lanterns first, then sunstone.
- **Things to find:** little side burrows, painted eggs on ledges, pawprints, a stream that joins the path, and a window in the rock with a first glimpse of the cavern.
- **The arrival:** the last bend opens high on the cavern wall, with the whole factory in view, and a mossy, rocky slope down to the floor (the slope in the first photo).
- **Safe:** walled off from caves, water and lava, and lit all the way so nothing spawns.

### Daylight

- **Sunstone** (working name): a new glowing block that lines the ceiling, warm like sunlight. Players can collect and build with it.
- **The catch:** light in Minecraft fades by one level a block and is gone after 15. A glowing ceiling 45 blocks up would leave the floor pitch black.
- **The answer:** the ceiling is what you see glowing, and the light itself comes from **invisible light blocks** (the game has one) spaced through the air. They don't get in the way of walking or building, and they're set once when the cavern is made, so there's no ongoing cost. Everywhere is bright enough that no monsters spawn.
- A biome can also set some of its own visual settings; whether that can lift the shadows further is to be tested.
- **Always day** down there, whatever the time above.

### The egg factory

Runs down the middle of the cavern, so you can follow an egg from start to finish:

1. **Cocoa grove:** jungle trees with cocoa pods, and rabbits picking them.
2. **Melting vats:** milk, dark and white chocolate, stirred by paddles.
3. **Moulds:** chocolate poured into egg halves, then joined.
4. **Cooling:** under the waterfall.
5. **Painting and foil:** rabbits with brushes.
6. **Packing:** into baskets, then off down the delivery tunnels.

- Eggs ride along on **conveyors** through all of it. They're drawn by each player's game and aren't real items, so a busy factory doesn't slow the server.
- **Worker rabbits** in aprons at each station.
- **Players can use it:** put cocoa, milk and sugar in at the start, and collect eggs at the end. More eggs for the same ingredients than by hand, as a reward for finding it.
- **It gets busier** in the weeks before Easter, and rests on Easter Monday.
- The Bunny's own cottage, garden and shop are at one end. He's home all year except Easter Sunday, and swaps carrots for eggs, chocolate and flowers.
- The conveyor, vat and other factory blocks could be craftable, so players can build their own factory.

### What the game allows (checked in 26.3)

- **Size:** a structure can reach 8 chunks (128 blocks) from its start in each direction, so this fits with room to spare.
- **Depth:** the world goes down to -64, so there's room below the surface for a 45-block-high cavern.
- **Biome:** the game can set the biome of part of a chunk (it's how `/fillbiome` works). Doing it while the cavern is being made needs a **test first**.
- **Sealing:** caves, lava and aquifers that cross the edge have to be walled off, so the cavern needs a shell.
- **New land only:** it can only be made in land nobody has visited. This one is too big to add under existing builds safely.

### Alternative: a world of its own

The rabbit hole could lead to a separate dimension. The holes could then appear in land already explored, light would be simple, and nothing could break into the cavern. But it wouldn't really be *under* the world: you couldn't dig to it or stumble on it. **Recommended: in the real world**, as the owner described.

## 5. Eggs, chocolate and baskets

Chocolate Easter eggs and a basket. (**owner**) The rest is **proposed**:

- **Chocolate:** cocoa beans, sugar and milk. Milk, dark and white.
- **Chocolate eggs:** wrapped in coloured foil. Small ones are a snack. Like candy canes, each chocolate has a short power.
- **Large hollow egg:** put an item inside and give it to someone. They crack it open to get it.
- **Basket:** carried or placed, dyeable. Holds eggs of every kind, and eggs you pick up go straight in. Shows how full it is.
- **Painted eggs:** paint any chicken egg (white, brown or blue) with dyes and patterns. Ornaments, not food.
- **Hot cross buns:** wheat, sugar, sweet berries. Best on Good Friday.

## 6. Good Friday fish

- Fish **fills you up twice as much** on Good Friday. (**owner**)
- Both hunger and saturation are doubled. It works on everything in the game's `minecraft:fishes` tag (raw and cooked cod and salmon, tropical fish, pufferfish), so fish from other mods that use the tag count too. (**proposed**)
- Checked: the game tells us which item was eaten at the moment it feeds the player (`FoodProperties.onConsume`), so this is a small hook, and nothing on the item changes.

## 7. Baby chicks

Chicks do something additional during Easter. (**owner**) **Proposed**, for all four days, Good Friday to Easter Monday:

- **Egg finders:** feed a chick seeds and it follows you. Near a hidden egg it cheeps faster, then runs over and pecks at the spot. Several follow in a line.
- Chicks hatched over Easter come in pastel colours, for life as a chick. They grow up to be ordinary chickens.

## 8. Something to build

Something buildable within the theme. (**owner**) Options:

- **A. An egg hunt (recommended; chosen by the owner, 2026-12-28; built in 0.8.0).** A **hunt sign** marks an area. Hide eggs in it (tucked in grass, leaves, flower pots, hay), set a time, ring the bell. Everyone hunts; the sign shows who found how many. Works all year, on any server, and uses the eggs, baskets and chicks.
- **B. Chocolate building blocks.** Blocks, stairs, slabs, doors and windows in three chocolates, with icing-style piping. The closest to gingerbread.
- **C. An Easter garden.** Giant painted eggs up to 4 blocks high, hedges clipped into rabbits, bunting along fences, flower arches.

A first, then C for decorating it. B if there's time.

## 9. Other ideas (proposed)

- Bunny ears and an Easter bonnet you decorate with flowers.
- A **bilby** as the Australian Easter Bunny: a setting, or a rare sighting.
- Rabbits: ordinary ones wear a ribbon at Easter, and foxes leave them alone.

## 10. What Christmas Eaves lends

Ideas and code can be copied over, as both mods are the owner's.

| Easter | From Christmas Eaves |
|---|---|
| Calendar and test command | `XmasDate`, `/xmas date` |
| Eggs per player per year, waiting for those away | `SantaLedger`, `SantaData` |
| Baskets and carrots left out | Treats for Santa |
| Hollow eggs with something inside | Presents |
| Placing the Warren, its map and trail | The witch's house |
| Asking claims first | `Claims.mayBuild` |
| Bonnet and ears | Santa hat |

New work: the cavern and its light, the factory, the Bunny himself, hidden eggs, the egg hunt, chicks that search, painted patterns.

## 11. Build order (proposed)

1. **Cavern test:** the mound, the winding path, and an empty, green, brightly lit cavern with its own biome. It's the biggest risk, so it comes first.
2. Calendar and test command; Good Friday fish.
3. Chocolate, eggs, painted eggs and the basket.
4. Hidden eggs, and the Bunny's Easter Sunday visit. **With this, Easter works.**
5. The Warren: landscape, factory, workers, the Bunny at home.
6. Chicks that find eggs.
7. The egg hunt.
8. Garden decorations and extras.

The Warren needs to be on The Farm well before Easter, so there's time to go and find it.

## 12. Built so far

### 0.1.0: the empty Warren (2026-12-28)

Owner: "That's all, build it" (the mound, the path and an empty, lit cavern, to judge the size and brightness). No factory, Bunny or eggs yet.

- **One structure** (`easter:warren`), one piece. `WarrenShape` is only sums, so each chunk works out its own part and they all agree. The path is a curve through fixed points that are shifted about by chance; the whole thing can face any of 8 ways.
- **Sizes:** cavern about 134 x 100 and 46 high; the path is 240 to 330 blocks from door to cavern, about 1 down in 4, in half-block steps (slabs), so there's no jumping. Mound 10 high.
- **Biome:** set by a mixin (`ChunkGenerator.createBiomes`) right after a chunk gets its biomes and before it has any ground. It isn't in the overworld's biome source, so `/locate biome` can't find it, but `/locate structure easter:warren` can.
- **Light:** `easter:daylight` is air that gives light 15, rather than vanilla's light block: nothing can be aimed at it, and saplings grow through it. Two in every 16 columns near the ground, and more every 6 blocks up. The biome also lifts the ambient light.
- **Sunstone** glows at full brightness from every side. No recipe yet: it's collected from the roof.
- **Where:** plains, sunflower plains, meadows, flower forests and cherry groves, 12 chunks clear of villages, where there's enough ground over the cavern and level ground to the door. In five searches on one seed: 1,100 to 2,800 blocks away.
- **Not built yet, from section 4:** side burrows, painted eggs on ledges, pawprints, the window in the rock, pastel lights on the pillars.

### 0.2.0: the sky and the egg factory (2026-12-28)

Owner, of 0.1.0: "I love it. That was really impressive. Love the waterfall in the cavern. All great." Then: "add some sky blue ceiling light blocks so that it's more of a daylight sky with part of them being yellow to make a sun", and "Then yes, add the factory."

- **Sky:** `skystone` (blue) over the roof, breaking up into rock towards the walls. The **sun** is a ball of sunstone, 15 across, hung half out of the roof, so it looks round from anywhere. White `cloudstone` clouds were added too (not asked for).
- **Trail:** now runs along the north side of a dead level floor (`WarrenShape.FACTORY_*`) that the factory stands on.
- **Factory** (`FactoryPlan`, the same in every Warren, in the Warren's own coordinates): cocoa grove, two cows, three copper vats (milk, dark, white) with paddles and a catwalk, press, cooling tunnel, painters, foil wrapper, packers, packing shed, and a burrow the baskets go down. 94 belts, 75 seconds from end to end.
- **Eggs on the belts aren't real.** Each belt's block entity knows only how far along it is and what comes on and off it; every player's game works out the eggs from the time (`EggLine`). The server does nothing.
- **Conveyor belts** do carry real items, animals and players, at the same speed (a block every 16 ticks). Sneaking stands still. Can be picked up and used elsewhere; no recipe yet.
- **Making eggs:** 2 cocoa beans, 1 sugar and 1 milk in the hopper make 12 eggs, 4 of each chocolate; the basket at the far end keeps each player's own. By hand the same makes 4. The hopper and basket can't be broken, as each is no use without the other.
- **Chocolate eggs:** milk (Speed), dark (Haste), white (Jump Boost), a minute each; foil is the game's `dyed_color`.
- **Rabbits:** 20 of them, each with a post it goes back to; four carry baskets about. They can't be hurt. A carrot gets an egg, once every 20 minutes for each rabbit.
- **Calendar:** Easter worked out by sum; `/easter date`. The factory has twice the eggs in the four weeks up to Easter Sunday, and stops on Easter Monday, when the rabbits doze.
- **Not built yet:** the Bunny, his cottage, garden and shop; plus what 0.1.0 left out.

### 0.3.0: the Easter Bunny (2026-12-28)

Owner, asked what to build next: "The Easter Bunny." How he does it follows the proposals in section 3.

- **The Bunny:** taller than the workers, lilac waistcoat, bow tie, one floppy ear, a basket of eggs on his back. Potters about his garden, waves to visitors, can't be hurt.
- **Cottage and garden:** a painted egg 12 high in the crook of the factory line, with a bed, rug and books inside; a carrot patch and flowers outside. Only in Warrens made from 0.3.0 on.
- **Swaps:** carrots for chocolate eggs, cocoa beans, tulips, alliums, cherry saplings, conveyor, sunstone, skystone and cloudstone. Restocks once a day. It's the game's own trading screen.
- **Easter Sunday:** ten eggs hidden outdoors for each player, 4 to 24 blocks from their bed if they're within 64 blocks of it, otherwise round them after three minutes. Tucked in beside something where possible; never on a roof, in a claim they can't build in, or in place of a block (a dusting of snow aside). Fewer than five good places: he tries again later.
- **Once a year each** (`BunnyData`). Anyone away gets theirs at their next visit that year; players first seen more than a fortnight after Easter wait for the next one.
- **Finding eggs:** click either way. Only their owner can take them on the day they're hidden, then anyone. A count, and a fanfare for the last.
- **Seeing him:** out of doors on the day, about once every eight minutes each, 20 to 30 blocks off. He bolts; within 5 blocks he's gone in a puff and leaves an egg or two. His garden is empty that day.
- **Testing:** `/easter bunny visit [players]`, `/easter bunny glimpse [players]`. Eggs from a pretend date don't use up the real Easter.
- **Not built yet from section 3:** the basket and carrot left out for him, pawprints, eggs on window sills.

### 0.4.0: stone rabbits, the egg store, chocolate river, hidden caves and the basket (2026-12-28)

Owner: "Yes basket and carrot, but I want to improve the cavern a bit as well. Can you make the pillars a bit more bunny shaped? Same texturing as you have now, the mossy stone pillars, but as bunnies holding up the roof. The eggs shouldn't go into a black void, instead they should go through to a new cavern where the eggs are stored on mossey, stone shelves ready to be delivered. In this cavern I also want a chocolate river and waterfall, and off from both caverns a few smaller caves with hidden treasures."

- **Stone rabbits** in place of the pillars: up to 7 in the main cavern and 2 in the store. Reshaped in 0.4.1. One is left out where the wall comes too close.
- **Egg store:** a second cavern, about 80 x 50 and 26 high, down a hall from the packing shed. The line runs on down the hall and between three rows of mossy stone shelves to the barrels. The collecting basket is still just past the packing shed.
- **`egg_heap`:** heaps and baskets of eggs, a plain block with models picked at random; comes apart into an egg or two.
- **Chocolate** is a real liquid (`ModFluids`): in the game's `water` tag, so you can swim in it, row on it and drown in it; slower than water and never makes more of itself. Has a bucket. Brown fog under it (a client mixin).
- **Hidden caves:** six, three off each cavern. One behind each fall; the rest behind hanging vines. Gold, crystals, a nest, a chocolate cellar, a secret garden, mushrooms. Each has a chest (`easter:chests/treasure`), always with a golden egg.
- **Golden egg:** Absorption II for 2 minutes, Regeneration II for 10 seconds, Luck for 5 minutes.
- **Easter basket** (sticks and wheat): holds nine eggs. Left out empty for 30 seconds or more within 32 blocks of its owner's bed (or of them), it's filled with six eggs and a treat, once a year each, room for an egg hunt or not. A **carrot** put in it is swapped for a golden egg. Test with `/easter bunny basket [players]`.
- **All of it only in Warrens made from 0.4.0 on.** They need more room, so they're a little rarer.
- **Not built yet:** pawprints, eggs on window sills, recipes for sunstone, skystone and conveyor.

### 0.4.1: plainer pillars (2026-12-28)

Owner, of the 0.4.0 statues (arms up, moss bellies, eyes and noses): "Their arms don't need to be up like that, it makes them look too chunky. Their ears can support the roof and they don't need to be overall too refined. It's better that they retain the pillar look with more of a bunny shape."

- A tapering pillar with a narrow neck, a round head with a hint of a muzzle, and two ears that spread where they meet the roof. No arms, feet or face. The same stone and moss as the walls, with a slightly worn outline.

### 0.5.0: the egg arch, pouring on cue, and the Bunny's headquarters (2026-12-28)

Owner: "it would be good if the entrance to the cavern (the inner entrance not the outer one) was in the shape of an easter egg, with some stock or other 'work' to create it." "The chocolate pouring doesn't turn on or off as filled egg moulds pass by. It would be a nicer effect if they actually turned on when an empty mould passed under them." "The Easter Bunnies house is quite tall. This is fine, but I think it should have a second floor where he works on his designs, so adding things like books, reading stand, desk, paint jars, etc. I'm also ok if this is built into one side of the cavern, and larger as a form of headquarters."

- **Egg arch** (`WarrenShape.gate`): 9 wide and 11 high, old stone bricks with painted and lit stones in the ring. The cavern's east end is now a rock face with the arch in it, and the roof is raised there so there's always room for it.
- **Pouring:** each spout runs only while a mould meant for it is underneath, and the mould fills as you watch. A third of the moulds are for each chocolate, so an empty one passes the milk and dark spouts if it's to be white. Drawn from the belt underneath, so it works in Warrens already made.
- **Headquarters:** the same painted egg, grown from 12 to 16 high and wider, still in the crook of the line. Home downstairs; stairs over bookshelves; studio upstairs with a desk at the window, paper, paint jars, painted eggs, a reading stand with his notebook, books, loom, cartography table, brush water, and egg drawings on the walls. The alternative was to build it into the cavern's side.
- **He works there:** every few minutes he goes in, up to the desk, draws for 50 seconds and comes back to the garden. He'll still swap while he's up there. `/easter bunny work [players]` sends him now. His hitbox is 0.6 wide (was 0.8), or he can't get past his own open door.
- **New blocks:** `painted_egg`, `paint_jars`, `egg_sketch`, each with a recipe. Which of the four patterns shows depends only on where it stands.
- **Arch and headquarters only in Warrens made from 0.5.0 on.**

### 0.6.0: Good Friday fish and Easter chicks (2026-12-28)

Owner: "Yes, build them", of the fish in section 6 and this for the chicks: they follow anyone carrying an Easter basket, and now and then scratch up a small chocolate egg.

- **Fish:** as section 6. A hook on `FoodProperties.onConsume`, on the server only, for anything in `minecraft:fishes`; a line over the hotbar says so.
- **Chicks:** any baby chicken, Good Friday to Easter Monday. Follows a basket in either hand from 10 blocks, a little faster than it follows seeds. After 100 to 200 seconds near one it stops, pecks at the ground for 2 seconds and leaves a mini egg. Only on ground a shovel digs (grass, dirt, sand).
- **Mini egg:** half a drumstick, eaten in half the time, in six sugar shell colours (`dyed_color`). No power, no recipe.
- **Not built from section 7:** chicks leading the way to the Bunny's hidden eggs, and pastel chicks.
- Runs with the other mods on Farm Dev (Mob Breeder, Lures, Christmas Eaves, Sorting Pipes, World Regen, Polymer, Continuity).

### 0.7.0: chicks find hidden eggs (2026-12-28)

Owner: "Yes, add that", of chicks leading you to the Bunny's hidden eggs.

- A chick near a player with a basket (within 8 blocks) notices an egg within 10 blocks of itself, cheeps, runs to it and pecks beside it, with notes over the egg, until it's found. After 20 seconds, or 10 seconds without getting there, it gives up and ignores that egg for a minute.
- Only eggs that player may take: their own on the day, anyone's after that (`HiddenEggBlockEntity.isFor`).
- It stops if the player goes more than 16 blocks off. Good Friday to Easter Monday, as the rest.

### 0.8.0: the egg hunt sign (2026-12-28)

Owner, choosing from the gaps found by looking at other Easter mods: "Egg hunt sign. Build the player-run hunt from section 8A; leave egg painting for later", then "Once done with the Hunt setup we need to do the egg painting. That I see as a big feature worth having." The details are the builder's:

- **Hunt sign** (planks, an egg, sticks): a paper board with rabbit's ears. Its reach is a circle of 16, 24, 32 or 48 blocks, and 32 up and down; the time is 2 to 30 minutes. Whoever placed it runs it, and ops can.
- **Hiding:** sneak and click with a chocolate or golden egg, anywhere in reach, where the player may build. On the ground, on leaves, or **in** grass, ferns and flowers (`#easter:hides_eggs`): the plant stays and the egg shows through it. Anyone may help to hide.
- **Before the bell** only the hider and whoever runs the hunt can take an egg back.
- **The bell** starts it: a message, a bar with the count and time left for everyone within 16 blocks of the edge, and the sign shows the time and the leaders. Nobody can find an egg they hid themselves. You keep what you find; every egg counts one.
- **The end:** when every egg's found, the time's up or it's stopped. The results stay on the sign until more eggs are hidden, and anyone can pick up what's left.
- **Chicks** help in any hunt, whatever the date: they follow a basket and lead you to eggs you may take.
- Works after a restart. Where the eggs are is never sent to players' games. If the sign's broken the eggs are anyone's.
- **Not built from 8A:** eggs inside flower pots and hay.
- **Tested in game:** a full hunt, the time running out, every egg found, stopping early, a restart in the middle, the sign broken in the middle, and the Bunny's own eggs still working. **Not tested:** with two real players at once; the other hider was faked.

### 0.9.0: egg painting (2026-12-28)

Owner: "Once done with the Hunt setup we need to do the egg painting. That I see as a big feature worth having." Built from section 5 ("paint any chicken egg (white, brown or blue) with dyes and patterns. Ornaments, not food"). The details are the builder's:

- **Where:** at the **paint jars**, the block that was already on the Bunny's desk (4 dyes and a glass bottle). Click them with any chicken's egg, or with one painted before, to touch it up.
- **The screen:** the shell laid out flat, 32 cells round and 14 down, with the egg itself beside it, turning to show where the brush is. Left paints, right scrapes back to the shell. Brush, big brush, fill, ring; stamps (heart, flower, star, rabbit, carrot, chick) and patterns that go right round (zigzag, waves, dots, plait); repeat 1, 2, 4 or 8 times round; undo; "Finish later" keeps the painting until the next egg of the same kind (until the game's closed).
- **Paint:** all 16 dyes. An egg takes **one of each dye that's new to it**, however much is used. Dyes the player doesn't have are greyed out. In Creative they're free.
- **The egg:** called a Hand-painted Egg, "Painted by" whoever last painted it. The shell stays white, brown or blue. Stands in a little cup, its front to whoever put it down; click to turn it. The same painting stacks. Shows its art in the hand, in item frames, on the ground, in **Easter baskets** and hidden in **egg hunts**.
- One block with no states; the art's in the item's `easter:egg_art` and the block entity. The server checks every painting it's sent: its size, the colours, the dyes, the egg and how far the jars are.
- **The older Painted Egg** (an egg and 3 dyes, with a pattern of its own) stays as the Bunny's studio ornament.
- **Not built:** copying a painting on to more eggs, saving or sharing designs, hanging eggs on an egg tree.
- **Not tested:** two players at once, or alongside the other mods.

### 0.9.1: lower spouts (2026-12-29)

Owner: "On the egg mould filling I would lower the liquid milk arm/dispenser so that it isn't as high up. This will give a better effect."

- All three arms are a block lower, with a copper nozzle that ends 10 pixels over the moulds, so the chocolate falls about a quarter as far.
- The nozzle is drawn, not built: in Warrens from before 0.9.1 the arm stays where it was and a longer pipe comes down from it to the same height.

### 0.10.0: hot cross buns and the large hollow egg (2026-12-29)

Owner: "Yes, build them", of the two things left in section 4. The details are the builder's:

- **Hot cross bun:** 3 wheat in a row, sugar above and sweet berries below, makes 2. Fills 2 drumsticks, and twice that on Good Friday, with a line over the hotbar (as the fish).
- **Large hollow egg:** 4 chocolate eggs of any kind in a ring. Any dyes change its foil, with something in it or not.
- **Hiding:** put it down and click it with something: the whole stack goes in, and it's tied with a ribbon. Nothing that can't go in a shulker box, and a hollow egg can't go in one itself. Holding the button down doesn't crack it again.
- **Giving:** break it to pick it up. The tooltip says there's something inside and who from, not what; players' games aren't told what's in one that's been put down.
- **Opening:** three taps, a longer crack each time. Out come the present and 4 mini eggs of shell. Where a claim lets you build only.
- What's inside is never lost: mined, broken in Creative, blown up, its floor taken away, or the item burnt.
- Runs with the other mods on Farm Dev. **Not tested:** two real players at once.

### 0.11.0: caves in different places, a proper staircase, and a press that presses (2026-12-29)

Owner: "The side cave with the treasure appears to always be in the same spot, and originally I asked for several. Can we adjust to be in random places, and more than one." "The stairs in the Easter Bunny's house are a little awkward." "And the egg press(?) doesn't come down close enough to the moulds."

- **Caves** (`WarrenShape.dig`): there were six, always in the same six places and too well hidden. Now 4 to 10 or so in the walls (6 or 7 on average over 150 seeds), and a one in two chance of one behind each fall. Place, direction, length, size and look all come from the Warren's seed. Each is checked for solid rock all round and a way to walk to it. Petals on the ground and a glow through the vines hint at the way in.
- **Stairs:** two wide, up the east side to a landing in the corner, then west along the back and out into the middle of the studio. A slab at the bottom, so you can get on from the room too. The bookshelves line the stairwell.
- **The Bunny's range** is 40 (was 16), or he can't plan a walk that long and climbs the wall instead.
- **Press** (`EggLine.press`): a bell that goes along with each mould, comes down over it to the belt, and lifts off an egg. The packing shed's press does the same over the baskets. Drawn, so it works in Warrens already made; the caves and stairs are only in Warrens made from 0.11.0 on.

### 0.11.1: the name, and recipes in the recipe book (2026-12-29)

- Easter Burrow in the mod list and as the name of the Creative tab. A README with pictures (`docs/images`).
- The recipe book shows only recipes a player has unlocked, and nothing unlocked ours, so searching it found none of them. Each recipe now has an unlock (`data/easter/advancement/recipes`): having any one of its ingredients, or for a hollow egg's foil, the egg.
- `recipe` in `tools/build_data.py` writes both files. `RecipeBookTest` checks that every recipe has its unlock.

### 0.11.2: the icon (2026-12-29)

- Owner, choosing from three: "The 1st one." The Easter Bunny at the door of his mound, with a basket of eggs. The others were the Bunny popping out of a painted egg, and his egg house seen through the egg arch (the owner's first pick, but hard to read when small).
- Drawn by `tools/draw_icon.py` (original art). `art/icon.png` is the 1024 px master; the mod ships the 512 px one, `assets/easter/icon.png`.
- The other two are kept in `art/ideas` (owner: "keep a record of the other two designs. The third may indeed make a good banner"): `hatching.png` and `looking-in.png`. The same tool draws them.
- **Banner** (2026-12-30): `art/banner.png`, 2400 x 800, at the top of the README. The looking-in design made wide, with the name in block letters and the factory's belt running past the house. `tools/draw_icon.py art/banner.png banner` draws it.
- **Recipe pictures** (2026-12-30, owner: "we don't have the recipe images like we use in the other mods"): in the README's recipe table, from `docs/recipes/`. Taken in the game by `the-farm/tools/recipe-shots` (`run-easter.sh`, then `easter-gifs.py`), which stops if a recipe has no picture. A choice of egg, wood or dye is an animation.

### 0.11.3: icons you can make out (2026-12-30)

- Owner, on the recipe pictures: "Why do the eggs use a 3d version? Yes I think improve them please." They're blocks, and a block's icon is its model, seen from the corner and small.
- The hunt sign, egg design and painted egg face you in a slot; those, the paint jars and the basket are larger. `ICONS` in `tools/build_data.py`. The sign's icon has a drawn egg on its paper. In the hand, on the ground and in an item frame they're still the block's model.
- The large hollow egg stays 3D, lit from the front, so half of it isn't dark. Being 3D sets it apart from the small chocolate eggs.
