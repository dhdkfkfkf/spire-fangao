package com.fangao.sts.patches;

import basemod.ReflectionHacks;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.screens.SingleCardViewPopup;

/**
 * 文森特卡牌的类型标签（攻击 / 技能 / 能力）原本沿用原版浅色小字，
 * 在自定义油画卡框的深色边带上几乎看不见。这里改为带深色描金标牌的暖白字，
 * 并稍微放大，确保每张牌的类型一眼可辨。
 */
@SpirePatch(clz = AbstractCard.class, method = "renderType",
        paramtypez = {SpriteBatch.class})
public class VincentCardTypePatch {

    private static final Color TEXT_COLOR = new Color(1.0F, 0.94F, 0.78F, 1.0F);
    private static final float OFFSET_Y = -23.0F;

    private static Texture plateTex;
    private static boolean plateTried;

    /** 启动阶段预加载标牌贴图，禁止在图鉴/卡牌渲染过程中临时创建纹理。 */
    public static synchronized void preload() {
        if (plateTried) {
            return;
        }
        plateTried = true;
        try {
            plateTex = ImageMaster.loadImage(FangaoMod.makeImagePath("ui/card_type_plate.png"));
            if (plateTex != null) {
                plateTex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
        } catch (Throwable ignored) {
            plateTex = null;
        }
    }

    private static String labelFor(AbstractCard.CardType type) {
        if (type == AbstractCard.CardType.ATTACK) {
            return FangaoText.get(67, "攻击");
        }
        if (type == AbstractCard.CardType.SKILL) {
            return FangaoText.get(68, "技能");
        }
        if (type == AbstractCard.CardType.POWER) {
            return FangaoText.get(69, "能力");
        }
        return null;
    }

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(AbstractCard card, SpriteBatch sb) {
        if (!(card instanceof AbstractVincentCard)) {
            return SpireReturn.Continue();
        }
        String label = labelFor(card.type);
        if (label == null) {
            return SpireReturn.Continue();
        }
        float alpha = 1.0F;
        try {
            Color renderColor = ReflectionHacks.getPrivate(card, AbstractCard.class, "renderColor");
            if (renderColor != null) {
                alpha = renderColor.a;
            }
        } catch (Throwable ignored) {
        }
        if (alpha <= 0.01F) {
            return SpireReturn.Return(null);
        }

        float unit = card.drawScale * Settings.scale;
        float offsetY = OFFSET_Y * unit;
        float rad = card.angle * MathUtils.degreesToRadians;
        float sin = MathUtils.sin(rad);
        float cos = MathUtils.cos(rad);
        float cx = card.current_x - offsetY * sin;
        float cy = card.current_y + offsetY * cos;

        BitmapFont font = FontHelper.cardTypeFont;
        font.getData().setScale(card.drawScale);
        GlyphLayout layout = new GlyphLayout(font, label);
        float plateW = Math.max(layout.width + 22.0F * unit, 52.0F * unit);
        float plateH = Math.max(layout.height + 9.0F * unit, 21.0F * unit);

        if (plateTex != null) {
            sb.setColor(1.0F, 1.0F, 1.0F, alpha);
            float hw = plateW * 0.5F;
            float hh = plateH * 0.5F;
            sb.draw(plateTex, cx - hw, cy - hh, hw, hh, plateW, plateH,
                    1.0F, 1.0F, card.angle, 0, 0,
                    plateTex.getWidth(), plateTex.getHeight(), false, false);
        }

        Color textColor = new Color(TEXT_COLOR.r, TEXT_COLOR.g, TEXT_COLOR.b, alpha);
        FontHelper.renderRotatedText(sb, font, label, card.current_x, card.current_y,
                0.0F, offsetY, card.angle, false, textColor);
        sb.setColor(Color.WHITE);
        return SpireReturn.Return(null);
    }

    /** 大图预览（图鉴 / 单卡查看）走 SingleCardViewPopup.renderCardTypeText，单独补上同款标牌。 */
    @SpirePatch(clz = SingleCardViewPopup.class, method = "renderCardTypeText",
            paramtypez = {SpriteBatch.class})
    public static class SingleCardViewTypePatch {
        @SpirePrefixPatch
        public static SpireReturn<Void> Prefix(SingleCardViewPopup popup, SpriteBatch sb) {
            try {
                AbstractCard card = ReflectionHacks.getPrivate(popup, SingleCardViewPopup.class, "card");
                if (!(card instanceof AbstractVincentCard)) {
                    return SpireReturn.Continue();
                }
                String label = labelFor(card.type);
                if (label == null) {
                    return SpireReturn.Continue();
                }
                BitmapFont font = FontHelper.panelNameFont;
                GlyphLayout layout = new GlyphLayout(font, label);
                float padX = 14.0F * Settings.scale;
                float padY = 6.0F * Settings.scale;
                float plateW = layout.width + padX * 2.0F;
                float plateH = layout.height + padY * 2.0F;
                float cx = Settings.WIDTH / 2.0F + 3.0F * Settings.scale;
                float cy = Settings.HEIGHT / 2.0F - 40.0F * Settings.scale;
                if (plateTex != null) {
                    sb.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                    float hw = plateW * 0.5F;
                    float hh = plateH * 0.5F;
                    sb.draw(plateTex, cx - hw, cy - hh, hw, hh, plateW, plateH,
                            1.0F, 1.0F, 0.0F, 0, 0,
                            plateTex.getWidth(), plateTex.getHeight(), false, false);
                }
                FontHelper.renderFontCentered(sb, font, label, cx, cy, TEXT_COLOR);
                sb.setColor(Color.WHITE);
                return SpireReturn.Return(null);
            } catch (Throwable ignored) {
                return SpireReturn.Continue();
            }
        }
    }
}
