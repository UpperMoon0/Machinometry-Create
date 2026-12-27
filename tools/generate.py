"""Regenerate original block resources and the two small Ponder structures with Pillow."""
import gzip
import json
import math
import struct
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
MOD = 'machinometry_create'
ART = ROOT / 'shared/src/main/resources/assets' / MOD
# Item name, core component, scale legend, housing type
DIALS = [
    ('precision_tachometer', 'speedometer', 'RPM', 'rotor'),
    ('stress_load_gauge', 'stressometer', 'SU', 'beam'),
    ('stress_capacity_gauge', 'large_cogwheel', 'FREE SU', 'beam'),
    ('kinetic_load_meter', 'gearbox', 'SU', 'beam'),
    ('overstress_indicator', 'clutch', 'TRIP', 'lamp'),
    ('generator_output_meter', 'shaft', 'GEN SU', 'rotor'),
    ('network_activity_gauge', 'cogwheel', 'LINK', 'rotor'),
    ('belt_throughput_meter', 'belt_connector', 'ITEM/S', 'track'),
    ('press_cycle_gauge', 'mechanical_press', 'TICKS', 'beam'),
    ('mechanical_processing_meter', 'depot', 'CYC/S', 'track'),
    ('pump_pressure_gauge', 'mechanical_pump', 'PUMP', 'pipe'),
    ('fluid_tank_gauge', 'fluid_tank', 'TANK', 'pipe'),
    ('boiler_water_gauge', 'fluid_pipe', 'WATER', 'pipe'),
    ('boiler_heat_gauge', 'steam_whistle', 'HEAT', 'lamp'),
    ('boiler_level_gauge', 'copper_sheet', 'LEVEL', 'pipe'),
    ('engine_efficiency_meter', 'steam_engine', 'EFF %', 'rotor'),
    ('factory_status_gauge', 'factory_gauge', 'STOCK', 'lamp'),
    ('stock_link_indicator', 'stock_link', 'WAIT', 'lamp'),
    ('package_logistics_meter', 'packager', 'BOX/S', 'track'),
    ('railway_cargo_meter', 'portable_storage_interface', 'OPS/S', 'track'),
    ('machine_uptime_meter', 'precision_mechanism', 'DUTY %', 'rotor'),
    ('pump_flow_meter', 'smart_fluid_pipe', 'FLOW/S', 'pipe')
]
ORIENTATIONS = {'north': (0, 0), 'east': (0, 90), 'south': (0, 180),
                'west': (0, 270), 'down': (90, 0), 'up': (270, 0)}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(',', ':')) + '\n')


def face(path, legend, index):
    canvas = Image.new('RGB', (128, 128), '#473931')
    d = ImageDraw.Draw(canvas)
    for margin, color in [(1, '#f7d67b'), (4, '#a47339'), (7, '#303233'), (11, '#ffedbc')]:
        d.ellipse((margin, margin, 127 - margin, 127 - margin), fill=color)
    for x in (8, 119):
        for y in (8, 119):
            d.ellipse((x-4, y-4, x+4, y+4), fill='#d4af66')
            d.line((x-2, y+2, x+2, y-2), fill='#4c3c31', width=2)
    for i in range(41):
        a = math.radians(120 - i * 6)
        def point(radius):
            return (63.5 - math.sin(a) * radius, 63.5 - math.cos(a) * radius)
        d.line((point(50), point(40 if i % 5 == 0 else 45)),
               fill='#9a2a17' if i >= 35 else '#242e32', width=3 if i % 5 == 0 else 1)
    font = ImageFont.load_default(size=13)
    for x, y, text in [(34, 81, '0'), (64, 32, '0.5'), (94, 81, '1'), (64, 94, legend)]:
        d.text((x, y), text, fill='#212e34', font=font, anchor='mm')
    d.text((64, 107), 'M' + str(index+1).zfill(2), font=ImageFont.load_default(size=9),
           fill='#684b2a', anchor='mm')
    path.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(path)


