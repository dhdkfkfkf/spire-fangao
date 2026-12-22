package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.screens.VictoryScreen;

/** 在 VictoryScreen 结算前黑屏阶段绘制梵高的通关文案（深蓝底暖米白字，淡入淡出）。 */
@SpirePatch(clz = VictoryScreen.class, method = "render",
        paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
public class VincentPoemRenderPatch {

    @SpirePostfixPatch
    public static void Postfix(VictoryScreen __instance, SpriteBatch sb) {
        VincentVictoryPoem.render(sb, __instance);
    }
}
