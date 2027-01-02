# Changelog

## 3.2.1

### Fixed

- Cogwheels, tracks and suspension on vehicles lowered the frame rate a lot when seen up close.
- Grousers lowered the frame rate a lot, most of all on long, wide and fast tracks.
- Tracks could keep turning with nothing driving them when Create's shafts, cogwheels or chain drives joined them at more than one axle.
- Turning cogwheels and other Create machinery were silent on vehicles. They now hum like they do in the world.
- Dyed cogwheels stayed undyed with Continuity and other mods that wrap block models.
- Cogwheels without physics that were moved with the Cog Alignment Lever still hit the world at their old place. They now collide where they are drawn.
- Tracks could wrap fully around a cogwheel and cross themselves, mostly after picking a side in the Cog Alignment Lever's Route mode. Tracks saved this way untangle on load.
- Route mode refuses sides that would run the track through a cogwheel.
- Long tracks with many picked sides and mixed cogwheel sizes froze the game for seconds.
- Tracks jumped up and stuck to blocks and physics objects above their lower side, which could also lift the vehicle.
- A block right above a track wheel lifted the vehicle.
- Vehicles did not weigh on ships and other physics objects they stood on. Heavily loaded ships now sit lower in the water.
- Parked vehicles hung in the air for up to a second after the ground under them was gone.
- Tracks sank into the ground for a moment when a vehicle landed hard on its front or back.
- The mod's tools, tracks and dyes could be used on cogwheels and tracks in land claimed by other players. They now respect claims of FTB Chunks and Open Parties and Claims.
- Some wheels resized with Create: Scalable Wheels were drawn at their full size after the Cog Alignment Lever was used on their wheel mount.
- Tracks and physics cogwheels still hit vehicles whose collision was turned off with Create Aeronautics: Toolgun.
- Industrial Belts held one stack per block, and vertical ones with grousers did not lift items, with Create: LazyTick installed.

## 3.2.0

### Added

- Tires: right-click a physics cogwheel twice with Create's belt or the Industrial Belt to wrap it in a tire that grips and pulls like a track. Tires roll freely while unpowered, take grousers, and come off with a Wrench.
- A Ponder scene for tires, with Bob driving a rover on them.
- Flanged cogwheels can be dyed: right-click one with any dye to paint its flanges, or with a water bottle to wash the paint off. A dyed cogwheel keeps its colour when broken, and dyes from other mods work too.
- Tracks and tires can be dyed the same way by right-clicking them. Create's belt and the Industrial Belt get stripes along their edges, and a Tank Tread is painted all over.
- A Ponder scene for dyeing cogwheels and tracks.
- Flanged cogwheels can be crafted into the next size up or down. Going up costs the difference between the two sizes, going down gives it back, and dyed cogwheels keep their colour.
- Suspension Controller: raises, lowers and tilts a vehicle on its Suspension Pieces while driving. Set Ride Height, Pitch and Roll with its three sliders or with redstone, and give it rotation to move.
- A Ponder scene and an advancement for the Suspension Controller.
- CC: Tweaked support: computers can set the Suspension Controller, brake tracks, tune Suspension Pieces and read a cogwheel's speed, stress, ground contact and suspension travel.
- Suspension arms on bare cogwheels and tires can mount upward or sideways as well as downward, so wheels can press against ceilings and walls. Cogwheels with an upright axle take arms on their sides.
- A larger bogie for medium, medium-large and large cogwheels, two-wide ones included. It joins two cogwheels of the same size two blocks apart.
- The Industrial Belt works as a conveyor between two shafts. It carries two stacks per block, twice as much as a Mechanical Belt at the same speed, and reaches twice as far.
- Vertical Industrial Belts lift items once fitted with grousers. Belts, funnels, hoppers and items thrown against them load them at any height.
- Two Ponder scenes for Industrial Belt conveyors and lifts.
- The Cog Alignment Lever's Offset mode on a wheel mount has a Moves row that moves the arm and spring together with the wheel instead of stretching them from the housing.
- The Cog Alignment Lever resizes the wheels on Aeronautics wheel mounts, from half to twice their size.
- A Ponder scene for resizing wheels.
- The Cog Alignment Lever's Offset and Size modes work on the wheel mounts of Create Offroad: Narrow Roads.
- Japanese translation, by kazuto06302.

