#!/usr/bin/env python3
"""Build original pixel-art, tree and forestry resources from the magic-tree manifest."""
import argparse, io, json, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
root = Path(__file__).resolve().parents[1]
res = root / 'src/main/resources'
assets = res / 'assets/rpg_core'
data = res / 'data/rpg_core'
catalog = json.loads((root/'scripts/magic_tree_catalog.json').read_text())
parser = argparse.ArgumentParser()
parser.add_argument('--check', action='store_true')
check = parser.parse_args().check
count = 0
def write(path, content):
    global count
    count += 1
    if isinstance(content,str): content=content.encode()
    if check:
        if not path.exists() or path.read_bytes()!=content: raise SystemExit(f'Out of date: {path.relative_to(root)}')
    else:
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_bytes(content)
def js(path,x): write(path,json.dumps(x,indent=2,ensure_ascii=False)+'\n')
def png(path,im):
    b=io.BytesIO(); im.save(b,format='PNG'); write(path,b.getvalue())
def tex(id): return 'rpg_core:block/'+id
def provider(name,props=None):
    state={'Name':name}
    if props: state['Properties']=props
    return {'type':'minecraft:simple_state_provider','state':state}
def item(name): return {'type':'minecraft:item','name':name}
def self_loot(name):
    return {'type':'minecraft:block','pools':[{'rolls':1,'entries':[item(name)],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
def leaf_loot(name,sapling):
    # A placed leaf or silk/shears harvest returns the leaf, not a bonus sapling.
    silk={'condition':'minecraft:match_tool','predicate':{'predicates':{'minecraft:enchantments':[{'enchantments':'minecraft:silk_touch','levels':{'min':1}}]}}}
    shears={'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}
    leaf=item(name); leaf['conditions']=[{'condition':'minecraft:any_of','terms':[shears,silk]}]
    seed=item(sapling); seed['conditions']=[{'condition':'minecraft:survives_explosion'},{'condition':'minecraft:random_chance','chance':0.075}]
    return {'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[leaf,seed]}]}]}
def shaped(name,ingredient,result):
    js(data/'recipe'/f'{name}.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':['##','##'],'key':{'#':{'item':ingredient}},'result':{'id':result,'count':3}})
def make_art(t,idx):
    a,b,c,d,e,f,g,h,i=t['colors']; rng=random.Random(4700+idx)
    art={}
    # Bark: layered vertical furrows, segmented flecks and distinctive arcane veins.
    for stripped in (False,True):
        im=Image.new('RGBA',(16,16),c if stripped else b); dr=ImageDraw.Draw(im)
        for x in range(16):
            col=rng.choice([b,c,c,d] if stripped else [a,a,b,b,c])
            for y in range(16):
                if rng.random()<.16: col=rng.choice([b,c,d] if stripped else [a,b,c])
                dr.point((x,y),fill=col)
        for k in range(4):
            x=(k*4+idx)%16
            dr.line([(x,0),(x,5),(min(15,x+1),9),(x,15)],fill=b if stripped else a)
        for k in range(2 if stripped else 3):
            x=2+((k*5+idx*2)%12); y=(k*6+idx)%13
            dr.line([(x,y),(x,y+2),(min(15,x+2),y+3)],fill=e)
            dr.point((x,y+1),fill=f)
        art[('stripped_' if stripped else '')+'log']=im
        top=Image.new('RGBA',(16,16),c); dr=ImageDraw.Draw(top)
        dr.rectangle((0,0,15,15),outline=c if stripped else a,width=1 if stripped else 2)
        for r in (2,4,6):
            dr.rounded_rectangle((r,r,15-r,15-r),radius=2,outline=b if r!=4 else d,width=1)
        dr.point((7,7),fill=e); dr.point((8,8),fill=f)
        dr.line([(7,7),(5,5),(5,3)],fill=e)
        art[('stripped_' if stripped else '')+'log_top']=top
    im=Image.new('RGBA',(16,16),c); dr=ImageDraw.Draw(im)
    for y in range(0,16,4):
        dr.rectangle((0,y,15,y+3),fill=rng.choice([b,c,c,d]))
        dr.line((0,y+3,15,y+3),fill=a)
        dr.line((0,y,15,y),fill=d)
        join=(y*3+idx*2)%13+1; dr.line((join,y,join,y+2),fill=b)
        for _ in range(4):
            x=rng.randrange(14); yy=y+rng.randint(1,2); dr.line((x,yy,min(15,x+rng.randint(1,3)),yy),fill=rng.choice([b,c,d]))
        dr.point(((join+6)%16,y+1),fill=e)
    art['planks']=im
    # Directional clusters and holes; no green biome tint. Some negative space for layered canopies.
    im=Image.new('RGBA',(16,16)); dr=ImageDraw.Draw(im)
    for yy in range(0,16,4):
        for xx in range(0,16,4):
            off=rng.choice([0,1]); fill=rng.choice([g,h,h,i])
            if rng.random()<.10: continue
            dr.polygon([(xx,yy+1),(xx+2,yy),(xx+3,yy+1),(xx+3,yy+3),(xx+1,yy+3),(xx,yy+2)],fill=fill)
            dr.line([(xx+off,yy+2),(xx+2,yy+1)],fill=i)
            dr.point((xx+2,yy+2),fill=g)
            if rng.random()<(.42 if idx!=2 else .18):
                dr.point((xx+1,yy+1),fill=e)
                if idx in (1,3,4): dr.point((xx+1,yy),fill=f)
    art['leaves']=im
    # Hand-designed miniature silhouettes: tall, flowering, narrow, forked, drooping, crooked.
    shapes=[[(7,14),(7,7),(4,4),(8,8),(11,3)],[(7,14),(8,8),(3,6),(8,8),(12,5)],
            [(7,14),(7,5),(5,2),(7,5),(9,3)],[(7,14),(8,8),(4,3),(8,8),(12,3)],
            [(7,14),(7,5),(3,5),(2,9),(7,5),(11,5),(13,9)],[(6,14),(8,10),(6,6),(9,3),(6,6),(3,3)]]
    im=Image.new('RGBA',(16,16)); dr=ImageDraw.Draw(im)
    dr.line(shapes[idx],fill=a,width=2); dr.line(shapes[idx],fill=c,width=1)
    for x,y in ((x,y) for x,y in shapes[idx] if y<=9):
        dr.ellipse((max(0,x-2),max(0,y-2),min(15,x+2),min(15,y+2)),fill=g)
        dr.ellipse((max(0,x-1),max(0,y-2),min(15,x+2),y+1),fill=h)
        dr.point((x,y),fill=e); dr.point((min(15,x+1),max(0,y-1)),fill=f)
    dr.line([(4,14),(7,12),(10,15)],fill=b)
    art['sapling']=im
    im=Image.new('RGBA',(16,16)); dr=ImageDraw.Draw(im)
    dr.polygon([(7,1),(10,4),(13,8),(13,11),(10,14),(5,14),(2,11),(3,8),(5,5)],fill=a)
    dr.polygon([(7,2),(9,5),(12,8),(12,11),(9,13),(5,13),(3,10),(5,6)],fill=h)
    dr.polygon([(7,4),(9,6),(11,9),(10,11),(7,12),(5,10),(5,8)],fill=e)
    dr.line([(7,5),(6,7),(6,9)],fill=f); dr.point((7,7),fill=f)
    dr.point((10,11),fill=d); dr.line([(10,12),(8,13)],fill=b)
    art['resin']=im
    return art
langpath=assets/'lang/en_us.json'
lang=json.loads(langpath.read_text())
tags={}
def tag(kind,name,values):
    tags.setdefault((kind,name),[]).extend(values)
atlas=Image.new('RGB',(940,60+len(catalog)*84),'#20252d'); ad=ImageDraw.Draw(atlas)
# Default embedded Pillow font keeps atlas deterministic across machines.
font=ImageFont.load_default()
ad.text((12,12),'MAGICAL FORESTRY / ORIGINAL 16 x 16 TEXTURES',font=font,fill='#e4e8ed')
labels=['Log','End grain','Stripped','Stripped end','Planks','Leaves','Sapling','Resin']
for j,label in enumerate(labels): ad.text((224+j*88,35),label,font=font,fill='#b5c4cc')
java=['package io.github.meepwned4.rpgcore.core;','','import java.util.*;','','/** Generated from scripts/magic_tree_catalog.json. Stable ordering is the forestry mask ABI. */','public final class MagicTreeCatalog {','    private MagicTreeCatalog() {}','    public record Tree(String id, String role, MaterialProperties.Properties properties, MaterialTraits traits, String rule, int light) {','        public String timber() { return "rpg_core:" + id + "_timber"; }','        public String resin() { return "rpg_core:" + id + "_resin"; }','        public List<String> timberForms() { return List.of(id + "_log", id + "_wood", "stripped_" + id + "_log", "stripped_" + id + "_wood"); }','    }','    public static final List<Tree> TREES = List.of(']
for idx,t in enumerate(catalog):
    n=t['id']; title=t['name']; q='rpg_core:'+n
    rule='species '+n+' '+' '.join(map(str,t['forestry']))
    java.append('        new Tree("%s", "%s", new MaterialProperties.Properties(%s), new MaterialTraits(%s, %s), "%s", %s)%s'%(n,t['role'],', '.join(map(str,t['stats'])),t['affinity'],t['flags'],rule,t['light'],',' if idx+1<len(catalog) else ''))
    art=make_art(t,idx)
    forms=[n+'_log',n+'_wood','stripped_'+n+'_log','stripped_'+n+'_wood']
    blocks=forms+[n+'_planks',n+'_leaves',n+'_sapling']
    for key,im in art.items():
        dest=assets/'textures'/('item' if key=='resin' else 'block')
        id=('stripped_'+n+key[len('stripped'):]) if key.startswith('stripped') else n+'_'+key
        png(dest/(id+'.png'),im)
    y=56+idx*84
    ad.text((12,y+12),title,font=font,fill='#ffffff')
    ad.text((12,y+30),t['role'],font=font,fill='#a7b9c6')
    for j,key in enumerate(['log','log_top','stripped_log','stripped_log_top','planks','leaves','sapling','resin']):
        im=art[key].resize((64,64),Image.Resampling.NEAREST); x=224+j*88
        ad.rectangle((x,y,x+63,y+63),fill='#353c48'); atlas.paste(im,(x,y),im)
    for block in blocks:
        full='rpg_core:'+block
        is_pillar=block in forms
        if is_pillar:
            bark=('stripped_' if block.startswith('stripped_') else '')+n+'_log'
            end=bark if block.endswith('_wood') else bark+'_top'
            model={'parent':'minecraft:block/cube_column','textures':{'side':tex(bark),'end':tex(end)}}
            horizontal={'parent':'minecraft:block/cube_column_horizontal','textures':model['textures']}
            js(assets/'models/block'/f'{block}_horizontal.json',horizontal)
            variants={'axis=y':{'model':'rpg_core:block/'+block},'axis=x':{'model':'rpg_core:block/'+block+'_horizontal','x':90,'y':90},'axis=z':{'model':'rpg_core:block/'+block+'_horizontal','x':90}}
        else:
            model={'parent':'minecraft:block/cube_all','textures':{'all':tex(block)}}
            if block.endswith('_leaves'): model['render_type']='minecraft:cutout_mipped'
            if block.endswith('_sapling'):
                model={'parent':'minecraft:block/cross','textures':{'cross':tex(block)},'render_type':'minecraft:cutout'}
            variants={'':{'model':'rpg_core:block/'+block}}
        js(assets/'models/block'/f'{block}.json',model)
        js(assets/'blockstates'/f'{block}.json',{'variants':variants})
        imodel={'parent':'rpg_core:block/'+block} if not block.endswith('_sapling') else {'parent':'minecraft:item/generated','textures':{'layer0':tex(block)}}
        js(assets/'models/item'/f'{block}.json',imodel)
        js(data/'loot_table/blocks'/f'{block}.json',leaf_loot(full,q+'_sapling') if block.endswith('_leaves') else self_loot(full))
        lang['block.rpg_core.'+block]=('Stripped ' if block.startswith('stripped_') else '')+title+' '+block.split('_')[-1].title()
    js(assets/'models/item'/f'{n}_resin.json',{'parent':'minecraft:item/generated','textures':{'layer0':'rpg_core:item/'+n+'_resin'}})
    lang['item.rpg_core.'+n+'_resin']=title+' Resin'
    for kind in ('block','item'):
        tag(kind,'logs',['rpg_core:'+s for s in forms])
        if n!='emberbark': tag(kind,'logs_that_burn',['rpg_core:'+s for s in forms])
        for suffix,tagname in [('planks','planks'),('leaves','leaves'),('sapling','saplings')]:
            tag(kind,tagname,[q+'_'+suffix])
    tag('block','mineable/axe',['rpg_core:'+s for s in forms]+[q+'_planks']); tag('block','mineable/hoe',[q+'_leaves'])
    js(data/'tags/item'/f'{n}_logs.json',{'replace':False,'values':['rpg_core:'+s for s in forms]})
    js(data/'recipe'/f'{n}_planks.json',{'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'tag':'rpg_core:'+n+'_logs'}],'result':{'id':q+'_planks','count':4}})
    shaped(n+'_wood',q+'_log',q+'_wood'); shaped('stripped_'+n+'_wood','rpg_core:stripped_'+n+'_log','rpg_core:stripped_'+n+'_wood')
    foliage={'type':'minecraft:blob_foliage_placer','height':t['crown'],'offset':0,'radius':t['radius']}
    trunk={'type':'minecraft:straight_trunk_placer','base_height':t['height'],'height_rand_a':2,'height_rand_b':1}
    minimum={'type':'minecraft:two_layers_feature_size','limit':1,'lower_size':0,'upper_size':t['radius']}
    if t['shape']=='conifer':
        foliage={'type':'minecraft:spruce_foliage_placer','radius':2,'offset':1,'trunk_height':2}
        minimum['limit']=2
    elif t['shape']=='flat':
        foliage={'type':'minecraft:acacia_foliage_placer','offset':0,'radius':3}
        trunk['type']='minecraft:forking_trunk_placer'
        minimum['upper_size']=3
    elif t['shape']=='fancy':
        foliage={'type':'minecraft:fancy_foliage_placer','height':4,'offset':3,'radius':2}
        trunk.update(type='minecraft:fancy_trunk_placer',base_height=7,height_rand_a=4,height_rand_b=0)
        minimum={'type':'minecraft:two_layers_feature_size','limit':0,'lower_size':0,'upper_size':1,'min_clipped_height':5}
    elif t['shape']=='forked':
        trunk['type']='minecraft:forking_trunk_placer'
        foliage['height']=4
    elif t['shape']=='willow':
        # Low broad canopy with a longer skirt than the round forms.
        foliage.update(height=5,offset=0,radius=3)
    js(data/'worldgen/configured_feature'/f'{n}_tree.json',{'type':'minecraft:tree','config':{
        'decorators':[],'dirt_provider':provider('minecraft:dirt'),'foliage_placer':foliage,
        'foliage_provider':provider(q+'_leaves',{'distance':'7','persistent':'false','waterlogged':'false'}),
        'force_dirt':False,'ignore_vines':True,'minimum_size':minimum,
        'trunk_placer':trunk,
        'trunk_provider':provider(q+'_log',{'axis':'y'})}})
    js(data/'worldgen/placed_feature'/f'{n}_tree.json',{'feature':q+'_tree','placement':[
        {'type':'minecraft:rarity_filter','chance':t['chance']},{'type':'minecraft:in_square'},
        {'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING_NO_LEAVES'},
        {'type':'minecraft:block_predicate_filter','predicate':{'type':'minecraft:would_survive','state':{'Name':q+'_sapling','Properties':{'stage':'0'}}}},{'type':'minecraft:biome'}]})
    js(data/'tags/worldgen/biome'/f'has_{n}.json',{'replace':False,'values':['minecraft:'+b for b in t['biomes']]})
    js(data/'neoforge/biome_modifier'/f'tree_{n}.json',{'type':'neoforge:add_features','biomes':'#rpg_core:has_'+n,'features':q+'_tree','step':'vegetal_decoration'})
java += ['    );','    public static Optional<Tree> forTimber(String id) { return TREES.stream().filter(t -> t.timber().equals(id)).findFirst(); }',
         '    public static Optional<Tree> forItem(String id) {','        return TREES.stream().filter(t -> t.resin().equals(id) || id.equals("rpg_core:" + t.id() + "_planks")','                || t.timberForms().stream().anyMatch(form -> id.equals("rpg_core:" + form))).findFirst();','    }','}']
write(root/'src/main/java/io/github/meepwned4/rpgcore/core/MagicTreeCatalog.java','\n'.join(java)+'\n')
for (kind,name),values in tags.items():
    path=res/'data/minecraft/tags'/kind/(name+'.json')
    # Own magic-tree entries but preserve pre-existing ore or external additions to combined tags.
    old=json.loads(path.read_text()) if path.exists() else {'replace':False,'values':[]}
    own=set(values)
    old['values']=[v for v in old['values'] if not isinstance(v,str) or v not in own]+values
    js(path,old)
js(langpath,dict(sorted(lang.items())))
png(root/'docs/magic-tree-artwork-atlas.png',atlas)
print(f'Magic tree content: {count} files '+('verified' if check else 'written'))
