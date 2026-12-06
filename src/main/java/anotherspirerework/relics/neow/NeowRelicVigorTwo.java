package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** Neow's Bounty: on pickup, raise Max HP by 20%, the base game's {@code hp_bonus * 2}. */
public final class NeowRelicVigorTwo extends AbstractNeowRelic implements NeowRelicGrant.AmountAware {
    private Integer grantedAmount;

    public NeowRelicVigorTwo() {
        super(NeowRelicCatalog.POS_VIGOR_TWO);
    }

    @Override
    public void applyAmount(int amount) {
        this.grantedAmount = amount;
    }

    @Override
    protected void apply() {
        int amount = grantedAmount != null ? grantedAmount
                : NeowRelicGrant.hpBonus(AbstractDungeon.player.maxHealth) * 2;
        AbstractDungeon.player.increaseMaxHp(amount, true);
    }
}