### Changed

- Tracks touch walls and ceilings along their whole loop, so the top run pushes against a low ceiling and drives along it, and a vehicle on its back or side rests on its tracks instead of sinking into the ground.
- Tracks climb walls and steps with the front of the track instead of bouncing off them, as far as the engine and grip allow.
- Wheels stop at walls instead of passing into them, and suspension arms settle properly on sloped ground.
- On a vehicle tipped onto its side or back, cogwheels, tracks and suspension work against whatever faces their underside, such as tunnel walls and ceilings, pressing only as hard as they are squeezed.
- Vehicles driving on Create's own belts climb edges up to a slab high instead of stopping at the smallest one. The Create Belt Climbing server setting turns this off.
- Running conveyor belts carry the tracks, tires and cogwheels standing on them, so vehicles can ride a conveyor.
- Tracks pull with the stress capacity their network has to spare, divided by their speed, instead of with the stress impact of their cogwheels. A stronger engine or lower gearing pulls harder, and more or bigger cogwheels add nothing. The Drive Force per Stress setting is replaced by Pull per Spare Stress.
- Cogwheels with physics on charge only their share of the vehicle's weight in stress, not the stress impact of their size.
- A vehicle's weight costs the same stress at the same speed whatever size its cogwheels are, so bigger cogwheels no longer make a vehicle cheaper to run.
- Powered bare cogwheels share the vehicle's weight in stress and pull with spare capacity like tracks do, and they turn as weakly as they drive.
- Unpowered bare cogwheels roll more freely than tracks, so a single powered bare cogwheel can move a vehicle on good ground.
- After picking a cogwheel with a Suspension Piece, the arm goes to the hinge spot you look closest to, so it can be placed from any viewing angle. On cogwheels with an upright axle, aiming at the upper or lower half of the cogwheel picks the end the arm hangs from. An arrow on the cogwheel shows which way the wheel will press. Where two arm directions share a hinge spot, moving the crosshair from the hinge toward a side picks it.
- The Cog Alignment Lever's Width mode is called Size.
- In Route mode the panel names the side of the cogwheel the track is on, instead of the run of track that was brought there.
- Route mode refuses a side the track already runs on, and one that another cogwheel stands in the way of.
- Debug logging moved to the common config, with a switch for each topic next to the main one.
- Create: Tracks and Create: Tracks+ can be installed together with this mod. The Take Over Wheel Mounts server setting picks which mod adjusts Aeronautics wheel mounts; by default this one does.
- Tracks and cogwheels draw faster, most of all when Flywheel is off.
- Vehicles standing still use less server time.
- The mod is now called Bits 'n' Tracks Community Edition, without Create in front, and Bits 'n' Tracks CE in the mod list.
- Industrial Belt tracks and tires have a more detailed texture with lugs along their edges.
- Alesrr's Head wears his current skin.

### Fixed

