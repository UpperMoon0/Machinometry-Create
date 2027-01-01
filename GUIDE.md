# Reading the instruments

In local mode the sensor is directly behind the face. The dial marks zero, midpoint and full scale. Gauges with a variable capacity show percentages. Fluid dials use millibuckets on Forge and NeoForge and droplets on Fabric. Half scale gives comparator strength 7, and full scale gives 15. Higher readings remain visible numerically. The default alarm trips at 100%. Right-click to open settings. Choose the alarm threshold and which faces send power. The setting belongs to that instrument and survives a world save.

## Keep the line connected

Place the shaft or pipe first. Attach the meter to a side, above or below the straight run. The existing line passes through a split collar. It carries the rotation or fluid, so you can take the display off without breaking the line. Two displays on the same segment share one collar.

![A tachometer around the shaft between a motor and a working press](docs/shaft.png)

![Delivery and pressure meters on opposite sides of a mechanical pump](docs/pipe.png)

- **Shaft** — Use the tachometer, load gauge, reserve gauge, trip relay, activity gauge or uptime meter on a bare shaft. Measures of a specific machine, such as its individual stress contribution, belong on that machine.
- **Pipe** — Use the pressure gauge or delivery meter on a straight bare copper pipe. Keep the intake route loaded. At a junction a delivery can belong to several routes, so a blank flow reading is safer than reporting the same delivery on every branch.
- **Belt** — On Create 0.3 and newer, attach the meter to the side of a bare, horizontal middle segment. A fork reaches under the moving belt. It counts items crossing that segment in either direction. A stack of 32 counts as 32 items.
- **Control room** — Attach a Display Link to a gauge on Create 6.

On 1.12.2, the Legacy Belt fills its base with full-width rails. Mount the meter flush on a side rail and leave the top open. Create Legacy supports shaft collars for speed, network activity and uptime. Use the [legacy placement table](platforms/forge-1.12.2/README.md) for its other instruments.

## Watching a production line from a control room

With Machinometry: Create and Create 6 on Minecraft 1.20.1 or 1.21.1, you can show a reading from any Machinometry instrument on a Display Board.

1. Mount the gauge on its machine and check that the needle is visible.
2. Assemble a Display Board and drive it with a spinning cogwheel.
3. Hold a Display Link and right-click the board to select the destination.
4. Without sneaking, place the link on a free face of the gauge. Open the link, choose **Instrument Reading**, select a row and confirm.

The link refreshes once per second. It follows the selected interval on compatible foundation flow meters. Older meters show the last completed tick with a /t suffix, so a short burst can fall between refreshes. On short rows, Fabric droplets can appear as `dr` with the same count. A power of ten can save space. For example, `1E6 mB` means 1,000,000 mB. A leading `~` marks a rounded number. If even that cannot fit with its sign and unit, `#` signals overflow. Shorten the label or extend the board. If a label leaves fewer than two characters for the reading, the board hides the label. Two dashes mean the reading is unavailable. Keep the gauge, machine and display loaded and within Create’s link range. For a warning lamp, use the alarm output at the gauge.

The Create editions for 1.12.2 and 1.16.5 lack Display Links. Use a comparator or wire a lamp to the gauge there.

![A pump and its delivery meter](docs/workshop-lesson.png)

Mount a Mechanical Processing Meter on a millstone.

Feed one wheat into the powered millstone after the dial warms up. Look for one completed cycle even when several items come out. A Machine Uptime Meter can still read 100% after the millstone runs out of wheat.

## Which instruments fit my factory?

For Forge 1.12.2, see the [Create Legacy guide](platforms/forge-1.12.2/README.md). Its stress gauges attach to a Stressometer, its activity gauge reads any kinetic member and its press uses a 1,280-step scale.

On Forge 1.16.5, all eight kinetic instruments work with Create 0.3.2g. The other seven instruments cover belt throughput, press travel, recipe cycles, fluid storage, pump pressure, pump flow and cargo transfers. Create 6 adds the factory panel, package, boiler and engine instruments.

