package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentCutscenePlayback;
import com.megacrit.cardcrawl.cutscenes.Cutscene;

/** 梵高心脏结局：用视频帧序列替换原版 Cutscene 的 update 流程。 */
@SpirePatch(clz = Cutscene.class, method = "update")
public class CutsceneVideoUpdatePatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(Cutscene __instance) {
        if (!VincentCutscenePlayback.shouldOverride(__instance)) {
            return SpireReturn.Continue();
        }
        if (!VincentCutscenePlayback.isFinished(__instance)) {
            VincentCutscenePlayback.update(__instance);
        }
        return SpireReturn.Return(null);
    }
}