- Cogwheels no longer stay tinted green after their network recovers from overstress.
- Tires resized by another mod, such as Create: Scalable Wheels, are drawn at their real size on wheel mounts adjusted with the Cog Alignment Lever or Suspension Tool.
- Linking cogwheels on different vehicles, or on a vehicle and the ground, no longer fills the screen with item stacks and drops the frame rate; the link is refused with a message.
- A road wheel pushed up into the top of its track no longer leaves the track wrapped around it after it drops back.
- Road wheels pushed far up by an edge or a step no longer drop out of the track for a moment.
- Tracks with road wheels set to a side in Route mode no longer end up wrapped around the wrong side of a wheel, which could slow a tank to a crawl. Tracks saved that way are put right when the world loads.
- Route mode no longer turns some tracks inside out, with the belt crossing itself between the cogwheels.
- Inserting a cogwheel into a track puts it into the stretch that was clicked, whichever way round the track was built.
- Track advancements are no longer awarded when the click did not build a track.
- Assembling or disassembling a vehicle through the middle of a two-wide cogwheel no longer duplicates its Suspension Piece.
- Widening a cogwheel on a bogie and fitting a suspension arm to the new half no longer loses a Suspension Piece.
- Wheels lowered on Aeronautics wheel mounts no longer sink into the ground and stay there after a drop.
- Loading a world no longer crashes the game with Sable 2.0.7.
- Loading chunks with cogwheel chains no longer crashes the game with Sodium.
- The game no longer crashes when a block disconnects itself from a rotation network that becomes overstressed, and worlds stuck in that crash load again.
- Tracks and chains are lit by the lamps, shade and coloured light around them instead of always looking like they stand under the open sky.
- Grousers bend with the track instead of sinking into it and flickering where it sags.
- Cogwheels, tracks and suspension no longer show through blocks and through themselves on Apple Silicon Macs with Flywheel on.
- Floating vehicles glide on when their tracks stop or slow down, instead of braking as if they stood on the ground.
- Vehicles without suspension drive straight and at full speed through shallow water.
- Water and lava no longer wash away cogwheels with physics on, and buckets no longer replace them.
- Tracks lying on their side no longer bend up toward blocks above them.
- Slack tracks on a vehicle that is upside down or on its side sag toward the ground instead of toward the vehicle's own underside.
- Cogwheels, tires and tracks pushed into the ground, for example with a staff or by a hard landing, climb back out instead of staying stuck inside it.
- Bare cogwheels and tires are solid on every side except the one their suspension presses with. They stop against walls, such as the side of a hole, instead of driving into them, and a vehicle lying on its side rests on them instead of sinking into the ground, without sliding away or bouncing when it falls.
- Vehicles no longer sag and rock when a world loads, which could tip some of them over.
- Parked vehicles with most of their weight at one end no longer rock back and forth on stiff suspension.
- Vehicles standing still no longer creep when something pushes on them, such as loose cargo or a gun swinging on its mount.
- Vehicles standing on another moving vehicle, such as a ship or a transporter, ride along with it instead of being left behind.
- A vehicle locked or joined to the ship it stands on no longer holds the ship up in the air.
- Tracks on Create contraptions far from the middle of the world no longer disappear with Flywheel on.
- Aiming at a long track in Route mode no longer makes the game stutter.
- Grousers drop as items when an explosion, a machine or a command removes the cogwheel that holds the track, instead of being lost.
- Inserting a cogwheel next to a matching one pairs both of them into a two-wide cogwheel, not just the new one.
- Team heads face forward when worn, and sit at the same height as vanilla heads when worn or in an item frame.
- A track or cogwheel braked before its engine starts stays braked when the engine comes up, instead of jerking forward or running at full speed.
- Players and mobs collide with offset and suspended cogwheels where they are drawn, not where their block is, on vehicles and off them.
- Hidden shaft ends and hidden cogwheels no longer block players and mobs, and the outline leaves out hidden shaft ends.
- Sneaking on a vehicle's physics cogwheels no longer holds the player in place.
- The Russian translation of the tool panel names the Shift key correctly.

## 3.1.0

### Added

- Tracks paddle in water, so a floating vehicle swims on its tracks at a share of their speed and can drive back out onto the shore. The new Water Speed and Water Grip settings adjust it.
- Create Big Cannons armor values for flanged cogwheels: wooden ones are as tough as Create's cogwheels, industrial ones as tough as an iron block.
- Unpowered tracks can roll freely: Shift + right-click a track in the Cog Alignment Lever's Physics mode. Off by default.
- Tracks throw spray when they drive, slip or land in water, and churn up bubbles under the surface.
- The Cog Alignment Lever works on Aeronautics wheel mounts: Offset moves the wheel, Visibility hides its housing, arm or spring, and Reset puts the wheel and every part back and clears its Suspension Tool settings. On the whole track, Offset, Visibility and Reset reach every wheel mount on the vehicle.
- The Suspension Tool tunes Aeronautics wheel mounts: Stiffness, Damping, Travel and Grip.
- Drive By Sable cables brake tracks through any face of a flanged cogwheel.
- Braked tracks and flanged cogwheels work as analog transmissions: power entering through any axle drives the track and everything it powers at (15 - signal) / 15 of the input speed, and signal 15 disconnects them.
- A braked track gives off light smoke where its input shaft slips.
- Flanged cogwheels have a tooltip.
- Ponder scenes for braking tracks, rolling freely and paddling, moving suspension pivots, and tuning wheel mounts.
- The Aeronautics Creative Tab common setting lists Bits 'n' Tracks as a section of the Create Aeronautics creative tab instead of a tab of its own.
- The Team Heads common setting leaves out the team heads, their recipes and their advancements.
- Simplified Chinese translation, by Shift5times.

