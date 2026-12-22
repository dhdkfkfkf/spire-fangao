package com.fangao.sts.actions;

import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** 选择 1 张手牌，使其本场战斗耗能减少 1（用于加歇医生肖像）。 */
public class ReduceHandCardCostAction extends AbstractGameAction {

    private boolean opened = false;

    public ReduceHandCardCostAction() {
        this.actionType = ActionType.CARD_MANIPULATION;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    @Override
    public void update() {
        AbstractPlayer p = AbstractDungeon.player;
        if (p == null) {
            this.isDone = true;
            return;
        }
        if (!opened) {
            if (p.hand.isEmpty()) {
                this.isDone = true;
                return;
            }
            AbstractDungeon.handCardSelectScreen.open(
                    FangaoText.get(22, "选择 1 张手牌，使其本场战斗耗能减少 1"), 1, false, false);
            opened = true;
            return;
        }
        if (AbstractDungeon.handCardSelectScreen.wereCardsRetrieved) {
            this.isDone = true;
            return;
        }
        if (AbstractDungeon.handCardSelectScreen.selectedCards.group.isEmpty()) {
            return;
        }
        AbstractCard chosen = AbstractDungeon.handCardSelectScreen.selectedCards.group.get(0);
        AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
        AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();

        p.hand.addToTop(chosen);
        chosen.updateCost(-1);
        chosen.applyPowers();
        chosen.superFlash();
        p.hand.refreshHandLayout();
        this.isDone = true;
    }
}
