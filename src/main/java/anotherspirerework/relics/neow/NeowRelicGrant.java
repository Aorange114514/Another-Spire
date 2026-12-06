package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.neow.NeowReward;

import java.util.function.Supplier;

/**
 * Builds and hands out the relic a chosen Neow starting option stands for, by exact id (never out of
 * a pool: the option promises a specific effect, not "some relic of this tier").
 *
 * <p>Percentages are rounded once, here, and travel to the relic as an absolute amount: the base game
 * computes {@code hp_bonus} once per option too, and a positive and a negative relic are handed out in
 * the same activation, so recomputing at pickup would be off by a point or two.
 *
 * <p>Building and spawning are separate steps on purpose: an option builds all of its relics first and
 * only then spawns them, so a failure can never leave the drawback spawned while the reward is handed
 * back to the base game (which would charge the cost twice).
 */
public final class NeowRelicGrant {
    /** Implemented by the relics that take an amount worked out from the player's Max HP. */
    public interface AmountAware {
        void applyAmount(int amount);
    }

    /** Implemented by the relics that need the {@link NeowReward} they were triggered by. */
    public interface RewardAware {
        void bindReward(NeowReward reward);
    }

    private NeowRelicGrant() {
    }

    /** The base game's {@code hp_bonus = (int)(maxHealth * 0.1F)}; worked out once per activation. */
    public static int hpBonus(int maxHealth) {
        return (int) (maxHealth * 0.1F);
    }

    /** The base game's {@code PERCENT_DAMAGE}: {@code currentHealth / 10 * 3}. */
    public static int bleedDamage(int currentHealth) {
        return currentHealth / 10 * 3;
    }

    /**
     * Builds the relic for an id and binds the amount / reward it may need. Nothing is handed out yet.
     *
     * @throws IllegalStateException when the id has no relic; callers check
     *         {@link NeowRelicCatalog#isBound} first, so this is an invariant being asserted
     */
    public static AbstractNeowRelic create(String localId, int amount, NeowReward reward) {
        Supplier<AbstractNeowRelic> factory = NeowRelicCatalog.factory(localId);
        if (factory == null) {
            throw new IllegalStateException("No Neow relic behind " + localId);
        }
        AbstractNeowRelic relic = factory.get();
        if (relic instanceof AmountAware) {
            ((AmountAware) relic).applyAmount(amount);
        }
        if (relic instanceof RewardAware) {
            ((RewardAware) relic).bindReward(reward);
        }
        return relic;
    }

    /** Spawns a relic built by {@link #create}; the base game applies it once it lands. */
    public static void spawn(AbstractNeowRelic relic) {
        AbstractDungeon.getCurrRoom().spawnRelicAndObtain(
                Settings.WIDTH / 2.0F, Settings.HEIGHT / 2.0F, relic);
    }
}
