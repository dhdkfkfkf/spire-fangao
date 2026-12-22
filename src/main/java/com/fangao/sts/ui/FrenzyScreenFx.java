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
 * 狂热态战斗特效（梵高油画风格）：
 * - 背景层（在战斗场景背景之后绘制，角色 / 敌人 / 卡牌位于其上）：
 *   厚涂星空油画背景、画面边缘的油彩漩涡边框、背景柏树剪影、向日葵与暖金光晕；
 * - 前景层（在 AbstractDungeon.render 之后、调色盘按钮之前绘制）：
 *   暗角、四角与边缘的厚涂漩涡笔触、闪烁的金色星晕、漂浮花瓣、四角星火光与厚涂颜料碎片；
 * - 进入狂热时播放星芒冲击环 + 旋转油画漩涡 + 飞溅星火；切回理性后整体淡出。
 */
public class FrenzyScreenFx implements PostUpdateSubscriber {

    private static final float FADE_IN_SECONDS = 0.50F;
    private static final float FADE_OUT_SECONDS = 0.60F;
    private static final float BURST_SECONDS = 0.95F;

    private static final int STAR_COUNT = 10;
    private static final int EMBER_COUNT = 76;
    private static final int DAB_COUNT = 26;
    private static final int PETAL_COUNT = 20;
    private static final int BURST_SPARKS = 30;

    private static final Color GOLD = new Color(1.0F, 0.82F, 0.36F, 1.0F);
    private static final Color AMBER = new Color(1.0F, 0.58F, 0.18F, 1.0F);
    private static final Color CRIMSON = new Color(0.95F, 0.24F, 0.14F, 1.0F);
    private static final Color PALE_GOLD = new Color(1.0F, 0.92F, 0.62F, 1.0F);
    private static final Color COBALT = new Color(0.35F, 0.58F, 1.0F, 1.0F);
    private static final Color TEAL = new Color(0.28F, 0.78F, 0.78F, 1.0F);
    private static final Color[] PALETTE = {GOLD, AMBER, CRIMSON, PALE_GOLD, GOLD, COBALT, TEAL};

    private static final String SKY_PATH = FangaoMod.makeImagePath("ui/frenzy/sky.png");
    private static final String FRAME_PATH = FangaoMod.makeImagePath("ui/frenzy/frame.png");
    private static final String WARMTH_PATH = FangaoMod.makeImagePath("ui/frenzy/warmth.png");
    private static final String VIGNETTE_PATH = FangaoMod.makeImagePath("ui/frenzy/vignette.png");
    private static final String EMBER_PATH = FangaoMod.makeImagePath("ui/frenzy/ember.png");
    private static final String DAB_PATH = FangaoMod.makeImagePath("ui/frenzy/dab.png");
    private static final String SWIRL_PATH = FangaoMod.makeImagePath("ui/frenzy/swirl.png");
    private static final String STAR_PATH = FangaoMod.makeImagePath("ui/frenzy/star.png");
    private static final String SUNFLOWER_PATH = FangaoMod.makeImagePath("ui/frenzy/sunflower.png");
    private static final String CYPRESS_PATH = FangaoMod.makeImagePath("ui/frenzy/cypress.png");
    private static final String CYPRESS_R_PATH = FangaoMod.makeImagePath("ui/frenzy/cypress_r.png");
    private static final String PETAL_PATH = FangaoMod.makeImagePath("ui/frenzy/petal.png");
    private static final String BURST_PATH = FangaoMod.makeImagePath("ui/frenzy/burst_ring.png");

    private static Texture skyTex;
    private static Texture frameTex;
    private static Texture warmthTex;
    private static Texture vignetteTex;
    private static Texture emberTex;
    private static Texture dabTex;
    private static Texture swirlTex;
    private static Texture starTex;
    private static Texture sunflowerTex;
    private static Texture cypressTex;
    private static Texture cypressRTex;
    private static Texture petalTex;
    private static Texture burstTex;
    private static boolean assetsAttempted;

