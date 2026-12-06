package anotherspirerework.relics.neow;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.neow.NeowReward;

/** Neow's Motley: on pickup, choose 1 of 3 Colorless cards (vanilla {@code RANDOM_COLORLESS}). */
public final class NeowRelicChoiceColorless extends AbstractNeowRelic implements NeowRelicGrant.RewardAware {
    private NeowReward reward;

    public NeowRelicChoiceColorless() {
        super(NeowRelicCatalog.POS_CHOICE_COLORLESS);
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
                reward.getColorlessRewardCards(false), null, cardRewardHeader());
    }
}