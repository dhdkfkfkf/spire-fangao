package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.helpers.controller.CInputActionSet;
import com.megacrit.cardcrawl.screens.VictoryScreen;
import com.megacrit.cardcrawl.ui.buttons.ReturnToMenuButton;

/**
 * 文案页期间冻结 VictoryScreen 自己的 update，由 VincentVictoryPoem 接管点击与淡入淡出；
 * 淡出结束后把原版「前进」按钮标记为点击并放行本帧 update，复用原版进入结算/解锁/统计分支。
 */
@SpirePatch(clz = VictoryScreen.class, method = "update")
public class VincentPoemUpdatePatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(VictoryScreen __instance) {
        if (!VincentVictoryPoem.isActive(__instance)) {
            return SpireReturn.Continue();
        }
        if (!VincentVictoryPoem.update(__instance)) {
            return SpireReturn.Return(null);
        }
        CInputActionSet.select.unpress();
        CInputActionSet.proceed.unpress();
        ReturnToMenuButton button = VincentVictoryPoem.returnButton(__instance);
        if (button != null && button.hb != null) {
            button.hb.clicked = true;
        }
        return SpireReturn.Continue();
    }
}
