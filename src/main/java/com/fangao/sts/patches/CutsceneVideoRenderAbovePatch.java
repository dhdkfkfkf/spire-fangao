package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentCutscenePlayback;
import com.megacrit.cardcrawl.cutscenes.Cutscene;

/** 梵高通关视频：在最上层绘制当前帧（16:9 居中适配），淡出时叠加透明度。 */
@SpirePatch(clz = Cutscene.class, method = "renderAbove",
        paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
public class CutsceneVideoRenderAbovePatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(Cutscene __instance, SpriteBatch sb) {
        if (!VincentCutscenePlayback.shouldOverride(__instance)) {
            return SpireReturn.Continue();
        }
        if (VincentCutscenePlayback.isFinished(__instance)) {
            return SpireReturn.Return(null);
        }
        VincentCutscenePlayback.renderAbove(sb, __instance);
        return SpireReturn.Return(null);
    }
}
