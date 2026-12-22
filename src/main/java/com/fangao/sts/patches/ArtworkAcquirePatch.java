package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.state.ArtworkRegistry;
import com.fangao.sts.state.ArtworkRewards;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.screens.CardRewardScreen;

/**
 * 拦截原版卡牌奖励的获得动作：若选中的是著作牌，改为收录进著作收藏，不进入普通牌组。
 */
@SpirePatch(clz = CardRewardScreen.class, method = "acquireCard", paramtypez = {AbstractCard.class})
public class ArtworkAcquirePatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(CardRewardScreen __instance, AbstractCard card) {
        if (card != null && ArtworkRegistry.isArtwork(card.cardID)) {
            ArtworkRewards.acquireFromReward(card.cardID, card.upgraded);
            return SpireReturn.Return(null);
        }
        return SpireReturn.Continue();
    }
}
