package com.fangao.sts.actions;

import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.List;

/**
 * 选择手牌中至多 maxTargets 张有号数的牌，将其当前号数设为 newNumber（1~12 循环）。
 * 用于《归零微光》（设为 1）与《模数重定向》（设为当前 X）。
 */
public class SetHandCardNumberAction extends AbstractGameAction {

    private final int newNumber;
    private final int maxTargets;
    private final boolean upTo;
    private boolean opened = false;
    private final List<AbstractCard> excluded = new ArrayList<>();

    public SetHandCardNumberAction(int newNumber) {
        this(newNumber, 1, false);
    }

    public SetHandCardNumberAction(int newNumber, int maxTargets, boolean upTo) {
        this.newNumber = newNumber;
        this.maxTargets = Math.max(1, maxTargets);
        this.upTo = upTo;
        this.actionType = ActionType.CARD_MANIPULATION;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    private static boolean isTunable(AbstractCard c) {
        return c instanceof AbstractVincentCard && ((AbstractVincentCard) c).getNumber() > 0;
    }

    @Override
    public void update() {
        AbstractPlayer p = AbstractDungeon.player;
        if (p == null) {
            this.isDone = true;
            return;
        }
        if (!opened) {
            excluded.clear();
            for (AbstractCard c : p.hand.group) {
                if (!isTunable(c)) {
                    excluded.add(c);
                }
            }
            int eligible = p.hand.size() - excluded.size();
            if (eligible <= 0) {
                this.isDone = true;
                return;
            }
            if (!excluded.isEmpty()) {
                p.hand.group.removeAll(excluded);
            }
            int count = Math.min(maxTargets, eligible);
            AbstractDungeon.handCardSelectScreen.open(
                    FangaoText.get(17, "选择 1 张手牌调整号数"), count,
                    false, false, false, false, upTo);
            opened = true;
            return;
        }
        if (AbstractDungeon.handCardSelectScreen.wereCardsRetrieved) {
            restoreExcluded(p);
            this.isDone = true;
            return;
        }
        if (AbstractDungeon.handCardSelectScreen.selectedCards.group.isEmpty()) {
            return;
        }
        List<AbstractCard> picked = new ArrayList<>(AbstractDungeon.handCardSelectScreen.selectedCards.group);
        AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
        AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();

        for (AbstractCard chosen : picked) {
            p.hand.addToTop(chosen);
            if (chosen instanceof AbstractVincentCard) {
                ((AbstractVincentCard) chosen).setNumber(this.newNumber);
                chosen.applyPowers();
                chosen.superFlash();
            }
        }
        restoreExcluded(p);
        p.hand.refreshHandLayout();
        this.isDone = true;
    }

    private void restoreExcluded(AbstractPlayer p) {
        if (excluded.isEmpty()) {
            return;
        }
        for (AbstractCard c : excluded) {
            p.hand.addToTop(c);
        }
        excluded.clear();
        p.hand.refreshHandLayout();
    }
}
