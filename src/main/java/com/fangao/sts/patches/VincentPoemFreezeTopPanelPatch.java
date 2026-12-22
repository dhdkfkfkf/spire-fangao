package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.ui.panels.TopPanel;

/** 顶栏隐藏时同时冻结 update，避免不可见的金币/药水/遗物热区被点到。 */
@SpirePatch(clz = TopPanel.class, method = "update")
public class VincentPoemFreezeTopPanelPatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix() {
        if (VincentVictoryPoem.isUiActive()) {
            return SpireReturn.Return(null);
        }
        return SpireReturn.Continue();
    }
}
