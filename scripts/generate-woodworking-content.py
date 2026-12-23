#!/usr/bin/env python3
"""Produce original native-resolution workshop, tool, component and bow artwork/resources."""
import argparse, io, json, hashlib
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ASSET=RES/'assets/rpg_core'
DATA=RES/'data/rpg_core'
arg=argparse.ArgumentParser();arg.add_argument('--check',action='store_true');CHECK=arg.parse_args().check
N=0
def write(path,data):
    global N
    N+=1
    data=data.encode() if isinstance(data,str) else data
    if CHECK:
        if not path.exists() or path.read_bytes()!=data:raise SystemExit('Out of date: '+str(path.relative_to(ROOT)))
    else:
        path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)
def js(path,value):write(path,json.dumps(value,indent=2,ensure_ascii=False)+'\n')
def png(path,im):
    b=io.BytesIO();im.save(b,format='PNG');write(path,b.getvalue())
def human(s):return s.replace('_',' ').title()
def rid(s):return 'rpg_core:'+s
# Each palette describes charcoal contour, dense grain, heartwood, edge highlight, and accent.
ordinary={
 'oak':['#4d3022','#906039','#bd8b51','#e4ba78','#f3cf86'],
 'spruce':['#37281d','#6d4b2e','#927040','#bb9460','#d7ab70'],
 'birch':['#554533','#a99a70','#d5c392','#f0e2b7','#fff0cf'],
 'jungle':['#533126','#a26345','#ce9565','#eeb789','#f8ce98'],
 'acacia':['#502b20','#a95431','#cc733d','#f2a063','#ffd18c'],
 'dark_oak':['#2c1b18','#56382a','#74533b','#97704e','#c19d6b'],
 'mangrove':['#48232b','#954450','#c57071','#ee9890','#ffc4b1'],
 'cherry':['#5f3449','#b06c86','#e3a0ad','#f6c6cc','#ffdee1'],
 'crimson':['#392238','#78304e','#ad4266','#d87892','#f3a6ac'],
 'warped':['#14373a','#286e66','#43a69b','#73cbb2','#abe6d0']}
