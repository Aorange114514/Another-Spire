package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** Neow's Coin: on pickup, gain 100 Gold (vanilla {@code HUNDRED_GOLD}). */
public final class NeowRelicCoin extends AbstractNeowRelic {
    private static final int GOLD = 100;

    public NeowRelicCoin() {
        super(NeowRelicCatalog.POS_COIN);
    }

    @Override
    protected void apply() {
        AbstractDungeon.player.gainGold(GOLD);
        CardCrawlGame.sound.play("GOLD_JINGLE");
    }
}