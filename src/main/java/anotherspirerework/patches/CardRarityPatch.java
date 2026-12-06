package anotherspirerework.patches;

import anotherspirerework.config.Config;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.green.AllOutAttack;
import com.megacrit.cardcrawl.cards.green.Dash;
import com.megacrit.cardcrawl.cards.green.EndlessAgony;
import com.megacrit.cardcrawl.cards.purple.Conclude;

/**
 * Rarity-only reworks: these keep their vanilla effect and only move rarity. Every pool,
 * shop price and compendium entry reads the prototype's rarity field, so setting it when the card
 * is constructed is the whole change; they are not in CardSwapPatch because nothing else moves.
 */
public class CardRarityPatch {
    static void makeCommon(AbstractCard card) {
        if (!Config.cards()) {
            return;
        }
        card.rarity = AbstractCard.CardRarity.COMMON;
    }

    @SpirePatch(clz = AllOutAttack.class, method = SpirePatch.CONSTRUCTOR)
    public static class AllOutAttackRarity {
        @SpirePostfixPatch
        public static void after(AllOutAttack __instance) {
            makeCommon(__instance);
        }
    }

    @SpirePatch(clz = Dash.class, method = SpirePatch.CONSTRUCTOR)
    public static class DashRarity {
        @SpirePostfixPatch
        public static void after(Dash __instance) {
            makeCommon(__instance);
        }
    }

    @SpirePatch(clz = EndlessAgony.class, method = SpirePatch.CONSTRUCTOR)
    public static class EndlessAgonyRarity {
        @SpirePostfixPatch
        public static void after(EndlessAgony __instance) {
            makeCommon(__instance);
        }
    }

    @SpirePatch(clz = Conclude.class, method = SpirePatch.CONSTRUCTOR)
    public static class ConcludeRarity {
        @SpirePostfixPatch
        public static void after(Conclude __instance) {
            makeCommon(__instance);
        }
    }
}
