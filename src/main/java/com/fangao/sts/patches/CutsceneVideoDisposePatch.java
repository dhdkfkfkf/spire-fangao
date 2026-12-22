package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.cutscene.VincentCutscenePlayback;
import com.megacrit.cardcrawl.cutscenes.Cutscene;

/** Cutscene 被释放时同时释放当前视频帧纹理与音频。 */
@SpirePatch(clz = Cutscene.class, method = "dispose")
public class CutsceneVideoDisposePatch {

    @SpirePostfixPatch
    public static void Postfix(Cutscene __instance) {
        VincentCutscenePlayback.onDispose(__instance);
    }
}
