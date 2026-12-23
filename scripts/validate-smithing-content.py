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
forms=['hot_billet','sword_blade','axe_head','pickaxe_head','shovel_head','hoe_head','plate','fitting','sword','axe','pickaxe','shovel','hoe','workpiece','cast_blank','helmet','chestplate','leggings','boots','shield']
equipment=['sword','axe','pickaxe','shovel','hoe']
protection=['helmet','chestplate','leggings','boots','shield']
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
        layers=model['textures'];assert len(layers)==(2 if form in equipment or form in ('hot_billet','shield') else 1)
        for sprite in layers.values():image(sprite)
        if form in equipment:
            assert model['parent']=='minecraft:item/handheld'
            tag={'sword':'swords','axe':'axes','pickaxe':'pickaxes','shovel':'shovels','hoe':'hoes'}[form]
            assert 'rpg_core:'+id in read(r/'data/minecraft/tags/item'/f'{tag}.json')['values']
            assert 'rpg_core:'+id in read(r/'data/minecraft/tags/item/enchantable/durability.json')['values']
        if form in protection:
            assert 'rpg_core:'+id in read(r/'data/minecraft/tags/item/enchantable/durability.json')['values']
        if form=='shield':
            assert model['overrides'][0]['predicate']['blocking']==1
            blocking=read(a/'models/item'/f'{id}_blocking.json')
            assert blocking['textures']==layers
    for layer in (1,2):
        with Image.open(a/'textures/models/armor'/f'forged_{metal}_layer_{layer}.png') as im:
            assert im.size==(64,32) and im.mode=='RGBA' and im.getbbox()
for id in ['smithing_forge','smithing_anvil','casting_table','quenching_trough','armorer_bench']:
    assert read(a/'blockstates'/f'{id}.json')['variants']['']['model']=='rpg_core:block/'+id
    for spr in read(a/'models/block'/f'{id}.json')['textures'].values():image(spr)
    assert (r/'data/rpg_core/loot_table/blocks'/f'{id}.json').is_file()
for id in ['smithing_forge','smithing_anvil','forge_coke','stone_smithing_hammer','bronze_smithing_hammer','iron_smithing_hammer','steel_smithing_hammer','casting_table','quenching_trough','armorer_bench','quenching_oil']+[f+'_mold' for f in ['sword_blade','axe_head','pickaxe_head','shovel_head','hoe_head','plate','fitting']]:
    recipe=read(r/'data/rpg_core/recipe'/f'{id}.json')
    assert recipe['result']['id']=='rpg_core:'+id
assert len(manifest['alloys'])+1==16
subprocess.run(['python3',str(root/'scripts/generate-smithing-content.py'),'--check'],check=True)
print('PASS: 35 metals, 700 item identities, 350 equipment identities, 70 worn armor textures, 35 blocking shield models, 16 alloy formulas, five stations, 18 recipes, and texture references.')
