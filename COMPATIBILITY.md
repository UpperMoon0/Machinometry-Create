# Version information

No combination has completed client and server gameplay acceptance. These are build candidates, not verified releases.

| Minecraft | Loader | Java | Create release | Source and artifact evidence |
| --- | --- | --- | --- | --- |
| 1.21.1 | NeoForge 21.1.240 | 21 | 6.0.10 | [Release tag](https://github.com/Creators-of-Create/Create/tree/mc1.21.1-6.0.10), [binary](https://modrinth.com/mod/create/version/UjX6dr61), Maven 6.0.10-280 |
| 1.20.1 | Forge 47.3.12 | 17 | 6.0.8 | [Release tag](https://github.com/Creators-of-Create/Create/tree/mc1.20.1-6.0.8), [binary](https://modrinth.com/mod/create/version/8amzvn9x), Maven 6.0.8-289 |
| 1.20.1 | Fabric Loader 0.17.2, Fabric API 0.92.6+1.20.1 | 17 | 6.0.8.1+build.1744 | [Release source](https://github.com/Fabricators-of-Create/Create/tree/4c3fe779d135d592548e4cb09da04d742d2637b7), [binary](https://modrinth.com/mod/create-fabric/version/HAqwA6X1) |

All candidates use Machinometry 0.1.0. The Create binaries were checked against the SHA-512 digests in the [official](https://api.modrinth.com/v2/project/create/version) and [Fabric](https://api.modrinth.com/v2/project/create-fabric/version) version feeds. The add-on observes the published machine state. No Create, Ponder or Flywheel assets are redistributed.

## Other targets

- Forge 1.12.2 has an [unofficial backport](https://github.com/Siepert123/create-legacy) with a different TileEntityKinetic API. Its rewrite uses a separate network implementation. There is no matching Machinometry target.
- Forge 1.16.5 has [Create 0.3.2g source](https://github.com/Creators-of-Create/Create/tree/mc1.16/dev). That generation uses KineticTileEntity and predates the current logistics systems. There is no matching Machinometry target.
- Fabric 1.21.1 has a development branch but no matching stable release in the Fabric port’s release feed.
- No matching Create release for Minecraft 26.1.2 or 26.2 was found in either release feed.
- [Create Tiers](https://github.com/UpperMoon0/Create-Tiers) modifies network stress and [Create Horse Power CE](https://github.com/UpperMoon0/CreateHorsePower-CE) provides generators. Neither is required. Compatibility remains unverified.

## Verification

The platform builds use Gradle 8.14.3. Run `./gradlew -p platforms/neoforge-1.21.1 build runGameTestServer` with a published Machinometry candidate. Set `-PmachinometryRepository=<Maven URL>` and `-PmachinometryVersion=<version>` for a candidate outside Maven Local. The GameTest connects a creative motor, shaft, tachometer and mechanical press, reverses the motor and replaces the shaft. Further tests simulate and execute a partial tank fill, then package a barrel’s contents and retry while the output is occupied. A pump between two tanks compares accepted deliveries with destination growth at steady speed. A driven three-section belt checks one stack crossing a segment midpoint. The tests for the sampling window run on every target.

The pump meter observes FluidNetwork destination fills only at an inbound source endpoint. Forge and NeoForge count the return value of executed fills. Fabric registers a success callback with the inserting transaction. A network change requires a new sampling window.

The belt hooks observe ordinary motion and the separate processing HOLD assignment in BeltInventory. The PackagerBlockEntity queue insertion and direct output notification are mutually exclusive. The item interface calls onContentTransferred after a successful non-simulated operation on Forge and NeoForge, or on successful Fabric transaction completion. The kinetic adapter reads already published stress and capacity fields and does not invoke network recalculation. The unit tests cannot establish that mixins apply at runtime.

The factory test runs in its own batch. It spins 1,000 shafts on 40 creative motors and adds 0, 10, 100, then 1,000 tachometers. Each phase reports Minecraft’s last 100 full server ticks and the process’s used Java heap, then checks every installed tachometer. The figures include the game, other mods and garbage collection. They do not estimate client frame time, retained memory per instrument or multiplayer traffic.
