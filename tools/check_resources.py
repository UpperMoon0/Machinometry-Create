"""Run after resource generation, before launching Minecraft."""
import gzip
from itertools import combinations
import json
import re
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOD = 'machinometry_create'
ART = ROOT / 'shared/src/main/resources/assets' / MOD


def load(path):
    return json.loads(path.read_text())


def verify():
    gauge = next((ROOT / 'shared/src/main/java').rglob('Gauge.java'))
    names = {constant.lower() for constant in re.findall(r'^    ([A-Z_]+)\(', gauge.read_text(), re.MULTILINE)}
    assert len(names) == 22
    assert {p.stem for p in (ART / 'blockstates').glob('*.json')} == names
    translations = load(ART / 'lang/en_us.json')
    expected = {f'facing={face},powered={power}'
                for face in ('north','south','west','east','up','down') for power in ('true','false')}
    for name in names:
        assert f'block.{MOD}.{name}' in translations
        variants = load(ART / f'blockstates/{name}.json')['variants']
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
    scenes = {path.stem: path for path in (ART / 'ponder').glob('*.nbt')}
    for root in ('shared', 'platforms/forge-1.16.5'):
        registration = next((ROOT / root / 'src/main/java').rglob('Scenes.java')).read_text()
        registered = re.findall(r'scene\(helper, Gauge\.([A-Z_]+),', registration)
        assert {item.lower() for item in registered} | {'remote_panel'} == set(scenes)
        assert 'for (Gauge gauge : Gauge.values()) remotePanel(helper, gauge);' in registration
        assert 'helper.addStoryBoard(helper.asLocation(gauge.path), "remote_panel"' in registration
        assert registration.count('new ItemStack(Items.COMPASS)') == 3
        for i in range(1, 6):
            assert translations[f'{MOD}.ponder.remote_panel.text_{i}'] in registration
    for key, text in translations.items():
        if key.startswith(MOD + '.ponder.'):
            # Ponder formats each label without arguments, even in paused scenes.
            assert '%' not in text.replace('%%', ''), key
    for scene in scenes.values():
        data = gzip.decompress(scene.read_bytes())
        instrument = 'precision_tachometer' if scene.stem == 'remote_panel' else scene.stem
        assert (MOD + ':' + instrument).encode() in data
        target = 'millstone' if scene.stem == 'mechanical_processing_meter' else 'shaft'
        assert ('create:' + target).encode() in data
        for key in ('header','text_1','text_2'):
            assert f'{MOD}.ponder.{scene.stem}.{key}' in translations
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
            for dial in dials:
                recipe = load(data / f'recipes/{dial}.json')
                assert recipe['result']['item'] == f'{MOD}:{dial}'
                keys.add(json.dumps(recipe['key'], sort_keys=True))
                if old:
                    variants = load(data / f'blockstates/{dial}.json')['variants']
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
            assert recipe['result']['id' if modern else 'item'] == f'{MOD}:{name}'
            cores = recipe['key']['C']['item']
            assert cores not in keys
            keys.add(cores)
            table = load(folder / ('loot_table' if modern else 'loot_tables') / 'blocks' / (name + '.json'))
            assert table['pools'][0]['entries'][0]['name'] == f'{MOD}:{name}'
        pickaxe = resources / 'data/minecraft/tags' / ('block' if modern else 'blocks') / 'mineable/pickaxe.json'
        assert set(load(pickaxe)['values']) == {MOD + ':' + name for name in names}
        print(f'{platform.name} validated {len(names)} models, blockstates, recipes and loot tables')


if __name__ == '__main__':
    verify()
