package com.fangao.sts.actions;

import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.List;

/** 从消耗堆选择至多 amount 张牌洗回抽牌堆（用于吃土豆的人）。 */
public class ExhaustToDrawPileAction extends AbstractGameAction {

    private final int amount;
    private final boolean allowSetSix;
    private boolean opened = false;

    public ExhaustToDrawPileAction(int amount) {
        this(amount, false);
    }

    public ExhaustToDrawPileAction(int amount, boolean allowSetSix) {
        this.amount = Math.max(1, amount);
        this.allowSetSix = allowSetSix;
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
            int count = Math.min(amount, p.exhaustPile.size());
            if (count <= 0) {
                this.isDone = true;
                return;
            }
            AbstractDungeon.gridSelectScreen.open(p.exhaustPile, count,
                    FangaoText.get(19, "选择要洗回抽牌堆的牌"), false, false, false, false);
            opened = true;
            return;
        }
        if (AbstractDungeon.gridSelectScreen.selectedCards.isEmpty()) {
            return;
        }
        List<AbstractCard> picked = new ArrayList<>(AbstractDungeon.gridSelectScreen.selectedCards);
        boolean setSixDone = false;
        for (AbstractCard c : picked) {
            p.exhaustPile.removeCard(c);
            p.drawPile.addToRandomSpot(c);
            c.unhover();
            c.unfadeOut();
            c.stopGlowing();
            if (allowSetSix && !setSixDone && c instanceof com.fangao.sts.cards.AbstractVincentCard
                    && ((com.fangao.sts.cards.AbstractVincentCard) c).getNumber() > 0) {
                ((com.fangao.sts.cards.AbstractVincentCard) c).setNumber(6);
                setSixDone = true;
            }
        }
        AbstractDungeon.gridSelectScreen.selectedCards.clear();
        this.isDone = true;
    }
}
