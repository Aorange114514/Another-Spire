package anotherspirerework.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.neow.NeowReward;
import com.megacrit.cardcrawl.neow.NeowReward.NeowRewardDrawback;
import com.megacrit.cardcrawl.neow.NeowReward.NeowRewardType;
import anotherspirerework.config.Config;
import anotherspirerework.relics.neow.AbstractNeowRelic;
import anotherspirerework.relics.neow.NeowRelicCatalog;
import anotherspirerework.relics.neow.NeowRelicGrant;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Turns a Neow starting option into a relic handout: the option gives one of this mod's 21 Neow
 * relics, and that relic applies the effect when it is picked up.
 *
 * <p>The base game gives no hook here - {@code NeowReward.activate()} applies the option inline - so
 * the whole method is taken over: the drawback relic first, then the reward relic, which is the order
 * the vanilla method applies the two in, so a cost is still paid before the payoff and is never paid
 * twice. A miss anywhere leaves the option entirely vanilla, because replacing half of an option is
 * worse than replacing none of it.
 */
@SpirePatch(clz = NeowReward.class, method = "activate", optional = true)
public final class NeowRewardPatch {
    /** Positive options this mod covers. */
    private static final Map<NeowRewardType, String> POSITIVE_RELICS = new EnumMap<>(NeowRewardType.class);

    /** Drawbacks covered by a negative relic ({@code NONE} is not one of them). */
    private static final Map<NeowRewardDrawback, String> NEGATIVE_RELICS = new EnumMap<>(NeowRewardDrawback.class);

    /** Left to the base game on purpose: the Lament relic and the boss relic swap. */
    private static final Set<NeowRewardType> VANILLA_TYPES = Collections.unmodifiableSet(EnumSet.of(
            NeowRewardType.THREE_ENEMY_KILL,
            NeowRewardType.BOSS_RELIC));

    static {
        POSITIVE_RELICS.put(NeowRewardType.HUNDRED_GOLD, NeowRelicCatalog.POS_COIN);
        POSITIVE_RELICS.put(NeowRewardType.TWO_FIFTY_GOLD, NeowRelicCatalog.POS_COFFER);
        POSITIVE_RELICS.put(NeowRewardType.TEN_PERCENT_HP_BONUS, NeowRelicCatalog.POS_VIGOR);
        POSITIVE_RELICS.put(NeowRewardType.TWENTY_PERCENT_HP_BONUS, NeowRelicCatalog.POS_VIGOR_TWO);
        POSITIVE_RELICS.put(NeowRewardType.THREE_CARDS, NeowRelicCatalog.POS_CHOICE);
        POSITIVE_RELICS.put(NeowRewardType.THREE_RARE_CARDS, NeowRelicCatalog.POS_CHOICE_RARE);
        POSITIVE_RELICS.put(NeowRewardType.RANDOM_COLORLESS, NeowRelicCatalog.POS_CHOICE_COLORLESS);
        POSITIVE_RELICS.put(NeowRewardType.RANDOM_COLORLESS_2, NeowRelicCatalog.POS_CHOICE_COLORLESS_RARE);
        POSITIVE_RELICS.put(NeowRewardType.ONE_RANDOM_RARE_CARD, NeowRelicCatalog.POS_RARE_CARD);
        POSITIVE_RELICS.put(NeowRewardType.REMOVE_CARD, NeowRelicCatalog.POS_TRIM);
        POSITIVE_RELICS.put(NeowRewardType.REMOVE_TWO, NeowRelicCatalog.POS_TRIM_TWO);
        POSITIVE_RELICS.put(NeowRewardType.UPGRADE_CARD, NeowRelicCatalog.POS_POLISH);
        POSITIVE_RELICS.put(NeowRewardType.TRANSFORM_CARD, NeowRelicCatalog.POS_SHIFT);
        POSITIVE_RELICS.put(NeowRewardType.TRANSFORM_TWO_CARDS, NeowRelicCatalog.POS_SHIFT_TWO);
        POSITIVE_RELICS.put(NeowRewardType.THREE_SMALL_POTIONS, NeowRelicCatalog.POS_FLASKS);
        POSITIVE_RELICS.put(NeowRewardType.RANDOM_COMMON_RELIC, NeowRelicCatalog.POS_COMMON_RELIC);
        POSITIVE_RELICS.put(NeowRewardType.ONE_RARE_RELIC, NeowRelicCatalog.POS_RARE_RELIC);

        NEGATIVE_RELICS.put(NeowRewardDrawback.TEN_PERCENT_HP_LOSS, NeowRelicCatalog.NEG_TOLL);
        NEGATIVE_RELICS.put(NeowRewardDrawback.NO_GOLD, NeowRelicCatalog.NEG_EMPTY_PURSE);
        NEGATIVE_RELICS.put(NeowRewardDrawback.PERCENT_DAMAGE, NeowRelicCatalog.NEG_BLEED);
        NEGATIVE_RELICS.put(NeowRewardDrawback.CURSE, NeowRelicCatalog.NEG_HEX);
    }