### Changed

- Vehicles with many kinetic blocks, such as cogwheels and mechanical arms, take less time to draw.
- Industrial flanged cogwheels are as hard and blast resistant as metal instead of wood.
- Heavy vehicles drive again instead of slipping in place: a vehicle's weight adds stress impact to its tracks. The new Weight Stress Impact setting adjusts it.
- Physics cogwheels without a track turn as they roll, and drive weakly when powered. The new Bare Cogwheel Drive Grip setting adjusts it.
- Marked as incompatible with Create: Tracks, Create: Tracks+ and Suspension Wrench.
- Updated the Russian translation.
- Hanahaki's Head is now the Translators' Head, shared by every translator, with a new look.
- Team heads show their roles when Shift is held.
- A redstone signal above any cogwheel of a track brakes the whole track.
- Item tooltips are shorter.
- Long Ponder scenes are split into shorter parts, and they cover the Track and Fit rows and where suspension pieces hang.
- The Collisions scene is also shown for flanged cogwheels, and the track scenes for Create's belt.

### Fixed

- Physics cogwheels without a track no longer float above the ground. The Model Offset, Collision Radius and Vertical Offset settings are removed.
- Physics cogwheels float in water like other blocks, so turning physics on no longer makes a vehicle sit lower or drift further.
- Cogwheels and tracks no longer jump to a different angle when their speed changes.
- The Cog Alignment Lever, Suspension Tool, Grousers and Suspension Pieces respect adventure mode, spectator mode, spawn protection and the world border.
- Splitting a wide cogwheel pair no longer duplicates its Suspension Piece.
- The Schematicannon charges one Suspension Piece for a wide arm and two for a wide bogie, instead of one per cogwheel.
- Leaving a world no longer keeps it in memory.

## 3.0.4

### Added

- Pivot mode for the Cog Alignment Lever, which moves the hinge of a suspension arm or bogie.
- A Track row in the lever's Offset mode, which runs a track straight down the middle of its cogwheels and wide enough to cover them, for interleaved road wheels. A Fit row leaves single cogwheels out of that width and centre.
- Vehicle weight now matters: a track pushes only as hard as the stress impact of its cogwheels allows, so heavy vehicles accelerate and climb more slowly. The new Drive Force per Stress setting adjusts it.

### Changed

- Tracked vehicles take much less time to simulate and draw, most of all when parked or out of view.
- Tracked vehicles no longer spin out when turning at speed, and run wide instead.
- Turning in place is limited by the new Max Turn Rate setting, 120 degrees per second by default.
- A vehicle coming out of a turn stops sliding sideways before it speeds back up.
- Marked as incompatible with the original Create: Bits 'n' Tracks on Modrinth and CurseForge, since this mod replaces it.

### Fixed

- A track no longer passes through a large cogwheel set between two smaller ones after physics is switched or a cogwheel is moved.
- A track no longer folds into a spike where two cogwheels are moved onto the same spot, and both keep turning.

## 3.0.3

### Changed

- The creative tab banners show the resource pack's slot outline instead of a fixed white one.

### Fixed

- The Bits 'n' Tracks creative tab no longer shows empty rows around its items when ModernFix is installed.
- Two kinetic blocks that keep passing their rotation source back and forth, such as a linked universal joint from Create Aeronautics: Transmission & Linkage, now break instead of crashing the server.
- Tracks grip and throw particles on a rotated physics object's upward faces, not only on the faces that were on top before it turned.
- Wheels ride up onto other physics objects instead of sinking into them, and tracks drape over them instead of hanging slack.
- Vehicles no longer twitch or bounce when resting on a block edge, carried by the track alone, or with a wheel hanging at full droop.

