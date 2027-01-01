"""Generate recipes and language data. Use the foundation workshop for models."""
import gzip
import json
import re
import struct
from pathlib import Path
from mode_recipes import apply_cycles
from mounts import MOUNTS, PIPES, SHAFTS


ROOT = Path(__file__).resolve().parent.parent
MOD = 'machinometry_create'
ART = ROOT / 'shared/src/main/resources/assets' / MOD
# Item name, core component, full-scale value, legend, housing type
DIALS = [
    ('precision_tachometer', 'speedometer', 256, 'RPM', 'rotor'),
    ('stress_load_gauge', 'stressometer', 100, 'LOAD %', 'beam'),
    ('stress_capacity_gauge', 'stressometer', 100, 'FREE %', 'beam'),
    ('kinetic_load_meter', 'gearbox', 1024, 'SU', 'beam'),
    ('overstress_indicator', 'stressometer', 100, 'TRIP %', 'lamp'),
    ('generator_output_meter', 'shaft', 16384, 'GEN SU', 'rotor'),
    ('network_activity_gauge', 'cogwheel', 64, 'LINK', 'rotor'),
    ('belt_throughput_meter', 'belt_connector', 64, 'ITEM/S', 'track'),
    ('press_cycle_gauge', 'mechanical_press', 240, 'TICKS', 'beam'),
    ('mechanical_processing_meter', 'depot', 4, 'CYC/S', 'track'),
    ('pump_pressure_gauge', 'mechanical_pump', 256, 'PUMP', 'pipe'),
    ('fluid_tank_gauge', 'fluid_tank', 100, 'TANK %', 'pipe'),
    ('boiler_water_gauge', 'fluid_pipe', 180, 'mB/T', 'pipe'),
    ('boiler_heat_gauge', 'steam_whistle', 18, 'HEAT', 'lamp'),
    ('boiler_level_gauge', 'copper_sheet', 18, 'LEVEL', 'pipe'),
    ('engine_efficiency_meter', 'steam_engine', 100, 'EFF %', 'rotor'),
    ('factory_status_gauge', 'factory_gauge', 100, 'STOCK %', 'lamp'),
    ('stock_link_indicator', 'stock_link', 100, 'WAIT %', 'lamp'),
    ('package_logistics_meter', 'packager', 4, 'BOX/S', 'track'),
    ('railway_cargo_meter', 'portable_storage_interface', 20, 'OPS/S', 'track'),
    ('machine_uptime_meter', 'precision_mechanism', 100, 'DUTY %', 'rotor'),
    ('pump_flow_meter', 'smart_fluid_pipe', 2000, 'mB/S', 'pipe')
]
ORIENTATIONS = {'north': (0, 0), 'east': (0, 90), 'south': (0, 180),
                'west': (0, 270), 'down': (90, 0), 'up': (270, 0)}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(',', ':')) + '\n')


# Capacity-relative instruments show percent. Fluid flows share a physical mB scale
# while the detailed Fabric readout retains native droplets.
def data(path, modern, legacy_ids=None):
    prefix = path / 'data' / MOD
    ids = []
    for name, component, *_ in DIALS:
        if legacy_ids is not None and name not in legacy_ids:
            continue
        key = MOD + ':' + name
        ids.append(key)
        recipe = {'type': 'minecraft:crafting_shaped', 'pattern': [' B ', 'GCG', ' E '],
                  'key': {k: {'item': v} for k, v in dict(B='create:brass_sheet', G='minecraft:glass_pane',
                          C='create:'+component, E='create:electron_tube').items()},
                  'result': {'id' if modern else 'item': key, 'count': 1}}
        # Three independent automation upgrades consume Create's Stressometer.
        top = {'stress_capacity_gauge': 'clock', 'overstress_indicator': 'redstone_torch'}.get(name)
        if top:
            recipe['pattern'][0] = 'BAB'
            recipe['key']['A'] = {'item': 'minecraft:' + top}
        write(prefix / ('recipe' if modern else 'recipes') / (name+'.json'), recipe)
        if legacy_ids is not None:
            continue  # 1.16 uses its own loot tables, tags and recipe discovery.
        write(prefix / ('loot_table' if modern else 'loot_tables') / 'blocks' / (name+'.json'),
              {'type': 'minecraft:block', 'pools': [{'rolls': 1,
               'conditions': [{'condition': 'minecraft:survives_explosion'}],
               'entries': [{'type': 'minecraft:item', 'name': key}]}]})
    if legacy_ids is not None:
        return
    write(prefix / ('advancement' if modern else 'advancements') / 'recipes/instruments.json',
          {'parent': 'minecraft:recipes/root', 'criteria': {'electronics': {
              'trigger': 'minecraft:inventory_changed',
              'conditions': {'items': [{'items': 'create:electron_tube' if modern else ['create:electron_tube']}]}}},
           'requirements': [['electronics']], 'rewards': {'recipes': ids}})
    write(path / 'data/minecraft/tags' / ('block' if modern else 'blocks') / 'mineable/pickaxe.json',
          {'replace': False, 'values': ids})


