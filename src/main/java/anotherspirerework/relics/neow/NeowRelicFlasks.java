package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.PotionHelper;
import com.megacrit.cardcrawl.rewards.RewardItem;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

/**
 * Neow's Flask Pouch: on pickup, open the reward screen holding 3 random potions and no card reward
 * (vanilla {@code THREE_SMALL_POTIONS}), the way the base game's Cauldron opens that screen.
 */
public final class NeowRelicFlasks extends AbstractNeowRelic {
    private static final int POTIONS = 3;

    public NeowRelicFlasks() {
        super(NeowRelicCatalog.POS_FLASKS);
    }

    @Override
    protected void apply() {
        CardCrawlGame.sound.play("POTION_1");
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        for (int i = 0; i < POTIONS; i++) {
            room.addPotionToRewards(PotionHelper.getRandomPotion());
        }
        // The second description line is the header of that screen, as it is for the Cauldron.
        AbstractDungeon.combatRewardScreen.open(
                DESCRIPTIONS.length > 1 ? DESCRIPTIONS[1] : DESCRIPTIONS[0]);
        room.rewardPopOutTimer = 0.0F;
        AbstractDungeon.combatRewardScreen.rewards
                .removeIf(item -> item.type == RewardItem.RewardType.CARD);
        AbstractDungeon.combatRewardScreen.positionRewards();
    }
}