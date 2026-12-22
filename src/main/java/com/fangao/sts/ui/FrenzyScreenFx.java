package com.fangao.sts.ui;

import basemod.interfaces.PostUpdateSubscriber;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

import java.util.Random;

/**
 * 狂热态战斗特效：
 * - 背景层（在战斗场景背景之后绘制，角色/卡牌位于其上）：暖金油画光、缓慢旋转的巨大星月漩涡；
 * - 前景层（在 AbstractDungeon.render 之后、调色盘按钮之前绘制）：
 *   屏幕边缘燃烧暗角、四角旋转漩涡笔触、漂浮火星与厚涂颜料碎片；
 * - 进入狂热时播放一次性的金色冲击环+飞溅爆发；切回理性后整体淡出。
 */
public class FrenzyScreenFx implements PostUpdateSubscriber {

    private static final float FADE_IN_SECONDS = 0.45F;
    private static final float FADE_OUT_SECONDS = 0.55F;
    private static final float BURST_SECONDS = 0.78F;

    private static final int EMBER_COUNT = 54;
    private static final int DAB_COUNT = 14;
    private static final int BURST_SPARKS = 18;

    private static final Color GOLD = new Color(1.0F, 0.82F, 0.36F, 1.0F);
    private static final Color AMBER = new Color(1.0F, 0.58F, 0.18F, 1.0F);
    private static final Color CRIMSON = new Color(0.95F, 0.24F, 0.14F, 1.0F);
    private static final Color PALE_GOLD = new Color(1.0F, 0.92F, 0.62F, 1.0F);
    private static final Color COBALT = new Color(0.35F, 0.58F, 1.0F, 1.0F);
    private static final Color[] PALETTE = {GOLD, AMBER, CRIMSON, PALE_GOLD, GOLD, COBALT};

    private static final String WARMTH_PATH = FangaoMod.makeImagePath("ui/frenzy/warmth.png");
    private static final String VIGNETTE_PATH = FangaoMod.makeImagePath("ui/frenzy/vignette.png");
    private static final String EMBER_PATH = FangaoMod.makeImagePath("ui/frenzy/ember.png");
    private static final String DAB_PATH = FangaoMod.makeImagePath("ui/frenzy/dab.png");
    private static final String SWIRL_PATH = FangaoMod.makeImagePath("ui/frenzy/swirl.png");
    private static final String BURST_PATH = FangaoMod.makeImagePath("ui/frenzy/burst_ring.png");

    private static Texture warmthTex;
    private static Texture vignetteTex;
    private static Texture emberTex;
    private static Texture dabTex;
    private static Texture swirlTex;
    private static Texture burstTex;
    private static boolean assetsAttempted;

    private static final float[] EMBER_X = new float[EMBER_COUNT];
    private static final float[] EMBER_Y = new float[EMBER_COUNT];
    private static final float[] EMBER_SPEED = new float[EMBER_COUNT];
    private static final float[] EMBER_DRIFT = new float[EMBER_COUNT];
    private static final float[] EMBER_FREQ = new float[EMBER_COUNT];
    private static final float[] EMBER_PHASE = new float[EMBER_COUNT];
    private static final float[] EMBER_SIZE = new float[EMBER_COUNT];
    private static final float[] EMBER_ALPHA = new float[EMBER_COUNT];
    private static final int[] EMBER_COLOR = new int[EMBER_COUNT];

    private static final float[] DAB_X = new float[DAB_COUNT];
    private static final float[] DAB_Y = new float[DAB_COUNT];
    private static final float[] DAB_SPEED = new float[DAB_COUNT];
    private static final float[] DAB_W = new float[DAB_COUNT];
    private static final float[] DAB_H = new float[DAB_COUNT];
    private static final float[] DAB_ROT = new float[DAB_COUNT];
    private static final float[] DAB_ROT_SPEED = new float[DAB_COUNT];
    private static final float[] DAB_ALPHA = new float[DAB_COUNT];
    private static final int[] DAB_COLOR = new int[DAB_COUNT];

    private static final float[] SPARK_ANGLE = new float[BURST_SPARKS];
    private static final float[] SPARK_SPEED = new float[BURST_SPARKS];
    private static final float[] SPARK_SIZE = new float[BURST_SPARKS];
    private static final float[] SPARK_PHASE = new float[BURST_SPARKS];

    private static final Color tmpColor = new Color();
    private static float time;
    private static float blend;
    private static float burstTime = -1.0F;
    private static boolean wasFrenzy;

