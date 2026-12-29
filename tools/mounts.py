"""Generate split bearings alongside each underlying six-way dial. No inline network replacement."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOD = 'machinometry_create'
ART = Path('src/main/resources/assets') / MOD
SHAFTS = {'precision_tachometer', 'stress_load_gauge', 'stress_capacity_gauge',
          'overstress_indicator', 'network_activity_gauge', 'machine_uptime_meter'}
LEGACY = {'precision_tachometer', 'network_activity_gauge', 'machine_uptime_meter'}
BELT = 'belt_throughput_meter'
MOUNTS = SHAFTS | {BELT}
PIPES = {'pump_flow_meter', 'pump_pressure_gauge'}
# Rotation from north and the world axes of the local horizontal and vertical bores.
FACES = {'north': (0, 0, 'x', 'y'), 'east': (0, 90, 'z', 'y'),
         'south': (0, 180, 'x', 'y'), 'west': (0, 270, 'z', 'y'),
         'up': (270, 0, 'x', 'z'), 'down': (90, 0, 'x', 'z')}


def parts(name, old=False):
    collar = 'pipe_clamp' if name in PIPES else 'shaft_clamp'
    prefix = MOD + (':' if old else ':block/')
    for face, (x, y, horizontal, vertical) in FACES.items():
        def part(model, **props):
            return {'when': dict(facing=face, **props), 'apply': dict(model=prefix+model, x=x, y=y)}
        if old:
            yield part(name)
        else:
            yield part(name, powered='false')
            yield part(name+'_alarm', powered='true')
        if name == BELT:
            if face not in ('up', 'down'):
                yield part('belt_saddle', clamp=horizontal)
            continue
        yield part(collar, clamp=horizontal)
        yield part(collar+'_vertical', clamp=vertical)


def generate():
    for old, names in ((False, MOUNTS | PIPES), (True, LEGACY)):
        folder = ROOT / ('platforms/forge-1.12.2' if old else 'shared') / ART / 'blockstates'
        for name in sorted(names):
            result = {'multipart': list(parts(name, old))}
            (folder/(name+'.json')).write_text(json.dumps(result, separators=(',', ':'))+'\n')


if __name__ == '__main__':
    generate()
