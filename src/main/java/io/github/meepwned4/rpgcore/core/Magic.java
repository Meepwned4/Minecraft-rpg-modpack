package io.github.meepwned4.rpgcore.core;

import java.util.Objects;

/**
 * Pure, deterministic spell-composition rules shared by player and NPC casters.
 * A spell is assembled from conceptual layers and material properties rather than
 * selected from a fixed spell tier. Minecraft effect execution belongs to the server adapter.
 */
public final class Magic {
    public static final String SPELLCRAFTING_TRACK = "rpg_core:spellcrafting";
    public static final String RITUALISM_TRACK = "rpg_core:ritualism";
    public static final String RESEARCH_TRACK = "rpg_core:arcane_research";
    public static final String CAST_ACTION = "rpg_core:cast_spell";
    public static final String RESEARCH_ACTION = "rpg_core:research_arcana";
    public static final int UNIT = 10_000;
    private Magic() {}

    public enum Principle {
        FORCE(1, 1), LIFE(2, 2), MATTER(3, 2), WARD(2, 1), PERCEPTION(1, 1), TRANSIT(4, 3),
        HEAT(2, 1), MOTION(2, 1), SPACE(4, 3), GRAVITY(4, 3), DECAY(3, 2);
        private final int cost, difficulty;
        Principle(int cost, int difficulty) { this.cost = cost; this.difficulty = difficulty; }
        public int cost() { return cost; }
        public int difficulty() { return difficulty; }
    }
    public enum Expression {
        BOLT(2, 1), TOUCH(1, 0), FIELD(4, 3), VEIL(2, 2), CHANNEL(3, 2),
        ACCELERATE(2, 1), CONDENSE(2, 2), DESTROY(4, 3), RESTORE(3, 2), BIND(3, 2), TRANSFORM(4, 3);
        private final int cost, difficulty;
        Expression(int cost, int difficulty) { this.cost = cost; this.difficulty = difficulty; }
        public int cost() { return cost; }
        public int difficulty() { return difficulty; }
    }
    public enum Form {
        SINGLE(1, 0), CONE(2, 2), BURST(3, 3), LINE(2, 2), SELF(1, 0),
        PROJECTILE(2, 1), BEAM(3, 2), AURA(3, 2), TOUCH(1, 0), FIELD(4, 3), CONSTRUCT(4, 3);
        private final int cost, difficulty;
        Form(int cost, int difficulty) { this.cost = cost; this.difficulty = difficulty; }
        public int cost() { return cost; }
        public int difficulty() { return difficulty; }
    }
    public enum Medium {
        AETHER(1, 0), FLAME(2, 1), WATER(2, 1), STONE(2, 1), WIND(2, 1), BLOOD(3, 3), LEY(3, 2),
        IRON(2, 1), COPPER(2, 1), AMETHYST(3, 2), MOONLEAF(2, 2), EMBERSTONE(3, 2), PURIFIED_ESSENCE(3, 2);
        private final int cost, difficulty;
        Medium(int cost, int difficulty) { this.cost = cost; this.difficulty = difficulty; }
        public int cost() { return cost; }
        public int difficulty() { return difficulty; }
    }

    /** Parameters are bounded basis-point multipliers for spell behavior. */
    public record Parameters(int range, int duration, int intensity, int radius,
                             int precision, int propagation, int targetCount) {
        /** Compatibility constructor for the original three parameter dimensions. */
        public Parameters(int range, int duration, int intensity) {
            this(range, duration, intensity, 1_000, 1_000, 1_000, 1_000);
        }
        public Parameters {
            if (range < 1 || range > 5_000 || duration < 1 || duration > 5_000
                    || intensity < 1 || intensity > 5_000 || radius < 1 || radius > 5_000
                    || precision < 1 || precision > 5_000 || propagation < 1 || propagation > 5_000
                    || targetCount < 1 || targetCount > 5_000) throw new IllegalArgumentException("Spell parameters out of bounds");
        }
        public static Parameters baseline() { return new Parameters(1_000, 1_000, 1_000); }
    }

    public record Spell(String id, String name, Principle principle, Expression expression,
                       Form form, Medium medium, Parameters parameters, int discoveryDifficulty) {
        public Spell {
            Ids.require(id); Objects.requireNonNull(name); Objects.requireNonNull(principle);
            Objects.requireNonNull(expression); Objects.requireNonNull(form); Objects.requireNonNull(medium);
            Objects.requireNonNull(parameters);
            if (!id.startsWith("rpg_core:") || name.isBlank() || name.length() > 64
                    || discoveryDifficulty < 1 || discoveryDifficulty > 100) throw new IllegalArgumentException("Invalid spell");
        }
        public int complexity() {
            return principle.difficulty() + expression.difficulty() + form.difficulty() + medium.difficulty()
                    + parameterComplexity(parameters);
        }
    }

