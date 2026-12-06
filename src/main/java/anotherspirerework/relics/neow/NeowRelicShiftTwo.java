package anotherspirerework.relics.neow;

import anotherspirerework.effects.ChooseDeckCardsEffect;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Duality: on pickup, transform 2 cards (vanilla {@code TRANSFORM_TWO_CARDS}). */
public final class NeowRelicShiftTwo extends AbstractNeowRelic {
    public NeowRelicShiftTwo() {
        super(NeowRelicCatalog.POS_SHIFT_TWO);
    }

    @Override
    protected void apply() {
        openGrid(ChooseDeckCardsEffect.Choice.TRANSFORM_TWO, NeowReward.TEXT[26], 2);
    }
}