## Kinetic machinery

**Keep the drive line intact.** For a horizontal shaft running east to west, place the sensor on its north, south, top or bottom face. For a vertical shaft, use any horizontal side. Keep both ends of the shaft clear. Measure a single machine’s demand at that machine and a generator’s output at its source.

### Choosing a gauge

Create’s Speedometer and Stressometer give instant local readings. The following upgrades add readings you can relay to another dial and independent alarm thresholds. On 1.16.5 and newer, use a glass pane on either side of the core and an electron tube directly below it. Complete the top row as shown. [Create Legacy](platforms/forge-1.12.2/README.md) uses different ingredients.

| Upgrade | Core | Top row, left to right | What the output means |
| --- | --- | --- | --- |
| Precision Tachometer | Speedometer | Empty, brass sheet, empty | Signed RPM on the face, magnitude on the comparator. Use a speed threshold to detect overspeed in either direction. |
| Stress Load Gauge | Stressometer | Empty, brass sheet, empty | Comparator strength rises as more capacity is used. Set the alarm to 80% for an early warning. |
| Ten-Second Reserve Gauge | Stressometer | Brass sheet, clock, brass sheet | Comparator strength rises with sustained spare capacity. Use its signal to permit a second machine to start. |
| Overstress Trip Relay | Stressometer | Brass sheet, redstone torch, brass sheet | Comparator strength 15 on overload and 0 otherwise. A fully loaded network still running at exactly 100% has not tripped. |

For example, a 1,000 SU generator normally drives 400 SU of machinery. A press briefly adds 500 SU. When the press stops, the load gauge returns to 400 SU. The reserve gauge continues to show the low point of **100 SU** until that sample leaves the 200-tick window. The comparator stays at 1 before recovering to 9. Check the drive is connected before treating a zero signal as a shortage.

### Kinetic readings

| Instrument | Place against | Reading |
| --- | --- | --- |
| Precision Tachometer | Shaft or kinetic device | Signed Create RPM. The needle and alarm use absolute speed, with a 256 RPM scale. The sign follows Create’s axis convention. |
| Stress Load Gauge | Network member | Network stress demand against generated capacity, in SU. Demand includes the theoretical demand of overstressed machinery. |
| Ten-Second Reserve Gauge | Network member | Minimum spare SU over 200 consecutive ticks, floored at zero. The denominator is the generation at that low point. The newest sample wins a tie. |
| Kinetic Load Meter | Individual machine | The member’s own contribution to network demand, in SU. |
| Overstress Trip Relay | Network member | One when Create marks the member overstressed, zero otherwise. |
| Kinetic Generator Output Meter | Registered kinetic source | Contributed SU at the source’s generated speed. A driven shaft alone is not a generator. |
| Network Activity Gauge | Network member | Number of loaded members registered in the network when the observed shaft turns, zero if stopped. This does not count completed work. |
| Machine Uptime Meter | Kinetic device | Percentage of the last 200 consecutive ticks with nonzero speed. A ten-second warm-up repeats after any gap. A moving machine may still be idle between jobs. |

Stress readings require enabled stress calculations. During a network split or removal, the needles can disappear until Create publishes the new membership. Reserve gauges on the same network share one observation window. A new network or a gap in observations requires a fresh ten seconds of loaded ticks. On 1.12.2 the window belongs to the observed Stressometer.

## Production and logistics

