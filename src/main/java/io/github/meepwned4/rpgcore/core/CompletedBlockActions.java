package io.github.meepwned4.rpgcore.core;

import java.util.*;
import java.util.function.LongPredicate;

/** Server-thread, per-dimension receipt batch; no Minecraft or player dependency. */
public final class CompletedBlockActions {
    public record Receipt(long position, UUID actor, String action, MiningTechniques.Mode technique) {
        public Receipt(long position, UUID actor, String action) {
            this(position, actor, action, MiningTechniques.Mode.STANDARD);
        }
        public Receipt {
            Objects.requireNonNull(actor);
            Objects.requireNonNull(technique);
            Ids.require(action);
        }
    }

    private final Map<Long, Receipt> pending = new LinkedHashMap<>();

    /**
     * Adapters must establish eligibility from trusted server events. One receipt
     * per position per batch, regardless of duplicate notifications or actor.
     */
    public boolean offer(Receipt receipt, boolean eligibleActor, boolean validTool,
                         boolean producedResource, boolean placedOrMoved) {
        Objects.requireNonNull(receipt);
        if (!eligibleActor || !validTool || !producedResource || placedOrMoved) return false;
        return pending.putIfAbsent(receipt.position(), receipt) == null;
    }

    /** Claim only confirmed removals, and discard all attempts after this tick. */
    public List<Receipt> finish(LongPredicate removed) {
        Objects.requireNonNull(removed);
        List<Receipt> completed = new ArrayList<>();
        for (Receipt receipt : pending.values()) {
            if (removed.test(receipt.position())) completed.add(receipt);
        }
        pending.clear();
        return List.copyOf(completed);
    }
}
