# Version information

These are pre-release build candidates. Full gameplay acceptance remains open on every platform.

| Minecraft | Loader | Java | Create release | Source and artifact evidence |
| --- | --- | --- | --- | --- |
| 1.21.1 | NeoForge 21.1.240 | 21 | 6.0.10 | [Release tag](https://github.com/Creators-of-Create/Create/tree/mc1.21.1-6.0.10), [binary](https://modrinth.com/mod/create/version/UjX6dr61), Maven 6.0.10-280 |
| 1.20.1 | Forge 47.3.12 | 17 | 6.0.8 | [Release tag](https://github.com/Creators-of-Create/Create/tree/mc1.20.1-6.0.8), [binary](https://modrinth.com/mod/create/version/8amzvn9x), Maven 6.0.8-289 |
| 1.20.1 | Fabric Loader 0.17.2, Fabric API 0.92.6+1.20.1 | 17 | 6.0.8.1+build.1744 | [Release source](https://github.com/Fabricators-of-Create/Create/tree/4c3fe779d135d592548e4cb09da04d742d2637b7), [binary](https://modrinth.com/mod/create-fabric/version/HAqwA6X1) |
| 1.16.5 | Forge 36.2.42 | 8 | 0.3.2g | [Create source](https://github.com/Creators-of-Create/Create/tree/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe), [Create binary](https://www.curseforge.com/minecraft/mc-mods/create/files/3536025), [Flywheel 0.2.5](https://www.curseforge.com/minecraft/mc-mods/flywheel/files/3535459) |
| 1.12.2 | Forge 14.23.5.2864 | 8 | Create Legacy 0.2.0a | [Backport source](https://github.com/Siepert123/create-legacy/tree/3d154348f256dbea7706e30fd27674c19220091c), [binary](https://modrinth.com/mod/create-legacy/version/FLd6AfVl), [dependencies](platforms/forge-1.12.2/README.md) |

All candidates use Machinometry 0.1.2. The Create 6 binaries were checked against the SHA-512 digests in the [official](https://api.modrinth.com/v2/project/create/version) and [Fabric](https://api.modrinth.com/v2/project/create-fabric/version) version feeds. The add-on observes the published machine state. No Create, Ponder or Flywheel assets are redistributed.

## Other targets

- Forge 1.12.2 uses the unofficial Create Legacy backport. The [later snapshots](https://github.com/Siepert123/create-legacy/tree/rewrite) changed both the package namespace and network implementation. This adapter targets the stable 0.2.0a release only.
- Fabric 1.21.1 has a development branch but no matching stable release in the Fabric port’s release feed.
- No matching Create release for Minecraft 26.1.2 or 26.2 was found in either release feed.
- [Create Tiers](https://github.com/UpperMoon0/Create-Tiers/tree/v0.4.0) replaces the capacity returned by Create’s kinetic network with its effective tier limit. The network gauges read Create’s synchronized stress and capacity. Individual generator readings can add up to more than the tier limit.
- [Create Horse Power CE](https://github.com/UpperMoon0/CreateHorsePower-CE/tree/v1.3.2) implements its crank as a Create generator. The output gauge checks the network’s source map and reads the individual generator’s actual capacity. A crank driven by a neighbour can rotate while providing no power.

### Testing companion mods

For the NeoForge 1.21.1 companion tests, place the NeoForge JARs from [Create Tiers 0.4.0](https://github.com/UpperMoon0/Create-Tiers/releases/tag/v0.4.0) and [Create Horse Power CE 1.3.2](https://github.com/UpperMoon0/CreateHorsePower-CE/releases/tag/v1.3.2) together in a directory outside the game instance. Run `./gradlew -p platforms/neoforge-1.21.1 -PcompanionMods=/absolute/path/to/jars runGameTestServer`. The build checks the release SHA-256 digests before compiling the optional fixtures. The distributed add-on excludes these tests and carries no dependency on either companion.

All 13 NeoForge GameTests passed with both companion releases installed alongside Create 6.0.10. A motor drove a shaft upgraded to a 512 SU network cap. The network gauge followed the limit and its removal while the generator gauge reported the higher individual output. A horse working a crank drove a separate network. Its generator dial agreed with the crank’s generated speed and stress coefficient. These two companion tests cover NeoForge 1.21.1 only.


## Verification

The [Forge 1.12.2 build](platforms/forge-1.12.2/README.md) includes eleven instruments. The Create Legacy binary matched the SHA-512 digest for Modrinth release FLd6AfVl. The build uses Gradle 5.6.4 and the wrapper inside the platform directory. Five tests passed for press, millstone and belt observations, covering duplicate reads, incomplete strokes, opposite directions, expiry, interruptions and belt rotation. The Network Activity Gauge followed a real network split from three members to one. An integrated client milled a dandelion into yellow dye, measured one cycle, then returned to zero. It also verified a powered Legacy Belt, a seven-item crossing, expiry back to zero and instrument readings on a separate motor, Stressometer and press.

The [Forge 1.16.5 build](platforms/forge-1.16.5/README.md) includes fifteen instruments. Create 0.3.2g requires a separate Flywheel installation. The compatible 1.16 builds of Flywheel carry a beta label. The pinned release files have SHA-256 digests `0384551c6a508d9a76fba101ca309c62419ee020d3fd57d5981a5b8411f0b6d4` for Create and `205f91f02310246bd4db8e361ba5da3c44cb922479de45da940553088e952dc2` for Flywheel. Six window and uptime tests passed. The integrated client powered a millstone and mechanical mixer, verified the milling result and two orange dyes, and measured one recipe on each machine. A powered mechanical press converted an iron ingot to a sheet. The fixture verified 16 RPM, positive stress demand and capacity, a single completed cycle and a return to idle. Removing the motor left a zero RPM reading until the shaft itself was removed. A side pickup registered seven items on a moving belt and returned to zero. The pump delivery reading matched the receiving tank’s growth over 20 ticks. Create 0.3.2g uses the rotational direction to choose the suction side. A smelting furnace drove a connected Flywheel. A Kinetic Generator Output Meter on the Furnace Engine matched the wheel’s output and lost the reading when the wheel was removed. The packaged JAR contains matching recipes, loot tables, blockstates and block and item models for all fifteen instruments.

Forge 1.20.1 passed 16 required tests with Create 6.0.8. NeoForge 1.21.1 passed those tests and the thousand-instrument factory with Create 6.0.10. A driven pump reversed between two tanks, stopped delivering into a full sink and measured both outlets at a split. A Display Link showed the selected one-second flow rate after a real item transfer. On a separately powered Display Board the tachometer reported zero for a stopped shaft, two dashes after removal and a visible overflow marker when the reading could not fit beside its label. The split bearing tests exercised shaft reversal, removal and a second display taking over the same collar. A separate 440-tick NeoForge press test verified the minimum reserve and expiry of the low point. On both loaders a Cart Assembler mounted a barrel. The interface registered two committed cargo operations and excluded simulated and rejected calls. The steam test used four tanks above a campfire, a Steam Engine and a shaft. The engine-mounted dial showed 12.5% efficiency and cleared after shaft removal. Two Factory Gauge panels on a real Stock Link reported one satisfied demand, then two after gold entered a barrel. Fabric 1.20.1 built a remapped JAR and passed the window tests and nested transfer transaction tests. These results cover the sampled mechanics with a local Machinometry 0.1.0 candidate. They do not validate every interaction, optional mod or model.

The 1.16.5 and newer platform builds use Gradle 8.14.3. Run `./gradlew -p platforms/neoforge-1.21.1 build runGameTestServer` or `./gradlew -p platforms/forge-1.20.1 build runGameTestServer` with a published Machinometry candidate. Set `-PmachinometryRepository=<Maven URL>` and `-PmachinometryVersion=<version>` for a candidate outside Maven Local. The GameTest connects a creative motor, shaft, tachometer and mechanical press, reverses the motor and replaces the shaft. Further tests simulate and execute a partial tank fill, then package a barrel’s contents and retry while the output is occupied. A pump between two tanks compares accepted deliveries with destination growth at steady speed. A driven three-section belt checks one stack crossing a segment midpoint. The standard sampling tests run on Create 0.3.2g and Create 6.

With a foundation that supports `OffsetPanel.bind`, add `-PoffsetTests` on NeoForge 1.21.1 or Forge 1.20.1. The tachometer switches to a separate idle shaft. Its neighbour must take over the freed collar and keep reading the reversed drive while the press turns.

Run `./gradlew -p platforms/fabric-1.20.1 -PgameTests runGameTest` for the Fabric fixtures and Create’s own tests. This test mod is separate from the distributed add-on. A powered pump transfers water between tanks. An aborted source fill must leave the tank empty. Once flow stabilizes, the physical meter must match the receiving tank’s growth in droplets over 20 ticks.

Fabric writes per-test results to `platforms/fabric-1.20.1/build/game-tests.xml`. The nine `fabricfactorytests.` cases cover a powered Display Board, shaft and pipe mounting on all axes, belt reversals, pump delivery, cargo, steam, stock, millstone and mixer operation.

With Machinometry candidate `38e4e7d`, all nine add-on cases passed. **67 of 69 tests passed** in the combined run. An earlier control without either Machinometry mod passed **58 of 60 tests**. The same two Create tests failed in each run. `TestItems.attributeFilters` could not find the expected brass block and `TestFluids.thresholdSwitch` still saw a lit lamp at tick 401. The cause remains open, so the full Fabric task still fails.

On Create 0.3.2g and Create 6, the processing adapter watches the final return of `Millstone.process` after ingredient consumption and the final return of `applyBasinRecipe` on a Mechanical Mixer after successful application. Both skip early returns. A press over a basin counts only its own completed stroke. The machine tests mill wheat and combine red and yellow dyes into two orange dyes. Both physical meters reported one cycle each on NeoForge 1.21.1, Forge 1.20.1 and Fabric 1.20.1.

The pump meter observes FluidNetwork destination fills only at an inbound source endpoint. Forge and NeoForge count the return value of executed fills. Fabric registers a success callback with the inserting transaction. A network change requires a new sampling window.

The belt hooks observe ordinary motion and the separate processing HOLD assignment in BeltInventory. The PackagerBlockEntity queue insertion and direct output notification are mutually exclusive. The item interface calls onContentTransferred after a successful non-simulated operation on Forge and NeoForge, or on successful Fabric transaction completion. The kinetic adapter reads already published stress and capacity fields and does not invoke network recalculation. The unit tests cannot establish that mixins apply at runtime.

The NeoForge factory test runs in its own batch. It spins 1,000 shafts on 40 creative motors and adds 0, 10, 100, then 1,000 tachometers. Each phase reports Minecraft’s last 100 full server ticks and the process’s used Java heap, then checks every installed tachometer. The figures include the game, other mods and garbage collection. They do not estimate client frame time, retained memory per instrument or multiplayer traffic.


### Factory measurement

In one run with 40 live kinetic networks, all 1,000 installed dials eventually reported the expected 16 RPM. The worker ran additional workloads during the test. These figures describe one observation under contention. The nonmonotonic tick times make them unsuitable for estimating marginal cost or establishing a regression threshold.

| Tachometers | Mean tick (ms) | 95th percentile (ms) | Used process heap (bytes) |
| ---: | ---: | ---: | ---: |
| 0 | 4.53 | 22.03 | 545871088 |
| 10 | 3.47 | 10.30 | 549453824 |
| 100 | 19.00 | 24.27 | 553953912 |
| 1,000 | 4.77 | 14.02 | 566226552 |

## Display Links

Create 6 supports gauge readings on Forge and Fabric 1.20.1 and NeoForge 1.21.1. The source uses Create’s passive refresh every 20 game ticks. It reads the latest sample with its unit. For a foundation flow meter this is the last completed tick, so short bursts can fall between refreshes. A missing measurement displays two dashes. Display Links are absent from Create Legacy on 1.12.2 and Create 0.3.2g on 1.16.5.
