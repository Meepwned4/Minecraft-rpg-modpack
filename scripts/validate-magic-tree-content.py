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
growth_seen = set()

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
    feature_dir = data/'worldgen/configured_feature'
    configured = read(feature_dir/(n+'_tree.json'))
    assert configured['type'] == 'minecraft:simple_random_selector', n
    choices = configured['config']['features']
    forms = tree['growth_forms']
    assert len(choices) == len(forms) == 3, n
    expected = [{'feature': q+'_tree_'+f['id'], 'placement': []} for f in forms]
    assert choices == expected, n
    assert len({json.dumps((f['trunk'], f['foliage']), sort_keys=True) for f in forms}) == 3, n
    for form in forms:
        variant_id = n+'_tree_'+form['id']
        assert variant_id not in growth_seen, variant_id
        growth_seen.add(variant_id)
        variant = read(feature_dir/(variant_id+'.json'))
        assert variant['type'] == 'minecraft:tree', variant_id
        config = variant['config']
        assert config['trunk_provider']['state'] == {'Name': q+'_log', 'Properties': {'axis': 'y'}}
        assert config['foliage_provider']['state'] == {'Name': q+'_leaves', 'Properties': {
            'distance': '7', 'persistent': 'false', 'waterlogged': 'false'}}
        assert config['trunk_placer'] == form['trunk']
        assert config['foliage_placer'] == form['foliage']
        assert config['minimum_size'] == form['clearance']
        assert config['decorators'] == [] and config['force_dirt'] is False
        foliage = config['foliage_placer']
        assert foliage['type'] in {'minecraft:cherry_foliage_placer', 'minecraft:spruce_foliage_placer',
                                  'minecraft:acacia_foliage_placer', 'minecraft:fancy_foliage_placer', 'minecraft:pine_foliage_placer'}
        if foliage['type'] == 'minecraft:cherry_foliage_placer':
            for key in ('corner_hole_chance', 'wide_bottom_layer_hole_chance',
                        'hanging_leaves_chance', 'hanging_leaves_extension_chance'):
                assert 0 < foliage[key] < 1, (variant_id, key)
        trunk = config['trunk_placer']
        if trunk['type'] == 'minecraft:cherry_trunk_placer':
            start = trunk['branch_start_offset_from_top']
            assert start['min_inclusive'] < start['max_inclusive'] < 0
    assert {p.stem for p in feature_dir.glob(n+'_tree_*.json')} == {
        n+'_tree_'+f['id'] for f in forms}, n
    placed = read(data/'worldgen/placed_feature'/(n+'_tree.json'))
    assert placed['feature'] == q+'_tree'
    assert placed['placement'][0]['chance'] == tree['chance']
    assert placed['placement'][-2]['predicate']['state']['Name'] == q+'_sapling'
    modifier = read(data/'neoforge/biome_modifier'/('tree_'+n+'.json'))
    assert modifier['type']=='neoforge:add_features' and modifier['step']=='vegetal_decoration'
    assert modifier['features']==q+'_tree' and modifier['biomes']=='#rpg_core:has_'+n
    assert set(read(data/'tags/worldgen/biome'/('has_'+n+'.json'))['values']) == {'minecraft:'+b for b in tree['biomes']}
assert len(blocks_seen)==42 and len(hashes)==48 and len(growth_seen)==18
print(f'PASS: {len(trees)} renewable tree species, {len(blocks_seen)} blocks, 6 resin items, {len(hashes)} distinct textures, 18 recipes and 6 complete worldgen chains, {len(growth_seen)} distinct native growth forms.')