## 3.0.2

### Added

- Keys for switching tool modes and for scrolling with a tool, for playing without a scroll wheel. They are unbound by default, under Bits 'n' Tracks in Controls.
- Tank Treads and tracks with grousers throw sparks when they slip or land on stone, metal and other pickaxe blocks, mixed with some of the ground's own particles. The blocks are listed in the `bits_n_tracks:sparks` block tag.
- Soft ground grips less while it is raining on it, set by the new Wet Soft Ground Grip setting.
- A track turning faster than the speed limit smokes and throws sparks for three seconds before it breaks, and slowing it down in that time saves it.
- 26 advancements in their own Bits 'n' Tracks tab, for building tracks, using the tools, saving or breaking an overspeeding track, driving 10,000 blocks on your own tracks, and collecting the team's heads.
- Recipes for the team's heads, one through each of Create's mechanical crafting, sequenced assembly, mixing, compacting, deploying and fan washing.

### Changed

- Bits 'n' Tracks has its own creative tab after the Bits 'n' Bobs tabs, with its banner at the top and a second banner over the team's heads.
- A Suspension Piece says why it can't go on: physics switched off, nothing to hang from, a hidden shaft, mismatched sizes or another piece in the way.
- Cogwheels with physics off are outlined in red while holding a Suspension Piece, and an arm or bogie with nothing to hang from is previewed in red.
- The Suspension Tool's panel says when the aimed cogwheel has physics off or no Suspension Piece.
- Track particles come from where the belt touches the ground, and a track sliding sideways throws them out to the side along its whole length.
- In Route mode the aimed side of a cogwheel is marked red when the track can't reach it, and clicking it says so.
- In Route mode a side can also be picked by aiming at the cogwheel's rim or shaft, and the centre that returns it to automatic is smaller, so small cogwheels are easier to aim at.
- Route mode's side markers sit inside the cogwheel's outline, so aiming at a marker always picks it. The Highlight Radius settings are gone.
- A jammed drive network with a track in it breaks a block right away, as in Create, instead of stopping and restarting the track up to three times first.
- The Powering Tracks Ponder scene is remade with all six cogwheel sizes and covers speed, stress, the speed limit and the overspeed warning.

### Fixed

- Grousers show their texture the right way round, on a track and in the inventory.
- The hub of 2-wide tiny cogwheels no longer has a stretched texture.
- Tracks no longer flicker with stretched black plates when drawn through Colorwheel.
- Route mode can wrap the track around any side of a cogwheel it can reach, including a cogwheel centred between two others, instead of only the side facing its nearest run.
- A cogwheel added to a track run without touching the track no longer pulls that run straight: it keeps its sag and lies on the ground.
- A track refits its length when a cogwheel joins or leaves it, instead of keeping the old length until its tension is changed.
- Tracks no longer briefly sag, turn inside out or flicker between two shapes after a cogwheel on them is moved, rerouted or changed.
- Tracks printed by a Schematicannon drive like the original, and printed arms and bogies stay on until the blocks they hang from are placed.

## 3.0.1

### Added

- Hanahaki's Head.

### Changed

- Grousers have a new model and texture, and show as that model in the inventory.
- New item icons for the Industrial Belt and the Tank Tread.
- Contributor heads sit higher in inventory slots.

### Fixed

- Vehicles on cogwheels without a track no longer slide endlessly: bare cogwheels roll freely, hold sideways and lock under a brake signal.

## 3.0.0

Requires NeoForge 21.1.228 or newer, Create Aeronautics 1.3.1 or newer and Bits 'n' Bobs 2.3.5 or newer.

### Upgrading from 2.x

