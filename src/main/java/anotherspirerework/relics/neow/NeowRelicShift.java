package anotherspirerework.relics.neow;

import anotherspirerework.effects.ChooseDeckCardsEffect;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Shift: on pickup, transform 1 card (vanilla {@code TRANSFORM_CARD}). */
public final class NeowRelicShift extends AbstractNeowRelic {
    public NeowRelicShift() {
        super(NeowRelicCatalog.POS_SHIFT);
    }

    @Override
    protected void apply() {
        openGrid(ChooseDeckCardsEffect.Choice.TRANSFORM_ONE, NeowReward.TEXT[25], 1);
    }
}