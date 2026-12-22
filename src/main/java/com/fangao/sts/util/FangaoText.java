package com.fangao.sts.util;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.ArtworkPool;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.localization.UIStrings;

import java.util.Locale;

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

    /**
     * 把卡面描述里的扩展词条 token 转成纯文本（用于 Buff 说明等不走卡牌解析器的位置）。
     * 中文词条例如 fangao:理性 直接去掉前缀；英文映射回本地化词条名。
     */
    public static String plainKeywordText(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (Settings.language == Settings.GameLanguage.ZHS) {
            return text.replace(FangaoMod.MOD_ID + ":", "");
        }
        String result = text;
        String prefix = FangaoMod.MOD_ID + ":";
        String[][] mappings = {
                {"loss-of-control", "Loss of Control"},
                {"exhaust-pile", "Exhaust Pile"},
                {"fractal-afterimage", "Fractal Afterimage"},
                {"divisor", "Divisor"},
                {"multiple", "Multiple"},
                {"palette", "Palette"},
                {"artwork", "Artwork"},
                {"reason", "Reason"},
                {"frenzy", "Frenzy"},
                {"number", "Number"},
                {"prime", "Prime Number"},
                {"odd", "Odd Number"},
                {"even", "Even Number"},
                {"hue", "Hue"},
                {"red", "Red"},
                {"yellow", "Yellow"},
                {"blue", "Blue"},
        };
        // 先替换长 token，避免 prime/odd/even 等被更短规则误伤。
        java.util.List<String[]> ordered = new java.util.ArrayList<String[]>();
        for (String[] m : mappings) {
            ordered.add(m);
        }
        java.util.Collections.sort(ordered, new java.util.Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                return b[0].length() - a[0].length();
            }
        });
        for (String[] m : ordered) {
            result = result.replace(prefix + m[0], m[1]);
        }
        return result.replace(prefix, "");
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

    /** 著作池词条 token（例如 fangao:红黄池 / fangao:red-yellow）。 */
    public static String artworkPoolKeyword(ArtworkPool pool) {
        if (pool == null) {
            return "";
        }
        String name;
        if (Settings.language == Settings.GameLanguage.ZHS) {
            name = pool.zhName;
        } else {
            name = pool.name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
        return FangaoMod.MOD_ID + ":" + name;
    }

    /** 色相词条 token（例如 fangao:红）；显示时只出现单字「红」。 */
    public static String hueKeyword(int hue) {
        if (hue < AbstractVincentCard.HUE_RED || hue > AbstractVincentCard.HUE_BLUE) {
            return "";
        }
        String name = hueName(hue);
        if (Settings.language != Settings.GameLanguage.ZHS) {
            name = name.toLowerCase(Locale.ROOT);
        }
        return FangaoMod.MOD_ID + ":" + name;
    }

    /** 卡面末尾的「保留」词条行（原版 RETAIN 关键词已在 GameDictionary 注册）。 */
    public static String retainKeywordSuffix() {
        if (Settings.language == Settings.GameLanguage.ZHS) {
            return " NL 保留 。";
        }
        return " NL Retain.";
    }

    /** 号数词条：普通牌在描述末尾显示「号数 X」/「Number X」，与色相词条并排。 */
    public static String numberKeyword(int number) {
        if (number <= 0) {
            return "";
        }
        String token = Settings.language == Settings.GameLanguage.ZHS
                ? FangaoMod.MOD_ID + ":号数" : FangaoMod.MOD_ID + ":number";
        return token + " " + number;
    }

    /**
     * 卡面描述末尾的元信息行：号数词条 + 色相词条。
     * 无色相的牌（著作牌等）只显示号数（若存在）；无号数的牌返回空串。
     */
    public static String cardMeta(int number, int hue) {
        StringBuilder sb = new StringBuilder();
        String num = numberKeyword(number);
        if (!num.isEmpty()) {
            sb.append(num);
        }
        String hk = hueKeyword(hue);
        if (!hk.isEmpty()) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            sb.append(hk);
        }
        return sb.toString();
    }
}
