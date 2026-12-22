package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.ui.FangaoToast;
import com.fangao.sts.ui.FrenzyScreenFx;
import com.fangao.sts.ui.PaletteButton;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/** 在 AbstractDungeon.render 之后绘制调色盘按钮与提示（位于鼠标指针之前，不遮挡光标）。 */
@SpirePatch(clz = AbstractDungeon.class, method = "render",
        paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
public class HudRenderPatch {

    @SpirePostfixPatch
    public static void Postfix(AbstractDungeon __instance, SpriteBatch sb) {
        FrenzyScreenFx.renderForeground(sb);
        PaletteButton.renderAll(sb);
        FangaoToast.render(sb);
    }
}
