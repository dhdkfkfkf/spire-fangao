package com.fangao.sts.characters;

import basemod.abstracts.CustomEnergyOrb;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.ImageMaster;

/**
 * 文森特双态能量球：
 * 理性 = 深群青构图仪 + 金色十二刻度（低速几何旋转）
 * 狂热 = 朱红/铬黄梵高式旋涡厚涂（高速旋转 + 轻微脉动）
 * 两态切换时 0.85 秒交叉溶解，并播放一次加色闪光环。
 */
public class VincentEnergyOrb extends CustomEnergyOrb {

    private static final float TRANSITION_SECONDS = 0.85F;
    private static final float FLASH_SECONDS = 0.7F;

    private static final float[] RATIONAL_SPEEDS = {-14.0F, 10.0F, -18.0F, 15.0F, 22.0F};
    private static final float[] FRENZY_SPEEDS = {-42.0F, 50.0F, -66.0F, 46.0F, -84.0F};

    private final Texture[] rationalEnergy;
    private final Texture[] rationalNoEnergy;
    private final Texture rationalBaseOn;
    private final Texture rationalBaseOff;
    private final Texture[] frenzyEnergy;
    private final Texture[] frenzyNoEnergy;
    private final Texture frenzyBaseOn;
    private final Texture frenzyBaseOff;
    private final Texture transitionFlash;

    private final float[] rationalAngles = new float[5];
    private final float[] frenzyAngles = {12.0F, 48.0F, -24.0F, 64.0F, -58.0F};

    /** 0 = 理性，1 = 狂热（线性目标，渲染时 smoothstep）。 */
    private float stateBlend = 0.0F;
    private boolean lastFrenzy = false;
    private float flash = 0.0F;
    private float flashAngle = 0.0F;
    private float time = 0.0F;

    public VincentEnergyOrb() {
        super(rationalPaths(), orbPath("vfx.png"), RATIONAL_SPEEDS);
        // super 已加载理性套：energyLayers[0..4] = layer1..5，baseLayer = layer6
        this.rationalEnergy = this.energyLayers;
        this.rationalNoEnergy = this.noEnergyLayers;
        this.rationalBaseOn = this.baseLayer;
        this.rationalBaseOff = loadOrb("rational/layer6d.png", 128, 128);
        this.frenzyEnergy = loadLayerSet("frenzy", false);
        this.frenzyNoEnergy = loadLayerSet("frenzy", true);
        this.frenzyBaseOn = loadOrb("frenzy/layer6.png", 128, 128);
        this.frenzyBaseOff = loadOrb("frenzy/layer6d.png", 128, 128);
        this.transitionFlash = loadOrb("transition_flash.png", 256, 256);
    }

    private static String orbPath(String relative) {
        return FangaoMod.makeCharacterPath("mainChar/orb/" + relative);
    }

    private static String[] rationalPaths() {
        return new String[]{
                orbPath("rational/layer1.png"),
                orbPath("rational/layer2.png"),
                orbPath("rational/layer3.png"),
                orbPath("rational/layer4.png"),
                orbPath("rational/layer5.png"),
                orbPath("rational/layer6.png"),
                orbPath("rational/layer1d.png"),
                orbPath("rational/layer2d.png"),
                orbPath("rational/layer3d.png"),
                orbPath("rational/layer4d.png"),
                orbPath("rational/layer5d.png"),
        };
    }

    private static Texture loadOrb(String relative, int w, int h) {
        Texture tex = ImageMaster.loadImage(orbPath(relative));
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return tex;
    }

    private static Texture[] loadLayerSet(String state, boolean off) {
        Texture[] arr = new Texture[5];
        for (int i = 0; i < 5; i++) {
            String name = off ? ("layer" + (i + 1) + "d.png") : ("layer" + (i + 1) + ".png");
            arr[i] = loadOrb(state + "/" + name, 128, 128);
        }
        return arr;
    }

    @Override
    public void updateOrb(int energy) {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05F);
        time += dt;

        boolean frenzy = VincentState.isFrenzy();
        if (frenzy != lastFrenzy) {
            lastFrenzy = frenzy;
            flash = 1.0F;
            flashAngle = 0.0F;
        }
        float target = frenzy ? 1.0F : 0.0F;
        float step = dt / TRANSITION_SECONDS;
        if (stateBlend < target) {
            stateBlend = Math.min(target, stateBlend + step);
        } else if (stateBlend > target) {
            stateBlend = Math.max(target, stateBlend - step);
        }

        // 理性保持从容，狂热转得更快；过渡时互相让位。
        float ratMul = 1.0F - 0.25F * stateBlend;
        float frenMul = 0.45F + 0.75F * stateBlend;
        for (int i = 0; i < 5; i++) {
            rationalAngles[i] = (rationalAngles[i] + RATIONAL_SPEEDS[i] * ratMul * dt) % 360.0F;
            frenzyAngles[i] = (frenzyAngles[i] + FRENZY_SPEEDS[i] * frenMul * dt) % 360.0F;
        }

        if (flash > 0.0F) {
            flash = Math.max(0.0F, flash - dt / FLASH_SECONDS);
            flashAngle = (flashAngle + dt * 260.0F) % 360.0F;
        }
    }

    @Override
    public void renderOrb(SpriteBatch sb, boolean enabled, float x, float y) {
        float smooth = stateBlend * stateBlend * (3.0F - 2.0F * stateBlend);
        float baseScale = 1.15F * Settings.scale;
        // 狂热时轻微呼吸脉动
        float pulse = 1.0F + 0.022F * smooth * (float) Math.sin(time * 8.5F);
        float scale = baseScale * pulse;

        // 先画理性整层（不透明底），再按 smooth 把狂热整层叠上去 = 自然交叉溶解
        if (smooth < 0.998F) {
            drawState(sb, rationalEnergy, rationalNoEnergy, rationalBaseOn, rationalBaseOff,
                    rationalAngles, enabled, 1.0F, scale, x, y);
        }
        if (smooth > 0.002F) {
            drawState(sb, frenzyEnergy, frenzyNoEnergy, frenzyBaseOn, frenzyBaseOff,
                    frenzyAngles, enabled, smooth, scale, x, y);
        }

        if (flash > 0.002F) {
            float flashScale = baseScale * (0.88F + (1.0F - flash) * 0.52F);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            sb.setColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, flash));
            sb.draw(transitionFlash, x - 128.0F, y - 128.0F, 128.0F, 128.0F,
                    256.0F, 256.0F, flashScale, flashScale, flashAngle,
                    0, 0, 256, 256, false, false);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
        sb.setColor(Color.WHITE);
    }

    private void drawState(SpriteBatch sb, Texture[] energyLayers, Texture[] noEnergyLayers,
                           Texture baseOn, Texture baseOff, float[] angles,
                           boolean enabled, float alpha, float scale, float x, float y) {
        Texture[] layers = enabled ? energyLayers : noEnergyLayers;
        for (int i = 0; i < layers.length; i++) {
            drawTexture(sb, layers[i], x, y, scale, angles[i], alpha);
        }
        drawTexture(sb, enabled ? baseOn : baseOff, x, y, scale, 0.0F, alpha);
    }

    private static void drawTexture(SpriteBatch sb, Texture tex, float x, float y,
                                    float scale, float angleDeg, float alpha) {
        if (tex == null) {
            return;
        }
        sb.setColor(1.0F, 1.0F, 1.0F, alpha);
        sb.draw(tex, x - 64.0F, y - 64.0F, 64.0F, 64.0F, 128.0F, 128.0F,
                scale, scale, angleDeg, 0, 0, 128, 128, false, false);
    }
}
