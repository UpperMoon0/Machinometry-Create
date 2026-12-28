# Machinometry: Create

Fit a dial to a shaft, watch a boiler’s water supply, or count items crossing a belt. Each meter has its own recipe and physical housing. The instruments attach beside the machine and leave its kinetic connections intact.

[Machinometry](https://github.com/UpperMoon0/Machinometry) · [Measurement guide](GUIDE.md) · [Version information](COMPATIBILITY.md) · [Changelog](CHANGELOG.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

![Six working gauges for shaft speed, ME cell occupancy, bytes, crafting CPUs, chemical volume and storage network activity](docs/workshop.png)

*Create, Applied Energistics 2, Mekanism and Refined Storage instruments running together on NeoForge 1.21.1.*

## Installation

This add-on requires Machinometry and Create on both the server and every client. Choose all three files for the same loader and Minecraft version. Fabric also requires Fabric API and the Fabric port of Create. On Forge 1.16.5, install [Flywheel 0.2.5](https://www.curseforge.com/minecraft/mc-mods/flywheel/files/3535459) alongside Create 0.3.2g. The [fifteen legacy instruments](platforms/forge-1.16.5/README.md) cover kinetics, belts, presses, mixers, millstones, tanks, pumps and contraption cargo. Boiler and logistics instruments require Create 6. For Forge 1.12.2 use the unofficial [Create Legacy edition](platforms/forge-1.12.2/README.md), with eleven instruments for kinetic networks, belts, presses and millstones. No other Machinometry add-on is required.

**Pre-release** — The [compatibility table](COMPATIBILITY.md) identifies candidate combinations. None has completed gameplay acceptance yet.

## Reading a machine

1. On 1.16.5 and newer, craft an instrument with a brass sheet above its core component, an electron tube below, and glass panes on either side. Check your recipe viewer for the core component. On Create 6, pick up an electron tube to unlock the recipes.
2. Place it on a free face of the target block. The dial faces outward. On a belt, choose the exact segment you want to measure.
3. Wear Engineer’s Goggles to read the current value or use the dial to inspect its recent average. Sneak and use to cycle the alarm threshold. A comparator reports the dial position.
4. On 1.16.5 and newer, hover over any Machinometry Create dial in your inventory and hold the Ponder key. Choose **Linking a remote panel** to see how a compass pairs two dials. The Precision Tachometer, Stress Load Gauge, Mechanical Processing Meter and Machine Uptime Meter also have their own lessons.

An idle shaft reads zero. A disconnected or incompatible target has no reading. A newly connected throughput meter needs a full second of server ticks before reporting its first complete interval.

The add-on is available under the [MIT license](LICENSE).
