package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** Neow's Coffer: on pickup, gain 250 Gold (vanilla {@code TWO_FIFTY_GOLD}). */
public final class NeowRelicCoffer extends AbstractNeowRelic {
    private static final int GOLD = 250;

    public NeowRelicCoffer() {
        super(NeowRelicCatalog.POS_COFFER);
    }

    @Override
    protected void apply() {
        AbstractDungeon.player.gainGold(GOLD);
        CardCrawlGame.sound.play("GOLD_JINGLE");
    }
}