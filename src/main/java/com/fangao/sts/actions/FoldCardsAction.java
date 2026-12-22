package com.fangao.sts.actions;

import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.util.FangaoText;
import com.fangao.sts.util.RetainHint;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.List;

/** 画布折叠：选择至多 count 张手牌保留，并使这些牌下回合耗能 -1。 */
public class FoldCardsAction extends AbstractGameAction {

    private final int count;
    private boolean opened = false;

    public FoldCardsAction(int count) {
        this.count = Math.max(1, count);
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
            int n = Math.min(count, p.hand.size());
            AbstractDungeon.handCardSelectScreen.open(
                    String.format(FangaoText.get(31, "选择至多 %d 张手牌保留，下回合耗能 -1"), count), n,
                    false, false, false, false, true);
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
        List<AbstractCard> picked = new ArrayList<>(AbstractDungeon.handCardSelectScreen.selectedCards.group);
        AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
        AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();

        for (AbstractCard c : picked) {
            p.hand.addToTop(c);
            RetainHint.grant(c);
            if (!VincentBuffs.nextTurnDiscountCards.contains(c)) {
                VincentBuffs.nextTurnDiscountCards.add(c);
            }
        }
        p.hand.refreshHandLayout();
        this.isDone = true;
    }
}
