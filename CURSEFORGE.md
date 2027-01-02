# Machinometry: Create

Give each production line its own instruments. Read exact signed RPM with Engineer’s Goggles, compare stress demand with available SU, watch boiler water and heat, and track packages leaving the packager. Fit a throughput meter beside a belt to see how many items cross that segment each second.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Create (Create Legacy on 1.12.2) and this add-on for the same Minecraft version and loader. With Create 6, send any Machinometry reading to a Display Board using a Display Link. [Check versions](https://github.com/UpperMoon0/Machinometry-Create/blob/main/COMPATIBILITY.md) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[![Watch the Machinometry trailer on YouTube](https://i.ytimg.com/vi/eMo6mSLYGQw/maxresdefault.jpg)](https://www.youtube.com/watch?v=eMo6mSLYGQw)

[Watch the Machinometry trailer on YouTube](https://www.youtube.com/watch?v=eMo6mSLYGQw)

## Press line

Mount the Precision Tachometer on the shaft feeding the Mechanical Press. The neighboring dial counts rotating members on that drive, so you can check how much of the line is turning.

![Press line](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Create/main/docs/gallery/room.png)

![Five rotating members and a shaft turning at 128 RPM](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Create/main/docs/gallery/detail.png)

Right-click the **Precision Tachometer** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Precision Tachometer settings in OpenUI MC](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Create/main/docs/gallery/ui.png)

### All 22 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 22 instrument faces on NeoForge 1.21.1 with Ponder example readings](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Create/main/docs/gallery/faces.png)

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

## Using the instruments

Upgrade a Create Speedometer to signal a speed threshold. Use a Stressometer to build an early warning dial, an overload relay or a gauge that remembers the lowest spare SU over the last ten seconds.

Use a comparator for analog output or set a warning threshold directly on the gauge. Compare machine uptime with completed recipes to find a spinning millstone that has run out of wheat. Hold the Ponder key over a dial on 1.16.5 and newer for mounting instructions. On Create 6, select a powered Display Board with a Display Link, then place the link on the gauge.

Requires **Machinometry** and **Create** on both sides. Install versions for the same Minecraft release and loader. For Fabric, use Create Fabric and Fabric API. On Forge 1.16.5, install Create 0.3.2g and Flywheel 0.2.5. That edition offers fifteen instruments for kinetics, belts, presses, mixers, millstones, tanks, pumps and contraption cargo. Steam and package monitoring require Create 6. The Forge 1.12.2 edition adds eleven instruments for kinetics, belts, presses and millstones to the unofficial Create Legacy 0.2.0a backport. It supports goggles. Ponder is available on 1.16.5 and newer.

## Documentation and support

- [Instrument guide](https://github.com/UpperMoon0/Machinometry-Create/blob/main/GUIDE.md)
- [Compatibility](https://github.com/UpperMoon0/Machinometry-Create/blob/main/COMPATIBILITY.md)
- [Join the Discord community](https://discord.gg/4vD9WuT2As)
- [Report bugs on GitHub](https://github.com/UpperMoon0/Machinometry-Create/issues)

[GNU General Public License v3.0 only](https://github.com/UpperMoon0/Machinometry-Create/blob/main/LICENSE)