def structure(instrument, assets, display):
    # Minimal Java structure NBT for the Ponder world.
    def string(s):
        return struct.pack('>H', len(s)) + s.encode()
    def num(i):
        return struct.pack('>i', i)
    def tag(t, key, payload):
        return bytes([t]) + string(key) + payload
    def array(t, key, items):
        return tag(9, key, bytes([t]) + num(len(items)) + b''.join(items))
    def vector(key, xyz):
        return array(3, key, list(map(num, xyz)))
    def state(block, **props):
        result = tag(8, 'Name', string(block))
        if props:
            result += tag(10, 'Properties', b''.join(tag(8, k, string(v)) for k,v in props.items()) + b'\0')
        return result + b'\0'
    def block(pos, idx, nbt=b''):
        return vector('pos', pos) + tag(3, 'state', num(idx)) + nbt + b'\0'
    width = 7
    base = [block((x, 0, z), 0) for x in range(width) for z in range(width)]
    palette = [state('minecraft:polished_andesite')]
    parts = []

    def place(x, block_id, y=2, z=3, nbt=b'', **props):
        palette.append(state('create:' + block_id if ':' not in block_id else block_id, **props))
        parts.append(block((x, y, z), len(palette) - 1, nbt))

    def integer(key, value):
        return tag(3, key, num(value))

    def compound(key, data):
        return tag(10, key, data + b'\0')

    def entity(kind, data):
        return compound('nbt', tag(8, 'id', string('create:' + kind)) + data)

    def controller(x, y, z):
        # Create's NBT reader accepts the compound form on every supported loader.
        return compound('Controller', b''.join(integer(k, v) for k, v in zip('XYZ', (x,y,z))))

    def water_feed():
        place(1, 'fluid_tank', bottom='true', top='true', shape='window')
        place(2, 'mechanical_pump', facing='east')
        place(2, 'cogwheel', z=4, axis='x')
        place(1, 'creative_motor', z=4, facing='east')

    def stock_network(x, z):
        place(x - 1, 'minecraft:barrel', z=z, facing='north')
        place(x, 'packager', z=z, facing='east', linked='true')
        place(x, 'stock_link', y=3, z=z, face='floor', facing='north',
              nbt=entity('packager_link', frequency))
        place(x, 'minecraft:hopper', y=1, z=z, facing='east')
        place(x+1, 'minecraft:barrel', y=1, z=z, facing='north')

    bearing = {'clamp': 'x'} if instrument in MOUNTS | PIPES else {}
    probe = compound('nbt', tag(8, 'id', string('machinometry:probe')))
    place(3, MOD+':'+instrument, z=2, facing='north', powered='false', nbt=probe, **bearing)
    if display:
        # A north-facing row has its controller at the east end. Drive the west
        # tile from underneath, with the motor one block in front of its cog.
        for x in range(3):
            info = integer('Controller', int(x == 2)) + integer('XSize', 3) + integer('YSize', 1)
            for line in (0, 1):
                info += compound('Display'+str(line), tag(8, 'Key', string('Default')))
            place(x, 'display_board', z=2, facing='north', up='false', down='false',
                  nbt=entity('flap_display', info))
        place(0, 'cogwheel', y=1, z=2, axis='z')
        place(0, 'creative_motor', y=1, z=1, facing='south')
        offset = compound('TargetOffset', integer('X', -1) + integer('Y', -1) + integer('Z', 0))
        source = compound('Source', tag(8, 'Id', string(MOD + ':instrument_reading')))
        place(3, 'display_link', y=3, z=2, facing='up', powered='false',
              nbt=entity('display_link', offset + integer('TargetLine', 0) + source))
    frequency = tag(11, 'Freq', num(4) + b''.join(map(num, (0, 0, 0, 1))))
    if instrument in SHAFTS:
        place(1, 'creative_motor', facing='east')
        for x in (2, 3, 4):
            place(x, 'shaft', axis='x')
        place(5, 'mechanical_press', facing='east')
        place(5, 'depot', y=1)
    elif instrument in PIPES or instrument == 'fluid_tank_gauge':
        water_feed()
        if instrument in PIPES:
            for x in (3, 4):
                place(x, 'fluid_pipe', east='true', west='true', north='false', south='false',
                      up='false', down='false')
        place(5 if instrument in PIPES else 3, 'fluid_tank', bottom='true', top='true', shape='window')
    elif instrument == 'generator_output_meter':
        place(3, 'creative_motor', facing='east')
        place(4, 'shaft', axis='x')
        place(5, 'mechanical_press', facing='east')
        place(5, 'depot', y=1)
    elif instrument in ('press_cycle_gauge', 'kinetic_load_meter'):
        place(1, 'creative_motor', facing='east')
        place(2, 'shaft', axis='x')
        place(3, 'mechanical_press', facing='east')
        place(3, 'depot', y=1)
    elif instrument == 'mechanical_processing_meter':
        place(3, 'creative_motor', y=1, facing='up')
        place(3, 'millstone')
        place(3, 'minecraft:hopper', y=3, facing='down')
    elif instrument == 'railway_cargo_meter':
        # Stationary pickup and the opposing face on a bearing-mounted cargo arm.
        interface = entity('portable_storage_interface', integer('Distance', 1) + integer('Timer', 12))
        place(3, 'portable_storage_interface', facing='east', nbt=interface)
        place(3, 'minecraft:hopper', y=1, facing='west')
        place(2, 'minecraft:barrel', y=1, facing='north')
        place(5, 'portable_storage_interface', facing='west', nbt=interface)
        place(5, 'minecraft:barrel', z=4, facing='up')
        place(5, 'mechanical_bearing', z=5, facing='north')
        place(5, 'creative_motor', z=6, facing='north')
    elif instrument == 'belt_throughput_meter':
        for x, part in enumerate(('start', 'middle', 'middle', 'end'), 2):
            data = controller(2,2,3) + integer('IsController', int(x == 2))
            data += integer('Length', 4) + integer('Index', x - 2)
            place(x, 'belt', facing='east', slope='horizontal', casing='false', part=part,
                  nbt=entity('belt', data))
        place(2, 'creative_motor', z=4, facing='north')
        place(2, 'minecraft:hopper', y=3, facing='down')
        place(5, 'minecraft:hopper', y=1, facing='east')
        place(6, 'minecraft:barrel', y=1, facing='north')
    elif instrument in ('factory_status_gauge', 'stock_link_indicator'):
        stock_network(4, 4)
        slots = b''
        for slot, item in zip(('top_left','top_right','bottom_left','bottom_right'),
                              ('iron_ingot','copper_ingot','gold_ingot','redstone')):
            stack = tag(8, 'id', string('minecraft:'+item)) + tag(1, 'Count', b'\1') + integer('count', 1)
            slots += compound(slot, frequency + integer('FilterAmount', 1) + compound('Filter', stack))
        place(3, 'brass_casing', y=1)
        place(3, 'factory_gauge', face='floor', facing='north', nbt=entity('factory_panel', slots))
    elif instrument == 'package_logistics_meter':
        stock_network(3, 3)
    elif instrument.startswith('boiler_') or instrument == 'engine_efficiency_meter':
        # Four blocks are required for boiler level one. The controller is the NW corner.
        water_feed()
        for x in (3, 4):
            for z in (3, 4):
                place(x, 'blaze_burner', y=1, z=z, blaze='kindled', facing='north')
                info = controller(3,2,3)
                if (x,z) == (3,3):
                    heat = integer('Engines', 1) + integer('ActiveHeat', 4) + integer('Supply', 10)
                    info = integer('Size', 2) + integer('Height', 1) + compound('Boiler', heat)
                place(x, 'fluid_tank', z=z, bottom='true', top='true', shape='plain',
                      nbt=entity('fluid_tank', info))
        place(4, 'steam_engine', y=3, face='floor', facing='north')
        place(4, 'powered_shaft', y=5, axis='x')
        for x in (3, 5):
            place(x, 'shaft', y=5, axis='x')
    else:
        raise ValueError('Missing machine for ' + instrument)
    contents = vector('size', [width,6,width]) + array(10, 'palette', palette)
    contents += array(10, 'blocks', base + parts)
    contents += array(10, 'entities', []) + tag(3, 'DataVersion', num(3465))
    template = ROOT / 'shared/src/gameTest/resources/data' / MOD / 'structure/workbench.nbt'
    template.parent.mkdir(parents=True, exist_ok=True)
    empty = vector('size', [5,4,5]) + array(10,'palette', [palette[0]]) + array(10,'blocks',[block((x, 0, z), 0) for x in range(5) for z in range(5)])
    empty += array(10,'entities',[]) + tag(3,'DataVersion',num(3955))
    template.write_bytes(gzip.compress(tag(10, '', empty + b'\0'), mtime=0))
    farm = vector('size', [28,4,42]) + array(10, 'palette', [palette[0]])
    farm += array(10, 'blocks', [block((0, 0, 0), 0)])
    farm += array(10, 'entities', []) + tag(3, 'DataVersion', num(3955))
    template.with_name('factory.nbt').write_bytes(gzip.compress(tag(10, '', farm + b'\0'), mtime=0))
    (assets / 'ponder').mkdir(parents=True, exist_ok=True)
    (assets / f'ponder/{instrument}.nbt').write_bytes(gzip.compress(tag(10, '', contents + b'\0'), mtime=0))


