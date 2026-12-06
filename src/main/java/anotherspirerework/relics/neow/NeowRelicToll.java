package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** Neow's Toll: on pickup, lose 10% of the Max HP the run starts with. */
public final class NeowRelicToll extends AbstractNeowRelic implements NeowRelicGrant.AmountAware {
    private Integer grantedAmount;

    public NeowRelicToll() {
        super(NeowRelicCatalog.NEG_TOLL);
    }

    @Override
    public void applyAmount(int amount) {
        this.grantedAmount = amount;
    }

    @Override
    protected void apply() {
        int amount = grantedAmount != null
                ? grantedAmount : NeowRelicGrant.hpBonus(AbstractDungeon.player.maxHealth);
        AbstractDungeon.player.decreaseMaxHealth(amount);
    }
}