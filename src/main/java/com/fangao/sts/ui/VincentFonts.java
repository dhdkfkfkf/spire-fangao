package com.fangao.sts.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.CardLibrary;
import com.megacrit.cardcrawl.localization.UIStrings;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 文森特卡牌专用标题字体：深墨字 + 浅暖色细描边。
 * 原版 cardTitleFont 自带很粗的深色描边，用于深色底；在暖米白底上深墨填充会被描边糊住。
 *
 * <p>使用非 incremental 模式一次性烘焙全部牌名字形：incremental 字体在卡牌图鉴/预览中
 * 会按需生成新字形并更新 PixmapPacker 页，在安卓端容易出现纹理/Pixmap 生命周期异常。
 */
public final class VincentFonts {

    private static final Color BORDER = new Color(0.97F, 0.91F, 0.80F, 0.88F);
    private static final Color SHADOW = new Color(0.12F, 0.07F, 0.04F, 0.18F);

    private static FreeTypeFontGenerator generator;
    private static boolean initialized = false;
    private static boolean failed = false;
    private static BitmapFont smallNormal;
    private static BitmapFont smallUpgraded;
    private static BitmapFont largeNormal;
    private static BitmapFont largeUpgraded;

    private VincentFonts() {
    }

    public static BitmapFont small(boolean upgraded) {
        ensureInit();
        return upgraded ? smallUpgraded : smallNormal;
    }

    public static BitmapFont large(boolean upgraded) {
        ensureInit();
        return upgraded ? largeUpgraded : largeNormal;
    }

    /** 在主菜单初始化完成后预热字体（此时 CardLibrary 已就绪）。 */
    public static void preload() {
        ensureInit();
    }

    private static void ensureInit() {
        if (initialized || failed) {
            return;
        }
        try {
            String glyphs = collectGlyphs();
            if (glyphs.length() <= 1) {
                // 卡池尚未就绪时跳过，等首次真正绘制牌名时再烘焙。
                return;
            }
            generator = new FreeTypeFontGenerator(
                    Gdx.files.internal("font/zhs/SourceHanSerifSC-Bold.otf"));
            smallNormal = make(26.0F, false, glyphs);
            smallUpgraded = make(26.0F, true, glyphs);
            largeNormal = make(46.0F, false, glyphs);
            largeUpgraded = make(46.0F, true, glyphs);
            generator.dispose();
            generator = null;
            initialized = true;
        } catch (Throwable t) {
            failed = true;
            if (generator != null) {
                try {
                    generator.dispose();
                } catch (Throwable ignored) {
                }
                generator = null;
            }
            if (Gdx.app != null) {
                Gdx.app.log("fangao", "Vincent title font init failed, fallback to default", t);
            }
        }
    }

    private static BitmapFont make(float size, boolean upgraded, String glyphs) {
        FreeTypeFontGenerator.FreeTypeFontParameter p =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = Math.round(size * Settings.scale);
        p.color = (upgraded ? AbstractVincentCard.UPGRADED_INK_COLOR
                : AbstractVincentCard.INK_COLOR).cpy();
        p.borderWidth = (size > 30.0F ? 1.8F : 1.0F) * Settings.scale;
        p.borderColor = BORDER.cpy();
        p.borderStraight = false;
        p.borderGamma = 0.9F;
        p.gamma = 1.0F;
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        p.kerning = true;
        p.spaceX = 0;
        p.incremental = false;
        p.characters = glyphs;
        p.shadowColor = SHADOW.cpy();
        p.shadowOffsetX = Math.round(1.2F * Settings.scale);
        p.shadowOffsetY = Math.round(1.8F * Settings.scale);
        return generator.generateFont(p);
    }

    private static String collectGlyphs() {
        Set<Character> unique = new LinkedHashSet<Character>();
        // 半角 ASCII、数字与常见标点（牌名升级的 "+"、英文牌名引号/连字符等）。
        for (char c = 32; c < 127; c++) {
            unique.add(Character.valueOf(c));
        }
        int vincentCards = 0;
        try {
            if (CardLibrary.cards != null) {
                for (AbstractCard card : CardLibrary.cards.values()) {
                    if (card instanceof AbstractVincentCard) {
                        vincentCards++;
                        if (card.name != null) {
                            addChars(unique, card.name);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (vincentCards == 0) {
            // 卡池尚未初始化：暂不烘焙，等首次绘制牌名时再收集完整字形。
            return "";
        }
        // 未注册进 CardLibrary 的选择卡名称与提示文本。
        try {
            UIStrings ui = CardCrawlGame.languagePack.getUIString(FangaoMod.makeID("UI"));
            if (ui != null && ui.TEXT != null) {
                int[] extra = {3, 4, 5, 6, 13, 14};
                for (int idx : extra) {
                    if (idx >= 0 && idx < ui.TEXT.length) {
                        addChars(unique, ui.TEXT[idx]);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        addChars(unique, "号数 +1-1红黄蓝");
        StringBuilder sb = new StringBuilder(unique.size());
        for (Character c : unique) {
            sb.append(c.charValue());
        }
        return sb.toString();
    }

    private static void addChars(Set<Character> set, String text) {
        if (text == null) {
            return;
        }
        for (int i = 0; i < text.length(); i++) {
            set.add(Character.valueOf(text.charAt(i)));
        }
    }
}
