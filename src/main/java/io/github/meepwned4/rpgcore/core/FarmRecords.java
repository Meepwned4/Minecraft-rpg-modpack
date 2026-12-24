package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** World/dimension-local sparse fertility and planting state, placed-produce exclusions,
 * and actor/crop fractional harvest carry. No loaded-entity dependency. */
public final class FarmRecords {
    private static final int LIMIT=1_000_000;
    public record Key(String dimension,long position){public Key{Ids.require(dimension);}}
    private record Carry(UUID actor,String crop){Carry{Objects.requireNonNull(actor);Ids.require(crop);}}
    public record Yield(Farming.Batch batch,int extra){public Yield{if(extra<0||extra>3)throw new IllegalArgumentException();}}
    private final Map<Key,Farming.Plot> plots=new HashMap<>();
    private final Set<Key> placed=new HashSet<>();
    private final Map<Carry,Integer> carries=new HashMap<>();
    private boolean dirty;
    public boolean dirty(){return dirty;}
    public Farming.Plot plot(Farming.Settings s,Key key){return plots.getOrDefault(key,Farming.Plot.initial(s));}
    private boolean update(Farming.Settings s,Key key,Farming.Plot value){
        if(value.equals(Farming.Plot.initial(s))){
            if(plots.remove(key)!=null)dirty=true;return true;
        }
        if(!plots.containsKey(key)&&plots.size()>=LIMIT)return false;
        if(!value.equals(plots.put(key,value)))dirty=true;return true;
    }
    public boolean plant(Farming.Settings s,Key key,Farming.Seed seed){return update(s,key,Farming.plant(plot(s,key),seed));}
    public void clearPlant(Farming.Settings s,Key key){update(s,key,Farming.clear(plot(s,key)));}
    public boolean compost(Farming.Settings s,Key key){
        var old=plot(s,key);var next=Farming.compost(s,old);
        return !old.equals(next)&&update(s,key,next);
    }
    public boolean placed(Key key){return placed.size()>=LIMIT||placed.contains(key);}
    public void exclude(Key key){
        if(placed.size()>=LIMIT&&!placed.contains(key))return;
        if(placed.add(key))dirty=true;
    }
    public void allow(Key key){if(placed.remove(key))dirty=true;}
    public int carry(UUID actor,String crop){return carries.getOrDefault(new Carry(actor,crop),0);}
    /** Only after a confirmed, deduplicated mature harvest. */
    public Yield harvest(Farming.Settings s,Key key,FarmCatalog.Crop crop,int moisture,int skill,UUID actor,boolean farmland){
        return harvest(s,key,crop,moisture,skill,actor,farmland,false);
    }
    public Yield harvest(Farming.Settings s,Key key,FarmCatalog.Crop crop,int moisture,int skill,UUID actor,boolean farmland,boolean retainedPlant){
        var old=plot(s,key);var h=Farming.harvest(s,old,crop,moisture,skill,farmland);
        var next=retainedPlant&&old.planted()!=null?Farming.plant(h.next(),old.planted()):h.next();
        // If storage capacity is reached, do not fabricate yield or pretend depletion was committed.
        if(!update(s,key,next))return new Yield(h.batch(),0);
        var carryKey=new Carry(actor,crop.id());int mass=carry(actor,crop.id())+h.bonusMass();
        int rest=mass%Farming.UNIT;
        if(rest>0&&!carries.containsKey(carryKey)&&carries.size()>=LIMIT)return new Yield(h.batch(),0);
        int previousCarry=carries.getOrDefault(carryKey,0);
        if(rest==0)carries.remove(carryKey);else carries.put(carryKey,rest);
        if(previousCarry!=rest)dirty=true;
        return new Yield(h.batch(),mass/Farming.UNIT);
    }
    public static FarmRecords load(Path path)throws IOException{
        var records=new FarmRecords();
        try(var reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)){
            if(!"version 1".equals(reader.readLine()))throw new IOException("Unsupported farming records");
            for(String line;(line=reader.readLine())!=null;){
                String[] f=line.split(" ",-1);
                try{
                    if(f.length==3&&f[0].equals("placed")){
                        var k=new Key(f[1],Long.parseLong(f[2]));if(records.placed.size()>=LIMIT||!records.placed.add(k))throw new IllegalArgumentException();
                    }else if(f.length==8&&f[0].equals("plot")){
                        var k=new Key(f[1],Long.parseLong(f[2]));Farming.Seed seed=null;
                        if(!f[5].equals("-"))seed=new Farming.Seed(f[5],Integer.parseInt(f[6]),Integer.parseInt(f[7]));
                        else if(!f[6].equals("0")||!f[7].equals("0"))throw new IllegalArgumentException();
                        var p=new Farming.Plot(Integer.parseInt(f[3]),FarmCatalog.Family.valueOf(f[4]),seed);
                        if(records.plots.size()>=LIMIT||records.plots.putIfAbsent(k,p)!=null)throw new IllegalArgumentException();
                    }else if(f.length==4&&f[0].equals("carry")){
                        var k=new Carry(UUID.fromString(f[1]),f[2]);int amount=Integer.parseInt(f[3]);
                        if(FarmCatalog.crop(k.crop()).isEmpty()||amount<=0||amount>=Farming.UNIT||records.carries.size()>=LIMIT||records.carries.putIfAbsent(k,amount)!=null)throw new IllegalArgumentException();
                    }else throw new IllegalArgumentException();
                }catch(IllegalArgumentException e){throw new IOException("Malformed farming record",e);}
            }
        }catch(NoSuchFileException missing){return records;}
        return records;
    }
    public void save(Path path)throws IOException{
        if(!dirty)return;
        Path target=path.toAbsolutePath();Files.createDirectories(target.getParent());
        Path tmp=Files.createTempFile(target.getParent(),"rpg-farm-",".tmp");
        Comparator<Key> order=Comparator.comparing(Key::dimension).thenComparingLong(Key::position);
        try{
            try(var writer=Files.newBufferedWriter(tmp,StandardCharsets.UTF_8)){
                writer.write("version 1\n");
                for(var k:plots.keySet().stream().sorted(order).toList()){
                    var p=plots.get(k);var seed=p.planted();
                    writer.write("plot "+k.dimension()+" "+k.position()+" "+p.fertility()+" "+p.lastFamily()+" "+(seed==null?"- 0 0":seed.crop()+" "+seed.vigor()+" "+seed.generation())+"\n");
                }
                for(var k:placed.stream().sorted(order).toList())writer.write("placed "+k.dimension()+" "+k.position()+"\n");
                for(var k:carries.keySet().stream().sorted(Comparator.comparing(Carry::actor).thenComparing(Carry::crop)).toList())
                    writer.write("carry "+k.actor()+" "+k.crop()+" "+carries.get(k)+"\n");
            }
            try(var channel=FileChannel.open(tmp,StandardOpenOption.WRITE)){channel.force(true);}
            Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);dirty=false;
        }finally{Files.deleteIfExists(tmp);}
    }
}
