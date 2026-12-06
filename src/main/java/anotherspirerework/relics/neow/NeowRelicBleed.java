package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** Neow's Bloodletting: on pickup, lose 30% of the current HP as HP loss (vanilla {@code PERCENT_DAMAGE}). */
public final class NeowRelicBleed extends AbstractNeowRelic {
    public NeowRelicBleed() {
        super(NeowRelicCatalog.NEG_BLEED);
    }

    @Override
    protected void apply() {
        AbstractDungeon.player.damage(new DamageInfo(null,
                NeowRelicGrant.bleedDamage(AbstractDungeon.player.currentHealth),
                DamageInfo.DamageType.HP_LOSS));
    }
}