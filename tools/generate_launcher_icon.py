"""Generate PagoControl's launcher from the wallet used by BrandMark.

Requires Pillow and resvg-py. Material AccountBalanceWallet geometry:
Copyright 2025 The Android Open Source Project; Apache License 2.0.
https://www.apache.org/licenses/LICENSE-2.0
"""
from pathlib import Path
from io import BytesIO
import resvg_py
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'app/src/main/res'
OUT = ROOT / 'docs/branding'
OUT.mkdir(parents=True, exist_ok=True)
BACKGROUND = '#F4C542'
FOREGROUND = '#171A16'
PATHS = [
    'M21,7.28 V5 c0,-1.1 -0.9,-2 -2,-2 H5 c-1.11,0 -2,0.9 -2,2 v14 c0,1.1 0.89,2 2,2 h14 c1.1,0 2,-0.9 2,-2 v-2.28 c0.59,-0.35 1,-0.98 1,-1.72 V9 c0,-0.74 -0.41,-1.37 -1,-1.72 Z M20,9 v6 h-7 V9 h7 Z M5,19 V5 h14 v2 h-6 c-1.1,0 -2,0.9 -2,2 v6 c0,1.1 0.9,2 2,2 h6 v2 H5 Z',
    'M16,12 m-1.5,0 a1.5,1.5 0,1 1,3 0 a1.5,1.5 0,1 1,-3 0',
]
HEADER = '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">'
NOTICE = '<!-- Wallet geometry: Copyright 2025 The Android Open Source Project. Apache-2.0: https://www.apache.org/licenses/LICENSE-2.0 -->\n'

def placement(adaptive):
    # BrandMark uses a 36dp material icon within a 72dp yellow tile.
    # Adaptive launchers show roughly the central 72dp of their 108dp canvas.
    scale = 1.5 if adaptive else 2.25
    return scale, 54 - 12.5 * scale, 54 - 12 * scale

scale, tx, ty = placement(True)
for name, color in [('ic_launcher_foreground', FOREGROUND), ('ic_launcher_monochrome', '#FFFFFF')]:
    paths = ''.join(f'<path android:fillColor="{color}" android:pathData="{path}" />\n' for path in PATHS)
    vector = f'{HEADER}\n<group android:scaleX="{scale}" android:scaleY="{scale}" android:translateX="{tx}" android:translateY="{ty}">\n{paths}</group>\n</vector>\n'
    (RES / f'drawable/{name}.xml').write_text(NOTICE + vector, encoding='utf-8')
(RES / 'drawable/ic_launcher_background.xml').write_text(
    f'{HEADER}\n<path android:fillColor="{BACKGROUND}" android:pathData="M0,0 H108 V108 H0 Z" />\n</vector>\n', encoding='utf-8')

def svg(round_icon=False, adaptive=False, export=False):
    scale, tx, ty = placement(adaptive)
    background = (f'<circle cx="54" cy="54" r="54" fill="{BACKGROUND}"/>' if round_icon else
                  f'<rect width="108" height="108" rx="{0 if export or adaptive else 36}" fill="{BACKGROUND}"/>')
    paths = ''.join(f'<path fill="{FOREGROUND}" d="{path}"/>' for path in PATHS)
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 108 108">{background}<g transform="translate({tx} {ty}) scale({scale})">{paths}</g></svg>'

export = svg(export=True)
(OUT / 'pagocontrol-icon.svg').write_text(NOTICE + export, encoding='utf-8')
(OUT / 'pagocontrol-icon.png').write_bytes(resvg_py.svg_to_bytes(svg_string=export))
(OUT / 'pagocontrol-adaptive-preview.png').write_bytes(resvg_py.svg_to_bytes(svg_string=svg(adaptive=True)))
for density, size in [('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)]:
    for suffix, rounded in [('', False), ('_round', True)]:
        data = resvg_py.svg_to_bytes(svg_string=svg(round_icon=rounded), width=size*4, height=size*4)
        Image.open(BytesIO(data)).resize((size, size), Image.Resampling.LANCZOS).save(
            RES / f'mipmap-{density}/ic_launcher{suffix}.webp', lossless=True)
