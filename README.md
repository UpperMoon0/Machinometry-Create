# Machinometry: Create

<img src="shared/src/main/resources/assets/machinometry_create/logo.png" alt="Machinometry Create gauge" width="96" align="right">

Fit a dial to a shaft, watch a boiler’s water supply, or count items crossing a belt. Each meter has its own recipe and physical housing. The instruments attach beside the machine and leave its kinetic connections intact.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Create (Create Legacy on 1.12.2) and this add-on for the same Minecraft version and loader. With Create 6, send any Machinometry reading to a Display Board using a Display Link. [Check versions](COMPATIBILITY.md) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[Machinometry](https://github.com/UpperMoon0/Machinometry) · [Measurement guide](GUIDE.md) · [Changelog](CHANGELOG.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

## Press line

Mount the Precision Tachometer on the shaft feeding the Mechanical Press. The neighboring dial counts rotating members on that drive, so you can check how much of the line is turning.

![Press line](docs/gallery/room.png)

![Five rotating members and a shaft turning at 128 RPM](docs/gallery/detail.png)

Right-click the **Precision Tachometer** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Precision Tachometer settings in OpenUI MC](docs/gallery/ui.png)

### All 22 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 22 instrument faces on NeoForge 1.21.1 with Ponder example readings](docs/gallery/faces.png)

## Reading Create tanks

On 1.16.5 and newer, mount the base **Tank Gauge** on a Create tank. It reads the controller automatically. An active boiler or creative tank has no ordinary stored volume. Existing Fluid Tank Gauges still work. Craft a spare legacy gauge alone to recover the base gauge.

Requires **Machinometry 0.1.2** or newer. Open **Readings** in the gauge settings to inspect recent samples. Under **Display**, choose **Diagnostic** or **Live value**, then press **Apply reading**. The Gauge Configurator copies the measurement, display and active alarm to compatible gauges. The needle and alarm keep using the live reading.

| Recent measurement | Instrument |
| --- | --- |
| Direction reversals across nonzero samples | Precision Tachometer |
| Smallest spare capacity, negative on overload | Stress Load Gauge |
| Current value minus the sampled minimum | Kinetic Load Meter |
| Observed transitions from zero to nonzero | Overstress Trip Relay |
| Drop from the sampled peak | Kinetic Generator Output Meter, Network Activity Gauge, Boiler Level Gauge, Engine Efficiency Meter |
| Consecutive ticks at zero | Belt Throughput Meter, Pump Delivery Meter |
| Ticks unchanged | Press Cycle Gauge |
| Net change per game second | Boiler Water Gauge |
| Highest sampled value | Boiler Heat Gauge |
| Lowest sampled value | Factory Status Gauge |
| Consecutive ticks above or below zero | Stock Link Indicator |

Only supported instruments appear on each version. Durations cover the current sample window. Forecasts assume the observed net rate continues.

## Installation

This add-on requires Machinometry and Create on both the server and every client. Choose all three files for the same loader and Minecraft version. Fabric also requires Fabric API and the Fabric port of Create. On Forge 1.16.5, install [Flywheel 0.2.5](https://www.curseforge.com/minecraft/mc-mods/flywheel/files/3535459) alongside Create 0.3.2g. The [fifteen legacy instruments](platforms/forge-1.16.5/README.md) cover kinetics, belts, presses, mixers, millstones, tanks, pumps and contraption cargo. Boiler and logistics instruments require Create 6. For Forge 1.12.2 use the unofficial [Create Legacy edition](platforms/forge-1.12.2/README.md), with eleven instruments for kinetic networks, belts, presses and millstones. No other Machinometry add-on is required.

**Pre-release** — The [compatibility table](COMPATIBILITY.md) identifies candidate combinations. None has completed gameplay acceptance yet.

## Upgrading a Create gauge

A dial shows its name while it waits for a signal. For a face pointing up or down, the name turns toward you. Once the dial has a reading, the needle follows the fixed scale.

Use Create’s Speedometer or Stressometer for an instant local reading. Upgrade one when you want to trigger a machine, watch from a control room or catch a brief dip in spare capacity. A **Precision Tachometer** takes a Speedometer as its core. It retains the sign of the RPM reading and can signal a speed threshold even after you walk away.

There are three Stressometer upgrades. Use the **Stress Load Gauge** for an early warning at a chosen load percentage, the **Ten-Second Reserve Gauge** to make sure there has been enough spare SU throughout a production cycle, and the **Overstress Trip Relay** to detect an actual overload. The [measurement guide](GUIDE.md#kinetic-machinery) explains the signals and recipes.

## Reading a machine

1. For standard recipes on 1.16.5 and newer, place glass panes on either side of the core and an electron tube below. Most recipes use a brass sheet above the core. The reserve gauge and trip relay use a clock or redstone torch between two brass sheets instead. On Create 6, pick up an electron tube to unlock the recipes.
2. Face the dial outward. On a shaft or straight pipe, attach it to the side and keep both ends open. On a belt, choose the exact segment you want to measure.
3. Wear Engineer’s Goggles to see the current value and what it covers. The Pump Delivery Meter combines deliveries to every outlet served by its intake. The Belt Throughput Meter counts only items crossing its segment. Right-click the dial to open settings and choose an alarm threshold. A comparator reports the dial position.
4. On 1.16.5 and newer, hover over a dial and hold the Ponder key to see where it fits on the machine.

### Display Boards

With Machinometry: Create and Create 6 on Minecraft 1.20.1 or 1.21.1, you can show a reading from any Machinometry instrument on a Display Board.

1. Mount the gauge on its machine and check that the needle is visible.
2. Assemble a Display Board and drive it with a spinning cogwheel.
3. Hold a Display Link and right-click the board to select the destination.
4. Without sneaking, place the link on a free face of the gauge. Open the link, choose **Instrument Reading**, select a row and confirm.

The link refreshes once per second. Two dashes mean the reading is unavailable. Keep the gauge, machine and display loaded and within Create’s link range. For a warning lamp, use the alarm output at the gauge.

An idle shaft reads zero. A disconnected or incompatible target has no reading. A newly connected throughput meter needs a full second of server ticks before reporting its first complete interval.

![Pump Delivery Meter mounted on a straight pipe in Ponder](docs/workshop-lesson.png)

## Computers

Read these instruments from Lua with the optional [Machinometry computer interface](https://github.com/UpperMoon0/Machinometry/blob/main/docs/computers.md). The computer reads the same server sample as the dial.

## License

[GNU General Public License v3.0 only](LICENSE) (GPL-3.0-only).