def model(name, kind, index):
    elements = []
    def part(lo, hi, texture, dial=False):
        faces = {side: {'texture': '#' + texture} for side in ORIENTATIONS}
        if dial:
            faces['north'] = {'texture': '#face', 'uv': [0, 0, 16, 16]}
        elements.append({'from': lo, 'to': hi, 'faces': faces})
    part([2, 2, 12.5], [14, 14, 16], 'base')
    part([3, 3, 4], [13, 13, 12], 'case')
    part([2, 2, 2], [14, 14, 4], 'brass', True)
    if kind == 'rotor':
        for y in (3, 11):
            for x in (1, 13):
                part([x, y, 5], [x+2, y+2, 11], 'brass')
        part([5, 13, 5], [11, 15, 11], 'base')
    elif kind == 'pipe':
        for x in (1, 13):
            part([x, 2, 7], [x+2, 14, 10], 'copper')
            for y in (3, 11):
                part([x, y, 6], [x+2, y+2, 11], 'brass')
    elif kind == 'beam':
        for y in (1, 13):
            part([1, y, 4], [15, y+2, 12], 'base')
            for x in (2, 12):
                part([x, y-.125 if y > 1 else y+.125, 3.75], [x+2, y+1.875, 4], 'brass')
    elif kind == 'lamp':
        for x in (1, 13):
            part([x, 3, 5], [x+2, 13, 10], 'lamp')
        part([3, 13, 4], [13, 15, 11], 'brass')
    else:
        for x in (1, 13):
            part([x, 2, 5], [x+2, 14, 11], 'base')
        for z in (5, 9):
            part([3, 1, z], [13, 3, z+2], 'copper')
    for n in range(index % 4 + 1):
        x = 4.5 + 2*n
        part([x, 4, 12], [x+1, 12, 12.5], 'brass')
    part([6, 14, 2.5], [10, 15, 4], 'lamp')
    textures = dict(base='minecraft:block/polished_deepslate', case='minecraft:block/stripped_dark_oak_log',
                    brass='minecraft:block/raw_gold_block', copper='minecraft:block/cut_copper',
                    lamp='minecraft:block/oxidized_copper', particle='#base', face=f'{MOD}:block/{name}')
    write(ART / f'models/block/{name}.json',
          {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements})
    parent = f'{MOD}:block/{name}'
    write(ART / f'models/block/{name}_alarm.json',
          {'parent': parent, 'textures': {'lamp': 'minecraft:block/redstone_block'}})
    write(ART / f'models/item/{name}.json', {'parent': parent})
    variants = {f'facing={side},powered={power}': dict(model=parent+suffix, x=x, y=y)
                for side, (x, y) in ORIENTATIONS.items() for power, suffix in [('true','_alarm'), ('false','')]}
    write(ART / f'blockstates/{name}.json', {'variants': variants})


def data(path, modern):
    prefix = path / 'data' / MOD
    ids = []
    for name, component, *_ in DIALS:
        key = MOD + ':' + name
        ids.append(key)
        recipe = {'type': 'minecraft:crafting_shaped', 'pattern': [' B ', 'GCG', ' E '],
                  'key': {k: {'item': v} for k, v in dict(B='create:brass_sheet', G='minecraft:glass_pane',
                          C='create:'+component, E='create:electron_tube').items()},
                  'result': {'id' if modern else 'item': key, 'count': 1}}
        write(prefix / ('recipe' if modern else 'recipes') / (name+'.json'), recipe)
        write(prefix / ('loot_table' if modern else 'loot_tables') / 'blocks' / (name+'.json'),
              {'type': 'minecraft:block', 'pools': [{'rolls': 1,
               'conditions': [{'condition': 'minecraft:survives_explosion'}],
               'entries': [{'type': 'minecraft:item', 'name': key}]}]})
    write(path / 'data/minecraft/tags' / ('block' if modern else 'blocks') / 'mineable/pickaxe.json',
          {'replace': False, 'values': ids})


def structure(name, source):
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
    palette = [state('minecraft:polished_andesite'), state('create:' + source, axis='z'),
               state(MOD+':'+name, facing='west', powered='false')]
    contents = vector('size', [5,3,5]) + array(10, 'palette', palette)
    contents += array(10, 'blocks', base + [block((2,1,z), 1) for z in (1,2,3)] + [block((1,1,2), 2)])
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
for i, (name, component, legend, kind) in enumerate(DIALS):
    face(ART / f'textures/block/{name}.png', legend, i)
    model(name, kind, i)
    lang['block.'+MOD+'.'+name] = name.replace('_',' ').title()
for name, header, first, second in [
        ('precision_tachometer', 'Checking shaft direction',
         'Mount the tachometer against a shaft. Its back touches the rotating block.',
         'Wear goggles to read signed RPM. Reversing a shaft changes the sign, while the needle shows magnitude.'),
        ('stress_load_gauge', 'Watching network load',
         'Attach a stress gauge to a network member. The dial compares demand with generated capacity.',
         'Sneak and use the gauge to set its warning threshold. The red lamp signals the limit.')]:
    structure(name, 'shaft')
    prefix = MOD+'.ponder.'+name+'.'
    lang.update({prefix+'header': header, prefix+'text_1': first, prefix+'text_2': second})
write(ART / 'lang/en_us.json', lang)
for path in (ROOT / 'platforms').iterdir():
    if path.is_dir():
        data(path / 'src/main/resources', path.name.startswith('neo'))
