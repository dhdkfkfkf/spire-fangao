package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.util.RetainHint;
import com.megacrit.cardcrawl.actions.unique.RetainCardsAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/**
 * 原版 RetainCardsAction 会把选中牌设为 retain=true 后放回手牌。
 * 梵高角色使用该动作时同步补上卡面「保留」词条（与风云 RetainHint 一致）。
 */
@SpirePatch(clz = RetainCardsAction.class, method = "update")
public class RetainHintPatch {

    @SpirePostfixPatch
    public static void Postfix() {
        AbstractPlayer p = AbstractDungeon.player;
        if (!(p instanceof Vincent)) {
            return;
        }
        syncGroup(p.hand);
        syncGroup(p.limbo);
    }

    private static void syncGroup(CardGroup group) {
        if (group == null || group.group == null) {
            return;
        }
        for (AbstractCard card : group.group) {
            if (card != null && card.retain) {
                RetainHint.sync(card);
            }
        }
    }
}