| Instrument | Place against | Reading |
| --- | --- | --- |
| Belt Throughput Meter | Belt segment | Items crossing that segment’s midpoint in either direction per 20 ticks. A returning stack crosses again. A stack resting on the belt adds nothing. |
| Press Cycle Gauge | Mechanical Press | Current cycle position on Create’s 240-unit progress scale. The scale advances with speed. Idle reads zero. |
| Mechanical Processing Meter | Mechanical Press, Millstone or Mechanical Mixer | Completed press strokes or successful milling or mixing recipes in the last 20 complete ticks. Mount against the machine itself, above the basin for a mixer. Each cycle counts once regardless of batch size, yield or secondary products. |
| Factory Status Gauge | Factory Gauge | Satisfied active panels over all active panels. Unknown while panels wait for network data. |
| Stock Link Indicator | Factory Gauge | Active panels waiting for the network over all active panels. |
| Package Logistics Meter | Packager | Packages prepared for output per 20 ticks, including queued boxes. Later removal of a queued box adds nothing. |
| Railway Cargo Meter | Stationary Portable Storage Interface | Successful item transfer callbacks per 20 ticks, including both loading and unloading. Works with train carriages and other contraptions. Each operation counts once regardless of stack size. |

Rates use complete server ticks and begin after a warm-up. Two dials on the same segment see the same window. Values are local activity rates. Adding successive meters along one route would count the same cargo at several observation points.

## Water and steam

| Instrument | Place against | Reading |
| --- | --- | --- |
| Fluid Tank Gauge | Ordinary Create Fluid Tank | Craft a base Tank Gauge alone to convert it. Repeat to switch back. Stored volume against controller capacity. Active boilers and creative tanks have no ordinary stored-volume reading. |
| Boiler Water Gauge | Boiler tank | Create’s own peak water supply statistic per tick, based on five-tick samples. It is not an instantaneous transfer count. |
| Boiler Heat Gauge | Boiler tank | Supplied heat score, with passive heat shown as one bar. |
| Boiler Level Gauge | Boiler tank | Lowest of supply, water and size levels. A passive boiler can show one bar with reduced efficiency. |
| Engine Efficiency Meter | Boiler tank with engines, Steam Engine or its powered shaft | Create’s per-engine efficiency percentage, including the passive penalty and sharing between engines. When mounted on the engine, this needs a connected powered shaft. |
| Pump Pressure Gauge | Side of a Mechanical Pump or straight bare copper pipe | Native net outward pressure at the discharge face, accounting for branching. A blocked pipe can have pressure without delivery. |
| Pump Delivery Meter | Side of a Mechanical Pump or straight bare copper pipe | Accepted deliveries per 20 complete ticks from the observed intake to all of its destinations. |

Keep the inlet and outlet open. The flow meter follows the intake path through up to 64 loaded two-port segments. If the path branches upstream, the intake is unloaded or Create has no established flow, the needle disappears. A branch after the sensor can supply several tanks. The dial reports their combined deliveries. To measure a single branch independently, place the foundation Fluid Flow Meter in that branch.

Forge and NeoForge display millibuckets. Fabric uses droplets, with 81 droplets per millibucket. Create simulates boiler levels rather than a physical temperature. Create Fabric build 1744 can add attempted water inserts to the boiler’s native supply score even if a transaction is cancelled. Use the score to assess the boiler’s operating limits. For verified fluid transfers, put a Machinometry Fluid Flow Meter in the fluid route.

## Keep moving parts and controls clear

Use a spare flank of a machine. Keep the area below a press or mixer, the top of the millstone and the belt loading path open. Leave the engine-to-shaft gap clear. A boiler wall is a good alternative to mounting directly on an engine.

For a Factory Gauge, choose an edge so every slot stays clickable. Keep the Packager rear against its inventory and leave its working front open. A stationary Portable Storage Interface needs a clear docking gap. In alarm settings, deselect the output side facing the machine to prevent unwanted packaging or an interrupted transfer.

If every side is in use, choose a separate panel within eight blocks. Right-click air with the Gauge Configurator and choose **Link machine**. Crouch-use the machine with the tool, then use it normally on the panel within 30 seconds.

## Troubleshooting

- A missing needle means the reading is unavailable. Check orientation, chunk loading, machine type and network membership.
- A water gauge needs a boiler with a connected engine or whistle. Use the Fluid Tank Gauge for a normal tank.
- If a busy belt reads zero, check whether stacks enter or leave before reaching the selected midpoint.
- If speed is zero while demand remains high, check the Overstress Trip Relay and restore sufficient generating capacity.
