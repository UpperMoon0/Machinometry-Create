# Machinometry: Create

Fit a dial to a shaft, watch a boiler’s water supply, or count items crossing a belt. Each meter has its own recipe and physical housing. The instruments attach beside the machine and leave its kinetic connections intact.

[Machinometry](https://github.com/UpperMoon0/Machinometry) · [Measurement guide](GUIDE.md) · [Version information](COMPATIBILITY.md) · [Changelog](CHANGELOG.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

![Six working gauges for shaft speed, ME cell occupancy, bytes, crafting CPUs, chemical volume and storage network activity](docs/workshop.png)

*Create, Applied Energistics 2, Mekanism and Refined Storage instruments running together on NeoForge 1.21.1.*

## Installation

This add-on requires Machinometry and Create on both the server and every client. Choose all three files for the same loader and Minecraft version. Fabric also requires Fabric API and the Fabric port of Create. Keep Create’s bundled dependencies installed. No other Machinometry add-on is required.

**Pre-release** — The [compatibility table](COMPATIBILITY.md) identifies candidate combinations. None has completed gameplay acceptance yet.

## Reading a machine

1. Craft an instrument with a brass sheet above its core component, an electron tube below, and glass panes on either side. Pick up an electron tube to unlock the recipes, or look them up in your recipe viewer.
2. Place it on a free face of the target block. The dial faces outward. On a belt, choose the exact segment you want to measure.
3. Wear Engineer’s Goggles to read the current value or use the dial to inspect its recent average. Sneak and use to cycle the alarm threshold. A comparator reports the dial position.
4. Hover over a Precision Tachometer or Stress Load Gauge in your inventory and hold the Ponder key for a placement demonstration.

An idle shaft reads zero. A disconnected or incompatible target has no reading. A newly connected throughput meter needs a full second of server ticks before reporting its first complete interval.

The add-on is available under the [MIT license](LICENSE).
