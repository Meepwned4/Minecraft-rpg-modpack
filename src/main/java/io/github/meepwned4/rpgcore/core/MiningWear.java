package io.github.meepwned4.rpgcore.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Deterministic per-tool fractional wear. One unit = one normal durability damage attempt. */
public final class MiningWear {
    private static final int UNIT = MiningProficiency.FULL_SPEED;
    private MiningWear() {}

    /** Invoke exactly once per confirmed eligible harvest; persist the remainder on that physical tool. */
    public static Charge accrue(int remainder, int extraWearBasisPoints) {
        if (remainder < 0 || remainder >= UNIT || extraWearBasisPoints < 0
                || extraWearBasisPoints > MiningProficiency.MAX_WEAR_PERCENT * 100) {
            throw new IllegalArgumentException("Invalid mining wear accumulation");
        }
        int sum = remainder + extraWearBasisPoints;
        return new Charge(sum % UNIT, sum / UNIT);
    }

    /**
     * One level-tick batch of short-lived attempts. The server adapter must supply
     * verified removal/harvest eligibility, the actual held object, and the
     * pre-damage value from the loot-tool copy. Claim consumes once, even on failure.
     */
    public static final class Pending<T, B> {
        private record Attempt<T, B>(UUID actor, B block, T tool, int damageBefore, int rate) {}
        private final Map<Long, Attempt<T, B>> attempts = new HashMap<>();

        public void forget(long position) { attempts.remove(position); }

        public void capture(long position, UUID actor, B block, T tool, int damageBefore, int rate) {
            if (damageBefore < 0 || rate <= 0 || rate > MiningProficiency.MAX_WEAR_PERCENT * 100) {
                throw new IllegalArgumentException("Invalid wear attempt");
            }
            attempts.put(position, new Attempt<>(Objects.requireNonNull(actor), Objects.requireNonNull(block),
                    Objects.requireNonNull(tool), damageBefore, rate));
        }

        public int claim(long position, UUID actor, B block, T liveTool, int originalDamage,
                         boolean removed, boolean eligible) {
            var attempt = attempts.remove(position);
            if (attempt == null || !removed || !eligible || !attempt.actor().equals(actor)
                    || attempt.block() != block || attempt.tool() != liveTool
                    || attempt.damageBefore() != originalDamage) return 0;
            return attempt.rate();
        }
    }

    public record Charge(int remainder, int damageAttempts) {
        public Charge {
            if (remainder < 0 || remainder >= UNIT || damageAttempts < 0 || damageAttempts > 1) {
                throw new IllegalArgumentException("Invalid mining wear charge");
            }
        }
    }
}