    static {
        Random rng = new Random(20261222L);
        for (int i = 0; i < EMBER_COUNT; i++) {
            EMBER_X[i] = rng.nextFloat();
            EMBER_Y[i] = rng.nextFloat() * 1.18F;
            EMBER_SPEED[i] = 0.025F + rng.nextFloat() * 0.085F;
            EMBER_DRIFT[i] = 0.01F + rng.nextFloat() * 0.045F;
            EMBER_FREQ[i] = 0.5F + rng.nextFloat() * 1.4F;
            EMBER_PHASE[i] = rng.nextFloat() * MathUtils.PI2;
            EMBER_SIZE[i] = 7.0F + rng.nextFloat() * 17.0F;
            EMBER_ALPHA[i] = 0.35F + rng.nextFloat() * 0.45F;
            EMBER_COLOR[i] = rng.nextInt(PALETTE.length);
        }
        for (int i = 0; i < DAB_COUNT; i++) {
            DAB_X[i] = rng.nextFloat();
            DAB_Y[i] = rng.nextFloat();
            DAB_SPEED[i] = 0.006F + rng.nextFloat() * 0.018F;
            DAB_W[i] = 44.0F + rng.nextFloat() * 66.0F;
            DAB_H[i] = 18.0F + rng.nextFloat() * 26.0F;
            DAB_ROT[i] = rng.nextFloat() * 360.0F;
            DAB_ROT_SPEED[i] = (rng.nextFloat() - 0.5F) * 22.0F;
            DAB_ALPHA[i] = 0.15F + rng.nextFloat() * 0.16F;
            DAB_COLOR[i] = rng.nextInt(PALETTE.length);
        }
        for (int i = 0; i < BURST_SPARKS; i++) {
            SPARK_ANGLE[i] = (float) (Math.PI * 2.0 * i / BURST_SPARKS)
                    + (rng.nextFloat() - 0.5F) * 0.22F;
            SPARK_SPEED[i] = 0.82F + rng.nextFloat() * 0.34F;
            SPARK_SIZE[i] = 14.0F + rng.nextFloat() * 20.0F;
            SPARK_PHASE[i] = rng.nextFloat();
        }
    }

    public FrenzyScreenFx() {
    }

    private static void ensureAssets() {
        if (assetsAttempted) {
            return;
        }
        assetsAttempted = true;
        warmthTex = load(WARMTH_PATH);
        vignetteTex = load(VIGNETTE_PATH);
        emberTex = load(EMBER_PATH);
        dabTex = load(DAB_PATH);
        swirlTex = load(SWIRL_PATH);
        burstTex = load(BURST_PATH);
    }

