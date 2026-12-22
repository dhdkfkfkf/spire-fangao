package com.fangao.sts.actions;

import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.List;

/** 相位洗牌：弃掉所有手牌，抽取等量（+额外）牌；理性态将 X 设为 6。 */
public class PhaseShuffleAction extends AbstractGameAction {

    private final int extraDraw;
    private final boolean setX6;

    public PhaseShuffleAction(int extraDraw, boolean setX6) {
        this.extraDraw = extraDraw;
        this.setX6 = setX6;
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
        List<AbstractCard> hand = new ArrayList<>(p.hand.group);
        int count = hand.size();
        for (AbstractCard c : hand) {
            p.hand.moveToDiscardPile(c);
        }
        p.hand.refreshHandLayout();
        if (setX6) {
            VincentState.setX(6);
        }
        if (count + extraDraw > 0) {
            addToTop(new DrawCardAction(p, count + extraDraw));
        }
        this.isDone = true;
    }
}
