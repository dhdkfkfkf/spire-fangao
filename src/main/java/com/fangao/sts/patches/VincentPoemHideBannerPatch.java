package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.ui.buttons.DynamicBanner;

/** 文案页期间不绘制原版「胜利！」横幅。 */
@SpirePatch(clz = DynamicBanner.class, method = "render",
        paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
public class VincentPoemHideBannerPatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(DynamicBanner __instance, SpriteBatch sb) {
        if (VincentVictoryPoem.isUiActive()) {
            return SpireReturn.Return(null);
        }
        return SpireReturn.Continue();
    }
}
