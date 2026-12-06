package anotherspirerework.relics.neow;

import anotherspirerework.AnotherSpireRework;
import basemod.BaseMod;
import basemod.helpers.RelicType;
import com.megacrit.cardcrawl.relics.AbstractRelic;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The 21 Neow relics (17 positive, 4 negative) that stand in for the base game's starting options.
 *
 * <p>This is the single source of the relic ids and of the relic behind each of them: the local id
 * gives the relic id ({@code anotherspirerework:<localId>}), the image path
 * ({@code images/relics/neow/<localId>.png}) and the localization key, and the factory table is the
 * only place a new relic is wired in.
 */
public final class NeowRelicCatalog {
    // Numeric effects: coins, Max HP, the four drawbacks.
    public static final String POS_COIN = "neow_pos_coin";
    public static final String POS_COFFER = "neow_pos_coffer";
    public static final String POS_VIGOR = "neow_pos_vigor";
    public static final String POS_VIGOR_TWO = "neow_pos_vigor_two";
    public static final String NEG_TOLL = "neow_neg_toll";
    public static final String NEG_EMPTY_PURSE = "neow_neg_empty_purse";
    public static final String NEG_BLEED = "neow_neg_bleed";
    public static final String NEG_HEX = "neow_neg_hex";

    // Card rewards and the single random rare card.
    public static final String POS_CHOICE = "neow_pos_choice";
    public static final String POS_CHOICE_RARE = "neow_pos_choice_rare";
    public static final String POS_CHOICE_COLORLESS = "neow_pos_choice_colorless";
    public static final String POS_CHOICE_COLORLESS_RARE = "neow_pos_choice_colorless_rare";
    public static final String POS_RARE_CARD = "neow_pos_rare_card";

    // Deck picks and the potion reward.
    public static final String POS_TRIM = "neow_pos_trim";
    public static final String POS_TRIM_TWO = "neow_pos_trim_two";
    public static final String POS_POLISH = "neow_pos_polish";
    public static final String POS_SHIFT = "neow_pos_shift";
    public static final String POS_SHIFT_TWO = "neow_pos_shift_two";
    public static final String POS_FLASKS = "neow_pos_flasks";

    // Vanilla relic handouts.
    public static final String POS_COMMON_RELIC = "neow_pos_common_relic";
    public static final String POS_RARE_RELIC = "neow_pos_rare_relic";

    /** Every relic, in catalog order. Registration, handing out and copying all read this one table. */
    private static final Map<String, Supplier<AbstractNeowRelic>> FACTORIES = new LinkedHashMap<>();

    static {
        FACTORIES.put(POS_COIN, NeowRelicCoin::new);
        FACTORIES.put(POS_COFFER, NeowRelicCoffer::new);
        FACTORIES.put(POS_VIGOR, NeowRelicVigor::new);
        FACTORIES.put(POS_VIGOR_TWO, NeowRelicVigorTwo::new);
        FACTORIES.put(NEG_TOLL, NeowRelicToll::new);
        FACTORIES.put(NEG_EMPTY_PURSE, NeowRelicEmptyPurse::new);
        FACTORIES.put(NEG_BLEED, NeowRelicBleed::new);
        FACTORIES.put(NEG_HEX, NeowRelicHex::new);
        FACTORIES.put(POS_CHOICE, NeowRelicChoice::new);
        FACTORIES.put(POS_CHOICE_RARE, NeowRelicChoiceRare::new);
        FACTORIES.put(POS_CHOICE_COLORLESS, NeowRelicChoiceColorless::new);
        FACTORIES.put(POS_CHOICE_COLORLESS_RARE, NeowRelicChoiceColorlessRare::new);
        FACTORIES.put(POS_RARE_CARD, NeowRelicRareCard::new);
        FACTORIES.put(POS_TRIM, NeowRelicTrim::new);
        FACTORIES.put(POS_TRIM_TWO, NeowRelicTrimTwo::new);
        FACTORIES.put(POS_POLISH, NeowRelicPolish::new);
        FACTORIES.put(POS_SHIFT, NeowRelicShift::new);
        FACTORIES.put(POS_SHIFT_TWO, NeowRelicShiftTwo::new);
        FACTORIES.put(POS_FLASKS, NeowRelicFlasks::new);
        FACTORIES.put(POS_COMMON_RELIC, NeowRelicCommonRelic::new);
        FACTORIES.put(POS_RARE_RELIC, NeowRelicRareRelic::new);
    }

    private NeowRelicCatalog() {
    }

    /** The full relic id, which is also the localization key of its RelicStrings entry. */
    public static String fullId(String localId) {
        return AnotherSpireRework.makeID(localId);
    }

    /** The relic behind a local id, or null when the id is not one of the 21. */
    public static Supplier<AbstractNeowRelic> factory(String localId) {
        return localId == null ? null : FACTORIES.get(localId);
    }

    /** Whether the id has a relic behind it; a miss leaves the whole Neow option vanilla. */
    public static boolean isBound(String localId) {
        return factory(localId) != null;
    }

    /** Every relic, in catalog order. Registration and the contract test read this. */
    public static Map<String, Supplier<AbstractNeowRelic>> factories() {
        return Collections.unmodifiableMap(FACTORIES);
    }

    /**
     * Puts every Neow relic into {@code RelicLibrary}. Unconditional: a relic handed out by an earlier
     * run has to stay resolvable when its save is loaded, or the load would find no prototype.
     */
    public static void registerAll() {
        for (Supplier<AbstractNeowRelic> factory : FACTORIES.values()) {
            AbstractRelic relic = factory.get();
            BaseMod.addRelic(relic, RelicType.SHARED);
        }
    }
}