magic=json.loads((ROOT/'scripts/magic_tree_catalog.json').read_text())
palettes=dict(ordinary)
for t in magic:palettes[t['id']]=t['colors'][:5]
names={t['id']:t['name'] for t in magic}
forms=['sawn_board','squared_beam','tool_haft','shaft','bow_stave','staff_blank','carved_fitting','bow']
label=['Sawn board','Squared beam','Tool haft','Shaft','Bow stave','Staff blank','Fitting','Finished bow']
def image(species,form,pull=0):
    a,b,c,d,e=palettes[species];im=Image.new('RGBA',(16,16));p=ImageDraw.Draw(im)
    if form=='sawn_board':
        p.polygon([(1,10),(10,1),(15,5),(6,14),(1,14)],fill=a)
        p.polygon([(2,10),(10,2),(14,5),(5,13),(2,12)],fill=c)
        p.polygon([(2,12),(5,13),(14,5),(14,7),(5,14),(2,13)],fill=b)
        p.line([(3,10),(10,3),(12,4)],fill=d);p.line([(5,11),(11,5)],fill=b);p.point((8,7),fill=e)
    elif form=='squared_beam':
        p.polygon([(1,9),(10,1),(15,5),(15,8),(6,15),(1,13)],fill=a)
        p.polygon([(2,9),(10,2),(14,5),(6,12)],fill=c)
        p.polygon([(6,12),(14,5),(14,8),(6,14)],fill=b)
        p.polygon([(2,10),(5,12),(5,14),(2,12)],fill=d)
        p.line([(4,9),(11,3)],fill=d);p.line([(8,10),(13,6)],fill=e);p.point((3,12),fill=b)
    elif form=='tool_haft':
        p.polygon([(1,12),(3,9),(7,6),(10,2),(13,1),(15,3),(14,5),(11,6),(8,10),(5,13),(3,15)],fill=a)
        p.polygon([(2,12),(4,10),(8,7),(11,3),(13,2),(14,3),(13,5),(10,6),(7,10),(4,14)],fill=c)
        p.line([(3,12),(8,8),(12,3)],fill=d);p.line([(2,12),(5,13)],fill=b);p.line([(6,9),(8,11)],fill=b)
        p.point((12,4),fill=e)
    elif form=='shaft':
        p.line([(2,14),(13,2)],fill=a,width=3);p.line([(2,13),(13,2)],fill=c,width=2)
        p.line([(3,12),(11,4)],fill=d);p.point((13,2),fill=e);p.point((2,14),fill=b)
    elif form=='bow_stave':
        p.line([(2,14),(3,10),(6,6),(10,3),(14,2)],fill=a,width=4)
        p.line([(2,13),(3,10),(6,6),(10,3),(14,2)],fill=c,width=2)
        p.line([(3,11),(6,7),(11,3)],fill=d);p.point((6,6),fill=e)
    elif form=='staff_blank':
        p.line([(2,14),(5,11),(8,7),(12,2)],fill=a,width=3)
        p.line([(2,13),(5,11),(8,7),(12,2)],fill=c,width=2)
        p.polygon([(10,1),(13,0),(15,2),(14,5),(11,5),(9,3)],fill=a)
        p.polygon([(11,2),(13,1),(14,2),(13,4),(11,4)],fill=d)
        p.line([(3,12),(10,5)],fill=d);p.point((12,3),fill=e)
    elif form=='carved_fitting':
        p.polygon([(2,4),(7,1),(12,3),(14,8),(10,14),(4,14),(1,10)],fill=a)
        p.polygon([(3,5),(7,2),(11,4),(13,8),(10,13),(5,13),(2,10)],fill=c)
        p.line([(3,6),(7,3),(10,4)],fill=d);p.line([(11,10),(9,12),(5,12)],fill=b)
        p.polygon([(6,5),(9,5),(11,8),(9,10),(6,10),(4,8)],fill=a)
        p.polygon([(6,6),(8,6),(9,8),(8,9),(6,9),(5,8)],fill=(0,0,0,0))
        p.point((10,5),fill=e)
    elif form=='bow':
        # Hand-drawn original four frames. Drawing pulls the string away and bends the limbs inward.
        tip1=(2+pull,13);tip2=(13,2+pull)
        curve=[tip1,(2+pull,9),(5,5),(9,2+pull),(13,2+pull)]
        grip=(6,6)
        p.line(curve,fill=a,width=3);p.line(curve,fill=c,width=2)
        p.line([(3+pull,9),(5,5),(9,3+pull)],fill=d)
        p.line([(4,5),(6,7)],fill=b,width=2);p.point(grip,fill=e)
        draw=(9+min(3,pull),9+min(3,pull))
        p.line([tip1,tip2] if pull==0 else [tip1,draw,tip2],fill='#e7d6aa')
        if pull:
            p.line([(max(1,draw[0]-8),max(1,draw[1]-8)),draw],fill='#bcb8aa')
            p.point((max(1,draw[0]-8),max(1,draw[1]-8)),fill='#eef1e4')
    else:raise AssertionError(form)
    return im
def generated(id):return {'parent':'minecraft:item/generated','textures':{'layer0':'rpg_core:item/'+id}}
def model(id,data=None):js(ASSET/'models/item'/f'{id}.json',data if data is not None else generated(id))
def itemtex(id,im):png(ASSET/'textures/item'/f'{id}.png',im)
langpath=ASSET/'lang/en_us.json';lang=json.loads(langpath.read_text())
atlas=Image.new('RGB',(950,164+len(palettes)*60),'#211b18')
ad=ImageDraw.Draw(atlas);font=ImageFont.load_default()
ad.text((12,8),'WOODWORKING / ORIGINAL NATIVE-RESOLUTION COMPONENTS',font=font,fill='#f6e5ca')
for j,l in enumerate(label):ad.text((180+j*94,32),l,font=font,fill='#c4b399')
hashes=set()
for row,species in enumerate(palettes):
    title=names.get(species,human(species))
    ad.text((12,58+row*60),title,font=font,fill='#efdfc7')
    for j,f in enumerate(forms):
        id=species+'_'+f
        im=image(species,f);itemtex(id,im)
        digest=hashlib.sha256(im.tobytes()).hexdigest()
        assert digest not in hashes,id;hashes.add(digest)
        enlarged=im.resize((48,48),Image.Resampling.NEAREST)
        x=180+j*94;y=48+row*60
        ad.rectangle((x,y,x+47,y+47),fill='#3b302a');atlas.paste(enlarged,(x,y),enlarged)
        lang['item.'+rid(id).replace(':','.')]=title+' '+human(f)
        if f=='bow':
            base=generated(id)
            # Original held transform for the diagonal silhouette. Draw states keep it.
            base['display']={
                'thirdperson_righthand':{'rotation':[-85,255,-40],'translation':[0,0,2],'scale':[0.85,0.85,0.85]},
                'thirdperson_lefthand':{'rotation':[-85,105,40],'translation':[0,0,2],'scale':[0.85,0.85,0.85]},
                'firstperson_righthand':{'rotation':[0,-80,20],'translation':[1,2,1],'scale':[0.75,0.75,0.75]},
                'firstperson_lefthand':{'rotation':[0,80,-20],'translation':[1,2,1],'scale':[0.75,0.75,0.75]}}
            base['overrides']=[]
            for frame,threshold in enumerate((0.0,0.35,0.75)):
                drawid=id+'_draw_'+str(frame)
                frame_im=image(species,f,frame+1)
                digest=hashlib.sha256(frame_im.tobytes()).hexdigest()
                assert digest not in hashes,drawid;hashes.add(digest)
                itemtex(drawid,frame_im)
                drawmodel=generated(drawid);drawmodel['display']=base['display'];model(drawid,drawmodel)
                base['overrides'].append({'predicate':{'pulling':1,'pull':threshold},'model':'rpg_core:item/'+drawid})
            model(id,base)
        else:model(id)
    # Intentionally plain building conversion, not a graded workshop action and not reversible.
    plank=('minecraft:' if species in ordinary else 'rpg_core:')+species+'_planks'
    js(DATA/'recipe'/f'{species}_board_to_planks.json',{'type':'minecraft:crafting_shapeless','category':'building',
        'ingredients':[{'item':rid(species+'_sawn_board')}],'result':{'id':plank,'count':1}})
