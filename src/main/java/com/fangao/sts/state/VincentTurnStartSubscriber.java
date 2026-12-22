package com.fangao.sts.state;

import basemod.interfaces.OnPlayerTurnStartSubscriber;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.util.RetainHint;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/**
 * 玩家回合开始：重置本回合计数，处理画布折叠的次回合减费，以及画室灯火的理性回合开始抽牌。
 */
public class VincentTurnStartSubscriber implements OnPlayerTurnStartSubscriber {

    @Override
    public void receiveOnPlayerTurnStart() {
        VincentBuffs.resetTurn();

        AbstractPlayer p = AbstractDungeon.player;
        if (!(p instanceof Vincent) || p.hand == null) {
            return;
        }
        RetainHint.clearAll();

        // 画布折叠：上回合指定的手牌若仍留在手中，本回合耗能 -1。
        if (!VincentBuffs.nextTurnDiscountCards.isEmpty()) {
            for (AbstractCard c : VincentBuffs.nextTurnDiscountCards) {
                if (p.hand.group.contains(c)) {
                    c.setCostForTurn(Math.max(0, c.costForTurn - 1));
                }
            }
            VincentBuffs.nextTurnDiscountCards.clear();
        }

        // 画室灯火（理性）：回合开始时若 X 为偶数，抽 1（升级 2）张。
        if (!VincentState.isFrenzy() && VincentBuffs.studioLamp > 0 && VincentState.getX() % 2 == 0) {
            int draw = VincentBuffs.studioLamp >= 2 ? 2 : 1;
            if (AbstractDungeon.actionManager != null) {
                AbstractDungeon.actionManager.addToBottom(new DrawCardAction(p, draw));
            }
        }

        // 耗材再利用：消耗堆仍达到 5 张时，每回合开始时自动触发一次。
        VincentState.tryTriggerMaterialReuse(p);
    }
}
