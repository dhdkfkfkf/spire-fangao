package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.ui.panels.TopPanel;

/** 文案页期间不绘制顶栏（金币 / 生命 / 遗物 / 药水），保持画面只有深蓝底与文字。 */
@SpirePatch(clz = TopPanel.class, method = "render",
        paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
public class VincentPoemHideTopPanelPatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(TopPanel __instance, SpriteBatch sb) {
        if (VincentVictoryPoem.isUiActive()) {
            return SpireReturn.Return(null);
        }
        return SpireReturn.Continue();
    }
}
