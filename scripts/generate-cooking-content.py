#!/usr/bin/env python3
"""Generate original pixel artwork and the complete Cooking catalog from its manifest."""
import argparse,io,json,random
from pathlib import Path
from PIL import Image,ImageDraw,ImageColor,ImageFont
p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');check=p.parse_args().check
root=Path(__file__).resolve().parents[1];res=root/'src/main/resources';a=res/'assets/rpg_core';d=res/'data/rpg_core'
rows=json.loads((root/'scripts/cooking_catalog.json').read_text());count=0
def write(path,b):
 global count
 count+=1
 if isinstance(b,str):b=b.encode()
 if check:
  if not path.exists() or path.read_bytes()!=b:raise SystemExit('Outdated: '+str(path.relative_to(root)))
 else:path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(b)
def js(path,obj):write(path,json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
def png(path,im):
 b=io.BytesIO();im.save(b,format='PNG');write(path,b.getvalue())
def tint(c,f):return tuple(max(0,min(255,round(k*f))) for k in ImageColor.getrgb(c))
def colors(c):return tint(c,.55),tint(c,.8),ImageColor.getrgb(c),tint(c,1.2)
def icon(r,i):
 im=Image.new('RGBA',(16,16));dr=ImageDraw.Draw(im);c=colors(r['color']);z=colors(r['accent']);kind=r['kind'];rng=random.Random(600+i*37)
 def spot(x,y,p):dr.point((x,y),fill=p)
 def poly(points,fill):dr.polygon(points,fill=fill)
 if kind=='sack':
  poly([(5,2),(10,2),(10,5),(13,9),(12,14),(3,14),(2,10),(5,5)],c[0])
  poly([(6,4),(9,4),(12,9),(11,13),(4,13),(3,10)],c[2]);dr.line((5,6,10,6),fill='#71553b',width=2)
  dr.line((4,10,5,8,7,8),fill=c[3]);dr.ellipse((6,9,9,12),fill=c[1])
 elif kind in ('dough','butter','cheese'):
  if kind=='cheese':
   poly([(2,11),(8,4),(13,6),(14,12),(3,14)],c[0]);poly([(3,10),(8,5),(13,7),(12,10)],c[3]);poly([(3,11),(12,10),(13,12),(4,13)],c[2])
   for q in [(6,11),(8,12),(10,8),(5,9)]:spot(*q,c[1])
  elif kind=='butter':
   poly([(2,6),(10,3),(14,6),(14,11),(6,14),(2,11)],c[0]);poly([(3,6),(10,4),(13,6),(6,9)],c[3]);poly([(3,7),(6,10),(6,13),(3,11)],c[1]);poly([(7,10),(13,7),(13,11),(7,13)],c[2])
  else:
   dr.ellipse((2,5,13,14),fill=c[0]);dr.ellipse((3,4,12,12),fill=c[2]);dr.arc((5,5,11,11),180,345,fill=c[3],width=2)
 elif kind=='herb':
  for x,y in [(3,11),(6,8),(9,11),(12,6),(5,4),(10,3)]:
   dr.line((x-1,y+2,x+1,y-2),fill=c[0],width=2);dr.ellipse((x-2,y-2,x+1,y+1),fill=c[2]);spot(x-1,y-1,z[3])
  dr.line((4,12,12,10),fill='#694c2d',width=2)
 elif kind=='chop':
  for x,y in [(3,9),(7,5),(11,10),(6,12),(11,5)]:
   cc=c if rng.random()>.35 else z;poly([(x-2,y-1),(x+1,y-2),(x+2,y+1),(x-1,y+2)],cc[0]);poly([(x-1,y-1),(x+1,y-1),(x+1,y),(x-1,y+1)],cc[2]);spot(x,y-1,cc[3])
 elif kind=='jar':
  poly([(5,2),(10,2),(10,5),(12,6),(12,13),(10,14),(5,14),(3,13),(3,6),(5,5)],'#4e4b49')
  dr.rectangle((4,6,11,12),fill=c[2]);dr.line((5,7,5,11),fill=c[3]);dr.rectangle((5,2,10,4),fill='#a28c68');dr.line((5,2,10,2),fill='#e1d1aa')
  dr.rectangle((6,8,10,10),fill='#dcc791');spot(8,9,z[1])
 elif kind=='drink':
  poly([(6,2),(9,2),(9,5),(12,7),(13,12),(11,14),(4,14),(2,12),(3,7),(6,5)],'#334d59')
  poly([(6,5),(9,5),(11,8),(12,12),(10,13),(5,13),(3,12),(4,8)],c[2])
  dr.line((5,8,5,11),fill='#e4f1ec');dr.line((6,13,10,13),fill=c[1]);dr.rectangle((6,1,9,3),fill='#b68b57')
  dr.line((6,1,9,1),fill='#ecd29b');dr.ellipse((7,8,10,11),fill=z[2])
 elif kind=='sorbet':
  poly([(3,8),(13,8),(11,13),(9,14),(6,14),(4,12)],'#47362e')
  dr.ellipse((2,6,13,11),fill='#966d53');dr.ellipse((3,5,12,10),fill=c[0])
  dr.ellipse((3,3,9,9),fill=c[2]);dr.ellipse((7,2,13,8),fill=z[2])
  dr.point((5,4),fill=c[3]);dr.point((9,3),fill=z[3]);dr.line((5,11,7,13,10,12),fill='#b1916a')
 elif kind=='skewer':
  dr.line((2,14,14,2),fill='#68492f',width=2);dr.line((2,14,14,2),fill='#d5ad76')
  for x,y in [(5,11),(8,8),(11,5)]:
   poly([(x-2,y-1),(x,y-3),(x+2,y),(x,y+2)],c[0]);poly([(x-1,y-1),(x,y-2),(x+1,y),(x,y+1)],c[2])
   spot(x,y-1,c[3]);spot(x+1,y-1,z[2])
 elif kind in ('bowl','plate'):
  if kind=='plate':
   dr.ellipse((1,5,14,14),fill='#5c5953');dr.ellipse((1,4,14,12),fill='#bcbab0');dr.ellipse((3,5,12,11),fill='#77746b')
   dr.ellipse((3,5,10,10),fill=c[0]);dr.ellipse((4,5,10,9),fill=c[2]);dr.line((5,6,8,6),fill=c[3])
   for x,y in [(11,8),(11,10),(8,11)]:dr.ellipse((x-1,y-1,x+1,y+1),fill=z[2]);spot(x,y-1,z[3])
  else:
   poly([(1,7),(14,7),(12,12),(10,14),(5,14),(3,12)],'#4a3329')
   poly([(2,8),(13,8),(11,12),(10,13),(5,13),(4,12)],'#825f43')
   dr.ellipse((1,3,14,10),fill='#503a2d');dr.ellipse((2,3,13,9),fill='#bc9870');dr.ellipse((3,4,12,8),fill=c[2])
   for k in range(8):
    x=rng.randint(4,11);y=rng.randint(5,7);spot(x,y,z[2] if k%2 else c[3])
   dr.line((3,10,5,12,10,12),fill='#bd9165')
 elif kind in ('bread','flatbread','toast'):
  if kind=='bread':
   poly([(2,9),(4,5),(8,3),(12,4),(14,7),(13,11),(10,13),(3,13)],c[0])
   poly([(3,9),(5,6),(8,4),(12,5),(13,8),(11,11),(4,12)],c[2])
   for x,y in [(6,6),(9,5),(11,7)]:dr.line((x-1,y+2,x+1,y),fill=c[3],width=2)
  else:
   dr.ellipse((1,6,14,13),fill=c[0]);dr.ellipse((2,5,13,11),fill=c[2]);dr.arc((3,5,12,10),200,345,fill=c[3])
   if kind=='toast':
    dr.ellipse((4,6,11,10),fill=z[1]);dr.ellipse((5,6,10,9),fill=z[2])
   else:
    for q in [(5,7),(8,8),(11,7),(6,10)]:spot(*q,c[1])
 elif kind=='sandwich':
  poly([(2,9),(12,5),(14,8),(5,14),(2,12)],c[0]);poly([(3,9),(12,6),(13,8),(5,12)],z[2]);poly([(2,7),(11,3),(14,6),(5,11)],c[0]);poly([(3,7),(11,4),(13,6),(5,10)],c[2]);dr.line((5,7,10,5),fill=c[3])
  dr.line((4,11,10,8,13,8),fill='#a83c34');dr.line((5,12,11,9),fill='#7d9d51')
 elif kind in ('pie','cake'):
  poly([(2,11),(3,6),(9,3),(14,6),(14,11),(8,14)],c[0]);poly([(3,7),(9,4),(13,6),(8,10)],c[2]);poly([(3,8),(8,11),(8,13),(3,11)],z[2]);poly([(9,11),(13,8),(13,11),(9,13)],c[1])
  if kind=='pie':
   for j in range(3):dr.line((5+j*2,6+j,8+j,5+j),fill=z[3])
  else:
   dr.line((4,9,8,11,13,8),fill=z[2]);dr.line((4,7,9,5,12,6),fill=c[3],width=2)
 elif kind=='cookie':
  for x,y in [(2,6),(7,3),(7,9)]:
   dr.ellipse((x,y,x+6,y+6),fill=c[0]);dr.ellipse((x+1,y,x+5,y+5),fill=c[2]);spot(x+2,y+1,c[3]);spot(x+3,y+3,z[1]);spot(x+4,y+2,z[2])
 elif kind=='roll':
  for x,y in [(2,6),(7,4),(7,10)]:
   dr.ellipse((x,y,x+5,y+5),fill=c[0]);dr.ellipse((x+1,y,x+5,y+4),fill=c[2]);dr.ellipse((x+2,y+1,x+4,y+3),fill=z[2]);spot(x+3,y+2,'#d18966')
 elif kind=='stuffed':
  poly([(5,3),(9,3),(13,7),(12,13),(8,14),(3,12),(2,7)],c[0]);poly([(4,5),(11,5),(12,8),(10,12),(7,13),(4,11),(3,7)],c[2]);dr.ellipse((4,3,11,7),fill=z[1]);dr.ellipse((5,3,10,6),fill=z[2]);dr.line((8,1,10,3),fill='#578449',width=2);spot(5,8,c[3])
 elif kind=='omelet':
  poly([(1,9),(3,5),(8,3),(13,5),(14,8),(11,12),(6,14),(2,12)],c[0]);poly([(2,9),(4,6),(8,4),(13,6),(12,9),(7,12),(3,11)],c[2]);dr.line((4,6,8,5,11,6),fill=c[3])
  for q in [(5,9),(8,7),(10,9),(7,11)]:spot(*q,z[2])
 else: # roast portions
  poly([(2,10),(3,7),(7,3),(12,4),(14,8),(12,11),(8,13),(3,13)],c[0]);poly([(3,9),(7,4),(11,5),(13,8),(10,11),(4,12)],c[2]);dr.line((5,7,8,5,10,6),fill=c[3]);dr.line((5,9,10,7),fill=c[1],width=2)
  for x,y in [(4,11),(6,10),(11,9)]:spot(x,y,z[2])
 if r.get('magic'):
  # Small coordinated glints distinguish enchanted food without obscuring the food itself.
  for x,y in [(2,2),(13,2),(14,13)]:
   if im.getpixel((x,y))[3]==0:
    dr.point((x,y),fill=z[3]);dr.point((x,y+1),fill=z[2])
  if im.getpixel((1,2))[3]==0:spot(1,2,z[2])
 return im
def itemmodel(n,parent='minecraft:item/generated'):
 js(a/'models/item'/f'{n}.json',{'parent':parent,'textures':{'layer0':f'rpg_core:item/{n}'}})
def texture(name,kind):
 im=Image.new('RGBA',(16,16),'#6c6256');dr=ImageDraw.Draw(im);rng=random.Random(311+kind)
 for y in range(16):
  for x in range(16):
   v=rng.randint(-15,15);dr.point((x,y),fill=(104+v,95+v,82+v,255))
 if kind==0: # stove front
  dr.rectangle((1,1,14,14),fill='#362e2a');dr.rectangle((2,2,13,5),fill='#806758');dr.rectangle((3,7,12,13),fill='#201d1b')
  dr.rectangle((4,9,11,12),fill='#783c29');dr.polygon([(4,12),(5,9),(6,11),(8,7),(9,10),(11,8),(11,12)],fill='#cf7138');dr.polygon([(6,12),(8,9),(10,12)],fill='#ecba65')
  dr.line((3,5,12,5),fill='#cc9a70');dr.point((8,3),fill='#e0b985')
 elif kind==1:
  for x in [2,8,13]:dr.line((x,1,x,14),fill='#52473e')
  dr.line((1,2,14,2),fill='#9b8d7c');dr.line((1,13,14,13),fill='#39312d')
 else:
  dr.rectangle((0,0,15,15),outline='#433a32',width=2);dr.rectangle((2,2,13,13),fill='#373435')
  for x,y in [(5,5),(11,5),(5,11),(11,11)]:dr.ellipse((x-2,y-2,x+2,y+2),fill='#70665d',outline='#201e1e');dr.point((x,y),fill='#242224')
 png(a/'textures/block'/f'{name}.png',im)
langpath=a/'lang/en_us.json';lang=json.loads(langpath.read_text());custom=[];enchanted=[];entries=[];products=set();ingredients=set();meals=set()
for i,r in enumerate(rows):
 output=r['output'];assert output not in products;products.add(output)
 if r['nutrition']:meals.add(output)
 parts=[]
 for n in r['ingredients']:
  ingredients.update(n['ids']);ids=', '.join(json.dumps(x) for x in n['ids'])
  parts.append(f'new Ingredient({json.dumps(n["label"])}, List.of({ids}), {n["count"]}, {str(n["quality"]).lower()})')
 rem='null' if r['remainder'] is None else json.dumps(r['remainder'])
 effects=', '.join(f'new EnchantedCuisine.Infusion(EnchantedCuisine.Kind.{e["kind"]}, {e["min_seconds"]}, {e["max_seconds"]})' for e in r.get('magic',[]))
 extra=f', {str(r.get("bottle",False)).lower()}, List.of({effects})' if r.get('magic') or r.get('bottle') else ''
 entries.append(f'        new Recipe("rpg_core:{r["id"]}", {json.dumps(r["label"])}, Method.{r["method"]}, "{output}", {r["count"]}, {r["nutrition"]}, {r["saturation"]}, {r["heat"]}, {r["difficulty"]}, List.of({", ".join(parts)}), {str(r["bowl"]).lower()}, {rem}{extra})')
 if not output.startswith('rpg_core:'):continue
 n=output.split(':')[1];im=icon(r,i);png(a/'textures/item'/f'{n}.png',im);itemmodel(n)
 label=n.removeprefix('cook_').removeprefix('meal_').replace('_',' ').title()
 lang[f'item.rpg_core.{n}']=label;custom.append((label,im))
 if r.get('magic'):enchanted.append((label,im))
for n,k in [('cooking_station_front',0),('cooking_station_side',1),('cooking_station_top',2)]:texture(n,k)
tex={face:'rpg_core:block/cooking_station_'+('front' if face=='north' else 'top' if face=='up' else 'side') for face in ['down','up','north','south','east','west']};tex['particle']='rpg_core:block/cooking_station_side'
js(a/'models/block/cooking_station.json',{'parent':'minecraft:block/cube','textures':tex})
js(a/'models/item/cooking_station.json',{'parent':'rpg_core:block/cooking_station'})
js(a/'blockstates/cooking_station.json',{'variants':{'':{'model':'rpg_core:block/cooking_station'}}})
js(d/'loot_table/blocks/cooking_station.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'rpg_core:cooking_station'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
js(d/'recipe/cooking_station.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':[' I ','BFB','BBB'],'key':{'I':{'item':'minecraft:iron_ingot'},'B':{'item':'minecraft:brick'},'F':{'item':'minecraft:furnace'}},'result':{'id':'rpg_core:cooking_station','count':1}})
# Harvest tool tag is shared with other workshop generators: preserve all unrelated values.
pick=res/'data/minecraft/tags/block/mineable/pickaxe.json';pickdata=json.loads(pick.read_text());pickdata['values']=sorted(set(pickdata['values'])|{'rpg_core:cooking_station'})
js(pick,pickdata)
for name,values in [('cooking_ingredients',ingredients),('cooking_products',products),('cooking_meals',meals)]:js(d/'tags/item'/f'{name}.json',{'replace':False,'values':sorted(values)})
js(d/'tags/entity_type/cooking_actors.json',{'replace':False,'values':['minecraft:villager']})
js(d/'tags/item/enchanted_meals.json',{'replace':False,'values':sorted(r['output'] for r in rows if r.get('magic'))})
js(d/'tags/damage_type/arcane_damage.json',{'replace':False,'values':['minecraft:magic','minecraft:indirect_magic','minecraft:wither','minecraft:dragon_breath']})
# Standard status-effect HUD sprites, not decorative item badges.
for name,color,accent,symbol in [('frost_ward','#518bab','#bdeafa','snow'),('ley_ward','#397e77','#aef6cb','rune')]:
 im=Image.new('RGBA',(18,18));sh=ImageDraw.Draw(im);c=colors(color);z=colors(accent)
 sh.polygon([(3,3),(9,1),(15,3),(15,10),(9,16),(3,10)],fill='#263746')
 sh.polygon([(4,4),(9,2),(14,4),(14,10),(9,15),(4,10)],fill=c[2])
 sh.line((5,5,9,3,13,5),fill=c[3]);sh.line((5,11,9,14,13,10),fill=c[0])
 if symbol=='snow':
  sh.line((9,5,9,12),fill=z[3]);sh.line((6,6,12,11),fill=z[3]);sh.line((6,11,12,6),fill=z[3])
 else:
  sh.polygon([(9,5),(12,8),(9,12),(6,8)],outline=z[3]);sh.line((9,6,9,12),fill=z[3])
 png(a/'textures/mob_effect'/f'{name}.png',im)
 lang['effect.rpg_core.'+name]=name.replace('_',' ').title()

lang.update({'block.rpg_core.cooking_station':'Cooking Station','screen.rpg_core.cooking':'Kitchen','track.rpg_core.cooking':'Cooking'})
if check:
 count+=1
 old=json.loads(langpath.read_text())
 if any(old.get(k)!=v for k,v in lang.items()):raise SystemExit('Missing localization')
else:js(langpath,dict(sorted(lang.items())))
header='''package io.github.meepwned4.rpgcore.core;

import java.util.*;
import static io.github.meepwned4.rpgcore.core.Cooking.*;

/** Generated from scripts/cooking_catalog.json. Order is the stable kitchen menu protocol. */
public final class CookingCatalog {
    private CookingCatalog(){}
    public static final List<Recipe> RECIPES=List.of(
'''
footer='''
    );
    private static final Map<String,Recipe> IDS=unique(false),OUTPUTS=unique(true);
    private static Map<String,Recipe> unique(boolean output){
        var map=new LinkedHashMap<String,Recipe>();
        for(var recipe:RECIPES)if(map.putIfAbsent(output?recipe.output():recipe.id(),recipe)!=null)throw new IllegalStateException("Duplicate cooking identity");
        return Map.copyOf(map);
    }
    private static final Set<String> INPUTS=Set.copyOf(RECIPES.stream().flatMap(r->r.ingredients().stream()).flatMap(i->i.ids().stream()).toList());
    public static Optional<Recipe> recipe(String id){return Optional.ofNullable(IDS.get(id));}
    public static Optional<Recipe> product(String item){return Optional.ofNullable(OUTPUTS.get(item));}
    public static boolean accepts(String item){return INPUTS.contains(item);}
}
'''
write(root/'src/main/java/io/github/meepwned4/rpgcore/core/CookingCatalog.java',header+',\n'.join(entries)+footer)
cols=6;w=cols*154;h=40+((len(custom)+cols-1)//cols)*74;atlas=Image.new('RGB',(w,h),'#272620');dr=ImageDraw.Draw(atlas);font=ImageFont.load_default();dr.text((10,10),'KITCHEN / ORIGINAL INGREDIENT AND MEAL ARTWORK',font=font,fill='#efdcae')
for i,(label,im) in enumerate(custom):
 x=(i%cols)*154;y=35+(i//cols)*74;large=im.resize((40,40),Image.Resampling.NEAREST);atlas.paste(large,(x+57,y),large);dr.text((x+77,y+45),label,anchor='mt',font=font,fill='#e6d7bb')
png(root/'docs/cooking-artwork-atlas.png',atlas)
magic_atlas=Image.new('RGB',(cols*175,40+((len(enchanted)+cols-1)//cols)*92),'#1a252d');md=ImageDraw.Draw(magic_atlas)
md.text((12,12),'ENCHANTED CUISINE / TWELVE MAGICAL DISHES',font=font,fill='#cde8e8')
for i,(label,im) in enumerate(enchanted):
 x=(i%cols)*175;y=38+(i//cols)*92;large=im.resize((48,48),Image.Resampling.NEAREST)
 magic_atlas.paste(large,(x+63,y),large);md.text((x+87,y+55),label,anchor='mt',font=font,fill='#ecdbbd')
png(root/'docs/enchanted-cuisine-atlas.png',magic_atlas)
print(f'Cooking: {len(rows)} recipes, {len(custom)} custom items, {count} generated files '+('verified' if check else 'written'))
