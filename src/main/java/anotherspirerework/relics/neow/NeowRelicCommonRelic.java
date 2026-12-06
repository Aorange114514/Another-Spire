package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.relics.AbstractRelic;

/** Neow's Trinket: on pickup, obtain a random Common relic (vanilla {@code RANDOM_COMMON_RELIC}). */
public final class NeowRelicCommonRelic extends AbstractNeowRelic {
    public NeowRelicCommonRelic() {
        super(NeowRelicCatalog.POS_COMMON_RELIC);
    }

    @Override
    protected void apply() {
        // Queued, not handed out here: see AbstractNeowRelic#queueRandomRelic.
        queueRandomRelic(AbstractRelic.RelicTier.COMMON);
    }
}