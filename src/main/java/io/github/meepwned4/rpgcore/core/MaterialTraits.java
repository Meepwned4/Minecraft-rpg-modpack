package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Stable environmental properties carried by recovered material, separate from craftsmanship. */
public record MaterialTraits(int affinity, int flags) {
    public static final int DATA_VERSION = 1;
    // Bands keep metadata stackable; bit positions are persistence ABI. Never reorder.
    public enum Trait {
        LEY_CHARGED(1,"Ley-charged"), CORRUPTED(2,"Corrupted"), HEAT_ENRICHED(4,"Heat-enriched"),
        PRESSURE_HARDENED(8,"Pressure-hardened"), RESONANT(16,"Resonant"), MANA_SATURATED(32,"Mana-saturated");
        private final int bit; private final String label;
        Trait(int bit,String label) { this.bit=bit;this.label=label; }
        public String label() { return label; }
    }
    public MaterialTraits {
        if (affinity < 0 || affinity > 10000 || affinity % 1000 != 0 || flags < 0 || (flags & ~63) != 0)
            throw new IllegalArgumentException("Invalid material traits");
    }
    public List<Trait> traits() {
        return Arrays.stream(Trait.values()).filter(t -> (flags & t.bit) != 0).toList();
    }
    /** Evaluate from the same immutable deposit assessment as grade, not separate rolls. */
    public static MaterialTraits assess(GeologicalEnvironment.Assessment a) {
        var d=a.deposit();var c=a.conditions();String material=d.key().material();int flags=0;
        if ((material.equals("rpg_core:copper") || material.equals("rpg_core:silver")) && c.ley()>=7000)
            flags|=Trait.LEY_CHARGED.bit;
        if (c.altered() || material.equals("rpg_core:corrupted_crystal")) flags|=Trait.CORRUPTED.bit;
        if (material.equals("rpg_core:nickel") && c.volcanic()>=7000) flags|=Trait.HEAT_ENRICHED.bit;
        if (material.equals("rpg_core:diamond") && c.pressure()>=7500) flags|=Trait.PRESSURE_HARDENED.bit;
        if (material.equals("rpg_core:quartz") && (d.magicalAffinity()>=6500 || c.ley()>=6500)) flags|=Trait.RESONANT.bit;
        if (material.equals("rpg_core:amethyst") && d.magicalAffinity()>=7500) flags|=Trait.MANA_SATURATED.bit;
        return new MaterialTraits(d.magicalAffinity()/1000*1000,flags);
    }
}
