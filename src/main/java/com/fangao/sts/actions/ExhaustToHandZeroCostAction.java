package com.fangao.sts.actions;

import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.List;

/**
 * 从消耗堆选择／随机取牌加入手牌，本回合耗能为 0。
 * 用于《桑树》（选择 1 张）与《鸢尾花》（随机 2 张）。
 */
public class ExhaustToHandZeroCostAction extends AbstractGameAction {

    private final int amount;
    private final boolean random;
    private boolean opened = false;

    public ExhaustToHandZeroCostAction(int amount) {
        this(amount, false);
    }

    public ExhaustToHandZeroCostAction(int amount, boolean random) {
        this.amount = Math.max(1, amount);
        this.random = random;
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
        if (random) {
            pullRandom(p);
            this.isDone = true;
            return;
        }

        if (!opened) {
            int count = Math.min(amount, p.exhaustPile.size());
            if (count <= 0) {
                this.isDone = true;
                return;
            }
            AbstractDungeon.gridSelectScreen.open(p.exhaustPile, count,
                    FangaoText.get(18, "选择 1 张牌加入手牌"), false, false, false, false);
            opened = true;
            return;
        }
        if (AbstractDungeon.gridSelectScreen.selectedCards.isEmpty()) {
            return;
        }
        List<AbstractCard> picked = new ArrayList<>(AbstractDungeon.gridSelectScreen.selectedCards);
        for (AbstractCard c : picked) {
            p.exhaustPile.removeCard(c);
            p.hand.addToHand(c);
            c.setCostForTurn(0);
            c.unhover();
            c.unfadeOut();
            c.stopGlowing();
        }
        AbstractDungeon.gridSelectScreen.selectedCards.clear();
        p.hand.refreshHandLayout();
        this.isDone = true;
    }

    private void pullRandom(AbstractPlayer p) {
        ArrayList<AbstractCard> pool = new ArrayList<>(p.exhaustPile.group);
        int count = Math.min(amount, pool.size());
        for (int i = 0; i < count; i++) {
            int idx = AbstractDungeon.cardRandomRng.random(pool.size() - 1);
            AbstractCard c = pool.remove(idx);
            p.exhaustPile.removeCard(c);
            p.hand.addToHand(c);
            c.setCostForTurn(0);
            c.unhover();
            c.unfadeOut();
            c.stopGlowing();
        }
        p.hand.refreshHandLayout();
    }
}
