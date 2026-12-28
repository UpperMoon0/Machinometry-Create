# Machinometry for Create 0.3.2g

Install Forge 36.2.42 for Minecraft 1.16.5, Machinometry 0.1.0, [Create 0.3.2g](https://www.curseforge.com/minecraft/mc-mods/create/files/3536025) and [Flywheel 0.2.5](https://www.curseforge.com/minecraft/mc-mods/flywheel/files/3535459). Flywheel labels all compatible 1.16 builds beta. This port uses the final 1.16 build. No later Create features are required.

## The fifteen dials

- Attach a Precision Tachometer to read signed RPM and a Machine Uptime Meter to see how often a machine has rotated during the last 200 uninterrupted ticks.
- Stress Load Gauge reports demand and generated capacity in SU. Ten-Second Reserve Gauge records the lowest spare SU during the last 200 consecutive ticks. Kinetic Load Meter and Generator Output Meter measure the target’s contribution. Overstress Trip Relay follows Create’s overload flag. Network Activity Gauge shows the loaded member count while the target rotates.
- Mount a kinetic dial directly on a Furnace Engine to monitor its connected Flywheel. The reading follows the wheel as it coasts after the furnace stops. Disconnecting the wheel makes the reading unavailable.
- Belt Throughput Meter measures items crossing the middle of the observed belt segment. Press Cycle Gauge shows current press travel in Create’s cycle units. Mechanical Processing Meter counts completed press strokes, millstone recipes and mixer recipes over the last 20 full ticks. Place it against the machine, including the mixer head above a basin.
- Attach a Pump Pressure Gauge or Pump Flow Meter to the side of a pump or straight copper pipe. Keep both ends open. Read the discharge pressure or the total deliveries from the upstream intake. The flow reading requires a loaded, unbranched intake route of at most 64 segments. Fluid Tank Gauge measures finite controller contents in mB.
- The Railway Cargo Meter counts successful item operations at a stationary Portable Storage Interface. Use the interface as the recipe core. Each partial or complete load or unload counts once, even if several items move. Simulated and rejected calls do not count. In this version it works with moving contraptions.
- Steam boiler, powered shaft, factory panels, stock links, packages and trains from later Create releases are absent in this generation.

Wear Engineer’s Goggles to inspect the gauge. Hover over any Machinometry Create dial in your inventory and hold the Ponder key. Choose **Linking a remote panel** to see how a compass pairs two dials. The Precision Tachometer, Stress Load Gauge, Mechanical Processing Meter and Machine Uptime Meter also have their own lessons.

## Verification

Compile against the pinned CurseForge releases using JDK 17 with a JDK 8 toolchain available. The ForgeGradle development run remaps the upstream refmaps. From the repository root run `./gradlew --no-daemon -p platforms/forge-1.16.5 test build`. The optional `-Psmoke runClient` fixture creates a disposable world, powers a mechanical press through a shaft, verifies the iron sheet output, checks signed RPM, demand and capacity, counts the completed cycle and confirms that removing the shaft clears the reading. It checks a Portable Storage Interface for simulated, rejected, partial and successful cargo operations and a return to idle. It also smelts ore in a furnace to drive a connected Flywheel and checks generator output at the engine before and after removing the wheel. Require `MACHINOMETRY_CREATE_1165_KINETICS_PASS` and a clean process exit.

The adapters follow [Create source at the release build](https://github.com/Creators-of-Create/Create/tree/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe) and [Flywheel 0.2.5](https://github.com/Jozufozu/Flywheel/tree/b725f2e53e3aa2252fa9635a251712f1380769c0). The press hook observes the transition to finished in the mapped and production tick methods. The flow hook wraps only the destination fill call and records the executed return value. Belt observations cover normal movement and processing holds. All four rates exclude partial first and current ticks.
