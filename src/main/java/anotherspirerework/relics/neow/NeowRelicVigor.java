package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** Neow's Vigor: on pickup, raise Max HP by 10% of the Max HP the run starts with. */
public final class NeowRelicVigor extends AbstractNeowRelic implements NeowRelicGrant.AmountAware {
    private Integer grantedAmount;

    public NeowRelicVigor() {
        super(NeowRelicCatalog.POS_VIGOR);
    }

    @Override
    public void applyAmount(int amount) {
        this.grantedAmount = amount;
    }

    @Override
    protected void apply() {
        int amount = grantedAmount != null
                ? grantedAmount : NeowRelicGrant.hpBonus(AbstractDungeon.player.maxHealth);
        AbstractDungeon.player.increaseMaxHp(amount, true);
    }
}