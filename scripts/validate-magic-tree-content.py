#!/usr/bin/env python3
"""Verify magic tree resource linkage and texture integrity independently of generation."""
import hashlib
import json
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[1]
asset = root / 'src/main/resources/assets/rpg_core'
data = root / 'src/main/resources/data/rpg_core'
vanilla = data.parent / 'minecraft/tags'
trees = json.loads((root / 'scripts/magic_tree_catalog.json').read_text())
lang = json.loads((asset / 'lang/en_us.json').read_text())
hashes = set()
blocks_seen = set()

def read(path):
    return json.loads(path.read_text())

def texture(path, cutout):
    with Image.open(path) as im:
        assert im.size == (16, 16), path
        rgba = im.convert('RGBA')
        alpha = rgba.getchannel('A').getextrema()
        assert alpha == ((0, 255) if cutout else (255, 255)), path
        digest = hashlib.sha256(rgba.tobytes()).hexdigest()
        assert digest not in hashes, f'duplicate artwork: {path}'
        hashes.add(digest)

def tag(kind, label, id):
    assert id in read(vanilla / kind / (label + '.json'))['values'], (kind, label, id)

for tree in trees:
    n = tree['id']
    q = 'rpg_core:' + n
    forms = [n + '_log', n + '_wood', 'stripped_' + n + '_log', 'stripped_' + n + '_wood']
    blocks = forms + [n + '_planks', n + '_leaves', n + '_sapling']
    for b in blocks:
        assert b not in blocks_seen
        blocks_seen.add(b)
        assert 'block.rpg_core.' + b in lang
        id = 'rpg_core:' + b
        model = read(asset / 'models/block' / (b + '.json'))
        states = read(asset / 'blockstates' / (b + '.json'))['variants']
        assert set(states) == ({'axis=x', 'axis=y', 'axis=z'} if b in forms else {''}), b
        for state in states.values():
            read(asset / 'models' / (state['model'].split(':')[1] + '.json'))
        for source in model['textures'].values():
            assert (asset / 'textures' / (source.split(':')[1] + '.png')).is_file(), source
        read(asset / 'models/item' / (b + '.json'))
        loot = read(data / 'loot_table/blocks' / (b + '.json'))
        entry = loot['pools'][0]['entries'][0]
        if b.endswith('_leaves'):
            assert entry['children'][0]['name'] == id
            assert entry['children'][1]['name'] == q + '_sapling'
            assert 'cutout' in model['render_type']
        else:
            assert entry['name'] == id
        if b in forms:
            for kind in ('block', 'item'):
                tag(kind, 'logs', id)
            tag('block', 'mineable/axe', id)
        else:
            for kind in ('block','item'):
                tag(kind, b.split('_')[-1] + ('s' if b.endswith('_sapling') else ''), id)
    for t in [n+'_log',n+'_log_top','stripped_'+n+'_log','stripped_'+n+'_log_top',n+'_planks',n+'_leaves',n+'_sapling']:
        texture(asset/'textures/block'/(t+'.png'),t.endswith(('_leaves','_sapling')))
    texture(asset/'textures/item'/(n+'_resin.png'),True)
    assert 'item.rpg_core.'+n+'_resin' in lang
    read(asset/'models/item'/(n+'_resin.json'))
    assert set(read(data/'tags/item'/(n+'_logs.json'))['values']) == {'rpg_core:'+f for f in forms}
    assert read(data/'recipe'/(n+'_planks.json'))['result'] == {'id':q+'_planks','count':4}
    for b in (n+'_wood','stripped_'+n+'_wood'):
        assert read(data/'recipe'/(b+'.json'))['result'] == {'id':'rpg_core:'+b,'count':3}
    configured = read(data/'worldgen/configured_feature'/(n+'_tree.json'))
    assert configured['type'] == 'minecraft:tree'
    assert configured['config']['trunk_provider']['state']['Name'] == q+'_log'
    assert configured['config']['foliage_provider']['state']['Name'] == q+'_leaves'
    placed = read(data/'worldgen/placed_feature'/(n+'_tree.json'))
    assert placed['feature'] == q+'_tree'
    assert placed['placement'][0]['chance'] == tree['chance']
    assert placed['placement'][-2]['predicate']['state']['Name'] == q+'_sapling'
    modifier = read(data/'neoforge/biome_modifier'/('tree_'+n+'.json'))
    assert modifier['type']=='neoforge:add_features' and modifier['step']=='vegetal_decoration'
    assert modifier['features']==q+'_tree' and modifier['biomes']=='#rpg_core:has_'+n
    assert set(read(data/'tags/worldgen/biome'/('has_'+n+'.json'))['values']) == {'minecraft:'+b for b in tree['biomes']}
assert len(blocks_seen)==42 and len(hashes)==48
print(f'PASS: {len(trees)} renewable tree species, {len(blocks_seen)} blocks, 6 resin items, {len(hashes)} distinct textures, 18 recipes and 6 complete worldgen chains.')
