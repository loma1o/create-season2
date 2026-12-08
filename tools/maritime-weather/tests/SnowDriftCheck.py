"""Run the shipped GLSL gap predicate on synthetic roof-map columns, without GL/Minecraft."""
import ast
from pathlib import Path
import re
import sys
from types import SimpleNamespace
import zipfile

with zipfile.ZipFile(sys.argv[1]) as archive:
    names = ['friends-ground.glsl'] + [f'assets/advancedweather/pinwheel/shader_injection/frozen_ground_{r}_fragment.glsl' for r in ('vanilla','sodium')]
    expressions = []
    for name in names:
        source = archive.read(name).decode()
        expression = re.search(r'bool friendsDriftGap\([^)]*\)\s*\{\s*return ([^;]+);',source)[1]
        assert 'awStep <= 3 && friendsStartOpen' in source, name
        assert 'bool friendsStartOpen = friendsDriftGap(friendsStartGap, awHeight, awLevel)' in source, name
        assert '|| friendsPaneOpening(awStart, awHeight, awUpwind)' in source, name
        assert 'if (!friendsDriftGap(awAheadGap, awHeight, awLevel)) break;' in source, name
        assert 'ivec2(mod(floor(awStart), 256.0)) + ivec2(256, 0)' in source, name
        expressions.append(expression)
    assert len(set(expressions)) == 1
tree = ast.parse(expressions[0].replace('&&','and'),mode='eval')
allowed = (ast.Expression,ast.BoolOp,ast.And,ast.Compare,ast.LtE,ast.GtE,ast.BinOp,ast.Add,ast.Attribute,ast.Name,ast.Load,ast.Constant)
assert all(isinstance(node,allowed) for node in ast.walk(tree)), 'Unexpected predicate syntax'
code = compile(tree,'shipped snow-drift.glsl','eval')
def open_gap(gap,height,level):
    return eval(code,{'__builtins__':{}},{'gap':SimpleNamespace(x=gap[0],y=gap[1]),'height':height,'level':level})
def drift(start,route,height=65.0,level=65.0,check_start=True):
    if check_start and not open_gap(start,height,level): return 0
    for step,(roof,gap) in enumerate(route,1):
        if roof <= height+0.6: return 1-(step-1)/3
        if not open_gap(gap,height,level): return 0
    return 0
outdoor = (64,(64,0))
closed = (63,0)
open_window = (68,65)
canopy = (70,64)
unknown = (-1e9,0)
assert drift(closed,[outdoor],check_start=False)==1, 'Reproduce former skipped-start bug'
cases = [
    ('glass touching receiver',closed,[outdoor],0),
    ('solid window column',unknown,[outdoor],0),
    ('closed window under a roof',closed,[(70,canopy),outdoor],0),
    ('open window',open_window,[outdoor],1),
    ('open street canopy',canopy,[outdoor],1),
    ('two-column open route',canopy,[(70,canopy),outdoor],2/3),
    ('three-column open route',canopy,[(70,canopy),(70,canopy),outdoor],1/3),
    ('closed neighbour',canopy,[(70,closed),outdoor],0),
    ('raised floor blocks path',(70,66),[outdoor],0),
    ('no roof-map gap yet',unknown,[outdoor],0),
]
for name,start,route,expected in cases:
    assert abs(drift(start,route)-expected)<1e-8,name
assert open_gap((66,65),65,65), 'Existing full-height gap boundary stays open'
assert not open_gap((65.5,65),65,65), 'Insufficient gap stays closed'
print(f'PASS: former skipped-glass case reproduced; {len(cases)+2} gap/trace cases with shipped predicate, all three shader routes guarded; no game/world')
