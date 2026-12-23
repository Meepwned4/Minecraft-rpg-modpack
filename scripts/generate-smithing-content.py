#!/usr/bin/env python3
"""Original tintable Smithing sprites, complete material-specific models, and recipe catalog."""
import argparse, io, json
from collections import Counter
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';A=RES/'assets/rpg_core';D=RES/'data/rpg_core'
cat=json.loads((ROOT/'scripts/material_catalog.json').read_text())
p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');check=p.parse_args().check
n=0
def write(path,x):
    global n
    n+=1;x=x.encode() if isinstance(x,str) else x
    if check:
        if not path.exists() or path.read_bytes()!=x:raise SystemExit('Out of date: '+str(path.relative_to(ROOT)))
    else:path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(x)
def js(path,x):write(path,json.dumps(x,indent=2,ensure_ascii=False)+'\n')
def png(path,im):
    f=io.BytesIO();im.save(f,format='PNG');write(path,f.getvalue())
def rid(id):return 'rpg_core:'+id
def human(id):return id.replace('_',' ').title()
metal=[]
for id,color in [('copper','da9061'),('iron','c5c4c7'),('gold','f6cf56')]:
    metal.append((id,'minecraft:raw_'+id,'minecraft:'+id+'_ingot',color))
for ore in cat['ores']:
    if ore['kind'] in ('metal','fantasy_metal'):
        metal.append((ore['id'],rid('raw_'+ore['id']),rid(ore['id']+'_ingot'),ore['color']))
for alloy in cat['alloys']:
    metal.append((alloy['id'],None,rid(alloy['id']+'_ingot'),alloy['color']))
metal.append(('netherite',None,'minecraft:netherite_ingot','78717f'))
assert len(metal)==35
alloys=[(a['id'],a['ingredients'],a['count']) for a in cat['alloys']]+[
    ('netherite',['minecraft:netherite_scrap']*4+['minecraft:gold_ingot']*4,1)]
java=['package io.github.meepwned4.rpgcore.core;','','import java.util.*;','',
      '/** Generated from scripts/material_catalog.json by generate-smithing-content.py. */',
      'public final class SmithingCatalog {','    private SmithingCatalog() {}',
      '    public record Metal(String id, String raw, String ingot, int color) {',
      '        public String material() { return "rpg_core:" + id; }',
      '        public MaterialProperties.Properties properties() { return MaterialProperties.BY_MATERIAL.get(material()); }',
      '        public String product(Smithing.Form form) { return "rpg_core:forged_" + id + "_" + form.suffix(); }','    }',
      '    public record Alloy(String metal, Map<String,Integer> ingredients, int count) {',
      '        public Alloy { ingredients = Map.copyOf(ingredients); }','    }',
      '    public static final List<Metal> METALS = List.of(']
for i,(id,raw,ingot,color) in enumerate(metal):
    java.append('        new Metal("%s", %s, "%s", 0x%s)%s'%(id,('"'+raw+'"') if raw else 'null',ingot,color,',' if i+1<len(metal) else ''))
java+=['    );','    public static final List<Alloy> ALLOYS = List.of(']
for i,(id,ingredients,count) in enumerate(alloys):
    entries=', '.join('Map.entry("%s", %s)'%(k,v) for k,v in sorted(Counter(ingredients).items()))
    java.append('        new Alloy("%s", Map.ofEntries(%s), %s)%s'%(id,entries,count,',' if i+1<len(alloys) else ''))
