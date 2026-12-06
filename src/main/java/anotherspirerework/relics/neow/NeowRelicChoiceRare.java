package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Trove: on pickup, choose 1 of 3 Rare cards (vanilla {@code THREE_RARE_CARDS}). */
public final class NeowRelicChoiceRare extends AbstractNeowRelic implements NeowRelicGrant.RewardAware {
    private NeowReward reward;

    public NeowRelicChoiceRare() {
        super(NeowRelicCatalog.POS_CHOICE_RARE);
    }

    @Override
    public void bindReward(NeowReward reward) {
        this.reward = reward;
    }

    @Override
    protected void apply() {
        // A copy without the option behind it would have to roll its own cards, which can miss the
        // rarity the option promises, so it only gives its cue.
        if (reward == null) {
            flash();
            return;
        }
        // The base game heads this one with its own "choose a rare card" line.
        AbstractDungeon.cardRewardScreen.open(
                reward.getRewardCards(true), null, NeowReward.TEXT[22]);
    }
}