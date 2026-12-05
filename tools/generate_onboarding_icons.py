"""Build the three onboarding illustrations as native vectors on pure white.

Optional PNG previews require resvg-py. All geometry is authored here.
"""
from pathlib import Path
from math import cos, sin, radians
import resvg_py

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'features/onboarding/src/main/res/drawable'
OUT = ROOT / 'docs/onboarding-icons'
RES.mkdir(parents=True, exist_ok=True)
OUT.mkdir(parents=True, exist_ok=True)
GOLD, INK, GREEN = '#F4C542', '#171A16', '#0BB787'
WHITE, BORDER = '#FFFFFF', '#E2E8F0'

def shape(d, fill=WHITE, stroke=None, width=1.5):
    return dict(d=d, fill=fill, stroke=stroke, width=width)

def circle(x, y, r, fill=WHITE, stroke=None, width=1.5):
    return shape(f'M{x-r},{y} a{r},{r} 0,1 0,{2*r} 0 a{r},{r} 0,1 0,{-2*r} 0', fill, stroke, width)

def tile(x, y, w, h, r, fill=WHITE, stroke=None, width=1.5):
    return shape(f'M{x+r},{y} H{x+w-r} Q{x+w},{y} {x+w},{y+r} V{y+h-r} Q{x+w},{y+h} {x+w-r},{y+h} H{x+r} Q{x},{y+h} {x},{y+h-r} V{y+r} Q{x},{y} {x+r},{y} Z', fill, stroke, width)

def base():
    paths = [shape('M0,0 H224 V224 H0 Z')]
    # Generous white space and fine rings replace the old cream bitmap canvas.
    for angle in range(0, 360, 9):
        a, b = radians(angle), radians(angle+3)
        paths.append(shape(f'M{112+96*cos(a):.3f},{112+96*sin(a):.3f} A96,96 0,0 1,{112+96*cos(b):.3f},{112+96*sin(b):.3f}', 'none', BORDER, 1.3))
    paths += [circle(112,112,76,WHITE,'#F8E7AF',1)]
    return paths

def badge(x, y, fill, kind):
    paths = [circle(x,y,20,WHITE),circle(x,y,17,fill)]
    if kind == 'check':
        paths.append(shape(f'M{x-7},{y} l5,5 l10,-11','none',WHITE,3))
    elif kind == 'shield':
        paths.append(shape(f'M{x},{y-9} l8,3 v6 q0,7 -8,11 q-8,-4 -8,-11 v-6 Z','none',WHITE,2))
    else:
        paths.append(shape(f'M{x},{y-10} l2.8,7.2 l7.2,2.8 l-7.2,2.8 l-2.8,7.2 l-2.8,-7.2 l-7.2,-2.8 l7.2,-2.8 Z',INK))
    return paths

payments=base()+[
    tile(62,72,104,90,25,'#EDF0F4'),
    tile(60,68,104,90,25,WHITE,BORDER),
    shape('M62,94 H162','none',BORDER,1.5),
    tile(74,80,16,3,1.5,'#E2E8F0'),
    shape('M113,103 L100,124 H110 L104,143 L125,118 H114 L120,103 Z',GOLD),
    circle(64,156,8,'#742284'),
]+badge(158,72,GREEN,'check')

privacy=base()+[
    tile(66,67,94,96,25,'#EDF0F4'),
    tile(64,64,94,96,25,WHITE,BORDER),
    shape('M92,108 V96 C92,73 122,73 122,96 V108','none',INK,5),
    tile(85,105,49,37,11,GOLD),
    shape('M94,110 H123','none','#F9DF84',2),
    circle(109.5,120,4,INK),
    shape('M109.5,122 V127','none',INK,2.5),
    circle(64,156,8,GOLD),
]+badge(159,72,GREEN,'shield')

clarity=base()+[
    tile(62,72,104,90,25,'#EDF0F4'),
    tile(60,68,104,90,25,WHITE,BORDER),
    tile(80,126,13,17,5,'#E2E8F0'),
    tile(105,112,13,31,5,GOLD),
    tile(130,96,13,47,5,GREEN),
    shape('M80,106 L103,95 L120,101 L143,82','none',INK,3.2),
    shape('M134,83 L143,82 L142,91','none',INK,3.2),
    circle(62,156,8,GREEN),
]+badge(158,71,GOLD,'star')

def write(name, paths):
    xml=['<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="224dp" android:height="224dp" android:viewportWidth="224" android:viewportHeight="224">']
    svg=['<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 224 224">']
    for p in paths:
        fill=p['fill']; stroke=p['stroke']; width=p['width']; d=p['d']
        attrs=f'android:fillColor="{fill if fill != "none" else "#00000000"}" android:pathData="{d}"'
        svg_attrs=f'fill="{fill}" d="{d}"'
        if stroke:
            attrs+=f' android:strokeColor="{stroke}" android:strokeWidth="{width}" android:strokeLineCap="round" android:strokeLineJoin="round"'
            svg_attrs+=f' stroke="{stroke}" stroke-width="{width}" stroke-linecap="round" stroke-linejoin="round"'
        xml.append(f'    <path {attrs} />')
        svg.append(f'<path {svg_attrs}/>')
    xml.append('</vector>');svg.append('</svg>')
    (RES/f'{name}.xml').write_text('\n'.join(xml)+'\n',encoding='utf-8')
    markup='\n'.join(svg)
    (OUT/f'{name}.svg').write_text(markup+'\n',encoding='utf-8')
    (OUT/f'{name}.png').write_bytes(resvg_py.svg_to_bytes(svg_string=markup))

for name, paths in [('onboarding_cobros',payments),('onboarding_privacidad',privacy),('onboarding_claridad',clarity)]:
    write(name,paths)
