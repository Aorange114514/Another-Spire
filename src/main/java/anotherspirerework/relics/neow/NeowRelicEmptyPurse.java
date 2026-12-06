package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** Neow's Empty Purse: on pickup, lose all Gold (vanilla {@code NO_GOLD}). */
public final class NeowRelicEmptyPurse extends AbstractNeowRelic {
    public NeowRelicEmptyPurse() {
        super(NeowRelicCatalog.NEG_EMPTY_PURSE);
    }

    @Override
    protected void apply() {
        AbstractDungeon.player.loseGold(AbstractDungeon.player.gold);
    }
}