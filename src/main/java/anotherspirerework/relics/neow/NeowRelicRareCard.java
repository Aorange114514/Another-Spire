package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardAndObtainEffect;

/** Neow's Reliquary: on pickup, obtain a random Rare card (vanilla {@code ONE_RANDOM_RARE_CARD}). */
public final class NeowRelicRareCard extends AbstractNeowRelic {
    public NeowRelicRareCard() {
        super(NeowRelicCatalog.POS_RARE_CARD);
    }

    @Override
    protected void apply() {
        AbstractCard card = AbstractDungeon.getCard(AbstractCard.CardRarity.RARE, rng()).makeCopy();
        AbstractDungeon.topLevelEffects.add(new ShowCardAndObtainEffect(card, centerX(), centerY()));
    }
}