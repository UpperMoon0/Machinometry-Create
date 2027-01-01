package com.nstut.machinometry.create;

import com.melonstudios.createapi.kinetic.IKineticTileEntity;
import com.melonstudios.createlegacy.tileentity.TileEntityBeltLegacy;
import com.melonstudios.createlegacy.tileentity.TileEntityPress;
import com.melonstudios.createlegacy.tileentity.TileEntityStressometer;
import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.MeasurementProfile;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Reading;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import static com.nstut.machinometry.api.Reading.unavailable;

enum Dial {
    NETWORK_ACTIVITY_GAUGE("members", 64,
            new MeasurementProfile("clamp", "network", "count", "none", 0, false)),
    PRECISION_TACHOMETER("RPM", 256,
            new MeasurementProfile("clamp", "machine", "rotation", "signed", 0, false)),
    MACHINE_UPTIME_METER("%", 100,
            new MeasurementProfile("clamp", "machine", "level", "none", 200, false)),
    GENERATOR_OUTPUT_METER("SU", 16384,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    KINETIC_LOAD_METER("SU", 1024,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    STRESS_LOAD_GAUGE("SU", 16384,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    STRESS_CAPACITY_GAUGE("SU", 16384,
            new MeasurementProfile("panel", "network", "level", "none", 200, false)),
    OVERSTRESS_INDICATOR("", 1,
            new MeasurementProfile("panel", "network", "binary", "none", 0, false)),
    BELT_THROUGHPUT_METER("items/s", 64,
            new MeasurementProfile("panel", "boundary", "rate", "none", 20, false)),
    PRESS_CYCLE_GAUGE("steps", 1280,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    MECHANICAL_PROCESSING_METER("cycles/s", 4,
            new MeasurementProfile("panel", "machine", "rate", "none", 20, false));

    static final String MOD = "machinometry_create";
    private static final Map<TileEntity, DutyCycle> uptime = new WeakHashMap<>();
    private static final Map<TileEntity, LegacyBelt> belts = new WeakHashMap<>();
    private static final Map<TileEntity, PressWindow> presses = new WeakHashMap<>();
    private static final Reading[] percent = new Reading[201];
    static {
        for (int i = 0; i < percent.length; i++) percent[i] = Reading.of(i / 2.0);
    }

    // NetworkContext.phase3 writes both snapshots, even during overload. The
    // other logger (Speedometer) discards them. Never run network discovery.
    private static final Field demand = snapshot("lastSU");
    private static final Field capacity = snapshot("lastMaxSU");
    private final Instrument instrument;

    private static Field snapshot(String name) {
        try {
            Field field = TileEntityStressometer.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | SecurityException ex) {
            return null;
        }
    }

    Dial(String unit, int scale, MeasurementProfile profile) {
        instrument = new Instrument(MOD + ":" + path(), unit, BigDecimal.valueOf(scale));
        profile.register(instrument);
        com.nstut.machinometry.api.Housing.register(instrument, HousingModels.boxes(instrument.id()));
    }

    String path() { return name().toLowerCase(Locale.ROOT); }

    ProbeBlock create() {
        int interval = this == MACHINE_UPTIME_METER || this == STRESS_CAPACITY_GAUGE
                || this == PRESS_CYCLE_GAUGE || this == OVERSTRESS_INDICATOR
                || this == BELT_THROUGHPUT_METER || this == MECHANICAL_PROCESSING_METER ? 1 : 10;
        if (this == PRECISION_TACHOMETER || this == NETWORK_ACTIVITY_GAUGE || this == MACHINE_UPTIME_METER)
            return new ShaftMount(instrument, (world, pos, side) -> sample(world, world.getTileEntity(pos)), interval);
        return new GoggleProbe(instrument, (world, pos, side) -> sample(world, world.getTileEntity(pos)), interval) {
            public boolean acceptsTarget(WorldServer server, net.minecraft.util.math.BlockPos pos, net.minecraft.util.EnumFacing side) {
                TileEntity tile = server.getTileEntity(pos);
                if (!(tile instanceof IKineticTileEntity)) return false;
                switch (Dial.this) {
                    case BELT_THROUGHPUT_METER: return tile instanceof TileEntityBeltLegacy;
                    case PRESS_CYCLE_GAUGE: return tile instanceof TileEntityPress;
                    case MECHANICAL_PROCESSING_METER:
                        return tile instanceof TileEntityPress || tile instanceof MillstoneEvents.Instrumented;
                    case GENERATOR_OUTPUT_METER: return ((IKineticTileEntity) tile).generatedSUMarkiplier() > 0;
                    case KINETIC_LOAD_METER: return true;
                    default: return tile instanceof TileEntityStressometer;
                }
            }
        };
    }

    Reading sample(WorldServer world, TileEntity tile) {
        if (!(tile instanceof IKineticTileEntity) || tile.isInvalid()) return unavailable();
        IKineticTileEntity member = (IKineticTileEntity) tile;
        switch (this) {
            case NETWORK_ACTIVITY_GAUGE:
                return Activity.sample(tile, world.getTotalWorldTime(), member.speed() != 0);
            case PRECISION_TACHOMETER:
                return Reading.of(member.speed());
            case MACHINE_UPTIME_METER:
                int active = uptime.computeIfAbsent(tile, k -> new DutyCycle())
                        .sample(world.getTotalWorldTime(), member.speed() != 0);
                return active < 0 ? Reading.warmingUp() : percent[active];
            case GENERATOR_OUTPUT_METER:
                // Furnace engines inspect neighbouring blocks. Skip chunk boundaries
                // when the complete source neighbourhood is unavailable.
                if (!world.isAreaLoaded(tile.getPos(), 4)) return unavailable();
                float rpm = member.generatedRPM();
                return rpm == 0 ? unavailable() : Reading.of(Math.abs(rpm) * member.generatedSUMarkiplier());
            case KINETIC_LOAD_METER:
                return Reading.of(Math.abs(member.speed()) * member.consumedStressMarkiplier());
            case BELT_THROUGHPUT_METER:
                if (!(tile instanceof TileEntityBeltLegacy)) return unavailable();
                return belts.computeIfAbsent(tile, k -> new LegacyBelt()).sample(world, (TileEntityBeltLegacy) tile);
            case PRESS_CYCLE_GAUGE:
                return tile instanceof TileEntityPress ? Reading.of(((TileEntityPress) tile).getProgress()) : unavailable();
            case MECHANICAL_PROCESSING_METER:
                if (tile instanceof MillstoneEvents.Instrumented) {
                    int rate = MillstoneEvents.sample(tile, world.getTotalWorldTime());
                    return rate < 0 ? Reading.warmingUp() : Reading.of(rate);
                }
                if (!(tile instanceof TileEntityPress)) return unavailable();
                int cycles = presses.computeIfAbsent(tile, k -> new PressWindow())
                        .sample(world.getTotalWorldTime(), ((TileEntityPress) tile).getProgress());
                return cycles < 0 ? Reading.warmingUp() : Reading.of(cycles);
            default:
                return stress(tile);
        }
    }

    private Reading stress(TileEntity tile) {
        if (!(tile instanceof TileEntityStressometer) || demand == null || capacity == null) return unavailable();
        try {
            float used = demand.getFloat(tile), generated = capacity.getFloat(tile);
            if (this == OVERSTRESS_INDICATOR) return Reading.of(used > generated ? 1 : 0);
            if (this == STRESS_LOAD_GAUGE) return Reading.of(used, generated);
            // Legacy publishes a local Stressometer snapshot without a persistent network handle.
            return ReserveWindow.observe(tile, tile.getWorld().getTotalWorldTime(), used, generated);
        } catch (IllegalAccessException ex) {
            return unavailable();
        }
    }

    static {
        com.nstut.machinometry.api.History.Metric.REVERSALS.register("machinometry_create",
                "precision_tachometer");
        com.nstut.machinometry.api.History.Metric.RESERVE.register("machinometry_create",
                "stress_load_gauge");
        com.nstut.machinometry.api.History.Metric.RISE.register("machinometry_create",
                "kinetic_load_meter");
        com.nstut.machinometry.api.History.Metric.TRIPS.register("machinometry_create",
                "overstress_indicator");
        com.nstut.machinometry.api.History.Metric.LOSS.register("machinometry_create",
                "generator_output_meter", "network_activity_gauge", "boiler_level_gauge", "engine_efficiency_meter");
        com.nstut.machinometry.api.History.Metric.IDLE.register("machinometry_create",
                "belt_throughput_meter", "pump_flow_meter");
        com.nstut.machinometry.api.History.Metric.STABLE.register("machinometry_create",
                "press_cycle_gauge");
        com.nstut.machinometry.api.History.Metric.VELOCITY.register("machinometry_create",
                "boiler_water_gauge");
        com.nstut.machinometry.api.History.Metric.PEAK.register("machinometry_create",
                "boiler_heat_gauge");
        com.nstut.machinometry.api.History.Metric.LOW.register("machinometry_create",
                "factory_status_gauge");
        com.nstut.machinometry.api.History.Metric.ACTIVE.register("machinometry_create",
                "stock_link_indicator");
    }
}
