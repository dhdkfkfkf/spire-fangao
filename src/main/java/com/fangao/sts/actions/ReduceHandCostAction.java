package com.fangao.sts.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** 手牌中所有牌本回合耗能减少 amount（最低 0）。需排在抽牌动作之后。 */
public class ReduceHandCostAction extends AbstractGameAction {

    private final int amount;

    public ReduceHandCostAction(int amount) {
        this.amount = amount;
        this.actionType = ActionType.CARD_MANIPULATION;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    @Override
    public void update() {
        if (AbstractDungeon.player != null) {
            for (AbstractCard c : AbstractDungeon.player.hand.group) {
                if (c.costForTurn > 0) {
                    c.setCostForTurn(Math.max(0, c.costForTurn - amount));
                }
            }
        }
        this.isDone = true;
    }
}
