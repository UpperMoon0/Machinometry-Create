"""Generate recipes and language data. Use the foundation workshop for models."""
import gzip
import json
import re
import struct
from pathlib import Path
from mounts import PIPES, SHAFTS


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


def structure(name, source, instrument=None):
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
    width = 7 if instrument else 5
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

    if instrument:
        # A free-standing brass control column with its own redstone alarm lamp.
        bearing = {'clamp': 'x'} if instrument in SHAFTS | PIPES else {}
        place(3, MOD+':'+instrument, z=2, facing='north', powered='false', **bearing)
        place(0, 'brass_casing', y=1)
        place(0, 'minecraft:redstone_lamp', lit='false')
        place(0, MOD+':'+instrument, z=2, facing='north', powered='false',
              **({'clamp': 'none'} if bearing else {}))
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
            raise ValueError('Missing remote panel machine for ' + instrument)
    elif source == 'shaft':
        place(2, 'creative_motor', z=0, facing='south')
        for z in (1, 2, 3):
            place(2, 'shaft', z=z, axis='z')
        place(2, 'mechanical_press', z=4, facing='south')
        place(2, 'depot', y=1, z=4)
        place(1, MOD+':'+name, z=2, facing='west', powered='false', clamp='z')
    else:
        place(2, 'creative_motor', y=1, z=2, facing='up')
        place(2, 'millstone', z=2)
        place(1, MOD+':'+name, z=2, facing='west', powered='false')
    contents = vector('size', [width,6 if instrument else 3,width]) + array(10, 'palette', palette)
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
    (ART / 'ponder').mkdir(exist_ok=True)
    (ART / f'ponder/{name}.nbt').write_bytes(gzip.compress(tag(10, '', contents + b'\0'), mtime=0))


lang = {}
for i, (name, component, scale, legend, kind) in enumerate(DIALS):
    lang['block.'+MOD+'.'+name] = name.replace('_',' ').title()
lang['block.' + MOD + '.stress_capacity_gauge'] = 'Ten-Second Reserve Gauge'
lang['block.' + MOD + '.overstress_indicator'] = 'Overstress Trip Relay'
for name, source, header, first, second in [
        ('precision_tachometer', 'shaft', 'Checking shaft direction',
         'Clip the tachometer onto the side of a shaft. Leave both ends open for rotation.',
         'Wear goggles to read signed RPM. Reversing a shaft changes the sign, while the needle shows magnitude.'),
        ('stress_load_gauge', 'shaft', 'Watching network load',
         'Attach a stress gauge to a network member. The dial compares demand with generated capacity.',
         'Sneak and use the gauge to set its warning threshold. The top window turns yellow at the limit.'),
        ('mechanical_processing_meter', 'millstone', 'Counting completed recipes',
         'Mount the meter against a millstone, mechanical mixer or press. Let it observe for a second.',
         'Each successful milling or mixing recipe adds one cycle. A press counts strokes, regardless of batch size.'),
        ('machine_uptime_meter', 'shaft', 'Checking machine uptime',
         'A running shaft can turn between jobs. The uptime meter tracks rotation over the last ten seconds.',
         'Stop the shaft for five seconds and the reading falls from full to half scale.')]:
    structure(name, source)
    prefix = MOD+'.ponder.'+name+'.'
    lang.update({prefix+'header': header, prefix+'text_1': first, prefix+'text_2': second})
for name, *_ in DIALS:
    schematic = 'remote_panel' if name == 'precision_tachometer' else 'remote_panel_' + name
    structure(schematic, None, name)
prefix = MOD + '.ponder.remote_panel.'
lang[prefix+'header'] = 'Linking a remote panel'
for i, message in enumerate([
        'Mount one dial against a machine. Use a compass on that dial first.',
        'Within one minute, use the compass on a second dial of the same type, up to 64 blocks away.',
        'Both dials follow the machine. Keep both ends loaded in the same dimension.',
        'Sneak and use the panel dial with an empty hand until its alarm is set to 70 percent.',
        'Use the compass on the panel again to unlink it. The unlinked dial has no machine behind it, so the lamp goes out.',
], 1):
    lang[prefix+f'text_{i}'] = message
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
