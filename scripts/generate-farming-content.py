#!/usr/bin/env python3
"""Deterministic original farm pixel artwork, recipes, loot, worldgen and Java catalog."""
import argparse,io,json,random
from pathlib import Path
from PIL import Image,ImageDraw,ImageColor,ImageFont
root=Path(__file__).resolve().parents[1]
res=root/'src/main/resources'; a=res/'assets/rpg_core'; d=res/'data/rpg_core'
manifest=json.loads((root/'scripts/farm_catalog.json').read_text())
check=argparse.ArgumentParser();check.add_argument('--check',action='store_true');check=check.parse_args().check
count=0
def write(path,content):
 global count
 count+=1
 content=content.encode() if isinstance(content,str) else content
 if check:
  if not path.exists() or path.read_bytes()!=content: raise SystemExit(f'Out of date: {path.relative_to(root)}')
 else:
  path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(content)
def js(path,obj):write(path,json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
def png(path,im):
 f=io.BytesIO();im.save(f,format='PNG');write(path,f.getvalue())
def tint(c,f):return tuple(max(0,min(255,round(x*f))) for x in ImageColor.getrgb(c))
def colors(c):return tint(c,.55),tint(c,.82),ImageColor.getrgb(c),tint(c,1.23)
def crop_art(t,stage,idx,wild=False):
 im=Image.new('RGBA',(16,16));dr=ImageDraw.Draw(im);g=colors(t['green']);p=colors(t['color']);rng=random.Random(1200+idx*31+stage)
 shape=t['shape']; h=[4,7,10,12,14][stage]; base=15; tips=[7] if stage==0 else [4,8,12] if shape in ('grain','spike','herb') else [5,10]
 for j,x in enumerate(tips):
  y=base-h+(j%2);bend=(-1 if j%2 else 1) if stage>1 else 0
  dr.line([(x,base),(x,base-h//2),(x+bend,y)],fill=g[0],width=2)
  dr.line([(x,base),(x,base-h//2),(x+bend,y)],fill=g[2])
  for k in range(1,stage+2):
   yy=max(y+1,base-2-k*2);side=-1 if (j+k)%2 else 1; xx=max(0,min(15,x+side*(2+(stage>1))))
   dr.polygon([(x,yy+2),(xx,yy),(xx,yy-2),(x,yy)],fill=g[1])
   dr.line((x,yy+1,xx,yy-1),fill=g[3])
  if stage>=3:
   xx=x+bend
   if shape in ('grain','spike'):
    for k in range(3):
     yy=y+k*2
     dr.ellipse((xx-1,yy,xx+1,yy+2),fill=p[0] if stage==3 else p[2]);dr.point((xx,yy),fill=p[3])
   elif shape=='flower':
    dr.ellipse((xx-3,y-1,xx+3,y+4),fill=p[0]);dr.ellipse((xx-2,y,xx+2,y+3),fill=p[2]);dr.point((xx,y+1),fill=p[3])
   elif shape in ('fruit','berry','pepper','pod','maize'):
    for k in range(1+(stage==4)):
     yy=min(13,y+4+k*3);u=xx+(-1 if k==0 else 2)
     dr.ellipse((u-2,yy-2,u+2,yy+2),fill=p[0]);dr.ellipse((u-1,yy-1,u+1,yy+1),fill=p[2]);dr.point((u-1,yy-1),fill=p[3])
   elif shape in ('root','bulb','leaf'):
    yy=13 if shape!='leaf' else y+3
    dr.ellipse((x-3,yy-2,x+3,yy+2),fill=p[0]);dr.ellipse((x-2,yy-2,x+2,yy+1),fill=p[2]);dr.line((x-1,yy-1,x,yy-2),fill=p[3])
 if wild:
  dr.line((2,15,5,12),fill=g[1]);dr.line((12,15,14,12),fill=g[3])
  for x in (3,13): dr.point((x,13),fill=p[2])
 return im
def item_art(t,seed,idx):
 im=Image.new('RGBA',(16,16));dr=ImageDraw.Draw(im);p=colors(t['color']);g=colors(t['green']);shape=t['shape']
 if seed:
  for j,(x,y) in enumerate([(5,10),(10,11),(8,5),(12,7)]):
   dr.ellipse((x-2,y-2,x+1,y+1),fill=p[0]);dr.ellipse((x-1,y-1,x+1,y),fill=p[1]);dr.point((x,y-1),fill=p[3])
  return im
 if shape in ('grain','spike','herb'):
  dr.line((5,14,10,2),fill=g[0],width=2);dr.line((5,14,10,2),fill=g[2])
  for j in range(5):
   x=10-j//2;y=3+j*2;dx=(-2 if j%2 else 2)
   dr.ellipse((x+dx-2,y-1,x+dx+1,y+2),fill=p[0]);dr.ellipse((x+dx-1,y,x+dx+1,y+1),fill=p[2]);dr.point((x+dx,y),fill=p[3])
 elif shape in ('root','bulb'):
  dr.polygon([(7,3),(12,5),(12,10),(8,14),(4,10),(3,6)],fill=p[0]);dr.polygon([(7,4),(11,6),(10,10),(8,12),(5,10),(4,6)],fill=p[2]);dr.line((5,6,7,5),fill=p[3],width=2);dr.line((7,4,5,1),fill=g[2],width=2);dr.line((8,4,11,1),fill=g[3],width=2)
 elif shape in ('leaf','flower'):
  dr.line((5,14,9,4),fill=g[0],width=2)
  for x,y in [(5,9),(10,8),(8,4)]:
   dr.ellipse((x-3,y-2,x+3,y+3),fill=p[0]);dr.ellipse((x-2,y-1,x+2,y+2),fill=p[2]);dr.line((x-1,y,x,y-1),fill=p[3])
  if shape=='flower':dr.ellipse((6,2,10,6),fill=p[3]);dr.point((8,4),fill=g[1])
 elif shape=='pod':
  dr.polygon([(3,12),(4,6),(10,2),(13,4),(12,9),(6,14)],fill=p[0]);dr.polygon([(5,11),(5,6),(10,3),(12,5),(10,9),(6,12)],fill=p[2])
  for x,y in [(6,9),(8,7),(10,5)]:dr.ellipse((x-1,y-1,x+1,y+1),fill=p[3])
 else:
  dr.ellipse((3,4,12,14),fill=p[0]);dr.ellipse((4,5,11,13),fill=p[2]);dr.ellipse((5,6,7,8),fill=p[3]);dr.line((7,4,11,1),fill=g[0],width=2);dr.line((7,4,5,2),fill=g[2],width=2)
  if shape=='berry':
   for x,y in [(6,9),(8,11),(10,7),(7,6)]:dr.point((x,y),fill=p[3])
 return im
def block_model(name,texture):js(a/'models/block'/f'{name}.json',{'parent':'minecraft:block/cross','textures':{'cross':f'rpg_core:block/{texture}'},'render_type':'minecraft:cutout'})
def item_model(name):js(a/'models/item'/f'{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'rpg_core:item/{name}'}})
def entry(id,n=1):
 x={'type':'minecraft:item','name':id}
 if n!=1:x['functions']=[{'function':'minecraft:set_count','count':n}]
 return x
def loot(crop,seed,produce,age):
 mature={'condition':'minecraft:block_state_property','block':crop,'properties':{'age':str(age)}}
 return {'type':'minecraft:block','pools':[{'rolls':1,'entries':[entry(seed)],'conditions':[{'condition':'minecraft:survives_explosion'}]}, {'rolls':1,'entries':[entry(produce,2)],'conditions':[mature,{'condition':'minecraft:survives_explosion'}]}, {'rolls':1,'entries':[entry(seed)],'conditions':[mature,{'condition':'minecraft:survives_explosion'}]}]}
langpath=a/'lang/en_us.json';lang=json.loads(langpath.read_text())
roles={}; java=[]
atlas=Image.new('RGB',(1020,48+len(manifest)*42),'#22282f');ad=ImageDraw.Draw(atlas);font=ImageFont.load_default()
ad.text((12,10),'FARMING / CULTIVATED CROPS, SEEDS, PRODUCE AND WILD PLANTS',fill='#e8dcc1',font=font)
for j,label in enumerate(['Seed','Sprout','Young','Growing','Budding','Ripe','Wild','Produce']):ad.text((240+j*91,28),label,fill='#c5d1c7',font=font)
for idx,t in enumerate(manifest):
 n=t['id']; q='rpg_core:'+n; seed=q+'_seeds';crop=q+'_crop';wild=q+'_wild'
 variants={f'age={age}':{'model':f'rpg_core:block/{n}_stage_{0 if age<2 else 1 if age<4 else 2 if age<6 else 3 if age==6 else 4}'} for age in range(8)}
 js(a/'blockstates'/f'{n}_crop.json',{'variants':variants})
 art=[]
 for stage in range(5):
  name=f'{n}_stage_{stage}';im=crop_art(t,stage,idx);png(a/'textures/block'/f'{name}.png',im);block_model(name,name);art.append(im)
 w=crop_art(t,4,idx,True);png(a/'textures/block'/f'{n}_wild.png',w);block_model(n+'_wild',n+'_wild')
 js(a/'blockstates'/f'{n}_wild.json',{'variants':{'':{'model':f'rpg_core:block/{n}_wild'}}})
 for name,is_seed in [(n+'_seeds',True),(n,False)]:
  im=item_art(t,is_seed,idx);png(a/'textures/item'/f'{name}.png',im);item_model(name)
  if is_seed:sprite_seed=im
  else:sprite_prod=im
 js(d/'loot_table/blocks'/f'{n}_crop.json',loot(crop,seed,q,7))
 js(d/'loot_table/blocks'/f'{n}_wild.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[entry(seed,2)],'conditions':[{'condition':'minecraft:survives_explosion'}]},{'rolls':1,'entries':[entry(q)],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
 # A wild patch uses the actual wild block's survival predicate. New chunks only.
 cfg={'type':'minecraft:random_patch','config':{'tries':24 if 'arcane' not in t['roles'] else 16,'xz_spread':6,'y_spread':2,'feature':{'feature':{'type':'minecraft:simple_block','config':{'to_place':{'type':'minecraft:simple_state_provider','state':{'Name':wild}}}},'placement':[{'type':'minecraft:block_predicate_filter','predicate':{'type':'minecraft:matching_blocks','blocks':['minecraft:air']}}]}}}
 js(d/'worldgen/configured_feature'/f'wild_{n}.json',cfg)
 js(d/'worldgen/placed_feature'/f'wild_{n}.json',{'feature':f'rpg_core:wild_{n}','placement':[{'type':'minecraft:rarity_filter','chance':8 if 'arcane' not in t['roles'] else 18},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING_NO_LEAVES'},{'type':'minecraft:biome'}]})
 js(d/'neoforge/biome_modifier'/f'wild_{n}.json',{'type':'neoforge:add_features','biomes':['minecraft:'+b for b in t['biomes']],'features':f'rpg_core:wild_{n}','step':'vegetal_decoration'})
 lang[f'item.rpg_core.{n}']=t['name'];lang[f'item.rpg_core.{n}_seeds']=t['name']+' Seeds';lang[f'block.rpg_core.{n}_crop']=t['name']+' Crop';lang[f'block.rpg_core.{n}_wild']='Wild '+t['name']
 for r in t['roles']:roles.setdefault(r,[]).append(q)
 roles.setdefault('seeds',[]).append(seed);roles.setdefault('produce',[]).append(q)
 rolejava=', '.join('"'+r+'"' for r in t['roles'])
 java.append(f'        new Crop("{q}", "{crop}", "{seed}", "{q}", Family.{t["family"]}, Mode.AGE, 7, {t["cost"]}, {t["nutrition"]}, Set.of({rolejava}), "{t["essence"]}", true)')
 y=48+idx*42;ad.text((12,y+11),t['name'],fill='#efe6d7',font=font);ad.text((129,y+11),t['family'].title(),fill='#9caaad',font=font)
 for j,im in enumerate([sprite_seed,*art,w,sprite_prod]):atlas.paste(im.resize((32,32),Image.Resampling.NEAREST),(240+j*91,y+3),im.resize((32,32),Image.Resampling.NEAREST))
# Ingredient categories include familiar vanilla supplies without touching vanilla tags.
vanilla={'grain':['wheat'],'vegetable':['carrot','potato','beetroot','pumpkin'],'fruit':['melon_slice','sweet_berries','glow_berries','apple'],'cooking':['wheat','carrot','potato','beetroot','pumpkin','melon_slice','sweet_berries','glow_berries','cocoa_beans','apple','sugar_cane','kelp'],'potion':['nether_wart','glow_berries'],'herbal':['nether_wart','cocoa_beans','sweet_berries','glow_berries'],'produce':['wheat','carrot','potato','beetroot','nether_wart','cocoa_beans','sweet_berries','glow_berries','melon_slice','pumpkin','sugar_cane','cactus','kelp','bamboo'],'seeds':['wheat_seeds','carrot','potato','beetroot_seeds','nether_wart','cocoa_beans','sweet_berries','glow_berries','melon_seeds','pumpkin_seeds','sugar_cane','cactus','kelp','bamboo']}
for role,ids in vanilla.items():roles.setdefault(role,[]).extend('minecraft:'+i for i in ids)
for role,values in sorted(roles.items()):js(d/'tags/item'/f'farm_{role}.json',{'replace':False,'values':sorted(set(values))})
js(d/'tags/block/farm_crops.json',{'replace':False,'values':['rpg_core:'+t['id']+'_crop' for t in manifest]+['minecraft:'+x for x in ['wheat','carrots','potatoes','beetroots','nether_wart','cocoa','sweet_berry_bush','cave_vines','cave_vines_plant','melon','pumpkin','sugar_cane','cactus','kelp','kelp_plant','bamboo']]})
js(d/'tags/block/wild_farm_plants.json',{'replace':False,'values':['rpg_core:'+t['id']+'_wild' for t in manifest]})
js(d/'tags/block/wild_herbs.json',{'replace':False,'values':['rpg_core:'+t['id']+'_wild' for t in manifest if 'herbal' in t['roles']]})
js(d/'tags/item/farm_compost_materials.json',{'replace':False,'values':['#rpg_core:farm_seeds','#rpg_core:farm_produce','#minecraft:leaves','minecraft:short_grass']})
js(d/'recipe/farm_compost.json',{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'tag':'rpg_core:farm_compost_materials'}]*3+[{'item':'minecraft:dirt'}],'result':{'id':'rpg_core:farm_compost','count':1}})
js(d/'recipe/soil_tester.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':[' C ',' I ',' S '],'key':{'C':{'item':'minecraft:copper_ingot'},'I':{'item':'minecraft:iron_ingot'},'S':{'item':'minecraft:stick'}},'result':{'id':'rpg_core:soil_tester','count':1}})
for name,label in [('farm_compost','Compost'),('soil_tester','Soil Tester')]:
 im=Image.new('RGBA',(16,16));dr=ImageDraw.Draw(im)
 if name=='farm_compost':
  dr.polygon([(3,13),(4,8),(7,5),(10,6),(13,10),(13,14),(3,14)],fill='#4a3325');dr.polygon([(4,11),(7,6),(10,8),(12,12),(12,13),(4,13)],fill='#846344')
  for x,y,c in [(6,9,'#749657'),(9,10,'#bda56a'),(10,12,'#506d3d'),(5,12,'#c5a481')]:dr.point((x,y),fill=c)
 else:
  dr.line((4,14,11,3),fill='#4b3527',width=3);dr.line((4,13,10,5),fill='#b18556',width=1);dr.polygon([(9,2),(13,1),(14,4),(11,7),(8,5)],fill='#697680');dr.line((11,2,13,2,13,4),fill='#d9dce0')
 png(a/'textures/item'/f'{name}.png',im);item_model(name);lang[f'item.rpg_core.{name}']=label
# Only compare our own language entries (other generators share the language file).
if not check:write(langpath,json.dumps(lang,indent=2,sort_keys=True,ensure_ascii=False)+'\n')
else:
 old=json.loads(langpath.read_text())
 if any(old.get(k)!=v for k,v in lang.items()):raise SystemExit('Missing farming localization')
png(root/'docs/farming-artwork-atlas.png',atlas)
source='''package io.github.meepwned4.rpgcore.core;

import java.util.*;
import static io.github.meepwned4.rpgcore.core.FarmCatalog.*;

/** Generated from scripts/farm_catalog.json; custom crops, actual seed and produce IDs. */
public final class FarmCustomCatalog {
    private FarmCustomCatalog(){}
    public static final List<Crop> CROPS=List.of(
'''+',\n'.join(java)+'\n    );\n}\n'
write(root/'src/main/java/io/github/meepwned4/rpgcore/core/FarmCustomCatalog.java',source)
print(f'Farming content: {count} files {"verified" if check else "generated"}; {len(manifest)} cultivated varieties and wild patches.')
