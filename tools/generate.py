"""Generate recipes and language data. Use the foundation workshop for models."""
import gzip
import json
import re
import struct
from pathlib import Path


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
    # Minimal Java structure NBT. The workpiece and gauge face west toward the camera.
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
    def block(pos, idx):
        return vector('pos', pos) + tag(3, 'state', num(idx)) + b'\0'
    base = [block((x, 0, z), 0) for x in range(5) for z in range(5)]
    palette = [state('minecraft:polished_andesite')]
    if name == 'remote_panel':
        palette += [state('create:shaft', axis='x'), state(MOD+':'+instrument, facing='north', powered='false', clamp='x'),
                    state('minecraft:smooth_stone'), state(MOD+':'+instrument, facing='north', powered='false', clamp='none')]
        parts = [block((4,1,2), 1), block((3,1,2), 1), block((3,1,1), 2),
                 block((1,1,2), 3), block((1,1,1), 4)]
    else:
        palette += [state('create:shaft', axis='z') if source == 'shaft' else state('create:' + source),
                    state(MOD+':'+name, facing='west', powered='false', **({'clamp':'z'} if source == 'shaft' else {}))]
        parts = [block((2,1,z), 1) for z in ((1,2,3) if source == 'shaft' else (2,))] + [block((1,1,2), 2)]
    contents = vector('size', [5,3,5]) + array(10, 'palette', palette)
    contents += array(10, 'blocks', base + parts)
    contents += array(10, 'entities', []) + tag(3, 'DataVersion', num(3465))
    template = ROOT / 'shared/src/gameTest/resources/data' / MOD / 'structure/workbench.nbt'
    template.parent.mkdir(parents=True, exist_ok=True)
    empty = vector('size', [5,4,5]) + array(10,'palette', [palette[0]]) + array(10,'blocks',base)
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
structure('remote_panel', 'shaft', 'precision_tachometer')
prefix = MOD + '.ponder.remote_panel.'
lang[prefix+'header'] = 'Linking a remote panel'
for i, message in enumerate([
        'Mount one dial against a machine. Use a compass on that dial first.',
        'Within one minute, use the compass on a second dial of the same type, up to 64 blocks away.',
        'Both dials follow the machine. Keep both ends loaded in the same dimension.',
        'Sneak and use the panel dial with an empty hand until its alarm is set to 70 percent.',
        'Use the compass on the panel again to unlink it. A dial facing a plain wall has no reading.',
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