java+=['    );','}']
write(ROOT/'src/main/java/io/github/meepwned4/rpgcore/core/SmithingCatalog.java','\n'.join(java)+'\n')
# Gray luminance masks are tinted by the server's item identity; the independent handle
# layer uses the species of actual woodworking haft. All artwork is newly drawn.
forms=['hot_billet','sword_blade','axe_head','pickaxe_head','shovel_head','hoe_head','plate','fitting','sword','axe','pickaxe','shovel','hoe','workpiece']
equipment=['sword','axe','pickaxe','shovel','hoe']
def sprite(form):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    a='#363636';b='#7d7d7d';c='#bfbfbf';h='#f4f4f4';g='#a5a5a5'
    if form=='hot_billet':
        d.polygon([(1,8),(5,4),(13,4),(15,8),(12,12),(2,12)],fill=a)
        d.polygon([(2,8),(5,5),(13,5),(14,8),(11,10),(2,10)],fill=c)
        d.polygon([(2,10),(11,10),(14,8),(12,11),(2,11)],fill=b);d.line((4,7,12,7),fill=h)
    elif form=='workpiece':
        d.polygon([(1,11),(2,7),(5,6),(9,2),(13,3),(15,6),(12,9),(9,10),(6,14),(3,14)],fill=a)
        d.polygon([(2,10),(4,7),(6,7),(10,3),(13,4),(14,6),(11,8),(8,9),(5,13),(3,13)],fill=c)
        d.line([(5,8),(10,4),(13,5)],fill=h);d.line([(4,12),(7,9),(10,8)],fill=b)
        for x,y in [(4,9),(8,7),(10,6),(6,11)]:d.point((x,y),fill=b)
    elif form in ('sword_blade','sword'):
        d.polygon([(3,9),(11,1),(15,0),(14,4),(6,12)],fill=a)
        d.polygon([(4,9),(12,2),(14,1),(13,4),(6,11)],fill=c)
        d.line([(5,9),(12,2)],fill=h);d.line([(6,10),(13,3)],fill=b)
        if form=='sword':
            d.line([(2,8),(7,13)],fill=a,width=3);d.line([(2,8),(7,13)],fill=c)
            d.point((1,14),fill=c)
    elif form in ('axe_head','axe'):
        d.polygon([(5,3),(11,0),(15,1),(15,6),(10,9),(8,7),(5,7)],fill=a)
        d.polygon([(6,3),(11,1),(14,2),(14,6),(10,8),(8,6),(6,6)],fill=c)
        d.line([(13,2),(14,3),(14,5),(11,7)],fill=h);d.rectangle((6,4,8,5),fill=b)
    elif form in ('pickaxe_head','pickaxe'):
        d.polygon([(1,2),(7,0),(12,2),(15,6),(15,9),(11,5),(7,3),(3,4),(0,6)],fill=a)
        d.polygon([(1,3),(7,1),(12,3),(14,6),(11,4),(7,2),(3,3),(1,4)],fill=c)
        d.line([(4,2),(7,1),(12,3)],fill=h);d.rectangle((7,3,9,5),fill=b)
    elif form in ('shovel_head','shovel'):
        d.polygon([(6,4),(10,0),(14,1),(15,5),(11,9),(8,8),(6,7)],fill=a)
        d.polygon([(7,4),(10,1),(13,2),(14,5),(11,8),(8,7)],fill=c)
        d.line([(10,2),(13,3),(13,5)],fill=h);d.line([(7,5),(9,7)],fill=b)
    elif form in ('hoe_head','hoe'):
        d.polygon([(3,4),(9,1),(14,1),(15,5),(11,6),(9,4),(5,7),(3,7)],fill=a)
        d.polygon([(4,4),(9,2),(13,2),(14,4),(11,5),(9,3),(5,6),(4,6)],fill=c)
        d.line([(9,2),(13,2),(14,3)],fill=h);d.point((5,5),fill=b)
    elif form=='plate':
        d.polygon([(1,5),(10,1),(15,5),(15,11),(6,15),(1,11)],fill=a)
        d.polygon([(2,5),(10,2),(14,5),(14,10),(6,14),(2,10)],fill=c)
        d.line([(3,5),(10,3),(13,5)],fill=h);d.line([(3,10),(6,13),(13,10)],fill=b)
        for pt in [(3,6),(10,4),(12,9),(6,12)]:d.point(pt,fill=g)
    elif form=='fitting':
        d.ellipse((3,1,12,14),fill=a);d.ellipse((4,2,11,13),fill=c);d.ellipse((6,4,9,11),fill=(0,0,0,0))
        d.line([(5,3),(8,2),(10,4)],fill=h);d.line([(10,9),(8,12),(6,12)],fill=b)
    return im
