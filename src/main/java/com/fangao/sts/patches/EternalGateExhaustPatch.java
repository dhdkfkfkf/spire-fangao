package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.relics.WashJarRelic;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

/**
 * 有牌进入消耗堆时：
 * - 累加本回合消耗堆计数（残响格挡）；
 * - 永恒之门：本回合每有一张牌进入消耗堆，额外获得格挡；
 * - 耗材再利用：每场战斗消耗堆首次达到 5 张时获得能量与格挡；
 * - 永燃画室（理性）：每回合前 1（升级 2）次获得能量。
 */
@SpirePatch(clz = AbstractCard.class, method = "triggerOnExhaust")
public class EternalGateExhaustPatch {

    @SpirePostfixPatch
    public static void Postfix(AbstractCard __instance) {
        AbstractPlayer p = AbstractDungeon.player;
        if (p == null || AbstractDungeon.currMapNode == null || AbstractDungeon.actionManager == null) {
            return;
        }
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        if (room == null || room.phase != AbstractRoom.RoomPhase.COMBAT) {
            return;
        }
        if (!(p instanceof com.fangao.sts.characters.Vincent)) {
            return;
        }

        VincentBuffs.cardsExhaustedThisTurn++;

        int block = VincentState.getEternalGateBlock();
        if (block > 0) {
            AbstractDungeon.actionManager.addToTop(new GainBlockAction(p, p, block));
        }

        if (VincentBuffs.materialReuse > 0 && !VincentBuffs.materialReuseUsed && p.exhaustPile.size() >= 5) {
            VincentBuffs.materialReuseUsed = true;
            boolean upg = VincentBuffs.materialReuse >= 2;
            int energy = upg ? 2 : 1;
            int blk = VincentState.isFrenzy() ? (upg ? 4 : 3) : (upg ? 9 : 6);
            AbstractDungeon.actionManager.addToTop(new GainBlockAction(p, p, blk));
            AbstractDungeon.actionManager.addToTop(new GainEnergyAction(energy));
        }

        if (!VincentState.isFrenzy() && VincentBuffs.everBurningStudio > 0) {
            int max = VincentBuffs.everBurningStudio >= 2 ? 2 : 1;
            if (VincentBuffs.everBurningUsed < max) {
                VincentBuffs.everBurningUsed++;
                AbstractDungeon.actionManager.addToTop(new GainEnergyAction(1));
            }
        }

        // 洗笔水罐：狂热下每回合首次消耗牌返还 1 点能量。
        boolean playedInFrenzy = VincentState.consumeFrenzyPlayed(__instance);
        boolean frenzyExhaust = VincentState.isFrenzy() || playedInFrenzy;
        if (frenzyExhaust && p.hasRelic(WashJarRelic.ID) && !VincentBuffs.washJarUsedThisTurn) {
            VincentBuffs.washJarUsedThisTurn = true;
            p.getRelic(WashJarRelic.ID).flash();
            AbstractDungeon.actionManager.addToTop(new GainEnergyAction(1));
        }
    }
}
