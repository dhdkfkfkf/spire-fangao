package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.cutscene.VincentCutscenePlayback;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.core.CardCrawlGame;

/** 退出游戏时释放通关视频音频/纹理与文案字体。 */
@SpirePatch(clz = CardCrawlGame.class, method = "dispose")
public class VincentVictoryDisposePatch {

    @SpirePostfixPatch
    public static void Postfix() {
        VincentVictoryPoem.dispose();
        VincentCutscenePlayback.disposeAll();
    }
}
