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
 *
 * <p>计时与点击推进不挂在 VictoryScreen.update 上，而是由 AbstractDungeon.update 的
 * Postfix 每帧驱动（见 VincentVictoryUpdatePatch）：这条结局路径下 screen 可能被房间
 * 逻辑抢回去，导致 VictoryScreen.update/render 不执行；独立驱动 + 更新前按住 VICTORY
 * 才能保证文案一定会显示且点击一定能进结算。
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
            logger.info("[fangao] victory poem begin");
        }
    }

    /** 是否处于梵高的文案页阶段（结算前黑屏，且当前屏幕就是 VICTORY）。 */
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
     * 文案页是否还欠着玩家一次「进入结算」：只要 VictoryScreen 已存在且还没点进统计，
     * 不管当前 screen 字段是什么，都要在 AbstractDungeon.update 之前把它按回 VICTORY。
     * 这与字修的处理一致：结局房间路径下 screen 可能在同一帧被房间/场景抢回去，
     * 导致 VictoryScreen.update()/render() 根本不跑，看起来就是黑屏卡死。
     */
    public static boolean isWaitingForStats() {
        VictoryScreen screen = AbstractDungeon.victoryScreen;
        if (screen == null || !(AbstractDungeon.player instanceof Vincent)) {
            return false;
        }
        return !showingStats(screen);
    }

    /**
     * 由 AbstractDungeon.update 的 Postfix 每帧调用，独立于 VictoryScreen.update 推进文案：
     * 淡入 -> 等点击 -> 淡出 -> 手动点原版按钮进入结算。
     */
    public static void tick() {
        VictoryScreen screen = AbstractDungeon.victoryScreen;
        if (screen == null || !(AbstractDungeon.player instanceof Vincent)) {
            return;
        }
        if (showingStats(screen)) {
            return;
        }
        ensureOwner(screen);
        if (state == STATE_DONE) {
            return;
        }
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1F);
        if (state == STATE_FADE_IN) {
            elapsed += dt;
            if (elapsed >= FADE_IN_SECONDS) {
                state = STATE_HOLD;
                elapsed = 0.0F;
            }
        } else if (state == STATE_HOLD) {
            elapsed += dt;
            boolean advanceInput = InputHelper.justClickedLeft
                    || CInputActionSet.select.isJustPressed()
                    || CInputActionSet.proceed.isJustPressed()
                    || (Gdx.input != null && Gdx.input.justTouched());
            if (elapsed >= HOLD_INPUT_GUARD && advanceInput) {
                state = STATE_FADE_OUT;
                elapsed = 0.0F;
                logger.info("[fangao] victory poem advance input received");
            }
        } else if (state == STATE_FADE_OUT) {
            elapsed += dt;
            if (elapsed >= FADE_OUT_SECONDS) {
                state = STATE_DONE;
                advance(screen);
            }
        }
    }

    /**
     * 任意位置点击继续：把原版 returnButton 的 hitbox 标成 clicked 再手动调一次 update，
     * 复用原版进入统计/解锁/结算的完整分支，不依赖 AbstractDungeon 当前帧是否把
     * VictoryScreen.update 调度到了。
     */
    private static void advance(VictoryScreen screen) {
        try {
            ReturnToMenuButton button = returnButton(screen);
            if (button == null || button.hb == null) {
                logger.warn("[fangao] victory poem advance skipped: returnButton missing");
                return;
            }
            CInputActionSet.select.unpress();
            CInputActionSet.proceed.unpress();
            button.hb.clicked = true;
            screen.update();
            logger.info("[fangao] victory poem advanced to stats");
        } catch (Throwable t) {
            logger.warn("[fangao] victory poem advance failed: " + t);
        }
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

        if (textAlpha > 0.001F && font != null) {
            float scale = Settings.scale > 0.0F
                    ? Settings.scale * FONT_SCALE : FONT_SCALE;
            if (Math.abs(scale - appliedScale) > 1.0E-4F) {
                font.getData().setScale(scale);
                appliedScale = scale;
            }
            Color color = new Color(TEXT_COLOR.r, TEXT_COLOR.g, TEXT_COLOR.b, textAlpha);
            FontHelper.renderFontCentered(sb, font, LINE,
                    Settings.WIDTH / 2.0F, Settings.HEIGHT / 2.0F, color);
        } else if (textAlpha > 0.001F) {
            // 安卓端等环境若 FreeType 字体加载失败，退回游戏内置中文字体，保证文案仍可见。
            renderFallback(sb, textAlpha);
        }
        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void renderFallback(SpriteBatch sb, float alpha) {
        BitmapFont fallback = FontHelper.cardTitleFont != null
                ? FontHelper.cardTitleFont : FontHelper.charTitleFont;
        if (fallback == null) {
            fallback = FontHelper.charDescFont;
        }
        if (fallback == null) {
            return;
        }
        float scale = Settings.scale > 0.0F
                ? Settings.scale * FONT_SCALE : FONT_SCALE;
        float oldScale = fallback.getData().scaleX;
        try {
            fallback.getData().setScale(scale);
            Color color = new Color(TEXT_COLOR.r, TEXT_COLOR.g, TEXT_COLOR.b, alpha);
            FontHelper.renderFontCentered(sb, fallback, LINE,
                    Settings.WIDTH / 2.0F, Settings.HEIGHT / 2.0F, color);
        } finally {
            fallback.getData().setScale(oldScale);
        }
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