    // 与 scripts/gen_frenzy_fx_assets.py 中的 STARS 保持一致
    private static final float[] STAR_X = {0.080F, 0.210F, 0.340F, 0.505F, 0.635F,
            0.765F, 0.115F, 0.925F, 0.430F, 0.650F};
    private static final float[] STAR_Y = {0.120F, 0.095F, 0.175F, 0.080F, 0.195F,
            0.100F, 0.405F, 0.420F, 0.330F, 0.455F};
    private static final float[] STAR_SIZE = {0.062F, 0.050F, 0.046F, 0.056F, 0.042F,
            0.065F, 0.042F, 0.050F, 0.040F, 0.044F};
    private static final float[] STAR_PHASE = new float[STAR_COUNT];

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
    private static final float[] DAB_DRIFT = new float[DAB_COUNT];
    private static final float[] DAB_PHASE = new float[DAB_COUNT];
    private static final float[] DAB_W = new float[DAB_COUNT];
    private static final float[] DAB_H = new float[DAB_COUNT];
    private static final float[] DAB_ROT = new float[DAB_COUNT];
    private static final float[] DAB_ROT_SPEED = new float[DAB_COUNT];
    private static final float[] DAB_ALPHA = new float[DAB_COUNT];
    private static final int[] DAB_COLOR = new int[DAB_COUNT];

