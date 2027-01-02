"""Run after resource generation, before launching Minecraft."""
import gzip
import sys
from zipfile import ZipFile
from io import BytesIO
from itertools import combinations
import json
import re
import tomllib
from pathlib import Path
from mode_recipes import apply_modes
from mounts import MOUNTS, LEGACY, PIPES, SHAFTS, parts

ROOT = Path(__file__).resolve().parent.parent
MOD = 'machinometry_create'
ART = ROOT / 'shared/src/main/resources/assets' / MOD


def load(path):
    return json.loads(path.read_text())


def recipe_key(name, recipe):
    if 'ingredients' in recipe:
        return ((recipe['ingredients'][0]['item'],),)
    ingredients = recipe['key']
    if name == 'precision_tachometer':
        assert ingredients['C']['item'] == 'create:speedometer'
    if name in ('stress_load_gauge', 'stress_capacity_gauge', 'overstress_indicator'):
        assert ingredients['C']['item'] == 'create:stressometer'
    cells = [tuple(ingredients[c]['item'] if c != ' ' else '' for c in row) for row in recipe['pattern']]
    # Shaped recipes also match when mirrored horizontally.
    return min(tuple(cells), tuple(row[::-1] for row in cells))


def verify_mounts():
    saddle = load(ART / 'models/block/belt_saddle.json')['elements']
    for part in saddle:
        a, b = part['from'], part['to']
        assert 16 <= a[2] < b[2] <= 32 and b[1] <= 13, part
        assert b[1] < 3 or b[2] <= 17 or a[2] >= 31, part
        for side, face in part['faces'].items():
            i, j = (0,1) if side in ('north','south') else (2,1) if side in ('east','west') else (0,2)
            u, v, endu, endv = face['uv']
            assert (endu-u, endv-v) == (b[i]-a[i], b[j]-a[j]), part
    contacts = [p['when'] for p in parts('belt_throughput_meter') if 'clamp' in p['when']]
    assert {(p['facing'],p['clamp']) for p in contacts} == {
        ('north','x'), ('south','x'), ('east','z'), ('west','z')}

    for kind, inset in [('shaft', 3), ('pipe', 4)]:
        for vertical in [False, True]:
            model = kind + '_clamp' + ('_vertical' if vertical else '')
            elements = load(ART / f'models/block/{model}.json')['elements']
            for element in elements:
                a, b = element['from'], element['to']
                assert 16 <= a[2] < b[2] <= 32, (model, element)
                # Reserve the full bore through both sides of the instrument.
                cross = 0 if vertical else 1
                assert (b[cross] <= inset or a[cross] >= 16-inset or
                        b[2] <= 16+inset or a[2] >= 32-inset), (model, element)
            for a,b in combinations(elements, 2):
                assert any(min(i,j) <= max(x,y) for i,j,x,y in
                           zip(a['to'], b['to'], a['from'], b['from'])), (model, a, b)


def read_scene(scene):
    """Read the NBT subset used here and resolve state indices to actual placed blocks."""
    stream = BytesIO(gzip.decompress(scene.read_bytes()))

    def number(size):
        return int.from_bytes(stream.read(size), 'big')

    def payload(kind):
        if kind == 1:
            return number(1)
        if kind == 11:
            return [number(4) for _ in range(number(4))]
        if kind == 3:
            return int.from_bytes(stream.read(4), 'big', signed=True)
        if kind == 8:
            return stream.read(number(2)).decode()
        if kind == 9:
            item = number(1)
            return [payload(item) for _ in range(number(4))]
        assert kind == 10, (scene, kind)
        compound = {}
        while child := number(1):
            key = payload(8)
            compound[key] = payload(child)
        return compound

    assert number(1) == 10 and payload(8) == ''
    root = payload(10)
    result = {}
    for block in root['blocks']:
        pos = tuple(block['pos'])
        assert pos not in result and all(0 <= x < limit for x, limit in zip(pos, root['size']))
        result[pos] = root['palette'][block['state']].copy()
        if 'nbt' in block:
            result[pos]['nbt'] = block['nbt']
    return result


