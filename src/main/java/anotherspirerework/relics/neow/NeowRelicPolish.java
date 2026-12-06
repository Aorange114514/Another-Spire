package anotherspirerework.relics.neow;

import anotherspirerework.effects.ChooseDeckCardsEffect;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Polish: on pickup, upgrade 1 card (vanilla {@code UPGRADE_CARD}). */
public final class NeowRelicPolish extends AbstractNeowRelic {
    public NeowRelicPolish() {
        super(NeowRelicCatalog.POS_POLISH);
    }

    @Override
    protected void apply() {
        openGrid(ChooseDeckCardsEffect.Choice.UPGRADE_ONE, NeowReward.TEXT[27], 1);
    }
}