- Physics cogwheels no longer have suspension of their own. Without a Suspension Piece a physics cogwheel is a rigid wheel, so existing vehicles ride without suspension until pieces are mounted. A piece needs a block touching the cogwheel along its axle to hang from.
- The suspension settings listed under Removed are gone, and any values set in them are ignored. Suspension is now tuned per cogwheel with the Suspension Tool.
- The Cog Alignment Lever now only works on Bits 'n' Tracks cogwheels.
- Cogwheels with physics enabled are converted when a 2.x world loads. A Bits 'n' Bobs or Design n' Decor cogwheel with physics enabled becomes the Bits 'n' Tracks cogwheel of the same size.
- Bits 'n' Tracks cogwheels no longer turn the blocks beside them, or get turned by them. Drive them through their axle or their track.
- The Cog Alignment Lever now works in modes, switched by holding Alt and scrolling. What replaced its old click controls is listed under Changed.
- The grip settings were reworked. Values set in Track Grip and Rolling Resistance are reset to the new defaults, and those listed under Removed are ignored.
- A Bits 'n' Tracks cogwheel with physics enabled but no track no longer grips the ground, so a vehicle standing on such cogwheels alone rolls and slides freely.

### Added

- Two-wide track wheels. A cogwheel placed beside another of the same size and material along its axle joins it into one wide wheel, and the track widens to match. Sneak while placing to keep them apart.
- The track now wraps around its cogwheels the way a real track sits on its road wheels. A cogwheel inside the loop that the track cannot reach is enclosed by it instead of pulling it out of shape, and turns freely until the track touches it.
- Track routing. In the Cog Alignment Lever's Route mode, right-clicking a cogwheel face brings the far run of track around that cogwheel and reverses its spin, and right-clicking the centre puts it back to automatic.
- The run of track between cogwheels now meets the ground. It drapes over terrain, carries the vehicle over what it crosses, and grips and drives along its length.
- Track tension. In the Cog Alignment Lever's Tension mode, right-click a track to select it and scroll to tighten or slacken it.
- Cogwheel width. In the Cog Alignment Lever's Width mode, right-click a cogwheel to narrow it a quarter at a time, down to half a block for a single wheel or one and a quarter for a two-wide one, and Shift + right-click to widen it. A track is as wide as the widest cogwheel it runs over.
- Hideable shafts. In the Cog Alignment Lever's Shaft mode, right-click either end of a cogwheel to hide or show its shaft there. A hidden shaft connects to nothing, so a cogwheel without shafts only turns with its track. A shaft holding a Suspension Piece can't be hidden.
- Tank Tread, a plated track made in a Mechanical Crafter and strung between cogwheels like the Industrial Belt.
- Grousers, made from Industrial Iron Blocks. Right-click a belt track with them to fit them along it, one for every block of track. The number needed is shown while aiming at a track, and they are taken from anywhere in the inventory. A belt with grousers grips much better on ice, snow and mud and a little worse on hard ground. The wrench takes the grousers off before the track itself, and they drop when the track is removed. The Tank Tread can't take them.
- Intermediate Physical Flanged Cogwheel and Intermediate Industrial Flanged Cogwheel, a size between tiny and small.
- Medium-Large Physical Flanged Cogwheel and Medium-Large Industrial Flanged Cogwheel, a size between medium and large.
- Suspension Piece, which mounts a swinging arm on a physics cogwheel, or a bogie across two small, intermediate or tiny cogwheels of the same size, two-wide ones included. It is crafted with the spring from Create Aeronautics.
- Suspension Tool, which reads and tunes a suspended cogwheel's stiffness, damping, travel and spring strength over 15 levels, for one cogwheel or a whole track at once.
- Ctrl + left-click with the Cog Alignment Lever switches its Offset, Width, Shaft and Reset modes between one cogwheel and the whole track. On the whole track, Offset only moves the cogwheels that share the clicked one's physics setting.
- A panel for the Cog Alignment Lever and the Suspension Tool, shown while holding either. It shows the current mode, the values of the cogwheel or track being worked on, and what to click or scroll.
- Sounds for the Cog Alignment Lever and the Suspension Tool when switching modes, adjusting values, toggling settings and when an action is refused.
- Physics cogwheels and tracks kick up dust from the ground they roll over, throw more when they spin in place or skid, and raise a burst of it when they land.
- Ponder scenes for the flanged cogwheels, tracks, the Cog Alignment Lever, the Suspension Piece and the Suspension Tool.
- Decorative heads of the mod's creators and contributors.
- Cogwheels with physics enabled now block players and other entities.
- Settings: a Belt section for how the track meets the ground and how its length and tension behave, Soft Ground Pressure, Sliding Grip, Suspension Smoothing, Debug Logging, geometry and stress settings for the intermediate and medium-large sizes, and client settings for Flywheel rendering, track update rate and animation distance.
- Polish translation.