def verify_lesson(scene, display):
    instrument = scene.stem
    blocks = read_scene(scene)
    dials = {p: b for p, b in blocks.items() if b['Name'].startswith(MOD + ':')}
    assert set(dials) == {(3, 2, 2)}, scene
    dial = dials[3, 2, 2]
    assert dial['Name'] == MOD + ':' + instrument, (scene, dial)
    assert dial['Properties']['facing'] == 'north'
    assert dial['nbt'] == {'id': 'machinometry:probe'}, scene
    if instrument in MOUNTS | PIPES:
        assert dial['Properties']['clamp'] == 'x'
    if display:
        # The upward link reads the block below it. Its relative offset must
        # point to the east (controller) end of the north-facing board.
        link = blocks[3, 3, 2]
        assert link['Name'] == 'create:display_link' and link['Properties']['facing'] == 'up'
        assert link['nbt']['Source']['Id'] == MOD + ':instrument_reading'
        assert link['nbt']['TargetLine'] == 0
        offset = link['nbt']['TargetOffset']
        assert tuple(a + offset[k] for a,k in zip((3,3,2), 'XYZ')) == (2,2,2)
        for x in range(3):
            tile = blocks[x, 2, 2]
            assert tile['Name'] == 'create:display_board' and tile['Properties']['facing'] == 'north'
            assert tile['nbt']['Controller'] == int(x == 2)
            assert tile['nbt']['XSize'] == 3 and tile['nbt']['YSize'] == 1
        assert blocks[0, 1, 2] == {'Name': 'create:cogwheel', 'Properties': {'axis': 'z'}}
        assert blocks[0, 1, 1] == {'Name': 'create:creative_motor', 'Properties': {'facing': 'south'}}
    else:
        assert not any(b['Name'].startswith('create:display_') for b in blocks.values())
    target = blocks[3, 2, 3]
    if instrument in SHAFTS:
        for x in (2, 3, 4):
            assert blocks[x, 2, 3] == {'Name': 'create:shaft', 'Properties': {'axis': 'x'}}
    elif instrument in PIPES:
        assert target['Name'] == 'create:fluid_pipe'
        assert {d for d, v in target['Properties'].items() if v == 'true'} == {'east', 'west'}
        assert blocks[2, 2, 3]['Name'] == 'create:mechanical_pump'
        assert blocks[1, 2, 3]['Name'] == blocks[5, 2, 3]['Name'] == 'create:fluid_tank'
    elif instrument.startswith('boiler_') or instrument == 'engine_efficiency_meter':
        assert target['Name'] == 'create:fluid_tank'
        assert blocks[4, 3, 3]['Name'] == 'create:steam_engine'
        assert blocks[4, 5, 3]['Name'] == 'create:powered_shaft'
        assert target['nbt']['Size'] == 2 and target['nbt']['Boiler']['Engines'] == 1
        for x in (3,4):
            for z in (3,4):
                assert blocks[x, 2, z]['Name'] == 'create:fluid_tank'
                assert blocks[x, 1, z]['Properties']['blaze'] == 'kindled'
    else:
        expected = {
            'fluid_tank_gauge': 'fluid_tank', 'generator_output_meter': 'creative_motor',
            'kinetic_load_meter': 'mechanical_press', 'press_cycle_gauge': 'mechanical_press',
            'mechanical_processing_meter': 'millstone', 'belt_throughput_meter': 'belt',
            'factory_status_gauge': 'factory_gauge', 'stock_link_indicator': 'factory_gauge',
            'package_logistics_meter': 'packager', 'railway_cargo_meter': 'portable_storage_interface'
        }
        assert target['Name'] == 'create:' + expected[instrument], scene
    assert all(b['Name'] != 'minecraft:smooth_stone' for b in blocks.values())
    for (x, y, z), part in blocks.items():
        if part['Name'] == 'create:mechanical_press':
            assert blocks[x, y-1, z]['Name'] == 'create:depot'
        if part['Name'] == 'create:mechanical_pump':
            assert blocks[x, y, z+1]['Name'] == 'create:cogwheel'
            assert blocks[x-1, y, z+1]['Name'] == 'create:creative_motor'
        if part['Name'] == 'create:packager':
            assert blocks[x-1, y, z]['Name'] == 'minecraft:barrel'
            assert blocks[x, y+1, z]['Name'] == 'create:stock_link'
            if target['Name'] == 'create:factory_gauge':
                for slot in ('top_left','top_right','bottom_left','bottom_right'):
                    assert target['nbt'][slot]['Freq'] == blocks[x, y+1, z]['nbt']['Freq']
                    assert target['nbt'][slot]['Filter']['id']
    if instrument == 'belt_throughput_meter':
        assert [blocks[x, 2, 3]['nbt']['Index'] for x in range(2,6)] == list(range(4))
        assert blocks[2, 2, 4]['Properties']['facing'] == 'north'
    if instrument == 'railway_cargo_meter':
        assert target['Properties']['facing'] == 'east'
        assert blocks[5, 2, 3]['Name'] == 'create:portable_storage_interface'
        assert blocks[5, 2, 3]['Properties']['facing'] == 'west'
        assert blocks[5, 2, 5]['Name'] == 'create:mechanical_bearing'


