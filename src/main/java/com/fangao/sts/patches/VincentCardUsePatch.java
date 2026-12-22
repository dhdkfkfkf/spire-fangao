package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 接管文森特角色每次出牌：构图链、X 更新、失控计数、狂热代价、额外结算、能力牌触发。 */
@SpirePatch(clz = AbstractPlayer.class, method = "useCard",
        paramtypez = {AbstractCard.class, AbstractMonster.class, int.class})
public class VincentCardUsePatch {

    @SpirePrefixPatch
    public static void Prefix(AbstractPlayer __instance, AbstractCard card, AbstractMonster target, int energyOnUse) {
        VincentState.beforeCardPlayed(__instance, card, target);
    }

    @SpirePostfixPatch
    public static void Postfix(AbstractPlayer __instance, AbstractCard card, AbstractMonster target, int energyOnUse) {
        VincentState.afterCardPlayed(__instance, card, target);
    }
}
