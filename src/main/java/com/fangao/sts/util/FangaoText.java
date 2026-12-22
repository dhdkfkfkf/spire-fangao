package com.fangao.sts.util;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.localization.UIStrings;

/** 文森特模组的界面/卡面短文本（中英双语言，来自 UIStrings）。 */
public final class FangaoText {

    private static final String UI_KEY = FangaoMod.makeID("UI");

    private FangaoText() {
    }

    public static String get(int index, String fallback) {
        UIStrings ui = CardCrawlGame.languagePack.getUIString(UI_KEY);
        if (ui != null && ui.TEXT != null && index >= 0 && index < ui.TEXT.length && ui.TEXT[index] != null) {
            return ui.TEXT[index];
        }
        return fallback;
    }

    public static String hueName(int hue) {
        switch (hue) {
            case AbstractVincentCard.HUE_RED:
                return get(3, "红");
            case AbstractVincentCard.HUE_YELLOW:
                return get(4, "黄");
            case AbstractVincentCard.HUE_BLUE:
                return get(5, "蓝");
            default:
                return get(6, "无");
        }
    }

    /** 色相词条 token（例如 fangao:红）；显示时只出现单字「红」。 */
    public static String hueKeyword(int hue) {
        if (hue < AbstractVincentCard.HUE_RED || hue > AbstractVincentCard.HUE_BLUE) {
            return "";
        }
        return FangaoMod.MOD_ID + ":" + hueName(hue);
    }

    /**
     * 卡面描述末尾只保留单字色相词条；号数改为卡面右下角手绘数字贴图。
     * 无色相的牌（著作牌等）不追加任何后缀。
     */
    public static String cardMeta(int number, int hue) {
        return hueKeyword(hue);
    }
}
