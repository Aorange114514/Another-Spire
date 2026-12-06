package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Tokens: on pickup, choose 1 of 3 cards (vanilla {@code THREE_CARDS}). */
public final class NeowRelicChoice extends AbstractNeowRelic implements NeowRelicGrant.RewardAware {
    private NeowReward reward;

    public NeowRelicChoice() {
        super(NeowRelicCatalog.POS_CHOICE);
    }

    @Override
    public void bindReward(NeowReward reward) {
        this.reward = reward;
    }

    @Override
    protected void apply() {
        // Only a prototype copy (a save load builds those through makeCopy) has no option behind it;
        // a roll of our own would hand over the wrong card, so such a relic only gives its cue.
        if (reward == null) {
            flash();
            return;
        }
        AbstractDungeon.cardRewardScreen.open(
                reward.getRewardCards(false), null, cardRewardHeader());
    }
}