def verify():
    verify_mounts()
    gauge = next((ROOT / 'shared/src/main/java').rglob('Gauge.java'))
    names = {constant.lower() for constant in re.findall(r'^    ([A-Z_]+)\(', gauge.read_text(), re.MULTILINE)}
    assert len(names) == 22
    assert {p.stem for p in (ART / 'blockstates').glob('*.json')} == names
    translations = load(ART / 'lang/en_us.json')
    expected = {f'facing={face},powered={power}'
                for face in ('north','south','west','east','up','down') for power in ('true','false')}
    for name in names:
        assert f'block.{MOD}.{name}' in translations
        assert translations[f'block.{MOD}.{name}.scope']
        assert all(f'tooltip.{MOD}.{name}.{field}' in translations for field in ('mount', 'scope'))
        definition = load(ART / f'blockstates/{name}.json')
        if name in MOUNTS | PIPES:
            assert definition == {'multipart': list(parts(name))}, name
        else:
            variants = definition['variants']
            assert set(variants) == expected
            for state, variant in variants.items():
                suffix = '_alarm' if state.endswith('true') else ''
                assert variant['model'] == f'{MOD}:block/{name}{suffix}'
        assert (ART / 'textures/block/workshop/brass_dial.png').is_file()
        model = load(ART / f'models/block/{name}.json')
        assert load(ART / f'models/item/{name}.json')['parent'] == f'{MOD}:block/{name}'
        assert load(ART / f'models/block/{name}_alarm.json')['parent'] == f'{MOD}:block/{name}'
        for element in model['elements']:
            for lo, hi, minimum, maximum in zip(element['from'], element['to'], (1,1,2), (15,15,16)):
                assert minimum <= lo <= hi <= maximum, (name, element)
        for a,b in combinations(model['elements'], 2):
            # A planar inlay replaces the bezel's omitted north face.
            if any(e['from'][2] == e['to'][2] for e in (a,b)):
                continue
            overlap = [min(ax,bx) - max(ai,bi) for ax,bx,ai,bi in
                       zip(a['to'], b['to'], a['from'], b['from'])]
            assert min(overlap) <= 0, (name, 'intersecting solids', a, b)
            for axis in range(3):
                if all(delta > 0 for i,delta in enumerate(overlap) if i != axis):
                    for side in ('from','to'):
                        assert a[side][axis] != b[side][axis], (name, 'coplanar faces', a, b)
    for root in ('shared', 'platforms/forge-1.16.5'):
        modern = root == 'shared'
        source = ROOT / root / 'src/main'
        assets = source / 'resources/assets' / MOD
        messages = load(assets / 'lang/en_us.json')
        registration = next((source / 'java').rglob('Scenes.java')).read_text()
        registered = re.findall(r'scene\(helper, Gauge\.([A-Z_]+),', registration)
        scenes = {path.stem: path for path in (assets / 'ponder').glob('*.nbt')}
        gauges = next((source / 'java').rglob('Gauge.java')).read_text()
        lesson_ids = {item.lower() for item in re.findall(r'^    ([A-Z_]+)\(', gauges, re.MULTILINE)}
        assert len(registered) == len(lesson_ids)
        assert {item.lower() for item in registered} == set(scenes) == lesson_ids
        assert 'helper.addStoryBoard(item, gauge.path,' in registration
        assert 'scene(helper, gauge, initial, next, scale, helper.asLocation(gauge.path))' in registration
        assert ('ResourceLocation.tryParse("machinometry:tank_gauge")' if modern
                else 'ResourceLocation("machinometry", "tank_gauge")') in registration
        assert 'COMPASS' not in registration
        assert 'probe.setPonderReading(example)' in registration
        for gauge, value in re.findall(r'scene\(helper, Gauge\.([A-Z_]+), [^,]+, (-?\d+)', registration):
            caption = messages[f'{MOD}.ponder.{gauge.lower()}.text_2']
            assert caption.startswith('Example') and re.search(rf'(?<!\d){value}(?!\d)', caption), caption
        assert ('setDisplayBoardText' in registration) == modern
        assert ('DISPLAY_LINK' in registration) == modern
        if modern:
            assert messages[MOD+'.display_source.instrument_reading'] == 'Instrument Reading'
        for scene in scenes.values():
            verify_lesson(scene, modern)
        for suffix in ['header'] + [f'text_{i}' for i in range(1, 7 if modern else 3)]:
            labels = [messages[f'{MOD}.ponder.{item}.{suffix}'] for item in lesson_ids]
            assert all(label and '%' not in label.replace('%%','') for label in labels)
            if suffix in ('header', 'text_1', 'text_2'):
                assert len(set(labels)) == len(lesson_ids), suffix
        for key, label in messages.items():
            if key.startswith(MOD + '.ponder.'):
                assert key.split('.')[2] in lesson_ids
                assert 'compass' not in label.lower()
                if not modern:
                    assert 'Display Link' not in label and 'Display Board' not in label
    for platform in (ROOT / 'platforms').glob('*-1.*'):
        resources = platform / 'src/main/resources'
        if platform.name in ('forge-1.12.2', 'forge-1.16.5'):
            old = platform.name == 'forge-1.12.2'
            enum = next((platform / 'src/main/java').rglob('Dial.java' if old else 'Gauge.java'))
            dials = {item.lower() for item in re.findall(r'^    ([A-Z_]+)\(', enum.read_text(), re.MULTILINE)}
            assert len(dials) == (11 if old else 15) and dials <= names
            data = resources / ('assets' if old else 'data') / MOD
            assert {f.stem for f in (data / 'recipes').glob('*.json')} == dials
            keys = set()
            language = resources / 'assets' / MOD / 'lang'
            scopes = (set(line.split('=')[0] for line in (language / 'en_us.lang').read_text().splitlines())
                      if old else load(language / 'en_us.json').keys())
            for dial in dials:
                assert ('tile.' if old else 'block.') + MOD + '.' + dial + '.scope' in scopes
                assert all(f'tooltip.{MOD}.{dial}.{field}' in scopes for field in ('mount', 'scope'))
                recipe = load(data / f'recipes/{dial}.json')
                assert recipe['type'].endswith(('shaped', 'shapeless'))
                keys.add(json.dumps(recipe['key'], sort_keys=True) if old else recipe_key(dial, recipe))
                if old:
                    definition = load(data / f'blockstates/{dial}.json')
                    if dial in LEGACY:
                        assert definition == {'multipart': list(parts(dial, True))}, dial
                        continue
                    variants = definition['variants']
                    assert set(variants) == {state.split(',')[0] for state in expected}
                    assert all(value['model'] == f'{MOD}:{dial}' for value in variants.values())
                else:
                    loot = load(data / f'loot_tables/blocks/{dial}.json')
                    assert loot['pools'][0]['entries'][0]['name'] == f'{MOD}:{dial}'
            assert len(keys) == len(dials)
            print(f'{platform.name} validated {len(dials)} legacy instruments')
            continue
        modern = platform.name.startswith('neo')
        if platform.name.startswith('fabric'):
            mods = load(resources / 'fabric.mod.json')['depends']
        else:
            meta = tomllib.loads(next((resources / 'META-INF').glob('*.toml')).read_text())
            mods = {d['modId'] for d in meta['dependencies'][MOD]}
        assert {'create','machinometry'}.issubset(mods)
        folder = resources / 'data' / MOD
        unlock = load(folder / ('advancement' if modern else 'advancements') / 'recipes/instruments.json')
        assert set(unlock['rewards']['recipes']) == {MOD + ':' + name for name in names}
        keys = set()
        for name in names:
            recipe = load(folder / ('recipe' if modern else 'recipes') / (name + '.json'))
            assert recipe['type'].endswith(('shaped', 'shapeless'))
            signature = recipe_key(name, recipe)
            assert signature not in keys, name
            keys.add(signature)
            table = load(folder / ('loot_table' if modern else 'loot_tables') / 'blocks' / (name + '.json'))
            assert table['pools'][0]['entries'][0]['name'] == f'{MOD}:{name}'
        pickaxe = resources / 'data/minecraft/tags' / ('block' if modern else 'blocks') / 'mineable/pickaxe.json'
        assert set(load(pickaxe)['values']) == {MOD + ':' + name for name in names}
        print(f'{platform.name} validated {len(names)} models, blockstates, recipes and loot tables')