    private static Texture load(String path) {
        try {
            Texture tex = ImageMaster.loadImage(path);
            if (tex != null) {
                tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
            return tex;
        } catch (Throwable t) {
            return null;
        }
    }

    @Override
    public void receivePostUpdate() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05F);
        time += dt;
        boolean isVincent = AbstractDungeon.player instanceof Vincent;
        boolean frenzy = isVincent && VincentState.isFrenzy();
        if (frenzy && !wasFrenzy) {
            burstTime = 0.0F;
        }
        if (!isVincent) {
            burstTime = -1.0F;
        }
        wasFrenzy = frenzy;
        float target = frenzy ? 1.0F : 0.0F;
        if (blend < target) {
            blend = Math.min(target, blend + dt / FADE_IN_SECONDS);
        } else if (blend > target) {
            blend = Math.max(target, blend - dt / FADE_OUT_SECONDS);
        }
        if (burstTime >= 0.0F) {
            burstTime += dt;
            if (burstTime >= BURST_SECONDS) {
                burstTime = -1.0F;
            }
        }
    }

    private static boolean isOverlayContext() {
        if (!(AbstractDungeon.player instanceof Vincent)) {
            return false;
        }
        if (AbstractDungeon.player.isDead) {
            return false;
        }
        if (AbstractDungeon.isScreenUp || AbstractDungeon.screen != AbstractDungeon.CurrentScreen.NONE) {
            return false;
        }
        AbstractRoom room;
        try {
            room = AbstractDungeon.getCurrRoom();
        } catch (NullPointerException e) {
            return false;
        }
        return room != null && room.phase == AbstractRoom.RoomPhase.COMBAT;
    }

    /** 由 AbstractScene.renderCombatRoomBg 的 Postfix 调用：位于战场背景之上、角色与卡牌之下。 */
    public static void renderBackgroundGlow(SpriteBatch sb) {
        if (blend <= 0.01F || !isOverlayContext()) {
            return;
        }
        ensureAssets();
        float w = Settings.WIDTH;
        float h = Settings.HEIGHT;
        float pulse = 0.82F + 0.18F * MathUtils.sin(time * 1.55F);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        if (warmthTex != null) {
            tmpColor.set(1.0F, 0.86F, 0.68F, 0.30F * blend * pulse);
            sb.setColor(tmpColor);
            sb.draw(warmthTex, 0.0F, 0.0F, w, h);
        }
        if (swirlTex != null) {
            float base = Math.min(w, h);
            tmpColor.set(1.0F, 0.58F, 0.22F, 0.055F * blend * (0.8F + 0.2F * pulse));
            sb.setColor(tmpColor);
            drawRotated(sb, swirlTex, w * 0.03F, h * 0.32F, base * 0.95F, time * 5.5F);
            tmpColor.set(0.38F, 0.56F, 1.0F, 0.045F * blend * (0.8F + 0.2F * pulse));
            sb.setColor(tmpColor);
            drawRotated(sb, swirlTex, w * 0.97F, h * 0.68F, base * 0.85F, -time * 6.5F + 160.0F);
        }
        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** 由 HudRenderPatch 在 AbstractDungeon.render 之后、调色盘按钮之前调用。 */
    public static void renderForeground(SpriteBatch sb) {
        if ((blend <= 0.005F && burstTime < 0.0F) || !isOverlayContext()) {
            return;
        }
        ensureAssets();
        float w = Settings.WIDTH;
        float h = Settings.HEIGHT;
        float scale = Settings.scale > 0.0F ? Settings.scale : 1.0F;
        float base = Math.min(w, h);
        float cx = w * 0.5F;
        float cy = h * 0.5F;

        // 1) 边缘燃烧暗角（普通透明混合，压在四周，不遮中心）
        if (vignetteTex != null) {
            float pulse = 0.82F + 0.12F * MathUtils.sin(time * 2.2F);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            sb.setColor(1.0F, 1.0F, 1.0F, blend * pulse);
            sb.draw(vignetteTex, 0.0F, 0.0F, w, h);
        }

        // 2) 四角缓慢旋转的星月漩涡（加色）
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        if (swirlTex != null) {
            float s = base * 0.60F;
            drawCornerSwirl(sb, swirlTex, w * 0.02F, h * 0.93F, s, time * 6.0F + 20.0F, GOLD, 0.115F * blend);
            drawCornerSwirl(sb, swirlTex, w * 0.98F, h * 0.92F, s * 0.95F, -time * 7.5F + 190.0F, AMBER, 0.095F * blend);
            drawCornerSwirl(sb, swirlTex, w * 0.04F, h * 0.08F, s * 0.92F, time * 5.2F + 105.0F, COBALT, 0.075F * blend);
            drawCornerSwirl(sb, swirlTex, w * 0.96F, h * 0.07F, s * 0.96F, -time * 6.8F + 310.0F, GOLD, 0.105F * blend);
        }

        // 3) 漂浮火星（颜料光点）
        if (emberTex != null) {
            for (int i = 0; i < EMBER_COUNT; i++) {
                float y01 = EMBER_Y[i] - time * EMBER_SPEED[i];
                y01 = y01 % 1.18F;
                if (y01 < 0.0F) {
                    y01 += 1.18F;
                }
                if (y01 > 1.02F) {
                    continue;
                }
                float x = EMBER_X[i] * w
                        + MathUtils.sin(time * EMBER_FREQ[i] + EMBER_PHASE[i]) * EMBER_DRIFT[i] * w;
                float yy = y01 * h;
                float twinkle = 0.55F + 0.45F * MathUtils.sin(time * (1.8F + EMBER_FREQ[i]) + EMBER_PHASE[i]);
                float alpha = blend * EMBER_ALPHA[i] * Math.max(0.0F, twinkle);
                if (alpha <= 0.01F) {
                    continue;
                }
                float size = EMBER_SIZE[i] * scale * (0.78F + 0.30F * twinkle);
                Color c = PALETTE[EMBER_COLOR[i]];
                tmpColor.set(c.r, c.g, c.b, alpha);
                sb.setColor(tmpColor);
                drawCentered(sb, emberTex, x, yy, size, 0.0F);
            }
        }

        // 4) 厚涂颜料碎片
        if (dabTex != null) {
            for (int i = 0; i < DAB_COUNT; i++) {
                float x01 = (DAB_X[i] + time * DAB_SPEED[i]) % 1.18F;
                float y01 = (DAB_Y[i] + time * DAB_SPEED[i] * 0.45F) % 1.18F;
                float x = (x01 - 0.09F) * w;
                float yy = (y01 - 0.09F) * h;
                float dw = DAB_W[i] * scale;
                float dh = DAB_H[i] * scale;
                Color c = PALETTE[DAB_COLOR[i]];
                tmpColor.set(c.r, c.g, c.b, blend * DAB_ALPHA[i]);
                sb.setColor(tmpColor);
                drawRotatedWH(sb, dabTex, x, yy, dw, dh, DAB_ROT[i] + time * DAB_ROT_SPEED[i]);
            }
        }

        // 5) 进入狂热的金色冲击环 + 飞溅火星 + 短暂闪白
        if (burstTime >= 0.0F) {
            float t = MathUtils.clamp(burstTime / BURST_SECONDS, 0.0F, 1.0F);
            float ease = 1.0F - (1.0F - t) * (1.0F - t);
            float fade = (1.0F - t) * (1.0F - t);
            if (burstTex != null) {
                float ringSize = (0.40F + 1.48F * ease) * base * 1.08F;
                tmpColor.set(1.0F, 0.75F, 0.34F, fade * 0.78F);
                sb.setColor(tmpColor);
                drawCentered(sb, burstTex, cx, cy, ringSize, t * 16.0F);
            }
            if (emberTex != null && dabTex != null) {
                for (int i = 0; i < BURST_SPARKS; i++) {
                    float radius = (0.10F + ease * (0.52F + 0.12F * SPARK_PHASE[i]) * SPARK_SPEED[i]) * base;
                    float sx = cx + MathUtils.cos(SPARK_ANGLE[i]) * radius;
                    float sy = cy + MathUtils.sin(SPARK_ANGLE[i]) * radius * 0.72F;
                    float size = SPARK_SIZE[i] * scale * (1.1F - 0.45F * t);
                    Color c = i % 4 == 0 ? PALE_GOLD : (i % 4 == 1 ? GOLD : (i % 4 == 2 ? AMBER : CRIMSON));
                    tmpColor.set(c.r, c.g, c.b, fade * 0.82F);
                    sb.setColor(tmpColor);
                    if (i % 3 == 0) {
                        drawRotatedWH(sb, dabTex, sx, sy, size * 1.7F, size * 0.72F,
                                SPARK_ANGLE[i] * MathUtils.radiansToDegrees + t * 90.0F);
                    } else {
                        drawCentered(sb, emberTex, sx, sy, size, 0.0F);
                    }
                }
            }
            if (t < 0.20F) {
                float fl = 1.0F - t / 0.20F;
                tmpColor.set(1.0F, 0.90F, 0.68F, 0.10F * fl);
                sb.setColor(tmpColor);
                sb.draw(ImageMaster.WHITE_SQUARE_IMG, 0.0F, 0.0F, w, h);
            }
        }

        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawCornerSwirl(SpriteBatch sb, Texture tex, float cx, float cy,
                                        float size, float angle, Color color, float alpha) {
        if (alpha <= 0.002F) {
            return;
        }
        tmpColor.set(color.r, color.g, color.b, alpha);
        sb.setColor(tmpColor);
        drawRotated(sb, tex, cx, cy, size, angle);
    }

    private static void drawCentered(SpriteBatch sb, Texture tex, float cx, float cy,
                                     float size, float angle) {
        float half = size * 0.5F;
        sb.draw(tex, cx - half, cy - half, half, half, size, size,
                1.0F, 1.0F, angle, 0, 0, tex.getWidth(), tex.getHeight(), false, false);
    }

    private static void drawRotated(SpriteBatch sb, Texture tex, float cx, float cy,
                                    float size, float angle) {
        drawCentered(sb, tex, cx, cy, size, angle);
    }

    private static void drawRotatedWH(SpriteBatch sb, Texture tex, float cx, float cy,
                                      float w, float h, float angle) {
        float hw = w * 0.5F;
        float hh = h * 0.5F;
        sb.draw(tex, cx - hw, cy - hh, hw, hh, w, h,
                1.0F, 1.0F, angle, 0, 0, tex.getWidth(), tex.getHeight(), false, false);
    }
}