    private NeowRewardPatch() {
    }

    @SpirePrefixPatch
    public static SpireReturn<Void> replaceOptionWithRelics(NeowReward reward) {
        // The switch is checked before anything else, so a disabled mod hands the option straight back.
        if (!Config.neow()) {
            return SpireReturn.Continue();
        }
        // Daily climbs and trials keep the vanilla options: their scores compare runs against each other.
        if (Settings.isDailyRun || Settings.isTrial) {
            return SpireReturn.Continue();
        }
        if (!covers(reward.type, reward.drawback)) {
            return SpireReturn.Continue();
        }
        String negativeId = reward.drawback == NeowRewardDrawback.NONE
                ? null : NEGATIVE_RELICS.get(reward.drawback);
        String positiveId = POSITIVE_RELICS.get(reward.type);
        if (!NeowRelicCatalog.isBound(positiveId)
                || (negativeId != null && !NeowRelicCatalog.isBound(negativeId))) {
            return SpireReturn.Continue();
        }
        // One rounding for the whole option: the base game works the share out once as well, and a
        // negative relic handed out before a positive one must not shift the positive one's amount.
        int hpBonus = NeowRelicGrant.hpBonus(AbstractDungeon.player.maxHealth);
        // Every relic of the option is built before the first one is spawned. Past this point the
        // option can never be handed back to the base game: doing so would apply the drawback again.
        AbstractNeowRelic drawback = negativeId == null
                ? null : NeowRelicGrant.create(negativeId, hpBonus, reward);
        AbstractNeowRelic gift = NeowRelicGrant.create(positiveId,
                positiveAmount(reward.type, hpBonus), reward);
        if (drawback != null) {
            NeowRelicGrant.spawn(drawback);
        }
        NeowRelicGrant.spawn(gift);
        // The vanilla method ends with this line; taking the method over means writing it here too.
        CardCrawlGame.metricData.addNeowData(reward.type.name(), reward.drawback.name());
        return SpireReturn.Return();
    }

    /**
     * Whether both halves of an option are covered, i.e. the option can be replaced as a whole. The
     * two types the base game keeps (the Lament relic and the boss relic swap) are never covered.
     */
    static boolean covers(NeowRewardType type, NeowRewardDrawback drawback) {
        if (type == null || drawback == null || VANILLA_TYPES.contains(type)) {
            return false;
        }
        if (!POSITIVE_RELICS.containsKey(type)) {
            return false;
        }
        return drawback == NeowRewardDrawback.NONE || NEGATIVE_RELICS.containsKey(drawback);
    }

    /**
     * The amount a positive relic adds to (or takes from) Max HP: {@code +20%} is twice the single
     * {@code hp_bonus} the base game works out, everything else uses that one value.
     */
    static int positiveAmount(NeowRewardType type, int hpBonus) {
        return type == NeowRewardType.TWENTY_PERCENT_HP_BONUS ? hpBonus * 2 : hpBonus;
    }
}
