package com.fangao.sts.patches;

import basemod.ReflectionHacks;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.ui.VincentFonts;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.screens.SingleCardViewPopup;

/**
 * 单卡大图预览（牌组查看 / 图鉴）默认用 CREAM_COLOR 画牌名与描述；
 * 文森特卡面是暖米白底，仅在该牌渲染文字期间临时切换成深墨色，结束后还原。
 */
public class VincentSingleCardViewPatch {

    private static Color savedCream;
    private static Color savedGold;
    private static boolean changed;

    private static void begin(SingleCardViewPopup popup) {
        changed = false;
        try {
            AbstractCard card = ReflectionHacks.getPrivate(popup, SingleCardViewPopup.class, "card");
            if (card instanceof AbstractVincentCard) {
                savedCream = Settings.CREAM_COLOR.cpy();
                savedGold = Settings.GOLD_COLOR.cpy();
                Settings.CREAM_COLOR.set(AbstractVincentCard.INK_COLOR);
                Settings.GOLD_COLOR.set(AbstractVincentCard.KEYWORD_COLOR);
                changed = true;
            }
        } catch (Exception ignored) {
        }
    }

    private static void end() {
        if (changed && savedCream != null) {
            Settings.CREAM_COLOR.set(savedCream);
        }
        if (changed && savedGold != null) {
            Settings.GOLD_COLOR.set(savedGold);
        }
        changed = false;
    }

    @SpirePatch(clz = SingleCardViewPopup.class, method = "render",
            paramtypez = {SpriteBatch.class})
    public static class RenderNumberPatch {
        @SpirePostfixPatch
        public static void Postfix(SingleCardViewPopup popup, SpriteBatch sb) {
            try {
                AbstractCard card = ReflectionHacks.getPrivate(popup, SingleCardViewPopup.class, "card");
                if (card instanceof AbstractVincentCard && card.isSeen && !card.isLocked) {
                    ((AbstractVincentCard) card).renderNumberSprite(sb,
                            Settings.WIDTH / 2.0F, Settings.HEIGHT / 2.0F,
                            2.0F * Settings.scale, 0.0F);
                }
            } catch (Exception ignored) {
            }
        }
    }

    @SpirePatch(clz = SingleCardViewPopup.class, method = "renderTitle",
            paramtypez = {SpriteBatch.class})
    public static class TitlePatch {
        @SpirePrefixPatch
        public static SpireReturn<Void> Prefix(SingleCardViewPopup popup, SpriteBatch sb) {
            try {
                AbstractCard card = ReflectionHacks.getPrivate(popup, SingleCardViewPopup.class, "card");
                if (card instanceof AbstractVincentCard && card.isSeen && !card.isLocked) {
                    BitmapFont font = VincentFonts.large(card.upgraded);
                    if (font != null) {
                        FontHelper.renderFontCentered(sb, font, card.name,
                                Settings.WIDTH / 2.0F,
                                Settings.HEIGHT / 2.0F + 338.0F * Settings.scale,
                                Color.WHITE);
                        return SpireReturn.Return(null);
                    }
                }
            } catch (Exception ignored) {
            }
            return SpireReturn.Continue();
        }
    }

    @SpirePatch(clz = SingleCardViewPopup.class, method = "renderDescriptionCN",
            paramtypez = {SpriteBatch.class})
    public static class DescriptionCNPatch {
        @SpirePrefixPatch
        public static void Prefix(SingleCardViewPopup popup, SpriteBatch sb) {
            begin(popup);
        }

        @SpirePostfixPatch
        public static void Postfix(SingleCardViewPopup popup, SpriteBatch sb) {
            end();
        }
    }

    @SpirePatch(clz = SingleCardViewPopup.class, method = "renderDescription",
            paramtypez = {SpriteBatch.class})
    public static class DescriptionPatch {
        @SpirePrefixPatch
        public static void Prefix(SingleCardViewPopup popup, SpriteBatch sb) {
            begin(popup);
        }

        @SpirePostfixPatch
        public static void Postfix(SingleCardViewPopup popup, SpriteBatch sb) {
            end();
        }
    }
}
