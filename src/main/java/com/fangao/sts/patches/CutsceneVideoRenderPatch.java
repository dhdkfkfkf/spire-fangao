package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentCutscenePlayback;
import com.megacrit.cardcrawl.cutscenes.Cutscene;

/** 梵高通关视频：Cutscene.render 只画全屏黑底，视频帧在 renderAbove 里绘制。 */
@SpirePatch(clz = Cutscene.class, method = "render",
        paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
public class CutsceneVideoRenderPatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(Cutscene __instance, SpriteBatch sb) {
        if (!VincentCutscenePlayback.shouldOverride(__instance)) {
            return SpireReturn.Continue();
        }
        // 播完后仍保留黑底（Cutscene.render 在 VictoryScreen 之前调用），
        // 避免 VictoryScreen 构造时黑幕尚未淡入导致背后房间闪一下。
        VincentCutscenePlayback.renderBlack(sb);
        return SpireReturn.Return(null);
    }
}
