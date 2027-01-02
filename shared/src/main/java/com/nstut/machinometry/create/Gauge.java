package com.nstut.machinometry.create;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.MeasurementProfile;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.create.mixin.KineticSnapshot;
import com.nstut.machinometry.create.mixin.NetworkIndex;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.actors.psi.PortableItemInterfaceBlockEntity;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.CreativeFluidTankBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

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
    PRESS_CYCLE_GAUGE("ticks", PressingBehaviour.CYCLE,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    MECHANICAL_PROCESSING_METER("cycles/s", 4,
            new MeasurementProfile("panel", "machine", "rate", "none", 20, false)),
    PUMP_FLOW_METER(MachinometryCreate.VOLUME + "/s", 2000 * MachinometryCreate.UNITS,
            new MeasurementProfile("clamp", "boundary", "rate", "output", 20, false)),
    PUMP_PRESSURE_GAUGE("pressure", 256,
            new MeasurementProfile("clamp", "machine", "level", "none", 0, false)),
    FLUID_TANK_GAUGE(MachinometryCreate.VOLUME, 8000 * MachinometryCreate.UNITS,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    BOILER_WATER_GAUGE(MachinometryCreate.VOLUME + "/t", 180 * MachinometryCreate.UNITS,
            new MeasurementProfile("panel", "multiblock", "rate", "none", 0, false)),
    BOILER_HEAT_GAUGE("heat", 18,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    BOILER_LEVEL_GAUGE("levels", 18,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    ENGINE_EFFICIENCY_METER("%", 100,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    FACTORY_STATUS_GAUGE("satisfied", 4,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    STOCK_LINK_INDICATOR("waiting", 4,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    PACKAGE_LOGISTICS_METER("boxes/s", 4,
            new MeasurementProfile("panel", "machine", "rate", "none", 20, false)),
    RAILWAY_CARGO_METER("ops/s", 20,
            new MeasurementProfile("panel", "machine", "rate", "none", 20, false)),
    MACHINE_UPTIME_METER("%", 100,
            new MeasurementProfile("clamp", "machine", "level", "none", 200, false));

    private static final Map<KineticBlockEntity, DutyCycle> uptime = new WeakHashMap<>();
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
                ServerLevel.class, FluidTankBlockEntity.class, this::ordinaryTank, this::sample);
        return GaugeMount.create(this, (level, pos, side) -> sample(level, level.getBlockEntity(pos)),
                this == MACHINE_UPTIME_METER || this == STRESS_CAPACITY_GAUGE
                || this == PRESS_CYCLE_GAUGE || this == OVERSTRESS_INDICATOR ? 1 : 10);
    }

    boolean accepts(ServerLevel level, BlockEntity target) {
        if (target == null || target.isRemoved() || target instanceof CreativeFluidTankBlockEntity) return false;
        switch (this) {
            case GENERATOR_OUTPUT_METER:
                // The ordinary bearing shares the windmill's generating base but only consumes rotation.
                return target instanceof GeneratingKineticBlockEntity
                        && !AllBlocks.MECHANICAL_BEARING.has(target.getBlockState());
            case PUMP_FLOW_METER:
            case PUMP_PRESSURE_GAUGE:
                return PumpDelivery.accepts(level, target);
            case BELT_THROUGHPUT_METER: return target instanceof BeltBlockEntity;
            case PRESS_CYCLE_GAUGE: return target instanceof MechanicalPressBlockEntity;
            case MECHANICAL_PROCESSING_METER:
                return target instanceof MechanicalPressBlockEntity || target instanceof MechanicalMixerBlockEntity
                        || target instanceof MillstoneBlockEntity;
            case RAILWAY_CARGO_METER: return target instanceof PortableItemInterfaceBlockEntity;
            case PACKAGE_LOGISTICS_METER: return target.getClass() == PackagerBlockEntity.class;
            case FACTORY_STATUS_GAUGE:
            case STOCK_LINK_INDICATOR: return target instanceof FactoryPanelBlockEntity;
            case ENGINE_EFFICIENCY_METER:
                return target instanceof SteamEngineBlockEntity || target instanceof PoweredShaftBlockEntity
                        || target instanceof FluidTankBlockEntity;
            case BOILER_WATER_GAUGE:
            case BOILER_HEAT_GAUGE:
            case BOILER_LEVEL_GAUGE:
            case FLUID_TANK_GAUGE: return target instanceof FluidTankBlockEntity;
            default: return target instanceof KineticBlockEntity;
        }
    }

    Reading sample(ServerLevel level, BlockEntity target) {
        if (target == null || target.isRemoved()) return unavailable();
        return switch (this) {
            case MACHINE_UPTIME_METER -> {
                if (!(target instanceof KineticBlockEntity machine)) yield unavailable();
                int active = uptime.computeIfAbsent(machine, key -> new DutyCycle())
                        .sample(level.getGameTime(), machine.getSpeed() != 0);
                yield active < 0 ? Reading.warmingUp() : percentages[active];
            }
            case BELT_THROUGHPUT_METER -> {
                if (!(target instanceof BeltBlockEntity belt) || !level.hasChunkAt(belt.getController()))
                    yield unavailable();
                var controller = belt.getControllerBE();
                yield controller != null && !controller.isRemoved() && controller.isController()
                        && belt.index >= 0 && belt.index < controller.beltLength
                        ? Observations.rate(controller, belt.index) : unavailable();
            }
            case PACKAGE_LOGISTICS_METER -> target.getClass() == PackagerBlockEntity.class
                    ? Observations.rate(target, 0) : unavailable();
            case RAILWAY_CARGO_METER -> target instanceof PortableItemInterfaceBlockEntity
                    ? Observations.rate(target, 0) : unavailable();
            case MECHANICAL_PROCESSING_METER -> (target instanceof MechanicalPressBlockEntity
                    || target instanceof MechanicalMixerBlockEntity || target instanceof MillstoneBlockEntity)
                    ? Observations.rate(target, 0) : unavailable();
            case PRESS_CYCLE_GAUGE -> {
                if (!(target instanceof MechanicalPressBlockEntity press)) yield unavailable();
                var cycle = press.getPressingBehaviour();
                yield Reading.of(cycle.running ? Math.min(cycle.runningTicks, PressingBehaviour.CYCLE) : 0);
            }
            case PUMP_FLOW_METER -> PumpDelivery.rate(level, target);
            case PUMP_PRESSURE_GAUGE -> PumpDelivery.pressure(level, target);
            case FACTORY_STATUS_GAUGE, STOCK_LINK_INDICATOR ->
                    target instanceof FactoryPanelBlockEntity panel ? factory(panel) : unavailable();
            case ENGINE_EFFICIENCY_METER -> {
                if (target instanceof SteamEngineBlockEntity source) {
                    var pos = source.getBlockPos();
                    var drive = SteamEngineBlock.getShaftPos(source.getBlockState(), pos);
                    if (!level.hasChunkAt(drive) || !(level.getBlockEntity(drive) instanceof PoweredShaftBlockEntity shaft)
                            || shaft.isRemoved() || !shaft.isPoweredBy(pos)) yield unavailable();
                    yield Reading.of(shaft.engineEfficiency * 100f);
                }
                if (target instanceof PoweredShaftBlockEntity shaft) {
                    if (shaft.enginePos == null) yield unavailable();
                    // Create stores the shaft-minus-engine offset, not an absolute position.
                    var engine = shaft.getBlockPos().subtract(shaft.enginePos);
                    if (!level.hasChunkAt(engine) || !(level.getBlockEntity(engine) instanceof SteamEngineBlockEntity source)
                            || source.isRemoved() || !SteamEngineBlock.getShaftPos(source.getBlockState(), engine)
                                    .equals(shaft.getBlockPos())) yield unavailable();
                    yield Reading.of(shaft.engineEfficiency * 100f);
                }
                yield target instanceof FluidTankBlockEntity tank ? tank(level, tank) : unavailable();
            }
            case FLUID_TANK_GAUGE, BOILER_HEAT_GAUGE, BOILER_WATER_GAUGE, BOILER_LEVEL_GAUGE -> target instanceof FluidTankBlockEntity tank
                    ? tank(level, tank) : unavailable();
            default -> target instanceof KineticBlockEntity member ? kinetics(member) : unavailable();
        };
    }

    private Reading kinetics(KineticBlockEntity member) {
        if (this == PRECISION_TACHOMETER) return Reading.of(member.getSpeed());
        if (!member.hasNetwork() || member.networkDirty) return unavailable();
        Map<Long, KineticNetwork> space = NetworkIndex.machinometry$networks().get(member.getLevel());
        KineticNetwork network = space == null ? null : space.get(member.network);
        if (network == null || !network.members.containsKey(member)) return unavailable();
        if (this == NETWORK_ACTIVITY_GAUGE) return Reading.of(member.getSpeed() == 0 ? 0 : network.members.size());
        if (!IRotate.StressImpact.isEnabled()) return unavailable();
        KineticSnapshot state = (KineticSnapshot) member;
        return switch (this) {
            case STRESS_LOAD_GAUGE -> Reading.of(state.machinometry$stress(), state.machinometry$capacity());
            case STRESS_CAPACITY_GAUGE -> ReserveWindow.observe(network, member.getLevel().getGameTime(),
                    state.machinometry$stress(), state.machinometry$capacity());
            case KINETIC_LOAD_METER -> Reading.of(network.getActualStressOf(member));
            case OVERSTRESS_INDICATOR -> Reading.of(member.isOverStressed() ? 1 : 0);
            case GENERATOR_OUTPUT_METER -> network.sources.containsKey(member)
                    ? Reading.of(network.getActualCapacityOf(member)) : unavailable();
            default -> unavailable();
        };
    }

    private boolean ordinaryTank(ServerLevel level, FluidTankBlockEntity part) {
        if (part.isRemoved() || part.getController() == null || !level.hasChunkAt(part.getController())) return false;
        var root = part.getControllerBE();
        return root != null && root.isController() && !root.isRemoved()
                && !(root instanceof CreativeFluidTankBlockEntity) && !root.boiler.isActive();
    }

    private Reading tank(ServerLevel level, FluidTankBlockEntity part) {
        if (part.getController() == null) return unavailable();
        if (!level.hasChunkAt(part.getController())) return unavailable();
        var controller = part.getControllerBE();
        if (controller == null || controller.isRemoved() || !controller.isController()
                || controller instanceof CreativeFluidTankBlockEntity) return unavailable();
        BoilerData boiler = controller.boiler;
        if (this == FLUID_TANK_GAUGE) {
            var storage = controller.getTankInventory();
            return boiler.isActive() || storage.getCapacity() <= 0 ? unavailable()
                    : Reading.of(storage.getFluidAmount(), storage.getCapacity());
        }
        if (!boiler.isActive()) return unavailable();
        int size = controller.getTotalTankSize();
        int sizeLimit = boiler.getMaxHeatLevelForBoilerSize(size);
        int waterLimit = boiler.getMaxHeatLevelForWaterSupply();
        int heat = boiler.passiveHeat ? 1 : boiler.activeHeat;
        int actual = Math.min(heat, Math.min(sizeLimit, waterLimit));
        return switch (this) {
            case BOILER_HEAT_GAUGE -> Reading.of(heat);
            case BOILER_WATER_GAUGE -> Reading.of(boiler.waterSupply);
            case BOILER_LEVEL_GAUGE -> Reading.of(actual);
            case ENGINE_EFFICIENCY_METER -> boiler.attachedEngines > 0
                    ? Reading.of(boiler.getEngineEfficiency(size) * 100f) : unavailable();
            default -> unavailable();
        };
    }

    private Reading factory(FactoryPanelBlockEntity board) {
        int active = 0, satisfied = 0, waiting = 0;
        for (var panel : board.panels.values()) {
            if (!panel.isActive()) continue;
            active++;
            if (panel.waitingForNetwork) waiting++;
            if (panel.satisfied) satisfied++;
        }
        if (active == 0) return unavailable();
        if (this == STOCK_LINK_INDICATOR) return Reading.of(waiting, active);
        return waiting > 0 ? unavailable() : Reading.of(satisfied, active);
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
