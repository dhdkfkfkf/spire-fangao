package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.ui.FrenzyScreenFx;
import com.megacrit.cardcrawl.scenes.TheBeyondScene;
import com.megacrit.cardcrawl.scenes.TheBottomScene;
import com.megacrit.cardcrawl.scenes.TheCityScene;
import com.megacrit.cardcrawl.scenes.TheEndingScene;

/**
 * 狂热态：在战斗场景背景之后铺一层暖色油画光与巨大星月漩涡（角色和卡牌绘制在其上）。
 * MTS 无法直接 patch 抽象方法 AbstractScene.renderCombatRoomBg（无局部变量表会 NPE），
 * 所以挂在四个具体场景实现上。
 */
public class FrenzyBackgroundPatch {

    @SpirePatch(clz = TheBottomScene.class, method = "renderCombatRoomBg",
            paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
    public static class BottomScenePatch {
        @SpirePostfixPatch
        public static void Postfix(TheBottomScene __instance, SpriteBatch sb) {
            FrenzyScreenFx.renderBackgroundGlow(sb);
        }
    }

    @SpirePatch(clz = TheCityScene.class, method = "renderCombatRoomBg",
            paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
    public static class CityScenePatch {
        @SpirePostfixPatch
        public static void Postfix(TheCityScene __instance, SpriteBatch sb) {
            FrenzyScreenFx.renderBackgroundGlow(sb);
        }
    }

    @SpirePatch(clz = TheBeyondScene.class, method = "renderCombatRoomBg",
            paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
    public static class BeyondScenePatch {
        @SpirePostfixPatch
        public static void Postfix(TheBeyondScene __instance, SpriteBatch sb) {
            FrenzyScreenFx.renderBackgroundGlow(sb);
        }
    }

    @SpirePatch(clz = TheEndingScene.class, method = "renderCombatRoomBg",
            paramtypes = {"com.badlogic.gdx.graphics.g2d.SpriteBatch"})
    public static class EndingScenePatch {
        @SpirePostfixPatch
        public static void Postfix(TheEndingScene __instance, SpriteBatch sb) {
            FrenzyScreenFx.renderBackgroundGlow(sb);
        }
    }
}
