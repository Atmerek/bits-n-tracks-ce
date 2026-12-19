# CC: Tweaked

With [CC: Tweaked](https://modrinth.com/mod/cc-tweaked) installed, computers and turtles can use the Suspension Controller and flanged cogwheels as peripherals.
The computer has to touch the block or reach it through a wired modem.

A program's height, pitch, roll and brake last until it releases them, or until its computer shuts down, reboots or is disconnected.
They stay in place when the program only ends, and they are not saved with the world.

## Suspension Controller

Type: `suspension_controller`

A program's value comes before redstone, and redstone comes before the slider.
The controller still needs rotation to move.

| Function | What it does |
| --- | --- |
| `setHeight(value)` | Sets the ride height, from -1 (lowest) to 1 (highest). |
| `setPitch(value)` | Sets the pitch, from -1 (front down) to 1 (front up). |
| `setRoll(value)` | Sets the roll, from -1 (right side down) to 1 (right side up). |
| `release()` | Hands all three back to redstone and the sliders. |
| `getHeight()`, `getPitch()`, `getRoll()` | Return where the suspension is now. |
| `getTarget()` | Returns the height, pitch and roll it is moving to. |
| `isMoving()` | Returns whether it is still moving. |

Values outside the range are set to its nearest end.

A computer or turtle beside the controller leaves the slider alone until it first gives a redstone signal.

```lua
local controller = peripheral.find("suspension_controller")
controller.setHeight(1)
controller.setPitch(0.25)
sleep(5)
controller.release()
```

## Flanged cogwheels

Type: `flanged_cogwheel`

| Function | What it does |
| --- | --- |
| `getSpeed()` | Returns the speed in RPM, negative when turning the other way. |
| `getStress()` | Returns the stress the cogwheel uses, in SU. |
| `isInTrack()` | Returns whether a track runs on it. |
| `isOnGround()` | Returns whether it rests on the ground. Always false off a vehicle. |
| `setBrake(signal)` | Brakes the whole track like a redstone signal, from 0 (released) to 15 (stopped). |
| `getBrake()` | Returns the signal braking the track, from any source. |
| `hasSuspension()` | Returns whether it has a Suspension Piece. |
| `getTravel()` | Returns how far the suspension has moved from its neutral position, in blocks. Up is positive. |
| `getTravelRange()` | Returns the lowest and highest `getTravel()` can reach. |
| `getTuning(setting)` | Returns the level of a Suspension Tool setting. |
| `setTuning(setting, level, wholeTrack)` | Sets a Suspension Tool setting to a level from 1 to 15. With `true` at the end it tunes every suspended cogwheel on the track. |

The settings are `"stiffness"`, `"damping"`, `"travel"` and `"strength"`.
Tuning is saved, as with the Suspension Tool.
The travel and tuning functions give an error on a cogwheel without a Suspension Piece.

When redstone and a program brake the same track, the stronger signal counts.

This steers a tank with one computer, wired to a cogwheel on each track:

```lua
local left = peripheral.wrap("flanged_cogwheel_0")
local right = peripheral.wrap("flanged_cogwheel_1")

left.setBrake(10)
sleep(2)
left.setBrake(0)
```
