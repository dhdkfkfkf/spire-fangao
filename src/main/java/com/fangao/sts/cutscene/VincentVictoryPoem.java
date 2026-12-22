package com.fangao.sts.cutscene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.fangao.sts.characters.Vincent;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.controller.CInputActionSet;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.screens.GameOverScreen;
import com.megacrit.cardcrawl.screens.VictoryScreen;
import com.megacrit.cardcrawl.ui.buttons.ReturnToMenuButton;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 心脏结局通关视频结束后的文案页：「谨以此作，敬文森特·梵高。」
 *
 * <p>画在 {@link VictoryScreen} 的结算前黑屏阶段（showingStats == false）。
 * 深蓝底 + 暖米白宋体：从视频尾帧黑场淡入背景与文字，停留等待点击任意处，
 * 再淡出到黑场后进入原版胜利结算。实现方式参考字修 VictoryPoem。
 */
public final class VincentVictoryPoem {

    private static final Logger logger = LogManager.getLogger(VincentVictoryPoem.class);

    private static final String FONT_PATH = "font/zhs/SourceHanSerifSC-Medium.otf";
    private static final int FONT_PIXEL_SIZE = 80;
    private static final float FONT_SCALE = 0.78F;

    private static final float BG_FADE_IN_SECONDS = 0.9F;
    private static final float FADE_IN_SECONDS = 1.8F;
    private static final float FADE_OUT_SECONDS = 1.2F;
    /** 淡入完成后稍等片刻再允许点击，避免连点直接跳过文案。 */
    private static final float HOLD_INPUT_GUARD = 0.25F;

    private static final String LINE = "谨以此作，敬文森特·梵高。";
    /** 参考用户提供的文案截图：深蓝底 + 暖米白字。 */
    private static final Color BG_COLOR = new Color(0.055F, 0.075F, 0.125F, 1.0F);
    private static final Color TEXT_COLOR = new Color(0.92F, 0.89F, 0.82F, 1.0F);

    private static final int STATE_FADE_IN = 0;
    private static final int STATE_HOLD = 1;
    private static final int STATE_FADE_OUT = 2;
    private static final int STATE_DONE = 3;

    private static BitmapFont font;
    private static boolean fontAttempted;
    private static float appliedScale = -1.0F;

    private static VictoryScreen owner;
    private static int state = STATE_DONE;
    private static float elapsed;

    private static Field showingStatsField;
    private static boolean showingStatsFieldMissing;

    private VincentVictoryPoem() {
    }

    private static void ensureOwner(VictoryScreen screen) {
        if (owner != screen) {
            owner = screen;
            state = STATE_FADE_IN;
            elapsed = 0.0F;
        }
    }

    /** 是否处于梵高的文案页阶段（结算前黑屏）。 */
    public static boolean isActive(VictoryScreen screen) {
        if (screen == null || AbstractDungeon.victoryScreen != screen) {
            return false;
        }
        if (AbstractDungeon.screen != AbstractDungeon.CurrentScreen.VICTORY) {
            return false;
        }
        if (!(AbstractDungeon.player instanceof Vincent)) {
            return false;
        }
        if (showingStats(screen)) {
            return false;
        }
        ensureOwner(screen);
        return state != STATE_DONE;
    }

    /** 提供给横幅 / 顶栏补丁判断当前是否应隐藏原版 UI。 */
    public static boolean isUiActive() {
        VictoryScreen screen = AbstractDungeon.victoryScreen;
        return screen != null && isActive(screen);
    }