def verify_jar(path):
    """Verify the filtered release JAR, including models only reachable from multipart states."""
    base = f'assets/{MOD}/'
    with ZipFile(path) as binary:
        files = set(binary.namelist())
        states = [entry for entry in files if entry.startswith(base + 'blockstates/') and entry.endswith('.json')]
        assert states, path
        old = base + 'lang/en_us.lang' in files
        scopes = (dict(line.split('=', 1) for line in binary.read(base + 'lang/en_us.lang').decode().splitlines()
                       if '=' in line) if old else json.loads(binary.read(base + 'lang/en_us.json')))
        for entry in states:
            name = Path(entry).stem
            assert scopes[('tile.' if old else 'block.') + MOD + '.' + name + '.scope']
            state = json.loads(binary.read(entry))
            models = ([part['apply'] for part in state['multipart']] if 'multipart' in state
                      else state['variants'].values())
            for model in models:
                asset = model['model'].split(':', 1)[1]
                key = base + 'models/' + ('block/' if old else '') + asset + '.json'
                assert key in files, (path, entry, key)
        print(f'{Path(path).name} validated {len(states)} packaged blockstates, models and scope labels')


if __name__ == '__main__':
    verify()
    for artifact in sys.argv[1:]:
        verify_jar(artifact)

apply_modes()
