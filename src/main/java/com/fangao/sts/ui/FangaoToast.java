package com.fangao.sts.ui;

import basemod.interfaces.PostUpdateSubscriber;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.FontHelper;

/** 屏幕中央的短提示，2 秒内淡出（手牌不足 / 非玩家回合 / 著作池为空等）。 */
public class FangaoToast implements PostUpdateSubscriber {

    private static final float DURATION = 2.0F;
    private static String message;
    private static float timer;

    public static void show(String text) {
        message = text;
        timer = DURATION;
    }

    public static void reset() {
        message = null;
        timer = 0.0F;
    }

    @Override
    public void receivePostUpdate() {
        if (timer > 0.0F) {
            timer -= Gdx.graphics.getDeltaTime();
        }
    }

    public static void render(SpriteBatch sb) {
        if (timer <= 0.0F || message == null) {
            return;
        }
        float alpha = Math.min(1.0F, timer / 0.4F);
        FontHelper.renderFontCentered(sb, FontHelper.buttonLabelFont, message,
                Settings.WIDTH / 2.0F, Settings.HEIGHT * 0.62F,
                new Color(1.0F, 1.0F, 1.0F, alpha));
    }
}