### Changed

- New models for every flanged cogwheel, by qwxon.
- New mod icon.
- Cogwheels and tracks are drawn through Flywheel when it is active, and tracks stay visible out to the render distance instead of 64 blocks.
- Bits 'n' Bobs chains on Bits 'n' Bobs cogwheels are left entirely to Bits 'n' Bobs, so they route, look and drive the same as without Bits 'n' Tracks.
- The Cog Alignment Lever works in eight modes: Offset, Route, Tension, Visibility, Physics, Width, Shaft and Reset. In Offset mode, right-click a cogwheel to select it, scroll to move it one pixel at a time and Shift + scroll to pick the axis, instead of clicking parts of its face. Visibility and physics are switched by right-clicking in their own modes, instead of right-clicking the centre and left-clicking.
- Resetting with the Cog Alignment Lever is done by right-clicking a cogwheel twice in Reset mode, and also resets suspension tuning.
- The Cog Alignment Lever now breaks blocks other than Bits 'n' Tracks cogwheels normally.
- The Industrial Belt recipe now takes two belt connectors and three iron nuggets, and makes two belts.
- Flanged cogwheel recipes scale with size: two cogwheels and an Industrial Belt make two small ones, a cogwheel and two belts make a medium one, and a large cogwheel and three belts make a large one. The industrial versions take Industrial Iron Blocks in place of the belts.
- Tracks grip harder, and only the track grips: a cogwheel without a track rolls freely. Grip follows the weight resting on the track, a track can skid in a hard turn at speed and grips less once it skids, and a redstone brake on any of a track's cogwheels brakes the whole track and holds only as well as the track grips.
- Tracks grip less on dirt, sand, gravel, clay, snow and mud than on stone. The Tank Tread bites into soft ground better than the Industrial Belt, and grips a little less on hard ground. On soft ground, a track that presses less, because it is wider, longer or carries less, grips better. Datapacks can change the grip of any block through the `bits_n_tracks:ground` data map.
- Tracks and Suspension Pieces add to a vehicle's mass: 0.25 for an Industrial Belt and 0.5 for a Tank Tread whatever their length, and 0.25 for each Suspension Piece.
- Updated the Russian translation, by Hanahaki.

### Removed

- Design n' Decor cogwheels can no longer be used in tracks.
- Settings: Cogwheel Suspension, Track Suspension, Base Strength, Spring Scale, Damping Scale, Cogwheel Spring, Track Spring, Cogwheel Damping, Track Damping, Cogwheel Impulse Limit, and the four Suspension Rest settings.
- Settings: Drive Traction, Brake Traction, Lateral Traction and Cogwheel Grip.

### Fixed

