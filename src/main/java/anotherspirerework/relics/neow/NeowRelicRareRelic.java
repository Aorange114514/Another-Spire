package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.relics.AbstractRelic;

/** Neow's Hidden Cache: on pickup, obtain a random Rare relic (vanilla {@code ONE_RARE_RELIC}). */
public final class NeowRelicRareRelic extends AbstractNeowRelic {
    public NeowRelicRareRelic() {
        super(NeowRelicCatalog.POS_RARE_RELIC);
    }

    @Override
    protected void apply() {
        // Queued, not handed out here: see AbstractNeowRelic#queueRandomRelic.
        queueRandomRelic(AbstractRelic.RelicTier.RARE);
    }
}