LESSONS = {
    'precision_tachometer': ('Checking shaft direction',
        'Clip the tachometer across the shaft. Keep both ends free to transmit rotation.',
        'Example — Reverse the motor. At -128 RPM the needle sits halfway up the 256 RPM scale. Goggles show the sign.'),
    'stress_load_gauge': ('Watching network stress',
        'Mount the load gauge on the shaft feeding the press. It reads the entire kinetic network.',
        'Example — With 1536 SU in use out of 2048 SU, the needle shows 75%% load. A full dial leaves no margin.'),
    'stress_capacity_gauge': ('Finding shortfalls in stress reserve',
        'Clip the reserve gauge onto a driven shaft to check how much stress capacity is still free.',
        'Example — A spike leaves 512 SU free out of 2048 SU. The gauge remembers this 25%% minimum for ten seconds.'),
    'kinetic_load_meter': ('Isolating the load of one press',
        'Attach the meter to the press housing. Leave its shaft connected to the motor.',
        'Example — Doubling the press speed doubles its load from 512 SU to 1024 SU. This meter counts only the press.'),
    'overstress_indicator': ('Detecting an overstressed drive',
        'Fit the trip relay to a shaft on the network you want to protect.',
        'Example — Excess demand stalls the drive. The relay reads 1 when tripped and 0 during a normal stop.'),
    'generator_output_meter': ('Measuring one generator’s contribution',
        'Mount the meter on the motor housing, away from its output shaft.',
        'Example — A motor configured for 32 SU per RPM contributes 4096 SU at 128 RPM.'),
    'network_activity_gauge': ('Counting rotating network members',
        'Clamp the gauge to a shaft in the drive you want to watch.',
        'Example — The spinning drive has 5 members. Stop the drive and the count drops to 0 members.'),
    'belt_throughput_meter': ('Counting items on one belt segment',
        'Clip onto the side of a bare middle belt segment. The fork fits underneath, leaving cargo clear.',
        'Example — A stack of 32 items crosses this segment in one second. The meter shows 32 items/s.'),
    'press_cycle_gauge': ('Following a press stroke',
        'Mount the gauge against the press above its depot. Keep the working space below clear.',
        'Example — At 120 ticks the press is halfway through its 240-tick cycle. The gauge returns to zero at idle.'),
    'mechanical_processing_meter': ('Counting completed milling recipes',
        'Feed the driven millstone through a hopper and attach the meter to its side.',
        'Example — One milling recipe finished in the last second. The meter shows 1 cycle/s, then zero after an idle second.'),
    'pump_flow_meter': ('Measuring total pump deliveries',
        'Clamp onto a straight pipe. Keep the intake unbranched. The meter adds deliveries to all outlets.',
        'Example — The tank accepts 1000 mB/s (81000 droplets/s). A full tank rejects new deliveries.'),
    'pump_pressure_gauge': ('Checking discharge pressure',
        'Clip the pressure gauge to the straight outlet pipe after the mechanical pump.',
        'Example — The outlet shows 128 pressure units. Pipe pressure can remain even when the receiving tank is full.'),
    'fluid_tank_gauge': ('Checking a tank’s fill level',
        'Attach the gauge to a storage tank connected to the pump outlet.',
        'Example — The tank holds 6000 mB (486000 droplets) of its 8000 mB capacity. The needle shows 75%% full.'),
    'boiler_water_gauge': ('Checking the boiler water feed',
        'Place the gauge on a boiler tank supplied by a driven mechanical pump.',
        'Example — The pump supplies 10 mB/t (810 droplets/t). Too little water limits output even with hot burners.'),
    'boiler_heat_gauge': ('Reading burner heat under a boiler',
        'Fuel the burners beneath a boiler and mount the heat gauge against a tank block.',
        'Example — Four fueled burners supply 4 heat units. The dial measures heat available to the boiler.'),
    'boiler_level_gauge': ('Finding the effective boiler level',
        'Mount the level gauge on a heated tank with a water supply and an attached steam engine.',
        'Example — Four tank blocks and 10 mB/t of water support level 1. More heat alone cannot raise that limit.'),
    'engine_efficiency_meter': ('Checking steam engine efficiency',
        'Attach the meter to the boiler feeding this engine. The powered shaft sits two blocks above the engine.',
        'Example — One engine gets 100%% of its rated output. Sharing the steam with more engines can lower that share.'),
    'factory_status_gauge': ('Checking factory stock targets',
        'Attach the gauge to a Factory Gauge with active stock panels on the Packager’s network.',
        'Example — With 3 satisfied panels out of 4, the dial shows 75%%. A panel waiting for its network blocks the reading.'),
    'stock_link_indicator': ('Spotting panels waiting for stock links',
        'Mount the indicator on the Factory Gauge. Its panels use the Stock Link on the Packager.',
        'Example — The count falls from 3 waiting panels to 0 when the link recovers. Low stock alone does not count.'),
    'package_logistics_meter': ('Counting packages at a Packager',
        'Mount the meter on the Packager connected to storage. Keep the output hopper clear.',
        'Example — One completed package in the last second gives 1 box/s, regardless of the contents.'),
    'railway_cargo_meter': ('Counting cargo handoffs',
        'Face two Portable Storage Interfaces across a one-block gap. Attach the meter to the stationary side.',
        'Example — Three successful transfers while docked give 3 ops/s. Each transfer counts once regardless of stack size.'),
    'machine_uptime_meter': ('Timing shaft uptime',
        'Clamp the uptime meter onto a running shaft. It watches rotation over the last ten seconds.',
        'Example — Stop the shaft for five seconds. Uptime falls from 100%% to 50%% over the ten-second window.'),
}