for f in forms:
    js(DATA/'tags/item'/f'woodworking_{f}s.json',{'replace':False,'values':[rid(s+'_'+f) for s in palettes]})
# Useful vanilla arrows are an intentional end of the graded chain (no XP here).
js(DATA/'recipe/woodworking_arrows.json',{'type':'minecraft:crafting_shapeless','category':'equipment',
    'ingredients':[{'tag':'rpg_core:woodworking_shafts'},{'item':'minecraft:flint'},{'item':'minecraft:feather'}],
    'result':{'id':'minecraft:arrow','count':4}})
kitids=[]
for name,metal,colors in [('flint','minecraft:flint',('#33343b','#69717b','#b6b8b5')),
                          ('bronze','rpg_core:bronze_ingot',('#633a24','#b47945','#efb977')),
                          ('iron','minecraft:iron_ingot',('#505864','#9fa9ac','#e1e7e4')),
                          ('steel','rpg_core:steel_ingot',('#303e55','#7389a0','#c2d5ed'))]:
    id=name+'_woodworking_kit';kitids.append(id);dark,metalcol,light=colors
    im=Image.new('RGBA',(16,16));p=ImageDraw.Draw(im)
    # Saw blade, carved handle and separate chisel over a wooden carrier.
    p.polygon([(1,9),(10,1),(14,2),(15,4),(12,7),(9,8),(8,10),(6,10),(5,12),(2,13)],fill='#3a251b')
    p.polygon([(2,9),(10,2),(14,3),(14,4),(11,7),(9,7),(8,9),(6,9),(5,11),(3,11)],fill=metalcol)
    p.line([(3,9),(10,3),(13,3)],fill=light);p.line([(6,9),(9,7),(12,5)],fill=dark)
    p.polygon([(1,10),(4,9),(6,12),(3,15),(1,14)],fill='#a27548');p.line([(2,11),(3,13)],fill='#e3b678')
    p.line([(7,14),(13,8)],fill='#3c291d',width=3);p.line([(8,13),(11,10)],fill='#bd8956',width=2)
    p.line([(11,10),(14,7)],fill=metalcol,width=2);p.point((14,7),fill=light)
    itemtex(id,im);model(id)
    x=180+(len(kitids)-1)*94;y=58+len(palettes)*60
    ad.text((x,y-12),human(name),font=font,fill='#c4b399')
    large=im.resize((48,48),Image.Resampling.NEAREST)
    ad.rectangle((x,y,x+47,y+47),fill='#3b302a');atlas.paste(large,(x,y),large)
    lang['item.rpg_core.'+id]=human(name)+' Woodworking Kit'
    js(DATA/'recipe'/f'{id}.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':['MM ',' MS',' S '],
        'key':{'M':{'item':metal},'S':{'item':'minecraft:stick'}},'result':{'id':rid(id),'count':1}})
