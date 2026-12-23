#!/usr/bin/env python3
import hashlib, json
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
res=root/'src/main/resources'
assets=res/'assets/rpg_core'
data=res/'data/rpg_core'
species=['oak','spruce','birch','jungle','acacia','dark_oak','mangrove','cherry','crimson','warped']+[
    t['id'] for t in json.loads((root/'scripts/magic_tree_catalog.json').read_text())]
forms=['sawn_board','squared_beam','tool_haft','shaft','bow_stave','staff_blank','carved_fitting','bow']
kits=[m+'_woodworking_kit' for m in ['flint','bronze','iron','steel']]
seen=set()
def read(path):return json.loads(path.read_text())
def texture(path,alpha):
    with Image.open(path) as im:
        assert im.size==(16,16),path
        rgba=im.convert('RGBA'); assert rgba.getchannel('A').getextrema()==alpha,path
        digest=hashlib.sha256(rgba.tobytes()).hexdigest()
        assert digest not in seen, path
        seen.add(digest)
def item(id):
    model=read(assets/'models/item'/f'{id}.json')
    assert model['textures']['layer0']=='rpg_core:item/'+id
    texture(assets/'textures/item'/f'{id}.png',(0,255))
    return model
lang=read(assets/'lang/en_us.json')
for form in forms:
    tag=read(data/'tags/item'/f'woodworking_{form}s.json')
    assert set(tag['values'])=={'rpg_core:'+s+'_'+form for s in species}
for s in species:
    for f in forms:
        id=s+'_'+f; model=item(id)
        assert 'item.rpg_core.'+id in lang
        if f=='bow':
            assert len(model['overrides'])==3
            for i,override in enumerate(model['overrides']):
                assert override['model']=='rpg_core:item/'+id+'_draw_'+str(i)
                assert override['predicate']['pulling']==1
                item(id+'_draw_'+str(i))
    recipe=read(data/'recipe'/f'{s}_board_to_planks.json')
    assert recipe['ingredients']==[{'item':'rpg_core:'+s+'_sawn_board'}]
    assert recipe['result']['count']==1
for kit in kits:
    item(kit)
    assert 'item.rpg_core.'+kit in lang
    assert read(data/'recipe'/f'{kit}.json')['result']['id']=='rpg_core:'+kit
bench='woodworking_bench'
for part in ['top','side','bottom','front']:texture(assets/'textures/block'/f'{bench}_{part}.png',(255,255))
assert read(data/'recipe'/f'{bench}.json')['result']['id']=='rpg_core:'+bench
assert read(data/'loot_table/blocks'/f'{bench}.json')['pools'][0]['entries'][0]['name']=='rpg_core:'+bench
assert read(assets/'blockstates'/f'{bench}.json')['variants']['']['model']=='rpg_core:block/'+bench
assert 'rpg_core:'+bench in read(res/'data/minecraft/tags/block/mineable/axe.json')['values']
assert read(data/'recipe/woodworking_arrows.json')['ingredients'][0]['tag']=='rpg_core:woodworking_shafts'
for tag in ['enchantable/bow','enchantable/durability']:
    values=read(res/'data/minecraft/tags/item'/f'{tag}.json')['values']
    assert {'rpg_core:'+s+'_bow' for s in species}.issubset(values)
assert len(seen)==184,len(seen)
print('PASS: 16 timber families, 128 registered-product resource sets, 184 distinct original textures, 22 starter recipes, 48 bow draw frames, tags and workshop model.')
