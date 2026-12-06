package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardAndObtainEffect;

/** Neow's Hex: on pickup, obtain a random Curse (vanilla {@code CURSE}). */
public final class NeowRelicHex extends AbstractNeowRelic {
    public NeowRelicHex() {
        super(NeowRelicCatalog.NEG_HEX);
    }

    @Override
    protected void apply() {
        AbstractDungeon.topLevelEffects.add(new ShowCardAndObtainEffect(
                AbstractDungeon.getCardWithoutRng(AbstractCard.CardRarity.CURSE), centerX(), centerY()));
    }
}