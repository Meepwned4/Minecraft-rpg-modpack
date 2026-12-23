#!/usr/bin/env python3
"""Original 16x16 bark/resin item sprites and standalone starter recipes."""
import argparse
import io
import json
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1]
resources = root / 'src/main/resources'
art = resources / 'assets/rpg_core'
recipes = resources / 'data/rpg_core/recipe'
check = argparse.ArgumentParser()
check.add_argument('--check', action='store_true')
args = check.parse_args()
files = 0

def write(path, content):
    global files
    files += 1
    if args.check:
        if not path.is_file() or path.read_bytes() != content:
            raise SystemExit(f'Out of date: {path.relative_to(root)}')
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(content)

def js(path, value):
    write(path, (json.dumps(value, indent=2, ensure_ascii=False) + '\n').encode())

def sprite(path, image):
    out = io.BytesIO()
    image.save(out, format='PNG')
    write(path, out.getvalue())

bark = Image.new('RGBA', (16,16))
d = ImageDraw.Draw(bark)
# Curled bark shards, hand-drawn at native resolution.
d.polygon([(2,12),(3,7),(7,2),(11,2),(13,5),(10,11),(7,14),(4,14)], fill='#34231e')
d.polygon([(3,11),(4,7),(8,3),(11,3),(12,5),(9,11),(7,13),(4,13)], fill='#98613a')
d.polygon([(4,11),(5,7),(8,4),(10,4),(9,7),(6,12)], fill='#be854e')
d.line([(5,11),(7,7),(10,4)], fill='#573726', width=1)
d.line([(4,12),(6,9)], fill='#e0a663', width=1)
d.line([(8,12),(10,9),(11,6)], fill='#633d28', width=1)
d.polygon([(8,13),(10,10),(13,8),(14,9),(13,12),(10,14)], fill='#493024')
d.line([(9,13),(11,11),(13,9)], fill='#ad7346', width=1)
d.point((11,12), fill='#d79b61')

resin = Image.new('RGBA', (16,16))
d = ImageDraw.Draw(resin)
# Golden amber globules, distinct silhouette and glints.
d.polygon([(3,8),(5,5),(8,3),(11,4),(13,7),(13,11),(10,14),(5,13),(3,11)], fill='#633817')
d.polygon([(4,8),(6,5),(8,4),(11,5),(12,8),(12,11),(10,13),(6,12),(4,11)], fill='#c17b22')
d.polygon([(5,8),(7,5),(9,5),(11,7),(11,10),(9,12),(6,11)], fill='#efb23c')
d.polygon([(6,7),(7,6),(9,6),(9,8),(7,9),(6,9)], fill='#ffdd7a')
d.point((7,7), fill='#fff1ba')
d.line([(10,9),(10,11),(8,12)], fill='#a35c19')
d.polygon([(1,12),(2,10),(4,10),(5,12),(4,14),(2,14)], fill='#824b1c')
d.line([(2,12),(3,11),(4,12)], fill='#e7a534')
d.point((3,12), fill='#ffe496')
for id, im in [('tree_bark', bark), ('tree_resin', resin)]:
    sprite(art / 'textures/item' / (id + '.png'), im)
    js(art / 'models/item' / (id + '.json'), {'parent':'minecraft:item/generated','textures':{'layer0':'rpg_core:item/'+id}})
def recipe(name, ingredients, result, count):
    js(recipes / (name + '.json'), {'type':'minecraft:crafting_shapeless','category':'misc',
        'ingredients':[{'item': item} for item in ingredients], 'result':{'id': result, 'count':count}})
recipe('bark_brown_dye', ['rpg_core:tree_bark'] * 3, 'minecraft:brown_dye', 1)
recipe('resin_torches', ['rpg_core:tree_resin','minecraft:stick'], 'minecraft:torch', 2)

langpath = art / 'lang/en_us.json'
lang = json.loads(langpath.read_text())
lang.update({'item.rpg_core.tree_bark':'Tree Bark','item.rpg_core.tree_resin':'Tree Resin',
             'screen.rpg_core.woodcutting.tab':'Forestry'})
js(langpath, dict(sorted(lang.items())))
print(f'Forestry content: {files} files {"verified" if args.check else "written"}')
