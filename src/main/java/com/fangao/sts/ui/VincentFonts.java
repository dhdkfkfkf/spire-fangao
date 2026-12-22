package com.fangao.sts.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.core.Settings;

/**
 * 文森特卡牌专用标题字体：深墨字 + 浅暖色细描边。
 * 原版 cardTitleFont 自带很粗的深色描边，用于深色底；在暖米白底上深墨填充会被描边糊住。
 */
public final class VincentFonts {

    private static final Color BORDER = new Color(0.97F, 0.91F, 0.80F, 0.88F);
    private static final Color SHADOW = new Color(0.12F, 0.07F, 0.04F, 0.18F);

    private static FreeTypeFontGenerator generator;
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

    private static void ensureInit() {
        if (generator != null || failed) {
            return;
        }
        try {
            generator = new FreeTypeFontGenerator(
                    Gdx.files.internal("font/zhs/SourceHanSerifSC-Bold.otf"));
            smallNormal = make(26.0F, false);
            smallUpgraded = make(26.0F, true);
            largeNormal = make(46.0F, false);
            largeUpgraded = make(46.0F, true);
        } catch (Throwable t) {
            failed = true;
            if (Gdx.app != null) {
                Gdx.app.log("fangao", "Vincent title font init failed, fallback to default", t);
            }
        }
    }

    private static BitmapFont make(float size, boolean upgraded) {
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
        p.incremental = true;
        p.characters = "";
        p.shadowColor = SHADOW.cpy();
        p.shadowOffsetX = Math.round(1.2F * Settings.scale);
        p.shadowOffsetY = Math.round(1.8F * Settings.scale);
        return generator.generateFont(p);
    }
}
