package com.nstut.machinometry.create;

import java.math.BigDecimal;
import java.util.Locale;
import com.simibubi.create.content.contraptions.components.actors.PortableItemInterfaceTileEntity;
import java.util.Map;
import java.util.WeakHashMap;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.MeasurementProfile;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.create.mixin.KineticSnapshot;
import com.nstut.machinometry.create.mixin.NetworkIndex;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.KineticNetwork;
import com.simibubi.create.content.contraptions.base.GeneratingKineticTileEntity;
import com.simibubi.create.content.contraptions.base.IRotate;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import com.simibubi.create.content.contraptions.relays.belt.BeltTileEntity;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import com.simibubi.create.content.contraptions.components.mixer.MechanicalMixerTileEntity;
import com.simibubi.create.content.contraptions.components.press.MechanicalPressTileEntity;
import com.simibubi.create.content.contraptions.fluids.tank.CreativeFluidTankTileEntity;
import com.simibubi.create.content.contraptions.fluids.tank.FluidTankTileEntity;
import com.simibubi.create.content.contraptions.components.flywheel.FlywheelBlock;
import com.simibubi.create.content.contraptions.components.flywheel.FlywheelTileEntity;
import com.simibubi.create.content.contraptions.components.flywheel.engine.EngineBlock;
import com.simibubi.create.content.contraptions.components.flywheel.engine.FurnaceEngineTileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.tileentity.TileEntity;

import static com.nstut.machinometry.api.Reading.unavailable;

