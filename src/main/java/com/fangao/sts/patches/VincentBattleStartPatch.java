package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.powers.VincentNumberPower;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.characters.AbstractPlayer;

/**
 * 每场战斗开始时重置梵高战斗状态（X=6、失控清零、能力等级清零，并应用事件待生效效果）。
 * 放在 applyStartOfCombatLogic 前缀：即使玩家用 Neow 换掉了初始遗物「黄金尺」，
 * 也不会漏掉战斗初始化；执行顺序早于各遗物的 atBattleStart。
 */
@SpirePatch(clz = AbstractPlayer.class, method = "applyStartOfCombatLogic")
public class VincentBattleStartPatch {

    @SpirePrefixPatch
    public static void Prefix(AbstractPlayer __instance) {
        if (__instance instanceof Vincent) {
            VincentState.resetForBattle();
            VincentNumberPower.applyTo(__instance);
        }
    }
}
