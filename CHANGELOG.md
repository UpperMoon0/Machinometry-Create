# Changelog

## 0.0.3 — Unreleased

Added reversible crafting conversions. Placed instruments keep their existing IDs and alarm settings.

On 1.16.5 and newer, craft Machinometry’s **Tank Gauge** and place it alone in the crafting grid to make the **Fluid Tank Gauge** for Create. Craft it alone again to return to the base gauge. This replaces the brass and electron tube recipe for this instrument. The Create version reads an ordinary tank through its controller. Active boilers and creative tanks remain excluded.

## 0.0.2

- Require Machinometry 0.1.1 for the matching Minecraft version and loader.
- Distribute this version under GPL-3.0-only.

## 0.0.1

- Added housing-specific collision shapes, measurement scope for computer readings and support for rotating alarm outputs when pasting with the Gauge Configurator.
- Each instrument has its own Ponder lesson on supported versions. Create 6 Display Links can read all Machinometry gauges.
- Added read-only Lua access through the optional Machinometry computer interface.
- Replaced cropped mechanism symbols with full-size markings on the mounting plates.
- Added split collars around bare shafts and straight pipes. The Pump Delivery Meter follows an unbranched intake and includes every receiving outlet. The pressure gauge reads native discharge pressure.
- Engineer’s Goggles identify the measurement scope. The Kinetic Generator Output Meter reports a single source in SU.
- On Create 0.3 and newer, the Belt Throughput Meter fits an open fork under a bare horizontal middle segment. Attach it from the side to keep cargo clear.
- Display Links follow the selected flow readout on compatible foundations and retain last-tick units on earlier versions.
- The Ten-Second Reserve Gauge remembers the lowest spare SU in the last 200 ticks. It replaces the instantaneous Stress Capacity Gauge while preserving placed blocks and inventory items.
- The reserve gauge and Overstress Trip Relay now use a Stressometer as their crafting core alongside the existing load gauge upgrade. The Create Legacy edition keeps its port-specific recipes.
- Added stepped brass dials and walnut casings.
- Added physical kinetic, processing, steam and logistics instrumentation.
- The Engine Efficiency Meter can read a Steam Engine directly while it drives its powered shaft.

- Added Engineer’s Goggles readings and introductory Ponder scenes for the Precision Tachometer, Stress Load Gauge, Mechanical Processing Meter and Machine Uptime Meter.
- The Mechanical Processing Meter counts completed millstone recipes on all editions and mechanical mixing recipes on 1.16.5 and newer.
- Added a fifteen-instrument edition for Create 0.3.2g on Forge 1.16.5, with a Portable Storage Interface operation counter, native goggles readings, Furnace Engine monitoring through an attached Flywheel and instrument-specific Ponder lessons.
- Added eleven instruments including a belt crossing meter and a network activity gauge for the unofficial Create Legacy 0.2.0a backport on Forge 1.12.2.
- Added survival recipes, alarm indicators and six-direction mounting.
