# Reading the instruments

In local mode the sensor is directly behind the face. The dial marks zero, midpoint and full scale. Gauges with a variable capacity show percentages. Fluid dials use millibuckets on Forge and NeoForge and droplets on Fabric. Half scale gives comparator strength 7, and full scale gives 15. Higher readings remain visible numerically. The default alarm trips at 100%. Sneak and use to cycle through disabled and 10% steps. The setting belongs to that instrument and survives a world save. The recent average covers up to 60 available samples, taken every ten game ticks (every tick for machine uptime).

## Watching a production line from a control room

On 1.16.5 and newer, hold the Ponder key over any dial from this add-on in your inventory. **Linking a remote panel** demonstrates the steps with two Precision Tachometers. The same method works for pairs of other matching instruments.

![A Create Ponder demonstration showing where to mount a matching remote dial](docs/ponder.png)

Place a Mechanical Processing Meter against a millstone. Place a second Mechanical Processing Meter on the control panel within 64 blocks. Use a compass on the first meter, then on the second within 1,200 game ticks. Both meters need to be loaded in the same dimension. The control panel can run its own warning lamp and comparator. Use the compass on the panel again to return it to local sampling.

For a quick check, feed one wheat into the powered millstone after the dial warms up. Both dials should briefly show one completed cycle, even when several items come out. A nearby Machine Uptime Meter can still read 100% after the millstone runs out of wheat. Check that the shaft keeps turning before looking for an interruption in the wheat supply.

## Which instruments fit my factory?

For Forge 1.12.2, see the [Create Legacy guide](platforms/forge-1.12.2/README.md). Its stress gauges attach to a Stressometer, its activity gauge reads any kinetic member and its press uses a 1,280-step scale.

On Forge 1.16.5, all eight kinetic instruments work with Create 0.3.2g. The other seven instruments cover belt throughput, press travel, recipe cycles, fluid storage, pump pressure, pump flow and cargo transfers. Create 6 adds the factory panel, package, boiler and engine instruments.

## Kinetic machinery

| Instrument | Place against | Reading |
| --- | --- | --- |
| Precision Tachometer | Shaft or kinetic device | Signed Create RPM. The needle and alarm use absolute speed, with a 256 RPM scale. The sign follows Create’s axis convention. |
| Stress Load Gauge | Network member | Network stress demand against generated capacity, in SU. Demand includes the theoretical demand of overstressed machinery. |
| Stress Capacity Gauge | Network member | Spare SU, floored at zero, against total generated SU. |
| Kinetic Load Meter | Individual machine | The member’s own contribution to network demand, in SU. |
| Overstress Indicator | Network member | One when Create marks the member overstressed, zero otherwise. |
| Generator Output Meter | Registered kinetic source | Contributed SU at the source’s generated speed. A driven shaft alone is not a generator. |
| Network Activity Gauge | Network member | Number of loaded members registered in the network when the observed shaft turns, zero if stopped. This does not count completed work. |
| Machine Uptime Meter | Kinetic device | Percentage of the last 200 consecutive ticks with nonzero speed. A ten-second warm-up repeats after any gap. A moving machine may still be idle between jobs. |

Stress readings require enabled stress calculations. During a network split or removal, unavailable readings can occur until Create publishes the new membership. For example, set a Stress Load Gauge to 80% to warn before extra machinery overloads the network. Use the Overstress Indicator when you need the actual trip condition.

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
| Fluid Tank Gauge | Ordinary Create Fluid Tank | Stored volume against controller capacity. Active boilers and creative tanks have no ordinary stored-volume reading. |
| Boiler Water Gauge | Boiler tank | Create’s own peak water supply statistic per tick, based on five-tick samples. It is not an instantaneous transfer count. |
| Boiler Heat Gauge | Boiler tank | Supplied heat score, with passive heat shown as one bar. |
| Boiler Level Gauge | Boiler tank | Lowest of supply, water and size levels. A passive boiler can show one bar with reduced efficiency. |
| Engine Efficiency Meter | Boiler tank with engines, Steam Engine or its powered shaft | Create’s per-engine efficiency percentage, including the passive penalty and sharing between engines. When mounted on the engine, this needs a connected powered shaft. |
| Pump Pressure Gauge | Mechanical Pump | Create pressure at the pump before branch splitting, equal to absolute speed. A blocked pipe can have pressure without any flow. |
| Pump Flow Meter | Mechanical Pump at a source endpoint | Accepted deliveries per 20 ticks across all destinations of the pump’s own source network. Mount the pump directly on the supplying tank. Intermediate pumps, missing flows and disconnected intakes show no reading. |

Forge and NeoForge display millibuckets. Fabric uses droplets, with 81 droplets per millibucket. Create simulates boiler levels rather than a physical temperature. Create Fabric build 1744 can add attempted water inserts to the boiler’s native supply score even if a transaction is cancelled. Use the score to assess the boiler’s operating limits. For verified fluid transfers, put a Machinometry Fluid Flow Meter in the fluid route.

## Troubleshooting

- A missing needle means the reading is unavailable. Check orientation, chunk loading, machine type and network membership.
- A water gauge needs a boiler with a connected engine or whistle. Use the Fluid Tank Gauge for a normal tank.
- If a busy belt reads zero, check whether stacks enter or leave before reaching the selected midpoint.
- If speed is zero while demand remains high, check the Overstress Indicator and restore sufficient generating capacity.
