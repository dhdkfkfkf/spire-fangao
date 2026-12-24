package com.fangao.sts.ui;

import basemod.interfaces.PostUpdateSubscriber;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.PaletteAction;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.state.VincentState;
import com.fangao.sts.util.FangaoAudio;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

/**
 * 战斗中的双态调和按钮（无文字，画家调色盘轮廓动画图标）：
 * 理性 = 蓝图盘 + 黄铜十二齿计算拨盘 + 两张卡进 / 一张卡出（慢速机械旋转）
 * 狂热 = 厚涂旋涡盘 + 两张染色卡融成金框小画（快速旋转 + 呼吸脉动）
 * 状态切换时 0.8 秒交叉溶解 + 斜向笔触/金框闪光；点击进入选牌。
 */
public class PaletteButton implements PostUpdateSubscriber {

    private static final float SIZE = 104.0F;
    private static final float OFFSET_X = 40.0F;
    private static final float OFFSET_Y = 300.0F;
    private static final float TRANSITION_SECONDS = 0.8F;
    private static final float FLASH_SECONDS = 0.7F;

    private static PaletteButton instance;

    private final Hitbox hb = new Hitbox(SIZE, SIZE);

    // 纹理（首次渲染时加载）
    private boolean loaded = false;
    private Texture ratBoard, ratSpin, ratFront, ratGlow;
    private Texture frenBoard, frenSpin, frenFront, frenGlow;
    private Texture flashTex;

    // 动画状态
    private float ratAngle = 0.0F;
    private float frenAngle = -20.0F;
    private float stateBlend = 0.0F;
    private boolean lastFrenzy = false;
    private float flash = 0.0F;
    private float flashAngle = 0.0F;
    private float time = 0.0F;

    private final Color tmpColor = new Color();

    public PaletteButton() {
        instance = this;
    }

    public static void renderAll(SpriteBatch sb) {
        if (instance != null) {
            instance.render(sb);
        }
    }

    private boolean isVisible() {
        if (!(AbstractDungeon.player instanceof Vincent)) {
            return false;
        }
        if (AbstractDungeon.isScreenUp || AbstractDungeon.screen != AbstractDungeon.CurrentScreen.NONE) {
            return false;
        }
        if (AbstractDungeon.player.isDead) {
            return false;
        }
        AbstractRoom room;
        try {
            room = AbstractDungeon.getCurrRoom();
        } catch (NullPointerException e) {
            // 战斗切换瞬间 currMapNode 可能为空；不要在这一帧显示按钮。
            return false;
        }
        return room != null && room.phase == AbstractRoom.RoomPhase.COMBAT;
    }

    private boolean canUseRightNow() {
        return AbstractDungeon.actionManager != null
                && AbstractDungeon.actionManager.phase == GameActionManager.Phase.WAITING_ON_USER
                && !AbstractDungeon.actionManager.turnHasEnded;
    }

    private boolean enoughMaterial() {
        return PaletteAction.countMaterials(AbstractDungeon.player, VincentState.isFrenzy())
                >= VincentState.getPaletteRequired();
    }

