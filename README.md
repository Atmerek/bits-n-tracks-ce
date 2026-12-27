![Bits 'n' Tracks](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/00_title.png)

# Bits 'n' Tracks Community Edition

[![Available on Modrinth](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.3.1/assets/cozy/available/modrinth_vector.svg)](https://modrinth.com/mod/bits-n-tracks-ce)
[![Available on CurseForge](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.3.1/assets/cozy/available/curseforge_vector.svg)](https://www.curseforge.com/minecraft/mc-mods/bits-n-tracks-ce)
[![Source on GitHub](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.3.1/assets/cozy/available/github_vector.svg)](https://github.com/Atmerek/bits-n-tracks-ce)
[![Join the Discord](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.3.1/assets/cozy/social/discord-plural_vector.svg)](https://discord.gg/CxTmpvp6gs)

![A tank on bogie suspension driving over slabs](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/01_hero.gif)

Build working tank tracks in Create.
Flanged cogwheels carry a belt or tread around them, and on a Sable vehicle the track grips the ground, drives it along and rides over what it crosses.

This is a community continuation of [**Bits 'n' Tracks**](https://modrinth.com/mod/create-bits-n-tracks) by *qwxon*, picking up development where the original left off.

## Requirements

### Game version

[![Minecraft 1.21.1, NeoForge 21.1.228 or newer](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/neoforge.svg)](https://neoforged.net)

### Required mods

[![Requires Create 6.0.10 or newer](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/create.svg)](https://modrinth.com/mod/create)
[![Requires Sable 2.0](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/sable.svg)](https://modrinth.com/mod/sable)
[![Requires Create: Bits 'n' Bobs 2.3.5 or newer](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/bits-n-bobs.svg)](https://modrinth.com/mod/create-bits-n-bobs)
[![Requires Create Aeronautics 1.3.1 or newer](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/aeronautics.svg)](https://modrinth.com/mod/create-aeronautics)

* **Create** supplies the rotation that drives the tracks
* **Sable** runs the vehicle physics
* **Bits 'n' Bobs** links the cogwheels a track runs on, and brings its own dependencies as well
* **Create Aeronautics** assembles the vehicles and gives the spring for the Suspension Piece recipe

### Optional mods

[![Supports Drive By Sable 2.1.0 or newer](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/drive-by-sable.svg)](https://modrinth.com/mod/drive-by-sable)
[![Supports CC: Tweaked 1.113 or newer](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/cc-tweaked.svg)](https://modrinth.com/mod/cc-tweaked)
[![Supports Colorwheel](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/badges/colorwheel.svg)](https://modrinth.com/mod/colorwheel)

* **Drive By Sable** cables can brake a track
* **CC: Tweaked** computers can read flanged cogwheels, brake tracks, tune suspension and set the Suspension Controller (see the [function list](https://github.com/Atmerek/bits-n-tracks-ce/blob/main/docs/computercraft.md))
* **Colorwheel** keeps Flywheel rendering on with Iris shaders

## What's inside

![Everything the mod adds](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/02_lineup.png)

* **Flanged cogwheels** in six sizes, plain and industrial, that carry a track
* **Three tracks**: Create's own belt, the Industrial Belt and the Tank Tread, plus grousers for the belts
* **Industrial conveyors** that carry twice as many items as Create's belts, reach twice as far and can lift items straight up
* **Suspension Pieces** that mount swinging arms and bogies
* **The Suspension Controller**, which raises, lowers and tilts a vehicle while it drives
* **Two tools**, the Cog Alignment Lever to shape a track and the Suspension Tool to tune its ride, both of which also work on Create Aeronautics wheel mounts

## Flanged cogwheels

![The six cogwheel sizes, plain and industrial](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/03_cogwheels.png)

Six sizes: tiny, intermediate, small, medium, medium-large and large, each in a plain and an industrial style.
The industrial models are based on the Industrial Cogwheels from Create: Gears n' Kinetics.
Any size can be crafted into the next one up for the difference in materials, or into the next one down to get that difference back.

A placed cogwheel drives its track and turns through its axle.
Switch physics on with the Cog Alignment Lever and it becomes a wheel of its Sable vehicle: it stands on the ground, blocks players and other entities, and can carry a Suspension Piece.

![Cogwheels in all sixteen dye colours](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/15_dyeing.png)

Right-click a cogwheel with any dye, including dyes from other mods, to paint its flanges, or with a water bottle to wash the paint off.
A dyed cogwheel keeps its colour when broken, and schematics keep it too.

## Tracks

![Create's belt, Industrial Belt, Industrial Belt with grousers, Tank Tread](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/04_tracks.png)

Every track is strung between cogwheels like a Bits 'n' Bobs chain.

* **Create's belt**: a belt connector makes a track right away, no extra crafting needed.
* **Industrial Belt**: the mod's own belt, made from belt connectors and iron nuggets.
* **Tank Tread**: a plated track made in a Mechanical Crafter, which bites into soft ground better and grips a little less on hard ground.
* **Grousers**: right-click either belt with them to fit them along it. A belt with grousers grips much better on ice, snow and mud and a little worse on hard ground.
* **Tires**: right-click a physics cogwheel twice with either belt to wrap that cogwheel alone. A tire grips and pulls like a track, takes grousers, and comes off with a Wrench.

A track grips by the weight resting on it, and less on dirt, sand, gravel, clay, snow and mud than on stone.
Datapacks can change the grip of any block.
The run of track between cogwheels drapes over terrain and carries the vehicle over obstacles.
The rest of the loop touches the world too: the front climbs walls and steps as far as the engine and grip allow, and the top pushes along a low ceiling.

![Dyed belts, tires and a dyed Tank Tread](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/18_dyed_tracks.png)

Dyes work on tracks and tires as well: right-click one to paint it, or use a water bottle to wash the paint off.
Belts get stripes along their edges, and a Tank Tread is painted all over.
A track or tire that is taken off loses its colour.

## Conveyors

![A lift carrying items from one Industrial Belt up to another](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/17_conveyors.gif)

The Industrial Belt is also an upgraded conveyor: right-click two shafts with it, like with a Mechanical Belt.
It carries two stacks per block, so it moves twice as much at the same speed, and it reaches twice as far.
Dyes, funnels, presses and fans work with it as usual.

A vertical Industrial Belt lifts items once it is fitted with grousers, one for every block.
Belts, funnels, hoppers and items thrown against its rising side load it at any height, and the items leave over the top on the other side.
Items always go up, whichever way the shafts turn.

## Driving

![A tank turning on the spot](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/12_steering.gif)

A track runs at the speed of its links, set by the size and rotational speed of its cogwheels, and pushes the vehicle to match it.
Steer by running the tracks at different speeds, for example by slowing, stopping or reversing one side.

Vehicles can also be carried: they ride along on ships, transporters and other moving vehicles they stand on, and running conveyor belts move them.

<details>
<summary>Stress, grip and turning limits</summary>

How hard a track can pull depends on its engine: the stress capacity its network has to spare, divided by how fast the track runs.
The spare capacity is what the network's sources provide minus what its other machines use, shared between the driven tracks on that network.
A stronger engine pulls harder, gearing a track down makes it pull harder and run slower, and the number or size of its cogwheels adds nothing.
Grip on the ground still limits the pull.
A vehicle's weight is charged to its tracks as stress impact, so a heavy vehicle needs a stronger engine to run at all, and if the engine cannot keep up the network overstresses and the tracks stop.
The charge follows how fast the vehicle travels, so it costs the same whatever size its cogwheels are.
The Weight Stress Impact setting sets how much stress each kpg of vehicle adds, and the Pull per Spare Stress setting sets how much pull each point of spare stress gives, where 0 removes that limit.

The vehicle turns at the rate the tracks' speed difference asks for, within two limits:

* While moving, it turns no tighter than its tracks' sideways grip can hold, so a fast vehicle runs wide instead of spinning out.
* In place, it spins no faster than the Max Turn Rate setting, 120 degrees per second by default.

Past those limits the tracks slip on the ground instead of turning the vehicle harder.
When the tracks run straight again, they first stop the vehicle sliding sideways, then speed it back up.

</details>

## Braking and rolling

![A braked track slowing the shaft it passes power to](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/13_braking.png)

Redstone brakes a track: a signal from the block above any of its cogwheels, or from a [Drive By Sable](https://modrinth.com/mod/drive-by-sable) cable on any face, brakes the whole track.

A braked track is also an analog transmission.
Power coming in through a cogwheel's axle drives the track, and everything it powers, at (15 - signal) / 15 of the input speed, and a full signal of 15 disconnects it.
The shaft feeding it keeps its speed and gives off light smoke where it slips.

<details>
<summary>Holding still and rolling freely</summary>

Braking and holding still on a slope only depend on grip.
An unpowered track holds the vehicle where it stands, like a parked one.
Shift + right-click a track in the lever's Physics mode to let it roll freely while unpowered instead, so the vehicle can coast or be towed.
Physics cogwheels without a track roll along as plain wheels and turn as they go.
Powered, they push only weakly, at 0.15 of their grip by default, so the tracks do the real work; the Bare Cogwheel Drive Grip setting adjusts it.
A tire rolls freely while unpowered and pushes with full grip when powered; Shift + right-click it in the lever's Physics mode to make it hold instead.

</details>

## Swimming

![A tank paddling across water](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/14_swimming.gif)

A vehicle that floats can swim on its tracks: the underside of a track in the water paddles it along at a share of the track's speed, 0.15 by default.
Steering works the same way as on land, only slower, and a track that reaches the bottom or the shore drives out as on land.
When the tracks stop, the vehicle glides on until the water slows it down.
Whether a vehicle floats depends on its blocks, so an amphibious hull needs light ones such as wool or planks.
The Water Speed and Water Grip settings set how fast and how hard tracks paddle.

## Wide wheels

![Narrowed, full-width and two-wide tracks](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/05_widths.png)

Place a cogwheel beside another of the same size and style along its axle and they join into one wide wheel, with the track widening to match.
Sneak while placing to keep them apart.
The lever's Size mode narrows a cogwheel a quarter at a time, and a track is always as wide as its widest cogwheel.

## Routing

![Automatic routing and Route mode](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/06_routing.png)

The track wraps around its cogwheels the way a real track sits on its road wheels.
A cogwheel inside the loop that the track cannot reach is enclosed by it, and turns freely until the track touches it.

With the lever's Route mode, bring the far run of track around any cogwheel instead.
That cogwheel then turns the other way, like a belt crossed over a pulley.

## Suspension

![Arm, bogie, wide bogie and larger bogie](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/07_suspension.png)

A **Suspension Piece** gives a physics cogwheel a sprung mount.

* **Arm**: right-click a physics cogwheel of any size to select it, then look beside it and right-click where the green preview fits. The arm pivots on the cogwheel's top corner, which needs a block touching it along the axle, and the lever's Pivot mode can move that hinge. If blocks on both sides could hold it, it mounts on the side you are looking toward. Uses one piece.
* **Arm, upward or sideways**: on a bare cogwheel or a tire the arm can also press the wheel up against a ceiling or sideways against a wall, for example in a tunnel. An arrow on the cogwheel shows which way it will press. Cogwheels with an upright axle take arms on their sides.
* **Bogie**: select a physics cogwheel, then right-click one of the same size next to it. Medium, medium-large and large cogwheels take a larger bogie and pair two blocks apart, with one block between them. The bogie hangs from a block right above its cogwheels or the gap between them, or one next to that spot along the axle, and blocks can sit on top of it. Uses two pieces.
* **Wide bogie**: the same between two two-wide cogwheels, each pair turning into two separate wheels with the bogie between them. Uses two pieces.

![Bogies rocking over a slab](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/08_bogie.gif)

Shift + right-click the cogwheel with an empty hand to take a piece or bogie back off.
A mount whose supporting block is removed drops its pieces.

## The Suspension Controller

![A tank raised, lowered and tilted by the Suspension Controller](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/16_suspension_controller.gif)

The Suspension Controller raises, lowers and tilts a whole vehicle on its Suspension Pieces, standing still or driving.
Place it with the sliders facing the driver, so its back points to the front of the vehicle, and give it rotation from above or below.
Then hold right-click on a slider and drag it to set the Ride Height, Pitch or Roll.

<details>
<summary>Rotation, stress and redstone</summary>

* **Rotation**: the suspension moves only while the controller turns, and moves faster the faster it turns. Without rotation it holds its position.
* **Stress**: it uses stress only while it adjusts or carries the vehicle.
* **Redstone**: a signal takes over a slider, for Ride Height from behind the controller, for Pitch from the driver's right and for Roll from the left. Signal 8 is neutral, while 0 and 15 move the slider to its ends.
* **Computers**: a [CC: Tweaked](https://github.com/Atmerek/bits-n-tracks-ce/blob/main/docs/computercraft.md) program can set all three, ahead of redstone and the sliders.

Only cogwheels with a Suspension Piece follow the controller, so wheel mounts and bare cogwheels keep their own ride.

</details>

## Getting started

Every part of the mod has a Ponder scene.
Hold the Ponder key (W by default) over a flanged cogwheel, a track, the Cog Alignment Lever, a Suspension Piece, the Suspension Controller, the Suspension Tool or a wheel mount.
The scenes walk through building a tracked vehicle, from placing and powering the cogwheels to tuning its suspension.

## The Cog Alignment Lever

![The Cog Alignment Lever nudging a cogwheel](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/09_lever.png)

The main tool of the mod.
It adjusts cogwheels after they are placed, narrows or hides them, routes and tensions the track, and switches physics on or off.
It only acts on Bits 'n' Tracks cogwheels and the tracks running on them, and breaks other blocks as normal.

<details>
<summary>Modes and controls</summary>

While you hold it, a panel beside the hotbar shows the current mode, the values of what you are working on, and what to click or scroll.
Hold Alt (Create's tool menu key) and scroll to switch modes.
Without a scroll wheel, bind Next and Previous Tool Mode and Scroll Up and Down with a Tool under Bits 'n' Tracks in Controls; they work with both tools.

* **Offset**: right-click a cogwheel to select it, then scroll to move it one pixel at a time. Shift + scroll picks the axis: along the axle, across, or up and down.
* **Offset, Track row**: the last Offset row switches the whole track between following its cogwheels and staying straight. A straight track runs down the middle of its cogwheels and widens to cover all of them, so they can slide along their axles beneath it, as interleaved road wheels need.
* **Offset, Fit row**: on a straight track, one more row leaves the selected cogwheel out of that width and centre, so thinner interleaved wheels can sit inside a track sized by the wheels at its ends.
* **Pivot**: right-click the hinge of a suspension arm or bogie to select it, then scroll to move it one pixel at a time, up to a block each way. Shift + scroll picks the axis. Moving an arm's hinge up, down or across changes the arm's length and angle, and so the path its wheel travels. Moving a bogie's hinge up or down changes the angle of its arms, and moving it across shifts the whole bogie with its wheels. Moving either along the axle only shifts where it meets its mount.
* **Route**: right-click a face to bring the far run of track around the cogwheel, so clicking the top wraps the bottom track over it, and reverses its spin. The centre puts its routing back to automatic.
* **Tension**: right-click a track to select it, then scroll to tighten it, so it holds its line, or slacken it, so it sags and follows the ground.
* **Visibility**: right-click a cogwheel to show or hide it.
* **Physics**: right-click a cogwheel to switch its physics on or off. Shift + right-click a track to switch whether it holds or rolls freely while unpowered.
* **Size**: right-click a cogwheel to narrow it a quarter at a time, and Shift + right-click to widen it. A track is as wide as its widest cogwheel.
* **Shaft**: right-click either end of a cogwheel to hide or show its shaft there. A hidden shaft connects to nothing, so a cogwheel without shafts only turns with its track.
* **Reset**: right-click a cogwheel twice to reset alignment, hinges, the Track and Fit rows, visibility, track routing, free rolling and suspension tuning.

Ctrl + left-click switches Offset, Pivot, Size, Shaft and Reset between one cogwheel and the whole track. On the whole track, Offset only moves the cogwheels that share the clicked one's physics setting.

</details>

## The Suspension Tool

![The Suspension Tool beside a cogwheel on an arm](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/10_tool.png)

The Suspension Tool reads and tunes cogwheels that carry a Suspension Piece.
It has four settings, stiffness, damping, travel and spring strength, each on levels 1 to 15 like a redstone signal, with 8 as the default.
It uses the same panel as the lever, with one mode per setting.

<details>
<summary>Controls</summary>

* **Look at a suspended cogwheel**: the panel and the dial show its levels.
* **Hold Alt and scroll**: switches setting.
* **Right-click a suspended cogwheel**: selects it.
* **Scroll**: raises or lowers the selected setting on the selected cogwheel by one level.
* **Ctrl + left-click**: switches between tuning one cogwheel and every suspended cogwheel on the track.

</details>

## Wheel mounts

![The Cog Alignment Lever and the Suspension Tool on a wheel mount](https://raw.githubusercontent.com/Atmerek/bits-n-tracks-ce/main/docs/readme/11_wheel_mounts.png)

Not everything worth tuning runs on tracks, and the tools don't play favourites.
Both of them also work on the wheel mounts from Create Aeronautics, so a wheeled buggy gets the same fussing as a tank.

* **Lever, Offset**: moves the wheel out along its axle, up and down, or across, a pixel at a time and up to two blocks each way. Per-track moves every wheel mount on the vehicle at once, so a wider stance is one scroll away. The Moves row picks whether the arm and spring stretch from the housing or move along with the wheel.
* **Lever, Visibility**: hides the housing (with its shaft), the arm or the spring, so only the tyre is left if you like. Per-track does it on every wheel mount of the vehicle.
* **Lever, Size**: right-click makes the wheel smaller and Shift + right-click makes it bigger, from half to twice its size, and the vehicle rides lower or higher to match. Per-track gives every wheel on the vehicle the same size.
* **Lever, Reset**: puts the wheel and its hidden parts back where they came from, at their normal size, and clears its Suspension Tool settings.
* **Suspension Tool**: tunes stiffness, damping, travel and grip on levels 1 to 15, with ranges sized for wheel mounts rather than cogwheels.

Offsets, sizes and tuning are saved on the mount, and schematics keep them.

The mounts from Create Offroad: Narrow Roads work too, apart from Visibility and the Moves row.

With Create: Tracks or Create: Tracks+ installed, only one mod adjusts wheel mounts at a time.
By default that is this one; turn off the Take Over Wheel Mounts setting to leave them to the other.

## Configuration

Physics settings are per world: suspension, cogwheel geometry, drive, friction, the belt, stress and sounds.
Open a world and use the Config button in the mod list to edit them, and drop a `bits_n_tracks-server.toml` into `defaultconfigs/` to give every new world the same values.
Client settings cover Flywheel rendering, how often tracks recompute their shape, and the distance past which they stop animating.
For modpacks, `bits_n_tracks-common.toml` can move the mod into the Create Aeronautics creative tab and leave out the team heads.

Shader packs just work.
With Iris, add [Colorwheel](https://modrinth.com/mod/colorwheel) to keep Flywheel rendering on.

## Help and feedback

Report bugs on the [issue tracker](https://github.com/Atmerek/bits-n-tracks-ce/issues), and ask questions or share builds on [Discord](https://discord.gg/CxTmpvp6gs).
Development builds, when one is out ahead of the latest release, are listed as alphas on Modrinth and CurseForge and as a pre-release on the [releases](https://github.com/Atmerek/bits-n-tracks-ce/releases) page.
They are meant for testing, not for normal play.

## Building from source

Gradle needs JDK 21.

```bash
./gradlew build           # jar lands in build/libs/
./gradlew runClient       # launch a dev client
```

## License and credits

**GPL-3.0-only.** See [LICENSE](https://github.com/Atmerek/bits-n-tracks-ce/blob/main/LICENSE).

Original mod and all original code by **qwxon**.
Community Edition by **Atmerek** and **Alesrr**, with contributions from **Cubester** and **ShioUmiusi** and art by **CloverKeep**.

Translations:
- Russian by **Hanahaki**
- Simplified Chinese by **Shift5times**
- Japanese by **kazuto06302**

Made with love ❤️