- The track cut through cogwheels, drove cogwheels it never reached, and could drop out of the kinetic network between sessions.
- Turning physics on or off for a cogwheel reset its alignment and visibility, and turned an industrial cogwheel wooden.
- Create schematics turned industrial cogwheels with physics enabled wooden, and dropped every cogwheel's alignment and visibility.
- Industrial cogwheels with physics enabled sounded like wooden ones.
- Cogwheels with physics enabled made no sound while rolling without power.
- Breaking a physics cogwheel by anything other than hand dropped a plain wooden cogwheel instead of the one that was placed, and breaking it with an axe or pickaxe dropped both.
- Tracks looked wet and glossy with shader packs, and were lit as if they faced the sky.
- A wheel pressed against a wall lost its grip as if it were in the air.
- A vehicle on a slope could drift sideways.
- Tracks built as their own structure and joined to the hull, such as on a Swivel Bearing or a bearing they pivot on, could not hold the vehicle up.
- A wheel touching several blocks could take its grip from the wrong one.
- The Cog Alignment Lever could not reach a cogwheel drawn away from its block, such as one hanging on its suspension.
- Bits 'n' Bobs chains and ropes could be placed on a cogwheel with physics enabled.
- Turning off Bits 'n' Bobs' undedicated chain drive setting broke every track on Bits 'n' Tracks cogwheels.
- Removing a cogwheel from a chain could crash the game.
- Tracks and chains pasted from a rotated schematic, or rotated with a contraption, came out turned twice as far as the blocks around them.
- Disassembling a vehicle that had turned broke its tracks.
- Cogwheel alignment offsets did not turn with a rotated schematic, a contraption or a disassembled vehicle.
- The Cog Alignment Lever was drawn at the wrong size in item frames.
- The Small Physical Flanged Cogwheel was drawn larger than the other cogwheels in inventories, and turned differently in item frames.
- The Cog Alignment Lever stacked up to 64.
- A cogwheel with physics enabled added no mass to its vehicle.
- The creative tab banner was stretched while hovered with some texture animation mods installed.

## 2.1.0

### Added

- A mod icon, shown in the mod list.
- Two settings. Suspension Speed Limit, under suspension, caps how hard a cogwheel can push off a surface, and Pivot Scrub, under friction, sets how freely the tracks let a vehicle turn.

### Changed

- Tracked vehicles now turn at the rate their two track speeds call for, so running one track forward and the other back turns the vehicle on the spot. Existing vehicles will steer more sharply than before.
- Suspension is stronger by default and vehicles sit higher on it. Anyone who raised the suspension strength setting to compensate can lower it again.

### Fixed

- Vehicles could not turn on the spot. The tracks slid sideways and the vehicle barely rotated.
- Breaking a vehicle into two parts could fling away the part that had a cogwheel on it.
- A cogwheel buried in terrain could launch the vehicle it was on.
- Enabling suspension on a cogwheel outside a vehicle dropped it by the full suspension travel.
- A suspension cogwheel's outline and hitbox stayed on the block grid while the cogwheel hung below it.
- Chain and belt selection, and the alignment lever's face selector, went by a cogwheel's grid position rather than where it was drawn.
- Tiny cogwheels used the small cogwheel's hitbox, and medium cogwheels used the large cogwheel's.
- Placing a vanilla chain or an industrial belt on a cogwheel that cannot take one showed a raw translation key instead of a message.

## 2.0.0

### Added

- A settings screen, reachable from the Config button in the mod list, covering suspension, geometry, drive, friction, stress and sound values. Previously every one of them was fixed and could not be changed.
- Suspension can be switched on or off separately for loose cogwheels and for cogwheels that are part of a track.

### Changed

- Renamed to Create: Bits 'n' Tracks Community Edition, shown in the creative menu as Bits 'n' Tracks CE. Existing worlds are unaffected, since block, item and recipe IDs are unchanged.
- A vehicle now travels at the speed its track links are moving, so its speed follows the size of its cogwheels and how fast they turn. Existing vehicles may run at a different speed than before.

### Fixed

- Tracks slid across the ground instead of rolling along it, and mixing cogwheel sizes in one track made it worse.
- Every suspension cogwheel added to a track raised the vehicle's top speed.
- Heavier vehicles had a lower top speed.
- Cogwheels hovering just above the ground still pushed the vehicle along.
- A vehicle whose tracks were stopped slid downhill instead of holding its position.
- The game crashed when moving out of range of a vehicle running on tracks.
- Cogwheels added by other mods could crash the game once suspension physics reached them.
- Vehicles were flung into the air the moment their tracks touched the ground, and kept bouncing instead of settling after a drop.
- Physics stopped being applied to some cogwheels after another one was broken.
- Cogwheel chains did not follow a contraption when it was moved or rotated.
- Cogwheels sometimes rendered with the wrong chain texture.
- Blocks from other mods could be mistaken for cogwheels and given the wrong track collision size.
- Chain integrity warnings filled the log.
