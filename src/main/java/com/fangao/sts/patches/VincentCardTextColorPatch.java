package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.Settings;

/**
 * 文森特卡面描述里的动态数字（!D! / !B! / !M! 等）沿用原版 Settings.CREAM_COLOR 等浅色，
 * 在暖米白底上看不清。仅在渲染该卡描述期间临时改成可读的深墨色系，结束后还原。
 */
public class VincentCardTextColorPatch {

    private static final Color DARK_GREEN = new Color(0.10F, 0.34F, 0.15F, 1.0F);
    private static final Color DARK_RED = new Color(0.55F, 0.10F, 0.10F, 1.0F);

    private static Color savedCream;
    private static Color savedGreen;
    private static Color savedRed;
    private static Color savedGold;
    private static boolean active = false;

    private static void begin(AbstractCard card) {
        if (!(card instanceof AbstractVincentCard)) {
            return;
        }
        savedCream = Settings.CREAM_COLOR.cpy();
        savedGreen = Settings.GREEN_TEXT_COLOR.cpy();
        savedRed = Settings.RED_TEXT_COLOR.cpy();
        savedGold = Settings.GOLD_COLOR.cpy();
        Settings.CREAM_COLOR.set(AbstractVincentCard.INK_COLOR);
        Settings.GREEN_TEXT_COLOR.set(DARK_GREEN);
        Settings.RED_TEXT_COLOR.set(DARK_RED);
        Settings.GOLD_COLOR.set(AbstractVincentCard.KEYWORD_COLOR);
        active = true;
    }

    private static void end() {
        if (!active) {
            return;
        }
        Settings.CREAM_COLOR.set(savedCream);
        Settings.GREEN_TEXT_COLOR.set(savedGreen);
        Settings.RED_TEXT_COLOR.set(savedRed);
        Settings.GOLD_COLOR.set(savedGold);
        active = false;
    }

    @SpirePatch(clz = AbstractCard.class, method = "renderDescriptionCN",
            paramtypez = {SpriteBatch.class})
    public static class DescriptionCNPatch {
        @SpirePrefixPatch
        public static void Prefix(AbstractCard card, SpriteBatch sb) {
            begin(card);
        }

        @SpirePostfixPatch
        public static void Postfix(AbstractCard card, SpriteBatch sb) {
            end();
        }
    }

    @SpirePatch(clz = AbstractCard.class, method = "renderDescription",
            paramtypez = {SpriteBatch.class})
    public static class DescriptionPatch {
        @SpirePrefixPatch
        public static void Prefix(AbstractCard card, SpriteBatch sb) {
            begin(card);
        }

        @SpirePostfixPatch
        public static void Postfix(AbstractCard card, SpriteBatch sb) {
            end();
        }
    }
}