DISPLAY_STEPS = [
    'Drive the board with a cogwheel, here at 32 RPM. Hold a Display Link and right-click the board.',
    'Place that Display Link on the top face of the instrument. Its base must touch the gauge.',
    'Right-click the link, choose Instrument Reading, select the first line and confirm.',
    'The board follows the measurement. Keep the link free of redstone power so it can send updates.',
]

SCOPES = {
    'precision_tachometer': 'Rotation at this block',
    'stress_load_gauge': 'Kinetic network demand',
    'stress_capacity_gauge': 'Network minimum reserve over 10 seconds',
    'kinetic_load_meter': 'This machine only',
    'overstress_indicator': 'Kinetic network overload',
    'generator_output_meter': 'This kinetic source only',
    'network_activity_gauge': 'Rotating members on this network',
    'belt_throughput_meter': 'Items crossing this segment in either direction',
    'press_cycle_gauge': 'Current stroke of this press',
    'mechanical_processing_meter': 'Completed cycles at this machine',
    'pump_pressure_gauge': 'Discharge pressure at this segment',
    'fluid_tank_gauge': 'Combined tank contents',
    'boiler_water_gauge': 'Peak water supply to this boiler',
    'boiler_heat_gauge': 'Heat supplied to this boiler',
    'boiler_level_gauge': 'Limiting level of this boiler',
    'engine_efficiency_meter': 'Efficiency per attached engine',
    'factory_status_gauge': 'Satisfied panels on this Factory Gauge',
    'stock_link_indicator': 'Waiting panels on this Factory Gauge',
    'package_logistics_meter': 'Packages at this packager',
    'railway_cargo_meter': 'Transfer operations at this interface',
    'machine_uptime_meter': 'Rotation time here over 10 seconds',
    'pump_flow_meter': 'All outlets served by this intake',
}