def haft(kind):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    end={'sword':(4,11),'axe':(8,5),'pickaxe':(8,4),'shovel':(9,7),'hoe':(6,5)}[kind]
    d.line([(1,14),end],fill='#454545',width=3);d.line([(2,13),end],fill='#bdbdbd',width=2)
    d.line([(3,12),(end[0]-1,end[1]+1)],fill='#eeeeee');d.point((2,14),fill='#7a7a7a')
    return im
masks={f:sprite(f) for f in forms}
handle={f:haft(f) for f in equipment}
for f,im in masks.items():png(A/'textures/item/smithing'/f'{f}.png',im)
for f,im in handle.items():png(A/'textures/item/smithing'/f'{f}_haft.png',im)
glow=Image.new('RGBA',(16,16));dr=ImageDraw.Draw(glow);dr.line([(3,8),(6,6),(12,6)],fill='#ffbc85');dr.point((4,9),fill='#ff7849')
png(A/'textures/item/smithing/hot_glow.png',glow)
lp=A/'lang/en_us.json';lang=json.loads(lp.read_text())
def model(id,textures,parent='minecraft:item/generated'):
    js(A/'models/item'/f'{id}.json',{'parent':parent,'textures':textures})
for id,raw,ingot,color in metal:
    for form in forms:
        item='forged_'+id+'_'+form
        tex={'layer0':rid('item/smithing/'+form)}
        if form in equipment:tex['layer1']=rid('item/smithing/'+form+'_haft')
        if form=='hot_billet':tex['layer1']=rid('item/smithing/hot_glow')
        model(item,tex,'minecraft:item/handheld' if form in equipment else 'minecraft:item/generated')
        lang['item.rpg_core.'+item]=human(id)+' '+human(form)
def tag(path,values):
    old=json.loads(path.read_text()) if path.exists() else {'replace':False,'values':[]}
    own=set(values);old['values']=[v for v in old['values'] if not isinstance(v,str) or v not in own]+list(values)
    js(path,old)
for form in forms:
    values=[rid('forged_'+id+'_'+form) for id,_,_,_ in metal]
    tag(D/'tags/item'/f'smithing_{form}s.json',values)
    if form in equipment:
        label={'sword':'swords','axe':'axes','pickaxe':'pickaxes','shovel':'shovels','hoe':'hoes'}[form]
        tag(RES/'data/minecraft/tags/item'/f'{label}.json',values)
        tag(RES/'data/c/tags/item/tools'/f'{form}.json',values)
# Add the Smithing products before previous generators' owned entries, keeping all checks reproducible.
def prepend_tag(path,values):
    old=json.loads(path.read_text()) if path.exists() else {'replace':False,'values':[]}
    own=set(values);old['values']=list(values)+[v for v in old['values'] if not isinstance(v,str) or v not in own]
    js(path,old)
