package com.fangao.sts.patches;

import basemod.ReflectionHacks;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.ui.PalettePreview;
import com.megacrit.cardcrawl.screens.select.HandCardSelectScreen;

/**
 * 原版选牌界面会在 selectionReason 前自动拼接「选择任意张牌来 / 选择一张牌来 / 确认将牌」等前缀，
 * 而调色盘提示本身已经写明要选择多少张牌，直接拼接会出现「选择…来选择…」的重复结构。
 * 调色盘选牌期间直接用完整提示替换原版拼接后的 message。
 */
@SpirePatch(clz = HandCardSelectScreen.class, method = "updateMessage")
public class PalettePromptPatch {

    @SpirePostfixPatch
    public static void Postfix(HandCardSelectScreen screen) {
        if (screen == null || !PalettePreview.isActive()) {
            return;
        }
        if (screen.selectionReason == null || screen.selectionReason.isEmpty()) {
            return;
        }
        try {
            ReflectionHacks.setPrivate(screen, HandCardSelectScreen.class,
                    "message", screen.selectionReason);
        } catch (Throwable ignored) {
        }
    }
}