    public record ReagentProfile(int potency, int stability, int conductivity, int resonance, int purity, int volatility) {
        /** Compatibility constructor for early Phase 2.15 reagent profiles. */
        public ReagentProfile(int potency, int stability, int resonance, int purity) {
            this(potency, stability, UNIT / 2, resonance, purity, 0);
        }
        public ReagentProfile {
            if (potency < 0 || potency > UNIT || stability < 0 || stability > UNIT
                    || conductivity < 0 || conductivity > UNIT || resonance < 0 || resonance > UNIT
                    || purity < 0 || purity > UNIT || volatility < 0 || volatility > UNIT)
                throw new IllegalArgumentException("Reagent values must be basis points");
        }
        public static ReagentProfile neutral() { return new ReagentProfile(5_000, 5_000, 5_000, 5_000, 5_000, 0); }
    }

    public record CastingProfile(int spellcraftingLevel, int willpowerLevel, int arcaneResearchLevel,
                                 int ritualismLevel) {
        public CastingProfile {
            if (spellcraftingLevel < 1 || spellcraftingLevel > 100 || willpowerLevel < 1 || willpowerLevel > 100
                    || arcaneResearchLevel < 1 || arcaneResearchLevel > 100 || ritualismLevel < 1 || ritualismLevel > 100)
                throw new IllegalArgumentException("Invalid caster levels");
        }
    }

    public record Assessment(boolean eligible, int manaCost, int potency, int stability,
                            int requiredLevel, int complexity, String reason) {}

    /** Fixed-point assessment. No random rolls: the same actor profile and spell always agree. */
    public static Assessment assess(Spell spell, CastingProfile caster, ReagentProfile reagent) {
        Objects.requireNonNull(spell); Objects.requireNonNull(caster); Objects.requireNonNull(reagent);
        int complexity = spell.complexity();
        int required = Math.min(100, spell.discoveryDifficulty() + complexity / 2);
        int level = spell.expression() == Expression.CHANNEL || spell.form() == Form.BURST
                ? caster.ritualismLevel() : caster.spellcraftingLevel();
        if (level < required) return new Assessment(false, 0, 0, reagent.stability(), required, complexity, "INSUFFICIENT_SKILL");
        int parameterScale = (spell.parameters().range() + spell.parameters().duration() + spell.parameters().intensity()
                + spell.parameters().radius() + spell.parameters().precision() + spell.parameters().propagation()
                + spell.parameters().targetCount()) / 7;
        long base = (long) (spell.principle().cost() + spell.expression().cost() + spell.form().cost() + spell.medium().cost()) * 100;
        long mana = base * parameterScale / UNIT;
        mana = mana * (15_000L - reagent.purity()) / 10_000L;
        // Conductive media carry projected/propagated effects efficiently; low
        // conductivity increases the material burden without changing base skill gates.
        if (spell.form() == Form.CONE || spell.form() == Form.LINE || spell.form() == Form.BURST) {
            mana = mana * (15_000L - reagent.conductivity()) / 10_000L;
        }
        mana = Math.max(1, Math.min(1_000_000, mana));
        int skillBonus = Math.min(3_000, Math.max(0, caster.spellcraftingLevel() - required) * 30
                + Math.max(0, caster.willpowerLevel() - 1) * 10);
        int potency = clamp(reagent.potency() + skillBonus, 0, UNIT);
        int stability = clamp((reagent.stability() + reagent.resonance()) / 2
                + Math.max(0, caster.arcaneResearchLevel() - 1) * 25
                - reagent.volatility(), 0, UNIT);
        return new Assessment(true, (int) mana, potency, stability, required, complexity, "READY");
    }

    private static int parameterComplexity(Parameters p) {
        return (Math.max(0, p.range() - UNIT) + Math.max(0, p.duration() - UNIT)
                + Math.max(0, p.intensity() - UNIT) + Math.max(0, p.radius() - UNIT)
                + Math.max(0, p.precision() - UNIT) + Math.max(0, p.propagation() - UNIT)
                + Math.max(0, p.targetCount() - UNIT)) / 1_000;
    }
    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
}
