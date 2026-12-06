package anotherspirerework.relics.neow;

import anotherspirerework.effects.ChooseDeckCardsEffect;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Pruning: on pickup, remove 2 cards from the deck (vanilla {@code REMOVE_TWO}). */
public final class NeowRelicTrimTwo extends AbstractNeowRelic {
    public NeowRelicTrimTwo() {
        super(NeowRelicCatalog.POS_TRIM_TWO);
    }

    @Override
    protected void apply() {
        openGrid(ChooseDeckCardsEffect.Choice.REMOVE_TWO, NeowReward.TEXT[24], 2);
    }
}