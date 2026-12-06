package anotherspirerework.relics.neow;

import anotherspirerework.effects.ChooseDeckCardsEffect;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Trimming: on pickup, remove 1 card from the deck (vanilla {@code REMOVE_CARD}). */
public final class NeowRelicTrim extends AbstractNeowRelic {
    public NeowRelicTrim() {
        super(NeowRelicCatalog.POS_TRIM);
    }

    @Override
    protected void apply() {
        openGrid(ChooseDeckCardsEffect.Choice.REMOVE_ONE, NeowReward.TEXT[23], 1);
    }
}