alltools=[rid('forged_'+id+'_'+f) for id,_,_,_ in metal for f in equipment]
hammerids=[]
for id,ingredient,col in [('stone','minecraft:cobblestone','#969193'),('bronze',rid('bronze_ingot'),'#d59c61'),('iron','minecraft:iron_ingot','#d1d2d5'),('steel',rid('steel_ingot'),'#9eaac0')]:
    item=id+'_smithing_hammer';hammerids.append(rid(item));im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    d.line([(1,14),(10,5)],fill='#3b291e',width=3);d.line([(2,13),(10,5)],fill='#b38a60',width=2)
    d.polygon([(4,4),(8,0),(15,5),(11,9)],fill='#323239');d.polygon([(5,4),(8,1),(14,5),(11,8)],fill=col)
    d.line([(7,3),(8,2),(13,5)],fill='#ece3c9');d.line([(9,7),(11,8)],fill='#706052')
    png(A/'textures/item'/f'{item}.png',im);model(item,{'layer0':rid('item/'+item)},'minecraft:item/handheld')
    lang['item.rpg_core.'+item]=human(id)+' Smithing Hammer'
    shaft={'item':'minecraft:stick'} if id=='stone' else {'tag':'rpg_core:woodworking_tool_hafts'}
    js(D/'recipe'/f'{item}.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':['MMM',' S '],
        'key':{'M':{'item':ingredient},'S':shaft},'result':{'id':rid(item),'count':1}})
prepend_tag(RES/'data/minecraft/tags/item/enchantable/durability.json',alltools+hammerids)
tag(RES/'data/minecraft/tags/item/enchantable/mining.json',[rid('forged_'+id+'_'+f) for id,_,_,_ in metal for f in equipment if f!='sword'])
tag(RES/'data/minecraft/tags/item/enchantable/sword.json',[rid('forged_'+id+'_sword') for id,_,_,_ in metal])
tag(RES/'data/minecraft/tags/item/enchantable/weapon.json',[rid('forged_'+id+'_'+f) for id,_,_,_ in metal for f in ['sword','axe']])
# Coke is an explicit higher-heat fuel, not a free material or a Smithing XP action.
im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
d.polygon([(2,8),(6,2),(12,3),(14,8),(11,14),(5,13)],fill='#292b32')
d.polygon([(3,8),(6,3),(11,4),(13,8),(10,12),(5,12)],fill='#4b4c58')
d.line([(4,8),(7,5),(10,5)],fill='#90939a');d.line([(8,10),(12,8)],fill='#796c66')
png(A/'textures/item/forge_coke.png',im);model('forge_coke',{'layer0':rid('item/forge_coke')});lang['item.rpg_core.forge_coke']='Forge Coke'
js(D/'recipe/forge_coke.json',{'type':'minecraft:smelting','category':'misc','ingredient':{'item':'minecraft:coal'},
    'result':{'id':rid('forge_coke')},'experience':0.0,'cookingtime':200})
for block in ['smithing_forge','smithing_anvil']:
    for part in ['top','side','front','bottom']:
        im=Image.new('RGBA',(16,16),'#554944' if block.endswith('forge') else '#73777f');d=ImageDraw.Draw(im)
        for y in (0,5,10,15):
            d.line((0,y,15,y),fill='#332f32')
            if y<15:d.line((0,y+1,15,y+1),fill='#a18a7c' if block.endswith('forge') else '#aab0b7')
        if block.endswith('forge'):
            if part=='front':
                d.rectangle((2,2,13,13),fill='#2e2729');d.rounded_rectangle((3,4,12,12),radius=2,fill='#221c1e')
                d.rectangle((4,9,11,12),fill='#8f4328');d.polygon([(4,10),(6,6),(7,10),(9,5),(11,11)],fill='#e98332')
                d.point((9,9),fill='#ffcf77')
            elif part=='top':
                d.rectangle((1,1,14,14),fill='#403438',outline='#9d7970',width=2);d.rectangle((3,3,12,12),fill='#251e24')
                for x,y in [(4,5),(8,4),(10,7),(5,10),(9,11)]:d.rectangle((x,y,x+1,y+1),fill='#c85e34')
            else:d.rectangle((2,3,13,12),outline='#47393b');d.line((3,4,12,4),fill='#8f7568')
        elif part=='top':
            d.rectangle((1,1,14,14),fill='#4a505a');d.polygon([(1,5),(4,3),(11,3),(14,7),(11,11),(3,11)],fill='#a7b0bc')
            d.line((4,4,11,4),fill='#dce5ee');d.line((4,9,11,9),fill='#6b7484')
        else:
            d.rectangle((0,0,15,4),fill='#89939e');d.rectangle((3,5,12,10),fill='#3c404b')
            d.rectangle((1,11,14,15),fill='#626b74');d.line((2,11,13,11),fill='#c8d0d5')
        png(A/'textures/block'/f'{block}_{part}.png',im)
    js(A/'models/block'/f'{block}.json',{'parent':'minecraft:block/cube','textures':{
        'up':rid('block/'+block+'_top'),'down':rid('block/'+block+'_bottom'),'north':rid('block/'+block+'_front'),
        'south':rid('block/'+block+'_side'),'east':rid('block/'+block+'_side'),'west':rid('block/'+block+'_side'),
        'particle':rid('block/'+block+'_side')}})
    js(A/'blockstates'/f'{block}.json',{'variants':{'':{'model':rid('block/'+block)}}})
    js(A/'models/item'/f'{block}.json',{'parent':rid('block/'+block)})
    js(D/'loot_table/blocks'/f'{block}.json',{'type':'minecraft:block','pools':[{'rolls':1,'conditions':[{'condition':'minecraft:survives_explosion'}],
        'entries':[{'type':'minecraft:item','name':rid(block)}]}]})
    lang['block.rpg_core.'+block]=human(block)
