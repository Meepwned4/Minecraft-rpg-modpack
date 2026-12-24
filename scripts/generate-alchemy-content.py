#!/usr/bin/env python3
"""Canonical potion catalog, distinct original 16x16 game icons, native-item resources and station artwork."""
import argparse,io,json,re
from pathlib import Path
from PIL import Image,ImageDraw,ImageColor,ImageFont
root=Path(__file__).resolve().parents[1];res=root/'src/main/resources';a=res/'assets/rpg_core';d=res/'data/rpg_core'
parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');check=parser.parse_args().check
manifest=json.loads((root/'scripts/alchemy_catalog.json').read_text())
count=0
def write(p,b):
 global count
 count+=1;b=b.encode() if isinstance(b,str) else b
 if check:
  if not p.exists() or p.read_bytes()!=b:raise SystemExit(f'Out of date: {p.relative_to(root)}')
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
def js(p,obj):write(p,json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
def png(p,im):
 b=io.BytesIO();im.save(b,format='PNG');write(p,b.getvalue())
q=lambda s:'rpg_core:'+s
quote=lambda s:json.dumps(s,ensure_ascii=False)
def shade(c,f):return tuple(max(0,min(255,round(n*f))) for n in ImageColor.getrgb(c))
langpath=a/'lang/en_us.json';lang=json.loads(langpath.read_text())
def icon(t,splash=False):
 im=Image.new('RGBA',(16,16));g=ImageDraw.Draw(im)
 dark,mid,light,bright=[shade(t['color'],f) for f in (.44,.72,1,1.24)]
 # Physical glass forms distinguish single, advanced and splash potions at inventory scale.
 if splash:
  outline=[(9,1),(13,3),(11,5),(11,8),(13,10),(12,13),(9,15),(4,14),(1,11),(2,7),(6,5),(8,4)]
  glass=[(9,3),(11,4),(10,6),(10,8),(12,10),(11,12),(9,14),(5,13),(2,11),(3,8),(7,6),(9,5)]
  g.polygon(outline,fill='#304550');g.polygon(glass,fill='#95b8bd')
  g.polygon([(3,9),(7,7),(10,8),(11,10),(10,12),(8,13),(5,12),(3,11)],fill=dark)
  g.polygon([(4,10),(7,8),(10,9),(10,11),(8,12),(5,11)],fill=light)
  g.line((9,1,12,3),fill='#b58a5b',width=2);g.line((3,8,3,10),fill='#e1f6f5')
 elif t['method']=='INFUSE':
  g.polygon([(6,1),(9,1),(9,4),(13,7),(13,10),(8,15),(2,10),(2,7),(6,4)],fill='#344451')
  g.polygon([(7,2),(8,2),(8,5),(12,7),(12,10),(8,14),(3,10),(3,8),(7,5)],fill='#97bdc1')
  g.polygon([(4,8),(8,7),(11,9),(10,11),(8,13),(4,10)],fill=dark)
  g.polygon([(5,9),(8,8),(10,9),(8,12)],fill=light)
  g.line((4,7,4,9),fill='#e1f5ef');g.rectangle((6,1,9,2),fill='#c4a36a')
  g.line((8,6,8,8),fill='#e9d7a2');g.line((7,7,9,7),fill='#e9d7a2')
 else:
  g.polygon([(6,1),(9,1),(9,4),(12,6),(13,9),(13,12),(10,14),(5,14),(2,12),(2,9),(3,6),(6,4)],fill='#2d424e')
  g.polygon([(7,3),(8,3),(8,5),(11,7),(12,9),(12,12),(10,13),(5,13),(3,12),(3,9),(4,7),(7,5)],fill='#9dbec0')
  g.polygon([(4,9),(10,7),(11,9),(11,11),(9,12),(5,12),(4,11)],fill=dark)
  g.polygon([(5,9),(10,8),(10,10),(8,11),(5,11)],fill=light)
  g.line((4,7,4,10),fill='#d8eceb');g.rectangle((6,1,9,2),fill='#bd9765')
 # Tiny secondary liquid highlights vary by effect, without looking like identical recolors.
 if t['effects'][0][0] in ('HEALING','REGENERATION','HEALTH_BOOST'):
  g.point((7,9),fill=bright);g.line((8,8,8,10),fill=bright)
 elif t['effects'][0][0] in ('POISON','HARMING','WEAKNESS','SLOWNESS'):
  g.point((7,10),fill=bright);g.point((9,9),fill=mid)
 else:g.point((8,9),fill=bright);g.point((6,10),fill=mid)
 return im
recipes=[]
for t in manifest:
 t=dict(t);t['item']='potion_'+t['id'];t['source']=None;recipes.append(t)
for t in manifest:
 if t['splash']:
  recipes.append(dict(id='splash_'+t['id'],item='splash_'+t['id'],name='Splash '+t['name'],color=t['color'],method='SPLASH',
    ingredients=[[q('potion_'+t['id']),1,True],['minecraft:gunpowder',1,False]],effects=t['effects'],source=q('potion_'+t['id'])))
names={q(r['item']):r['name'] for r in recipes}
def label(id):
 if id in names:return names[id]
 if 'item.'+id.replace(':','.') in lang:return lang['item.'+id.replace(':','.')]
 return id.split(':',1)[1].removeprefix('herb_').replace('_',' ').title()
lines=[]
atlas=Image.new('RGB',(920,44+((len(recipes)+3)//4)*72+90),'#20272d');ad=ImageDraw.Draw(atlas);font=ImageFont.load_default()
ad.text((12,12),'ALCHEMY / BREWS, ELIXIRS AND THROWABLE POTIONS',fill='#ebe2ce',font=font)
for idx,t in enumerate(recipes):
 n=t['item'];im=icon(t,t['method']=='SPLASH');png(a/'textures/item'/f'{n}.png',im)
 js(a/'models/item'/f'{n}.json',{'parent':'minecraft:item/generated','textures':{'layer0':q('item/'+n)}})
 lang['item.rpg_core.'+n]=t['name']
 x=25+(idx%4)*228;y=44+(idx//4)*72;big=im.resize((40,40),Image.Resampling.NEAREST);atlas.paste(big,(x,y),big)
 ad.text((x+48,y+3),t['name'],fill='#e9dfca',font=font)
 ad.text((x+48,y+17),'/'.join(v[0].replace('_',' ').title() for v in t['effects']),fill='#a4b8bb',font=font)
 ad.text((x+48,y+31),t['method'].title(),fill='#a9a38d',font=font)
 ingredients=','.join(f'new Ingredient({quote(i)},{quote(label(i))},{num},{str(grade).lower()})' for i,num,grade in t['ingredients'])
 effects=','.join(f'new Profile(Kind.{k},{lo},{hi},{rank})' for k,lo,hi,rank in t['effects'])
 color=int(t['color'].lstrip('#'),16);source=quote(t['source']) if t['source'] else 'null'
 lines.append(f'        new Recipe({quote(q(n))},{quote(t["name"])},Method.{t["method"]},List.of({ingredients}),0x{color:06x},List.of({effects}),{source})')
name='alchemy_table';sy=44+((len(recipes)+3)//4)*72
for z,side in enumerate(['top','side','front']):
 im=Image.new('RGBA',(16,16),'#555d61');g=ImageDraw.Draw(im)
 for y in range(0,16,4):
  g.rectangle((0,y,15,y+3),fill=['#69777a','#546367','#637075','#536168'][y//4]);g.line((0,y,15,y),fill='#354347')
 g.line((0,0,15,0),fill='#b08964',width=2);g.line((0,15,15,15),fill='#3a3434',width=2)
 if side=='top':
  g.rectangle((2,2,13,13),fill='#343d43');g.rectangle((3,3,12,12),outline='#bc925c')
  g.ellipse((4,5,11,12),fill='#8d6e4f');g.ellipse((5,6,10,11),fill='#6eaaad')
  g.rectangle((7,2,8,5),fill='#cbd3cf');g.point((6,8),fill='#d6f0de')
 elif side=='front':
  g.rectangle((2,3,13,13),fill='#342f2f');g.rectangle((3,4,12,12),fill='#846648')
  g.polygon([(6,4),(8,4),(8,7),(11,9),(10,11),(5,11),(4,9),(6,7)],fill='#a7c6ba')
  g.rectangle((6,8,9,10),fill='#5aa9a2');g.point((7,8),fill='#e5f0d2')
 else:
  g.rectangle((2,4,13,12),outline='#ae8259');g.line((3,11,12,5),fill='#b4916b',width=2)
 png(a/'textures/block'/f'{name}_{side}.png',im);big=im.resize((48,48),Image.Resampling.NEAREST);atlas.paste(big,(25+z*100,sy),big);ad.text((25+z*100,sy+52),'Table '+side,fill='#e9dfca',font=font)
js(a/'blockstates'/f'{name}.json',{'variants':{'':{'model':q('block/'+name)}}})
js(a/'models/block'/f'{name}.json',{'parent':'minecraft:block/cube','textures':{k:q('block/'+name+'_'+v) for k,v in {'down':'side','up':'top','north':'front','south':'side','east':'side','west':'side','particle':'side'}.items()}})
js(a/'models/item'/f'{name}.json',{'parent':q('block/'+name)})
js(d/'loot_table/blocks'/f'{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':q(name)}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
js(d/'recipe'/f'{name}.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':[' G ','ICI','SSS'],'key':{'G':{'item':'minecraft:glass_bottle'},'I':{'item':'minecraft:copper_ingot'},'C':{'item':'minecraft:cauldron'},'S':{'item':'minecraft:stone'}},'result':{'id':q(name),'count':1}})
js(d/'tags/entity_type/alchemy_actors.json',{'replace':False,'values':['minecraft:villager']})
js(d/'tags/item/alchemy_potions.json',{'replace':False,'values':[q(r['item']) for r in recipes]})
js(d/'tags/item/alchemy_drinkables.json',{'replace':False,'values':[q(r['item']) for r in recipes if r['method']!='SPLASH']})
js(d/'tags/item/alchemy_splash.json',{'replace':False,'values':[q(r['item']) for r in recipes if r['method']=='SPLASH']})
js(d/'tags/item/alchemy_infusions.json',{'replace':False,'values':[q(r['item']) for r in recipes if r['method']=='INFUSE']})
js(d/'tags/item/alchemy_catalysts.json',{'replace':False,'values':sorted({i[0] for r in recipes if r['method']!='SPLASH' for i in r['ingredients'] if not i[0].startswith('rpg_core:herb_')})})
pick=res/'data/minecraft/tags/block/mineable/pickaxe.json';pickdata=json.loads(pick.read_text());pickdata['values']=sorted(set(pickdata['values'])|{q(name)});js(pick,pickdata)
lang.update({'block.rpg_core.alchemy_table':'Alchemy Table','screen.rpg_core.alchemy':'Alchemy Table','track.rpg_core.alchemy':'Alchemy'});js(langpath,dict(sorted(lang.items())))
png(root/'docs/alchemy-artwork-atlas.png',atlas)
java='''package io.github.meepwned4.rpgcore.core;

import java.util.*;
import static io.github.meepwned4.rpgcore.core.Alchemy.*;

/** Generated from scripts/alchemy_catalog.json; splash profiles are exact conversions of their source. */
public final class AlchemyCatalog {
    private AlchemyCatalog(){}
    public static final List<Recipe> RECIPES=List.of(
'''+',\n'.join(lines)+'''
    );
    private static final Map<String,Recipe> PRODUCTS;
    private static final Set<String> INGREDIENTS;
    static{
        var products=new LinkedHashMap<String,Recipe>();var ingredients=new HashSet<String>();
        for(var r:RECIPES){
            if(products.putIfAbsent(r.id(),r)!=null)throw new IllegalStateException("Duplicate potion "+r.id());
            r.ingredients().forEach(i->ingredients.add(i.item()));
            if(r.splash()){
                var source=products.get(r.sourcePotion());
                if(source==null||source.splash()||!source.profiles().equals(r.profiles())||source.color()!=r.color())
                    throw new IllegalStateException("Invalid splash conversion "+r.id());
            }
        }
        PRODUCTS=Map.copyOf(products);INGREDIENTS=Set.copyOf(ingredients);
    }
    public static Optional<Recipe> recipe(String id){return Optional.ofNullable(PRODUCTS.get(id));}
    public static Optional<Recipe> product(String id){return recipe(id);}
    public static boolean accepts(String item){return INGREDIENTS.contains(item);}
}
'''
write(root/'src/main/java/io/github/meepwned4/rpgcore/core/AlchemyCatalog.java',java)
print(f'Alchemy: {len(manifest)} drinkable brews/elixirs, {len(recipes)-len(manifest)} splash variants, {count} generated files {"verified" if check else "written"}')