    /**
     * 由 VictoryScreen.update 的 Prefix 调用。
     *
     * @return true 表示淡出已完成，本帧应让原版 update 执行点击推进，进入结算
     */
    public static boolean update(VictoryScreen screen) {
        if (!isActive(screen)) {
            return false;
        }
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1F);
        boolean advanceInput = InputHelper.justClickedLeft
                || CInputActionSet.select.isJustPressed()
                || CInputActionSet.proceed.isJustPressed();
        if (state == STATE_FADE_IN) {
            elapsed += dt;
            if (elapsed >= FADE_IN_SECONDS) {
                state = STATE_HOLD;
                elapsed = 0.0F;
            }
        } else if (state == STATE_HOLD) {
            elapsed += dt;
            if (elapsed >= HOLD_INPUT_GUARD && advanceInput) {
                state = STATE_FADE_OUT;
                elapsed = 0.0F;
            }
        } else if (state == STATE_FADE_OUT) {
            elapsed += dt;
            if (elapsed >= FADE_OUT_SECONDS) {
                state = STATE_DONE;
                return true;
            }
        }
        return false;
    }

    /** 由 VictoryScreen.render 的 Postfix 调用。 */
    public static void render(SpriteBatch sb, VictoryScreen screen) {
        if (!isActive(screen)) {
            return;
        }
        ensureFont();
        float bgAlpha;
        float textAlpha;
        if (state == STATE_FADE_IN) {
            bgAlpha = MathUtils.clamp(elapsed / BG_FADE_IN_SECONDS, 0.0F, 1.0F);
            float t = MathUtils.clamp(
                    (elapsed - 0.25F) / (FADE_IN_SECONDS - 0.25F), 0.0F, 1.0F);
            textAlpha = t * t * (3.0F - 2.0F * t);
        } else if (state == STATE_HOLD) {
            bgAlpha = 1.0F;
            textAlpha = 1.0F;
        } else if (state == STATE_FADE_OUT) {
            float k = MathUtils.clamp(1.0F - elapsed / FADE_OUT_SECONDS, 0.0F, 1.0F);
            bgAlpha = k;
            textAlpha = k;
        } else {
            return;
        }

        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sb.setColor(BG_COLOR.r, BG_COLOR.g, BG_COLOR.b, bgAlpha);
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, 0.0F, 0.0F, Settings.WIDTH, Settings.HEIGHT);

        if (font != null && textAlpha > 0.001F) {
            float scale = Settings.scale > 0.0F
                    ? Settings.scale * FONT_SCALE : FONT_SCALE;
            if (Math.abs(scale - appliedScale) > 1.0E-4F) {
                font.getData().setScale(scale);
                appliedScale = scale;
            }
            Color color = new Color(TEXT_COLOR.r, TEXT_COLOR.g, TEXT_COLOR.b, textAlpha);
            FontHelper.renderFontCentered(sb, font, LINE,
                    Settings.WIDTH / 2.0F, Settings.HEIGHT / 2.0F, color);
        }
        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** 读取 VictoryScreen 的 returnButton，用于淡出后触达原版结算分支。 */
    public static ReturnToMenuButton returnButton(VictoryScreen screen) {
        try {
            Field field = GameOverScreen.class.getDeclaredField("returnButton");
            field.setAccessible(true);
            return (ReturnToMenuButton) field.get(screen);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void ensureFont() {
        if (fontAttempted) {
            return;
        }
        fontAttempted = true;
        try {
            FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                    Gdx.files.internal(FONT_PATH));
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                    new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = FONT_PIXEL_SIZE;
            parameter.characters = glyphs();
            parameter.color = Color.WHITE;
            parameter.hinting = FreeTypeFontGenerator.Hinting.Slight;
            parameter.kerning = false;
            parameter.minFilter = Texture.TextureFilter.Linear;
            parameter.magFilter = Texture.TextureFilter.Linear;
            font = generator.generateFont(parameter);
            generator.dispose();
            logger.info("[fangao] victory poem font ready");
        } catch (Throwable t) {
            font = null;
            logger.warn("[fangao] victory poem font failed: " + t);
        }
    }

    private static String glyphs() {
        Set<Character> unique = new LinkedHashSet<Character>();
        for (int i = 0; i < LINE.length(); i++) {
            unique.add(Character.valueOf(LINE.charAt(i)));
        }
        unique.add(Character.valueOf(' '));
        StringBuilder sb = new StringBuilder(unique.size());
        for (Character c : unique) {
            sb.append(c.charValue());
        }
        return sb.toString();
    }

    private static boolean showingStats(VictoryScreen screen) {
        if (showingStatsField == null && !showingStatsFieldMissing) {
            try {
                showingStatsField = GameOverScreen.class.getDeclaredField("showingStats");
                showingStatsField.setAccessible(true);
            } catch (Throwable t) {
                showingStatsFieldMissing = true;
                logger.warn("[fangao] cannot read showingStats: " + t);
            }
        }
        if (showingStatsField == null) {
            // 读不到字段时按已进入结算处理，避免文案压住正式结算。
            return true;
        }
        try {
            return showingStatsField.getBoolean(screen);
        } catch (Throwable t) {
            return true;
        }
    }

    /** 退出游戏时释放字体与状态。 */
    public static void dispose() {
        if (font != null) {
            try {
                font.dispose();
            } catch (Throwable ignored) {
            }
            font = null;
        }
        fontAttempted = false;
        appliedScale = -1.0F;
        owner = null;
        state = STATE_DONE;
        elapsed = 0.0F;
    }
}