lang = {}
for name, *_ in DIALS:
    lang['block.'+MOD+'.'+name+'.scope'] = SCOPES[name]
    lang['block.'+MOD+'.'+name] = name.replace('_',' ').title()
lang['block.' + MOD + '.pump_flow_meter'] = 'Pump Delivery Meter'
lang['block.' + MOD + '.generator_output_meter'] = 'Kinetic Generator Output Meter'
lang['block.' + MOD + '.stress_capacity_gauge'] = 'Ten-Second Reserve Gauge'
lang['block.' + MOD + '.overstress_indicator'] = 'Overstress Trip Relay'
legacy_root = ROOT / 'platforms/forge-1.16.5/src/main/resources'
legacy_names = {p.stem for p in (legacy_root / 'data' / MOD / 'recipes').glob('*.json') if not p.stem.startswith('cycle_')}
legacy_lang = {}
for name, *_ in DIALS:
    title, first, second = LESSONS[name]
    prefix = MOD + '.ponder.' + name + '.'
    lesson = {prefix+'header': title, prefix+'text_1': first, prefix+'text_2': second}
    lang.update(lesson)
    for i, message in enumerate(DISPLAY_STEPS, 3):
        if i == 6 and name in ('pump_flow_meter', 'fluid_tank_gauge', 'boiler_water_gauge'):
            message = 'The board follows the reading. Here “dr” stands for droplets on Fabric. Redstone power pauses the link.'
        lang[prefix+f'text_{i}'] = message
    structure(name, ART, True)
    if name in legacy_names:
        assets = legacy_root / 'assets' / MOD
        structure(name, assets, False)
        legacy_lang.update(lesson)
        legacy_lang[prefix+'text_2'] = re.sub(r' \(\d+ droplets[^)]*\)', '', second)
        key = 'block.'+MOD+'.'+name
        legacy_lang[key] = lang[key]
        legacy_lang[key+'.scope'] = SCOPES[name]
lang[MOD+'.display_source.instrument_reading'] = 'Instrument Reading'
help_text = json.loads((ROOT / 'tools/tooltips.json').read_text())
assert set(help_text) == {dial[0] for dial in DIALS}
for name, (mount, scope) in help_text.items():
    help_keys = {f'tooltip.{MOD}.{name}.mount': mount, f'tooltip.{MOD}.{name}.scope': scope}
    lang.update(help_keys)
    if name in legacy_names:
        legacy_lang.update(help_keys)
write(legacy_root / 'assets' / MOD / 'lang/en_us.json', legacy_lang)
write(ART / 'lang/en_us.json', lang)
for path in (ROOT / 'platforms').iterdir():
    # 1.12.2 uses the port's own metadata-based crafting recipes.
    if not path.is_dir() or path.name == 'forge-1.12.2':
        continue
    legacy_ids = None
    if path.name == 'forge-1.16.5':
        enum = next((path / 'src/main/java').rglob('Gauge.java'))
        legacy_ids = {name.lower() for name in re.findall(r'^    ([A-Z_]+)\(', enum.read_text(), re.MULTILINE)}
    data(path / 'src/main/resources', path.name.startswith('neo'), legacy_ids)

apply_cycles(write=True)