    private static final float[] PETAL_X = new float[PETAL_COUNT];
    private static final float[] PETAL_Y = new float[PETAL_COUNT];
    private static final float[] PETAL_SPEED = new float[PETAL_COUNT];
    private static final float[] PETAL_DRIFT = new float[PETAL_COUNT];
    private static final float[] PETAL_FREQ = new float[PETAL_COUNT];
    private static final float[] PETAL_PHASE = new float[PETAL_COUNT];
    private static final float[] PETAL_SIZE = new float[PETAL_COUNT];
    private static final float[] PETAL_ROT = new float[PETAL_COUNT];
    private static final float[] PETAL_ROT_SPEED = new float[PETAL_COUNT];
    private static final float[] PETAL_ALPHA = new float[PETAL_COUNT];
    private static final int[] PETAL_COLOR = new int[PETAL_COUNT];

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
        for (int i = 0; i < STAR_COUNT; i++) {
            STAR_PHASE[i] = rng.nextFloat() * MathUtils.PI2;
        }
        for (int i = 0; i < EMBER_COUNT; i++) {
            EMBER_X[i] = rng.nextFloat();
            EMBER_Y[i] = rng.nextFloat() * 1.18F;
            EMBER_SPEED[i] = 0.018F + rng.nextFloat() * 0.070F;
            EMBER_DRIFT[i] = 0.010F + rng.nextFloat() * 0.042F;
            EMBER_FREQ[i] = 0.5F + rng.nextFloat() * 1.4F;
            EMBER_PHASE[i] = rng.nextFloat() * MathUtils.PI2;
            EMBER_SIZE[i] = 8.0F + rng.nextFloat() * 18.0F;
            EMBER_ALPHA[i] = 0.40F + rng.nextFloat() * 0.45F;
            EMBER_COLOR[i] = rng.nextInt(PALETTE.length);
        }
        for (int i = 0; i < DAB_COUNT; i++) {
            DAB_X[i] = rng.nextFloat();
            DAB_Y[i] = rng.nextFloat();
            DAB_SPEED[i] = 0.005F + rng.nextFloat() * 0.016F;
            DAB_DRIFT[i] = 0.012F + rng.nextFloat() * 0.032F;
            DAB_PHASE[i] = rng.nextFloat() * MathUtils.PI2;
            DAB_W[i] = 48.0F + rng.nextFloat() * 70.0F;
            DAB_H[i] = 18.0F + rng.nextFloat() * 26.0F;
            DAB_ROT[i] = rng.nextFloat() * 360.0F;
            DAB_ROT_SPEED[i] = (rng.nextFloat() - 0.5F) * 26.0F;
            DAB_ALPHA[i] = 0.18F + rng.nextFloat() * 0.19F;
            DAB_COLOR[i] = rng.nextInt(PALETTE.length);
        }
        for (int i = 0; i < PETAL_COUNT; i++) {
            PETAL_X[i] = rng.nextFloat();
            PETAL_Y[i] = rng.nextFloat();
            PETAL_SPEED[i] = 0.010F + rng.nextFloat() * 0.026F;
            PETAL_DRIFT[i] = 0.018F + rng.nextFloat() * 0.045F;
            PETAL_FREQ[i] = 0.45F + rng.nextFloat() * 1.15F;
            PETAL_PHASE[i] = rng.nextFloat() * MathUtils.PI2;
            PETAL_SIZE[i] = 0.026F + rng.nextFloat() * 0.032F;
            PETAL_ROT[i] = rng.nextFloat() * 360.0F;
            PETAL_ROT_SPEED[i] = (rng.nextFloat() - 0.5F) * 90.0F;
            PETAL_ALPHA[i] = 0.45F + rng.nextFloat() * 0.30F;
            PETAL_COLOR[i] = rng.nextInt(4);
        }
        for (int i = 0; i < BURST_SPARKS; i++) {
            SPARK_ANGLE[i] = (float) (Math.PI * 2.0 * i / BURST_SPARKS)
                    + (rng.nextFloat() - 0.5F) * 0.22F;
            SPARK_SPEED[i] = 0.82F + rng.nextFloat() * 0.34F;
            SPARK_SIZE[i] = 14.0F + rng.nextFloat() * 22.0F;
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
        skyTex = load(SKY_PATH);
        frameTex = load(FRAME_PATH);
        warmthTex = load(WARMTH_PATH);
        vignetteTex = load(VIGNETTE_PATH);
        emberTex = load(EMBER_PATH);
        dabTex = load(DAB_PATH);
        swirlTex = load(SWIRL_PATH);
        starTex = load(STAR_PATH);
        sunflowerTex = load(SUNFLOWER_PATH);
        cypressTex = load(CYPRESS_PATH);
        cypressRTex = load(CYPRESS_R_PATH);
        petalTex = load(PETAL_PATH);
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
        float base = Math.min(w, h);
        float pulse = 0.84F + 0.16F * MathUtils.sin(time * 1.45F);

        // 1) 梵高星空油画背景：半透明覆盖战场背景，保留一点原场景
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        if (skyTex != null) {
            tmpColor.set(1.0F, 1.0F, 1.0F, 0.64F * blend);
            sb.setColor(tmpColor);
            sb.draw(skyTex, -w * 0.008F, -h * 0.008F, w * 1.016F, h * 1.016F);
        }

        // 2) 暖金油画光与巨大旋转漩涡（加色，位于背景层）
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        if (warmthTex != null) {
            tmpColor.set(1.0F, 0.88F, 0.66F, 0.30F * blend * pulse);
            sb.setColor(tmpColor);
            sb.draw(warmthTex, 0.0F, 0.0F, w, h);
        }
        if (swirlTex != null) {
            tmpColor.set(1.0F, 0.66F, 0.24F, 0.115F * blend * (0.8F + 0.2F * pulse));
            sb.setColor(tmpColor);
            drawRotated(sb, swirlTex, w * 0.04F, h * 0.32F, base * 0.98F, time * 5.2F + 15.0F);
            tmpColor.set(0.36F, 0.60F, 1.0F, 0.105F * blend * (0.8F + 0.2F * pulse));
            sb.setColor(tmpColor);
            drawRotated(sb, swirlTex, w * 0.96F, h * 0.68F, base * 0.92F, -time * 6.2F + 205.0F);
            tmpColor.set(0.24F, 0.76F, 0.84F, 0.085F * blend * (0.8F + 0.2F * pulse));
            sb.setColor(tmpColor);
            drawRotated(sb, swirlTex, w * 0.18F, h * 0.86F, base * 0.78F, time * 4.6F + 105.0F);
            tmpColor.set(1.0F, 0.58F, 0.22F, 0.095F * blend * (0.8F + 0.2F * pulse));
            sb.setColor(tmpColor);
            drawRotated(sb, swirlTex, w * 0.82F, h * 0.86F, base * 0.78F, -time * 5.8F + 310.0F);
        }

        // 3) 油彩边框、柏树剪影、向日葵（普通混合，位于角色与卡牌之后，不挡操作）
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        if (frameTex != null) {
            tmpColor.set(1.0F, 1.0F, 1.0F, 0.92F * blend);
            sb.setColor(tmpColor);
            sb.draw(frameTex, 0.0F, 0.0F, w, h);
        }
        if (cypressTex != null || cypressRTex != null) {
            float cw = base * 0.44F;
            float ch = base * 0.88F;
            float sway = MathUtils.sin(time * 0.85F) * 1.6F;
            float alpha = 0.74F * blend;
            if (cypressTex != null) {
                tmpColor.set(1.0F, 1.0F, 1.0F, alpha);
                sb.setColor(tmpColor);
                drawRotatedWH(sb, cypressTex, w * 0.060F, h * 0.560F, cw, ch, sway);
            }
            if (cypressRTex != null) {
                tmpColor.set(1.0F, 1.0F, 1.0F, alpha);
                sb.setColor(tmpColor);
                drawRotatedWH(sb, cypressRTex, w * 0.940F, h * 0.560F, cw, ch, -sway);
            }
        }
        if (sunflowerTex != null) {
            drawSunflower(sb, w * 0.085F, h * 0.70F, base * 0.275F,
                    -12.0F + time * 3.2F, 0.88F * blend, 0.97F + 0.03F * MathUtils.sin(time * 1.7F));
            drawSunflower(sb, w * 0.925F, h * 0.30F, base * 0.225F,
                    18.0F - time * 4.2F, 0.82F * blend, 0.98F + 0.03F * MathUtils.sin(time * 1.3F + 1.2F));
            drawSunflower(sb, w * 0.910F, h * 0.76F, base * 0.170F,
                    40.0F + time * 5.2F, 0.76F * blend, 0.97F + 0.03F * MathUtils.sin(time * 1.9F + 2.4F));
        }
        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawSunflower(SpriteBatch sb, float cx, float cy, float size,
                                      float angle, float alpha, float scale) {
        if (alpha <= 0.002F) {
            return;
        }
        tmpColor.set(1.0F, 1.0F, 1.0F, alpha);
        sb.setColor(tmpColor);
        drawCentered(sb, sunflowerTex, cx, cy, size * scale, angle);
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

        // 1) 暗角（普通透明混合，深蓝紫 + 绯红危险感）
        if (vignetteTex != null) {
            float pulse = 0.84F + 0.12F * MathUtils.sin(time * 2.1F);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            tmpColor.set(1.0F, 1.0F, 1.0F, 0.78F * blend * pulse);
            sb.setColor(tmpColor);
            sb.draw(vignetteTex, 0.0F, 0.0F, w, h);
        }

        // 2) 四角与边缘旋转的厚涂漩涡（加色）
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        if (swirlTex != null) {
            drawCornerSwirl(sb, w * 0.00F, h * 0.98F, base * 0.54F, time * 6.5F + 20.0F, GOLD, 0.26F * blend);
            drawCornerSwirl(sb, w * 1.00F, h * 0.98F, base * 0.52F, -time * 7.8F + 190.0F, AMBER, 0.23F * blend);
            drawCornerSwirl(sb, w * 0.01F, h * 0.02F, base * 0.46F, time * 5.4F + 105.0F, COBALT, 0.22F * blend);
            drawCornerSwirl(sb, w * 0.99F, h * 0.03F, base * 0.50F, -time * 7.0F + 310.0F, GOLD, 0.24F * blend);
            drawCornerSwirl(sb, w * 0.42F, h * 1.04F, base * 0.42F, time * 4.8F + 70.0F, COBALT, 0.14F * blend);
            drawCornerSwirl(sb, w * 0.57F, h * 0.01F, base * 0.36F, -time * 6.0F + 235.0F, TEAL, 0.14F * blend);
        }

        // 3) 闪烁的金色星晕（与背景油画的星位对应）
        if (starTex != null) {
            for (int i = 0; i < STAR_COUNT; i++) {
                float twinkle = 0.68F + 0.32F * MathUtils.sin(time * (1.4F + 0.14F * i) + STAR_PHASE[i]);
                float alpha = blend * (0.42F + 0.44F * Math.max(0.0F, twinkle));
                if (alpha <= 0.01F) {
                    continue;
                }
                float x = STAR_X[i] * w + MathUtils.sin(time * 0.45F + STAR_PHASE[i]) * base * 0.010F;
                float y = STAR_Y[i] * h + MathUtils.cos(time * 0.37F + STAR_PHASE[i] * 1.3F) * base * 0.008F;
                float size = base * STAR_SIZE[i] * 3.1F * (0.86F + 0.22F * twinkle);
                Color c = PALETTE[i % 3];
                tmpColor.set(c.r, c.g, c.b, alpha);
                sb.setColor(tmpColor);
                drawCentered(sb, starTex, x, y, size, time * 4.0F + i * 17.0F);
            }
        }

        // 4) 漂浮花瓣（向日葵花瓣 / 油彩笔触）
        if (petalTex != null) {
            for (int i = 0; i < PETAL_COUNT; i++) {
                float x01 = (PETAL_X[i] + time * PETAL_SPEED[i]
                        + MathUtils.sin(time * PETAL_FREQ[i] + PETAL_PHASE[i]) * 0.045F) % 1.14F;
                float y01 = (PETAL_Y[i] + time * PETAL_SPEED[i] * 0.72F
                        + MathUtils.cos(time * PETAL_FREQ[i] * 0.8F + PETAL_PHASE[i]) * 0.035F) % 1.14F;
                if (x01 < 0.0F) x01 += 1.14F;
                if (y01 < 0.0F) y01 += 1.14F;
                float x = (x01 - 0.07F) * w;
                float y = (y01 - 0.07F) * h;
                float size = base * PETAL_SIZE[i] * (0.88F + 0.18F * MathUtils.sin(time * 1.2F + PETAL_PHASE[i]));
                Color c = PALETTE[PETAL_COLOR[i]];
                tmpColor.set(c.r, c.g, c.b, blend * PETAL_ALPHA[i]);
                sb.setColor(tmpColor);
                drawCentered(sb, petalTex, x, y, size,
                        PETAL_ROT[i] + time * PETAL_ROT_SPEED[i]);
            }
        }

        // 5) 漂浮四角星火光（颜料光点）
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

        // 6) 厚涂颜料碎片
        if (dabTex != null) {
            for (int i = 0; i < DAB_COUNT; i++) {
                float x01 = (DAB_X[i] + time * DAB_SPEED[i]
                        + MathUtils.sin(time * 0.55F + DAB_PHASE[i]) * DAB_DRIFT[i]) % 1.16F;
                float y01 = (DAB_Y[i] + time * DAB_SPEED[i] * 0.42F
                        + MathUtils.cos(time * 0.48F + DAB_PHASE[i]) * DAB_DRIFT[i] * 0.7F) % 1.16F;
                if (x01 < 0.0F) x01 += 1.16F;
                if (y01 < 0.0F) y01 += 1.16F;
                float x = (x01 - 0.08F) * w;
                float yy = (y01 - 0.08F) * h;
                float dw = DAB_W[i] * scale;
                float dh = DAB_H[i] * scale;
                Color c = PALETTE[DAB_COLOR[i]];
                tmpColor.set(c.r, c.g, c.b, blend * DAB_ALPHA[i]);
                sb.setColor(tmpColor);
                drawRotatedWH(sb, dabTex, x, yy, dw, dh, DAB_ROT[i] + time * DAB_ROT_SPEED[i]);
            }
        }

        // 7) 进入狂热的星芒冲击环 + 旋转油画漩涡 + 飞溅星火 + 短暂暖金闪光
        if (burstTime >= 0.0F) {
            float t = MathUtils.clamp(burstTime / BURST_SECONDS, 0.0F, 1.0F);
            float ease = 1.0F - (1.0F - t) * (1.0F - t);
            float fade = (1.0F - t) * (1.0F - t);
            if (swirlTex != null) {
                float swirlSize = (0.45F + 1.45F * ease) * base * 1.15F;
                tmpColor.set(1.0F, 0.74F, 0.30F, fade * 0.42F);
                sb.setColor(tmpColor);
                drawCentered(sb, swirlTex, cx, cy, swirlSize, t * 120.0F);
            }
            if (burstTex != null) {
                float ringSize = (0.34F + 1.55F * ease) * base * 1.08F;
                tmpColor.set(1.0F, 0.78F, 0.36F, fade * 0.82F);
                sb.setColor(tmpColor);
                drawCentered(sb, burstTex, cx, cy, ringSize, t * 18.0F);
                float innerSize = (0.20F + 0.95F * ease) * base * 0.90F;
                tmpColor.set(1.0F, 0.88F, 0.52F, fade * 0.46F);
                sb.setColor(tmpColor);
                drawCentered(sb, burstTex, cx, cy, innerSize, -t * 26.0F + 30.0F);
            }
            if (emberTex != null && dabTex != null && starTex != null) {
                for (int i = 0; i < BURST_SPARKS; i++) {
                    float radius = (0.09F + ease * (0.52F + 0.12F * SPARK_PHASE[i]) * SPARK_SPEED[i]) * base;
                    float sx = cx + MathUtils.cos(SPARK_ANGLE[i]) * radius;
                    float sy = cy + MathUtils.sin(SPARK_ANGLE[i]) * radius * 0.72F;
                    float size = SPARK_SIZE[i] * scale * (1.12F - 0.45F * t);
                    Color c = i % 5 == 0 ? PALE_GOLD : (i % 5 == 1 ? GOLD : (i % 5 == 2 ? AMBER : (i % 5 == 3 ? CRIMSON : COBALT)));
                    tmpColor.set(c.r, c.g, c.b, fade * 0.86F);
                    sb.setColor(tmpColor);
                    int kind = i % 4;
                    if (kind == 0) {
                        drawRotatedWH(sb, dabTex, sx, sy, size * 1.9F, size * 0.78F,
                                SPARK_ANGLE[i] * MathUtils.radiansToDegrees + t * 110.0F);
                    } else if (kind == 1) {
                        drawCentered(sb, starTex, sx, sy, size * 1.7F, t * 70.0F + i * 23.0F);
                    } else {
                        drawCentered(sb, emberTex, sx, sy, size, 0.0F);
                    }
                }
            }
            if (t < 0.22F) {
                float fl = 1.0F - t / 0.22F;
                sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                tmpColor.set(1.0F, 0.86F, 0.56F, 0.16F * fl);
                sb.setColor(tmpColor);
                sb.draw(ImageMaster.WHITE_SQUARE_IMG, 0.0F, 0.0F, w, h);
            }
        }

        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawCornerSwirl(SpriteBatch sb, float cx, float cy,
                                        float size, float angle, Color color, float alpha) {
        if (alpha <= 0.002F) {
            return;
        }
        tmpColor.set(color.r, color.g, color.b, alpha);
        sb.setColor(tmpColor);
        drawRotated(sb, swirlTex, cx, cy, size, angle);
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
