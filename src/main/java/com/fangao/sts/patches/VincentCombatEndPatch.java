package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

/** 战斗结束（含胜利/死亡）时清除狂热等战斗状态，避免战斗外卡面仍显示狂热数值。 */
@SpirePatch(clz = AbstractRoom.class, method = "endBattle")
public class VincentCombatEndPatch {

    @SpirePostfixPatch
    public static void Postfix() {
        VincentState.onCombatEnd();
    }
}
