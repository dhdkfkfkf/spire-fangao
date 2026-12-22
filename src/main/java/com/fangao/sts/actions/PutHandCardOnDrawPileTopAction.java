package com.fangao.sts.actions;

import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** 选择 1 张手牌放回抽牌堆顶（用于橄榄树）。 */
public class PutHandCardOnDrawPileTopAction extends AbstractGameAction {

    private boolean opened = false;

    public PutHandCardOnDrawPileTopAction() {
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
                    FangaoText.get(23, "选择 1 张手牌放到抽牌堆顶"), 1, false, false);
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

        chosen.unhover();
        chosen.unfadeOut();
        chosen.stopGlowing();
        p.hand.group.remove(chosen);
        p.drawPile.addToTop(chosen);
        p.hand.refreshHandLayout();
        this.isDone = true;
    }
}