js(D/'recipe/smithing_forge.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':['BBB','BFB','BBB'],
    'key':{'B':{'item':'minecraft:cobblestone'},'F':{'item':'minecraft:furnace'}},'result':{'id':rid('smithing_forge'),'count':1}})
js(D/'recipe/smithing_anvil.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':['III',' S ','SSS'],
    'key':{'I':{'item':'minecraft:iron_ingot'},'S':{'item':'minecraft:cobblestone'}},'result':{'id':rid('smithing_anvil'),'count':1}})
picktag=RES/'data/minecraft/tags/block/mineable/pickaxe.json'
pick=json.loads(picktag.read_text());pick['values']=sorted(set(pick['values'])|{rid('smithing_forge'),rid('smithing_anvil')});js(picktag,pick)
lang.update({'screen.rpg_core.smithing_forge':'Metalworking Forge','screen.rpg_core.smithing_anvil':'Smithing Anvil'})
js(lp,dict(sorted(lang.items())))
# Review atlas is actual palette-multiplied art, including sample haft tones.
def tint(im,color):
    rgb=tuple(int(color[i:i+2],16) for i in (0,2,4));out=Image.new('RGBA',im.size)
    out.putdata([(r*rgb[0]//255,g*rgb[1]//255,b*rgb[2]//255,a) for r,g,b,a in im.getdata()]);return out
atlas=Image.new('RGB',(1144,65+len(metal)*38),'#292324');ad=ImageDraw.Draw(atlas);font=ImageFont.load_default()
ad.text((12,12),'SMITHING / ORIGINAL METAL MASKS + MATERIAL TINTS + INDEPENDENT HAFT LAYERS',font=font,fill='#ecd9bf')
for j,f in enumerate(forms):ad.text((163+j*69,35),human(f),font=font,fill='#bcd0d7')
for i,(id,_,_,color) in enumerate(metal):
    y=59+i*38;ad.text((12,y+9),human(id),font=font,fill='#fff0d9')
    for j,f in enumerate(forms):
        im=tint(masks[f],color)
        if f in equipment:im.alpha_composite(tint(handle[f],'bf905c'))
        if f=='hot_billet':im.alpha_composite(glow)
        im=im.resize((32,32),Image.Resampling.NEAREST);x=163+j*69
        ad.rectangle((x,y,x+31,y+31),fill='#3e3534');atlas.paste(im,(x,y),im)
png(ROOT/'docs/smithing-artwork-atlas.png',atlas)
print(f'Smithing content: {n} files {"verified" if check else "written"}; {len(metal)} metals, {len(metal)*len(forms)} material-specific item models, {len(alloys)} alloy recipes.')
