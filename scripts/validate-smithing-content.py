#!/usr/bin/env python3
"""Independent structural checks for all registered metal forms and the actual layered artwork."""
import json
import subprocess
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
r=root/'src/main/resources'
a=r/'assets/rpg_core'
manifest=json.loads((root/'scripts/material_catalog.json').read_text())
metals=['copper','iron','gold']+[o['id'] for o in manifest['ores'] if o['kind'] in ('metal','fantasy_metal')]+[m['id'] for m in manifest['alloys']]+['netherite']
forms=['hot_billet','sword_blade','axe_head','pickaxe_head','shovel_head','hoe_head','plate','fitting','sword','axe','pickaxe','shovel','hoe','workpiece']
equipment=['sword','axe','pickaxe','shovel','hoe']
lang=json.loads((a/'lang/en_us.json').read_text())
def read(p):return json.loads(p.read_text())
def image(name):
    ns,path=name.split(':')
    assert ns=='rpg_core',name
    with Image.open(a/'textures'/(path+'.png')) as im:
        assert im.size==(16,16) and im.mode=='RGBA' and im.getbbox(),name
assert len(set(metals))==35
for metal in metals:
    for form in forms:
        id='forged_'+metal+'_'+form
        model=read(a/'models/item'/f'{id}.json')
        assert 'item.rpg_core.'+id in lang
        layers=model['textures'];assert len(layers)==(2 if form in equipment or form=='hot_billet' else 1)
        for sprite in layers.values():image(sprite)
        if form in equipment:
            assert model['parent']=='minecraft:item/handheld'
            tag={'sword':'swords','axe':'axes','pickaxe':'pickaxes','shovel':'shovels','hoe':'hoes'}[form]
            assert 'rpg_core:'+id in read(r/'data/minecraft/tags/item'/f'{tag}.json')['values']
            assert 'rpg_core:'+id in read(r/'data/minecraft/tags/item/enchantable/durability.json')['values']
for id in ['smithing_forge','smithing_anvil']:
    assert read(a/'blockstates'/f'{id}.json')['variants']['']['model']=='rpg_core:block/'+id
    for spr in read(a/'models/block'/f'{id}.json')['textures'].values():image(spr)
    assert (r/'data/rpg_core/loot_table/blocks'/f'{id}.json').is_file()
for id in ['smithing_forge','smithing_anvil','forge_coke','stone_smithing_hammer','bronze_smithing_hammer','iron_smithing_hammer','steel_smithing_hammer']:
    recipe=read(r/'data/rpg_core/recipe'/f'{id}.json')
    assert recipe['result']['id']=='rpg_core:'+id
assert len(manifest['alloys'])+1==16
subprocess.run(['python3',str(root/'scripts/generate-smithing-content.py'),'--check'],check=True)
print('PASS: 35 metals, 490 item models, 175 equipment identities, 16 alloy formulas, both stations, 7 recipes, and texture references.')