bench='woodworking_bench'
# A solid joiner's bench with front tool drawer, wood-grain side, and a used work surface.
for part in ['top','side','bottom','front']:
    im=Image.new('RGBA',(16,16),'#6d4a2d');p=ImageDraw.Draw(im)
    for y in (0,5,10,15):
        p.line((0,y,15,y),fill='#3c291e')
        if y<15:p.line((0,y+1,15,y+1),fill='#a57a48')
    if part=='top':
        p.rectangle((1,1,14,14),outline='#d9b27b')
        p.line([(3,11),(8,6),(12,3)],fill='#3c291e',width=3)
        p.line([(4,11),(8,7),(12,3)],fill='#b4bfc1',width=2)
        p.rectangle((2,10,5,13),fill='#7b5034');p.line((3,11,4,12),fill='#dca86d')
        for x in (8,10,12):p.line((x,8,x,12),fill='#c69c64')
    elif part=='front':
        p.rectangle((1,1,14,14),fill='#513620');p.rectangle((2,2,13,7),fill='#9f7647')
        p.rectangle((3,3,12,6),outline='#68492d');p.line((6,5,9,5),fill='#e0bd83')
        p.rectangle((2,9,13,13),fill='#6c4c31');p.line((2,10,13,10),fill='#a67d50')
        for x in (2,13):p.rectangle((x,8,x+1,14),fill='#39291e')
    elif part=='side':
        p.rectangle((0,0,15,3),fill='#ad8050');p.line((0,3,15,3),fill='#39291e')
        for x in (1,12):p.rectangle((x,4,x+2,15),fill='#48301e');p.line((x+1,4,x+1,15),fill='#9c7247')
        p.rectangle((4,6,11,12),outline='#48301e');p.line((5,7,10,7),fill='#c09861')
    else:p.rectangle((2,2,13,13),outline='#462d1e')
    png(ASSET/'textures/block'/f'{bench}_{part}.png',im)
    j=['top','side','bottom','front'].index(part)+4
    x=180+j*94;y=58+len(palettes)*60
    ad.text((x,y-12),human(part),font=font,fill='#c4b399')
    atlas.paste(im.resize((48,48),Image.Resampling.NEAREST),(x,y))
js(ASSET/'models/block'/f'{bench}.json',{'parent':'minecraft:block/cube','textures':{
    'up':rid('block/'+bench+'_top'),'down':rid('block/'+bench+'_bottom'),
    'north':rid('block/'+bench+'_front'),'south':rid('block/'+bench+'_side'),
    'east':rid('block/'+bench+'_side'),'west':rid('block/'+bench+'_side'),'particle':rid('block/'+bench+'_side')}})
js(ASSET/'blockstates'/f'{bench}.json',{'variants':{'':{'model':rid('block/'+bench)}}})
model(bench,{'parent':rid('block/'+bench)})
js(DATA/'loot_table/blocks'/f'{bench}.json',{'type':'minecraft:block','pools':[{'rolls':1,'conditions':[
    {'condition':'minecraft:survives_explosion'}],'entries':[{'type':'minecraft:item','name':rid(bench)}]}]})
js(DATA/'recipe'/f'{bench}.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':['PPP','SFS','S S'],
    'key':{'P':{'tag':'minecraft:planks'},'S':{'item':'minecraft:stick'},'F':{'item':'minecraft:flint'}},
    'result':{'id':rid(bench),'count':1}})
def extend_tag(path,ids):
    old=json.loads(path.read_text()) if path.exists() else {'replace':False,'values':[]}
    old['values']=[x for x in old['values'] if not isinstance(x,str) or x not in ids]+list(ids)
    js(path,old)
# This axe tag is shared with magical forestry. Preserve all existing entries, let the magic generator keep its own ordering.
axe=RES/'data/minecraft/tags/block/mineable/axe.json'
old=json.loads(axe.read_text()) if axe.exists() else {'replace':False,'values':[]}
if rid(bench) not in old['values']:old['values'].insert(0,rid(bench))
js(axe,old)
bows=[rid(s+'_bow') for s in palettes]
extend_tag(RES/'data/minecraft/tags/item/enchantable/bow.json',bows)
extend_tag(RES/'data/minecraft/tags/item/enchantable/durability.json',bows+[rid(k) for k in kitids])
extend_tag(RES/'data/c/tags/item/tools/bow.json',bows)
lang.update({'block.rpg_core.woodworking_bench':'Woodworking Bench','screen.rpg_core.woodworking':'Woodworking',
             'track.rpg_core.woodworking':'Woodworking'})
js(langpath,dict(sorted(lang.items())))
ad.text((12,58+len(palettes)*60),'Kits and bench',font=font,fill='#efdfc7')
png(ROOT/'docs/woodworking-artwork-atlas.png',atlas)
print(f'Woodworking: {N} files {"verified" if CHECK else "written"}; {len(palettes)} species, {len(palettes)*len(forms)} products, {len(hashes)} original component/bow textures.')