public enum Gauge {
    PRECISION_TACHOMETER("RPM", 256,
            new MeasurementProfile("clamp", "machine", "rotation", "signed", 0, false)),
    STRESS_LOAD_GAUGE("SU", 16384,
            new MeasurementProfile("clamp", "network", "level", "none", 0, false)),
    STRESS_CAPACITY_GAUGE("SU", 16384,
            new MeasurementProfile("clamp", "network", "level", "none", 200, false)),
    KINETIC_LOAD_METER("SU", 1024,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    OVERSTRESS_INDICATOR("", 1,
            new MeasurementProfile("clamp", "network", "binary", "none", 0, false)),
    GENERATOR_OUTPUT_METER("SU", 16384,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    NETWORK_ACTIVITY_GAUGE("members", 64,
            new MeasurementProfile("clamp", "network", "count", "none", 0, false)),
    BELT_THROUGHPUT_METER("items/s", 64,
            new MeasurementProfile("clamp", "boundary", "rate", "none", 20, false)),
    RAILWAY_CARGO_METER("ops/s", 20,
            new MeasurementProfile("panel", "machine", "rate", "none", 20, false)),
    PRESS_CYCLE_GAUGE("ticks", 240,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    MECHANICAL_PROCESSING_METER("cycles/s", 4,
            new MeasurementProfile("panel", "machine", "rate", "none", 20, false)),
    PUMP_FLOW_METER("mB/s", 2000,
            new MeasurementProfile("clamp", "boundary", "rate", "output", 20, false)),
    PUMP_PRESSURE_GAUGE("pressure", 256,
            new MeasurementProfile("clamp", "machine", "level", "none", 0, false)),
    FLUID_TANK_GAUGE("mB", 8000,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    MACHINE_UPTIME_METER("%", 100,
            new MeasurementProfile("clamp", "machine", "level", "none", 200, false));

    private static final Map<KineticTileEntity, DutyCycle> uptime = new WeakHashMap<>();
    private static final Reading[] percentages = new Reading[201];
    static {
        for (int i = 0; i <= 200; i++) percentages[i] = Reading.of(i / 2.0);
    }

    static final String ID = "machinometry_create";
    final String path = name().toLowerCase(Locale.ROOT);
    final Instrument instrument;

    Gauge(String unit, int scale, MeasurementProfile profile) {
        instrument = new Instrument(ID + ":" + path, unit, BigDecimal.valueOf(scale));
        profile.register(instrument);
        com.nstut.machinometry.api.Housing.register(instrument, HousingModels.boxes(instrument.id()));
    }

    ProbeBlock block() {
        if (this == FLUID_TANK_GAUGE) com.nstut.machinometry.api.TankAdapters.register(
                ServerWorld.class, FluidTankTileEntity.class, this::accepts, this::sample);
        return GaugeMount.create(this, (level, pos, side) -> sample(level, level.getBlockEntity(pos)),
                this == MACHINE_UPTIME_METER || this == STRESS_CAPACITY_GAUGE
                || this == PRESS_CYCLE_GAUGE || this == OVERSTRESS_INDICATOR ? 1 : 10);
    }

    boolean accepts(ServerWorld level, TileEntity target) {
        if (target == null || target.isRemoved()) return false;
        switch (this) {
            case GENERATOR_OUTPUT_METER:
                // The ordinary bearing shares the windmill's generating base but only consumes rotation.
                return target instanceof FurnaceEngineTileEntity || (target instanceof GeneratingKineticTileEntity
                        && !AllBlocks.MECHANICAL_BEARING.has(target.getBlockState()));
            case PUMP_FLOW_METER:
            case PUMP_PRESSURE_GAUGE:
                return PumpDelivery.accepts(level, target);
            case BELT_THROUGHPUT_METER: return target instanceof BeltTileEntity;
            case PRESS_CYCLE_GAUGE: return target instanceof MechanicalPressTileEntity;
            case MECHANICAL_PROCESSING_METER:
                return target instanceof MechanicalPressTileEntity || target instanceof MechanicalMixerTileEntity
                        || target instanceof MillstoneTileEntity;
            case RAILWAY_CARGO_METER: return target instanceof PortableItemInterfaceTileEntity;
            case FLUID_TANK_GAUGE: return ordinaryTank(level, target) != null;
            default: return target instanceof KineticTileEntity || target instanceof FurnaceEngineTileEntity;
        }
    }

    private static FluidTankTileEntity ordinaryTank(ServerWorld level, TileEntity target) {
        if (!(target instanceof FluidTankTileEntity) || target instanceof CreativeFluidTankTileEntity) return null;
        FluidTankTileEntity tank = (FluidTankTileEntity) target;
        if (tank.getController() == null || !level.hasChunkAt(tank.getController())) return null;
        FluidTankTileEntity root = tank.getControllerTE();
        return root == null || root.isRemoved() || !root.isController()
                || root instanceof CreativeFluidTankTileEntity ? null : root;
    }

    Reading sample(ServerWorld level, TileEntity target) {
        if (target == null || target.isRemoved()) return unavailable();
        if (this == PUMP_FLOW_METER) return PumpDelivery.rate(level, target);
        if (this == PUMP_PRESSURE_GAUGE) return PumpDelivery.pressure(level, target);
        if (this == RAILWAY_CARGO_METER)
            return target instanceof PortableItemInterfaceTileEntity ? Observations.rate(target, 0) : unavailable();
        if (this == FLUID_TANK_GAUGE) {
            FluidTankTileEntity root = ordinaryTank(level, target);
            if (root == null) return unavailable();
            return Reading.of(root.getTankInventory().getFluidAmount(), root.getTankInventory().getCapacity());
        }
        if (target instanceof FurnaceEngineTileEntity) {
            // EngineTileEntity.attachWheel places the driven generator two blocks out.
            // The engine's requested speed is not the wheel's actual speed during the
            // stopping cooldown. Only follow an existing connection back to this engine.
            Direction facing = target.getBlockState().getValue(EngineBlock.FACING);
            BlockPos wheel = target.getBlockPos().relative(facing, 2);
            if (!level.hasChunkAt(wheel)) return unavailable();
            target = level.getBlockEntity(wheel);
            if (!(target instanceof FlywheelTileEntity) || target.isRemoved()
                    || FlywheelBlock.getConnection(target.getBlockState()) != facing.getOpposite())
                return unavailable();
        }
        if (!(target instanceof KineticTileEntity)) return unavailable();
        KineticTileEntity member = (KineticTileEntity) target;
        switch (this) {
            case MACHINE_UPTIME_METER:
                int active = uptime.computeIfAbsent(member, key -> new DutyCycle())
                        .sample(level.getGameTime(), member.getSpeed() != 0);
                return active < 0 ? Reading.warmingUp() : percentages[active];
            case BELT_THROUGHPUT_METER:
                if (!(member instanceof BeltTileEntity)) return unavailable();
                BeltTileEntity belt = (BeltTileEntity) member;
                if (belt.getController() == null || !level.hasChunkAt(belt.getController())) return unavailable();
                BeltTileEntity controller = belt.getControllerTE();
                return controller != null && !controller.isRemoved() && controller.isController()
                        && belt.index >= 0 && belt.index < controller.beltLength
                        ? Observations.rate(controller, belt.index) : unavailable();
            case MECHANICAL_PROCESSING_METER:
                return (member instanceof MechanicalPressTileEntity
                    || member instanceof MechanicalMixerTileEntity || member instanceof MillstoneTileEntity) ? Observations.rate(member, 0) : unavailable();
            case PRESS_CYCLE_GAUGE:
                if (!(member instanceof MechanicalPressTileEntity)) return unavailable();
                MechanicalPressTileEntity press = (MechanicalPressTileEntity) member;
                return Reading.of(press.running ? Math.min(Math.abs(press.runningTicks), 240) : 0);
            default: return kinetics(member);
        }
    }

    private Reading kinetics(KineticTileEntity member) {
        if (this == PRECISION_TACHOMETER) return Reading.of(member.getSpeed());
        if (!member.hasNetwork() || member.networkDirty) return unavailable();
        Map<Long, KineticNetwork> space = NetworkIndex.machinometry$networks().get(member.getLevel());
        KineticNetwork network = space == null ? null : space.get(member.network);
        if (network == null || !network.members.containsKey(member)) return unavailable();
        if (this == NETWORK_ACTIVITY_GAUGE) return Reading.of(member.getSpeed() == 0 ? 0 : network.members.size());
        if (!IRotate.StressImpact.isEnabled()) return unavailable();
        KineticSnapshot state = (KineticSnapshot) member;
        switch (this) {
            case STRESS_LOAD_GAUGE: return Reading.of(state.machinometry$stress(), state.machinometry$capacity());
            case STRESS_CAPACITY_GAUGE: return ReserveWindow.observe(network, member.getLevel().getGameTime(),
                    state.machinometry$stress(), state.machinometry$capacity());
            case KINETIC_LOAD_METER: return Reading.of(network.getActualStressOf(member));
            case OVERSTRESS_INDICATOR: return Reading.of(member.isOverStressed() ? 1 : 0);
            case GENERATOR_OUTPUT_METER: return network.sources.containsKey(member)
                    ? Reading.of(network.getActualCapacityOf(member)) : unavailable();
            default: return unavailable();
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
