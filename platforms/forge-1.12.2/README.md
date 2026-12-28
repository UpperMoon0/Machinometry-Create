# Machinometry for Create Legacy

This edition is for the unofficial [Create Legacy 0.2.0a](https://modrinth.com/mod/create-legacy/version/FLd6AfVl) on Minecraft 1.12.2. Use Forge 14.23.5.2864, Java 8 and Machinometry 0.1.0. Install [MelonLib 1.2](https://www.curseforge.com/minecraft/mc-mods/melonlib/files/6110523), [MysticalLib 1.13.0](https://www.curseforge.com/minecraft/mc-mods/mysticallib/files/3483816) and [ConnectedTexturesMod 1.0.2.31](https://www.curseforge.com/minecraft/mc-mods/ctm/files/2915363) with the client. Create Legacy requires MelonLib and MysticalLib on the server too. The newer snapshot series uses a different machine API.

## Instruments

Fit a Speedometer or Stressometer between two glass panes in the crafting grid. Place an iron ingot above it and the component in the last column below. Place the finished instrument directly against the monitored block. Equip Engineer’s Goggles for a numeric reading. Right-click the dial with an empty hand to open settings and choose an alarm threshold.

| Instrument | Mount on | Reading | Core | Component |
| --- | --- | --- | --- | --- |
| Network Activity Gauge | Any kinetic member | Rotating network member count, zero while stopped | Speedometer | Comparator |
| Precision Tachometer | Any kinetic block | Signed RPM | Speedometer | Redstone |
| Machine Uptime Meter | Any kinetic block | Rotation time over 200 uninterrupted ticks | Speedometer | Clock |
| Kinetic Load Meter | Individual machine | Running load in SU at actual shaft speed, zero when stopped | Stressometer | Iron ingot |
| Kinetic Generator Output Meter | Active source | Individual generated capacity in SU | Stressometer | Observer |
| Stress Load Gauge | Stressometer | Demand and total generation in SU | Stressometer | Redstone |
| Ten-Second Reserve Gauge | Stressometer | Lowest spare SU recorded at this Stressometer over 200 consecutive ticks | Stressometer | Gold ingot |
| Overstress Trip Relay | Stressometer | Whether demand exceeds generation | Stressometer | Redstone torch |
| Belt Throughput Meter | Side rail of a powered Legacy Belt | Observed items crossing the middle per 20 ticks | Speedometer | Legacy Belt |
| Press Cycle Gauge | Mechanical press | Progress on the native 1,280-step scale | Speedometer | Piston |
| Mechanical Processing Meter | Mechanical press or millstone | Completed strokes or milling recipes per 20 ticks | Speedometer | Hopper |

The stress demand, headroom and overload dials require a **Stressometer** in the shaft line. A Speedometer discards network stress updates. If a generator has stopped or nearby chunks are unloaded the output reading can be unavailable. The stroke counter requires 20 consecutive observed transitions. It measures the return to zero after a full stroke, regardless of item count. The millstone counts one cycle when it consumes an input. A second output from the same recipe adds no extra cycle. This release has no mechanical mixer or Ponder system.

The belt meter follows dropped item stacks on a single segment. It counts movement in either direction once a stack reaches the center line. It needs 20 uninterrupted server ticks. It omits crossings if the same entity was not on that segment in the preceding tick or its stack size changed during the crossing. For best results, use a straight section away from presses and pickup points. It measures passage, not delivery into an inventory.

## Verification

The millstone hook observes the single call to `clean()` after `TileEntityMillstone.tick` consumes its input. If that hook is missing, the dial shows no reading. The client check mills a dandelion and checks for a single cycle followed by an idle window.

The activity meter observes the existing `NetworkContext.phase3` call to `networkFunc` on Create Legacy 0.2.0a. It reads the completed membership count for watched targets without a second network walk. A moving member without a current observation gives no reading. The client check splits a three-member network and expects the motor to report one member.

The [release source](https://github.com/Siepert123/create-legacy/tree/3d154348f256dbea7706e30fd27674c19220091c/create-legacy-mod/src/main/java/com/melonstudios) defines the network phases in `NetworkContext`. Phase three updates the Stressometer’s protected `lastSU` and `lastMaxSU` snapshots even when overloaded. The adapter reads these fields without rerunning network discovery. It follows the local kinetic tooltip for running load. During overload this differs from the demand that stopped the network. The press clears progress after reaching or exceeding 1,280 steps.

Use the wrapper in this directory with Java 8 and a pinned Machinometry binary. Run `./gradlew test build` for the release and `./gradlew -Psmoke runClient` for the optional integrated world. Require a clean exit and the marker `MACHINOMETRY_CREATE_1122_PASS`.
