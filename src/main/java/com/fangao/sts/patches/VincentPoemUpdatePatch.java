package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.screens.VictoryScreen;

/**
 * 文案页期间冻结 VictoryScreen 自己的 update，避免「前进」按钮提前响应或直接进入结算；
 * 文案的计时与点击推进由 {@link VincentVictoryUpdatePatch} 在 AbstractDungeon.update 后置
 * 独立驱动，淡出完成后手动调用一次 VictoryScreen.update() 进入原版结算。
 */
@SpirePatch(clz = VictoryScreen.class, method = "update")
public class VincentPoemUpdatePatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(VictoryScreen __instance) {
        if (VincentVictoryPoem.isActive(__instance)) {
            return SpireReturn.Return(null);
        }
        return SpireReturn.Continue();
    }
}
