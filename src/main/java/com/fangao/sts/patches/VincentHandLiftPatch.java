package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.state.FangaoConfig;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/**
 * 梵高的自定义卡面底部带有号数，原版手牌扇形位置会让两侧牌的下缘落到屏幕外。
 * 这里只在梵高战斗内手牌重排后做一次纵向校正：
 * 1. 整组手牌最低点抬到屏幕底部上方，保证整张卡面与号数完整露出；
 * 2. 若原版扇形纵向跨度超过安全区，仅压小纵向弧度，横向扇形、角度与操作逻辑不变；
 * 3. 手牌最高点留在原版悬停位置下方，悬停时仍会正常上移并放大。
 */
@SpirePatch(clz = CardGroup.class, method = "refreshHandLayout")
public class VincentHandLiftPatch {

    /** 自定义卡面有效内容底边（512 像素贴图中的 y=469）相对贴图中心 256 的偏移。 */
    private static final float CARD_CONTENT_BOTTOM = 213.0F;
    /** refreshHandLayout 给手牌设定的常态缩放。 */
    private static final float HAND_DRAW_SCALE = 0.75F;
    /** 卡面底边与屏幕底部保留的空隙。 */
    private static final float BOTTOM_MARGIN = 4.0F;
    /** 常态手牌最高点与原版悬停位置之间保留的空隙，保证悬停仍向上。 */
    private static final float HOVER_CLEARANCE = 8.0F;

    @SpirePostfixPatch
    public static void Postfix(CardGroup __instance) {
        if (__instance == null || __instance.group == null || __instance.group.isEmpty()) {
            return;
        }
        if (!FangaoConfig.isHandLiftEnabled()) {
            return;
        }
        if (!(AbstractDungeon.player instanceof Vincent)
                || AbstractDungeon.player.hand != __instance
                || !VincentState.isInCombat()) {
            return;
        }

        float scale = Settings.scale;
        float minCenterY = (CARD_CONTENT_BOTTOM * HAND_DRAW_SCALE + BOTTOM_MARGIN) * scale;
        float maxCenterY = com.megacrit.cardcrawl.characters.AbstractPlayer.HOVER_CARD_Y_POSITION
                - HOVER_CLEARANCE * scale;
        if (maxCenterY <= minCenterY) {
            for (AbstractCard card : __instance.group) {
                card.target_y = minCenterY;
            }
            return;
        }

        float lowest = Float.MAX_VALUE;
        float highest = -Float.MAX_VALUE;
        for (AbstractCard card : __instance.group) {
            if (card == null) {
                continue;
            }
            if (card.target_y < lowest) {
                lowest = card.target_y;
            }
            if (card.target_y > highest) {
                highest = card.target_y;
            }
        }
        if (lowest == Float.MAX_VALUE) {
            return;
        }

        if (lowest >= minCenterY && highest <= maxCenterY) {
            return;
        }
        if (lowest >= maxCenterY) {
            return;
        }

        float targetMin = Math.max(minCenterY, lowest);
        float available = maxCenterY - targetMin;
        if (available <= 0.0F) {
            return;
        }
        float span = highest - lowest;
        float factor = span > available && span > 0.0F ? available / span : 1.0F;
        for (AbstractCard card : __instance.group) {
            if (card == null) {
                continue;
            }
            card.target_y = targetMin + (card.target_y - lowest) * factor;
        }
    }
}
