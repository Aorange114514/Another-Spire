package anotherspirerework.relics.neow;

import anotherspirerework.AnotherSpireRework;
import anotherspirerework.effects.ChooseDeckCardsEffect;
import basemod.abstracts.CustomRelic;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.neow.NeowEvent;
import com.megacrit.cardcrawl.random.Random;
import com.megacrit.cardcrawl.relics.AbstractRelic;

import java.util.function.Supplier;

/**
 * Base class of the 21 Neow relics: a {@code SPECIAL} relic whose effect runs once, when the starting
 * option hands it out, because that is the moment the base game would have applied the option.
 *
 * <p>{@link #onEquip()} is final and only forwards to {@link #apply()}: the call chain is
 * {@code NeowEvent.update -> buttonEffect -> spawnRelicAndObtain -> obtain -> onEquip}, so an exception
 * escaping here stops {@code NeowEvent.waitingToSave} from being set - the run then never saves its
 * {@code POST_NEOW} state while the relic already sits in the bar. Swallowing it in one place means a
 * new relic cannot forget to.
 *
 * <p>The texture is passed in rather than loaded by BaseMod, so the mod's own path convention and the
 * placeholder fallback stay in one place.
 */
public abstract class AbstractNeowRelic extends CustomRelic {
    private final String localId;

    protected AbstractNeowRelic(String localId) {
        super(NeowRelicCatalog.fullId(localId), NeowRelicTextures.load(localId),
                RelicTier.SPECIAL, LandingSound.FLAT);
        this.localId = localId;
    }

    /** What the starting option does, once, on pickup. */
    protected abstract void apply();

    @Override
    public final void onEquip() {
        try {
            apply();
        } catch (RuntimeException failure) {
            AnotherSpireRework.logger.error("Neow relic " + relicId + " failed to apply its effect", failure);
        }
    }

    /**
     * A fresh relic of the same kind, which is what a save load builds its prototype copies from.
     * These relics carry no state a copy could lose: the only field below the base class is the
     * amount a Max HP relic is handed (consumed inside the same {@code onEquip}), and the vanilla
     * counter is never used.
     */
    @Override
    public AbstractRelic makeCopy() {
        Supplier<AbstractNeowRelic> factory = NeowRelicCatalog.factory(localId);
        if (factory == null) {
            throw new IllegalStateException("No Neow relic is registered for " + relicId);
        }
        return factory.get();
    }

    @Override
    public String getUpdatedDescription() {
        return DESCRIPTIONS == null || DESCRIPTIONS.length == 0 ? "" : DESCRIPTIONS[0];
    }

    /**
     * Opens the shared deck picker right away - the base game's own Neow grids are opened the same
     * way, in the same frame the relic is picked up, so the "continue" button the event shows next
     * can never be pressed first.
     *
     * @return false when there is nothing to pick, in which case the relic only gives its cue
     */
    protected final boolean openGrid(ChooseDeckCardsEffect.Choice choice, String message, int maxCards) {
        if (ChooseDeckCardsEffect.openNow(choice, message, maxCards)) {
            return true;
        }
        AnotherSpireRework.logger.warn("Nothing to pick for Neow relic " + relicId + ", no grid opened.");
        flash();
        return false;
    }

    /**
     * Queues one vanilla relic of the given tier. It cannot be handed out right here: {@code onEquip}
     * runs while {@code OverlayMenu} walks {@code player.relics}, so adding to that list would throw a
     * {@code ConcurrentModificationException}. The queue is drained after that walk.
     */
    protected final void queueRandomRelic(AbstractRelic.RelicTier tier) {
        AbstractRelic relic = AbstractDungeon.returnRandomRelic(tier);
        if (relic == null) {
            throw new IllegalStateException("No relic left in the " + tier + " pool");
        }
        AbstractDungeon.overlayMenu.relicQueue.add(relic);
    }

    /** The header the base game puts over the card reward screen it opens for a starting option. */
    protected static String cardRewardHeader() {
        return CardCrawlGame.languagePack.getUIString("CardRewardScreen").TEXT[1];
    }

    /** The event's own RNG, which is what the base game's Neow options roll with. */
    protected static Random rng() {
        return NeowEvent.rng != null ? NeowEvent.rng : AbstractDungeon.cardRng;
    }

    protected static float centerX() {
        return Settings.WIDTH / 2.0F;
    }

    protected static float centerY() {
        return Settings.HEIGHT / 2.0F;
    }
}