    private void ensureTextures() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            ratBoard = load("ui/palette/rational/board.png");
            ratSpin = load("ui/palette/rational/spin.png");
            ratFront = load("ui/palette/rational/front.png");
            ratGlow = load("ui/palette/rational/glow.png");
            frenBoard = load("ui/palette/frenzy/board.png");
            frenSpin = load("ui/palette/frenzy/spin.png");
            frenFront = load("ui/palette/frenzy/front.png");
            frenGlow = load("ui/palette/frenzy/glow.png");
            flashTex = load("ui/palette/transition_flash.png");
        } catch (Exception ignored) {
        }
    }

    private static Texture load(String rel) {
        Texture t = ImageMaster.loadImage(FangaoMod.makeImagePath(rel));
        if (t != null) {
            t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        return t;
    }

    private void updateAnimation() {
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
        float ratMul = 1.0F - 0.35F * stateBlend;
        float frenMul = 0.45F + 0.75F * stateBlend;
        ratAngle = (ratAngle + 16.0F * ratMul * dt) % 360.0F;
        frenAngle = (frenAngle - 92.0F * frenMul * dt) % 360.0F;
        if (flash > 0.0F) {
            flash = Math.max(0.0F, flash - dt / FLASH_SECONDS);
            flashAngle = (flashAngle + dt * 120.0F) % 360.0F;
        }
    }

    @Override
    public void receivePostUpdate() {
        updateAnimation();
        if (!isVisible()) {
            hb.hovered = false;
            hb.clickStarted = false;
            hb.clicked = false;
            return;
        }

        hb.width = SIZE * Settings.scale;
        hb.height = SIZE * Settings.scale;
        hb.move(OFFSET_X * Settings.scale + SIZE * Settings.scale / 2.0F,
                OFFSET_Y * Settings.scale + SIZE * Settings.scale / 2.0F);
        hb.update();

        if (hb.hovered && InputHelper.justClickedLeft) {
            hb.clickStarted = true;
        }
        if (hb.clicked) {
            hb.clicked = false;
            FangaoAudio.play(FangaoAudio.PALETTE_CLICK);
            if (!canUseRightNow()) {
                FangaoToast.show(FangaoText.get(10, "现在不是你的回合"));
            } else if (!enoughMaterial()) {
                FangaoToast.show(String.format(
                        FangaoText.get(9, "手牌不足，至少需要 %d 张牌"), VincentState.getPaletteRequired()));
            } else {
                AbstractDungeon.actionManager.addToBottom(new PaletteAction(VincentState.getPaletteRequired()));
            }
        }
    }

    private void render(SpriteBatch sb) {
        if (!isVisible()) {
            return;
        }
        ensureTextures();
        if (ratBoard == null) {
            return;
        }
        boolean usable = canUseRightNow() && enoughMaterial();
        float smooth = stateBlend * stateBlend * (3.0F - 2.0F * stateBlend);
        float pulse = 1.0F + 0.02F * smooth * (float) Math.sin(time * 8.5F);
        float hoverScale = (hb.hovered && usable) ? 1.06F : 1.0F;
        float size = SIZE * Settings.scale * pulse * hoverScale;
        float cx = OFFSET_X * Settings.scale + SIZE * Settings.scale / 2.0F;
        float cy = OFFSET_Y * Settings.scale + SIZE * Settings.scale / 2.0F;
        float dim = usable ? 1.0F : 0.62F;
        float alphaBase = usable ? 1.0F : 0.72F;

        sb.setColor(Color.WHITE);
        if (smooth < 0.998F) {
            drawStack(sb, ratBoard, ratSpin, ratFront, ratGlow, ratAngle,
                    1.0F, dim, alphaBase, usable, cx, cy, size, false);
        }
        if (smooth > 0.002F) {
            drawStack(sb, frenBoard, frenSpin, frenFront, frenGlow, frenAngle,
                    smooth, dim, alphaBase, usable, cx, cy, size, true);
        }
        if (flash > 0.002F && flashTex != null) {
            float fsize = size * (0.90F + (1.0F - flash) * 0.45F);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            tint(sb, 1.0F, 1.0F, 1.0F, Math.min(1.0F, flash * 0.95F));
            drawTex(sb, flashTex, cx, cy, fsize, flashAngle);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
        sb.setColor(Color.WHITE);
    }

    private void drawStack(SpriteBatch sb, Texture board, Texture spin, Texture front, Texture glow,
                           float angle, float stateAlpha, float dim, float baseAlpha, boolean usable,
                           float cx, float cy, float size, boolean frenzy) {
        float alpha = stateAlpha * baseAlpha;
        tint(sb, dim, dim, dim, alpha);
        drawTex(sb, board, cx, cy, size, 0.0F);
        tint(sb, dim, dim, dim, alpha);
        drawTex(sb, spin, cx, cy, size, angle);
        // 卡牌与结果元素保持清晰
        float fd = Math.min(1.0F, dim + 0.08F);
        tint(sb, fd, fd, fd, alpha);
        drawTex(sb, front, cx, cy, size, 0.0F);
        // 呼吸光晕（加色混合）
        if (glow != null && usable) {
            float pulse = frenzy
                    ? (0.52F + 0.28F * (float) Math.sin(time * 6.5F))
                    : (0.42F + 0.24F * (float) Math.sin(time * 2.4F));
            float ga = Math.max(0.0F, pulse) * alpha;
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            tint(sb, 1.0F, 1.0F, 1.0F, ga);
            drawTex(sb, glow, cx, cy, size, 0.0F);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    private void tint(SpriteBatch sb, float r, float g, float b, float a) {
        tmpColor.set(r, g, b, a);
        sb.setColor(tmpColor);
    }

    private static void drawTex(SpriteBatch sb, Texture tex, float cx, float cy,
                                float size, float angleDeg) {
        if (tex == null) {
            return;
        }
        float half = size / 2.0F;
        sb.draw(tex, cx - half, cy - half, half, half, size, size,
                1.0F, 1.0F, angleDeg, 0, 0, 256, 256, false, false);
    }
}
