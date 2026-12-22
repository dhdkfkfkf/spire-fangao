package com.fangao.sts.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.state.ArtworkRewards;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.controller.CInputActionSet;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.vfx.AbstractGameEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 收录著作牌后的展示演出：
 * 暗幕淡入 → 金色光晕/星芒 → 卡牌放大登场 → 显示「已加入著作收藏」与提示 → 点击任意处或自动淡出。
 * 仅用于收录名画确认后的仪式感反馈，放在 topLevelEffects 上绘制，不遮挡结算逻辑。
 */
public class ArtworkRevealEffect extends AbstractGameEffect {

    private static final String FONT_PATH = "font/zhs/SourceHanSerifSC-Bold.otf";
    private static final String GLOW_PATH = FangaoMod.makeImagePath("ui/acquire_glow.png");
    private static final String SPARKLE_PATH = FangaoMod.makeImagePath("ui/acquire_sparkle.png");

    private static final float ENTER_SECONDS = 0.55F;
    private static final float INPUT_GUARD_SECONDS = 0.65F;
    private static final float AUTO_CLOSE_SECONDS = 4.8F;
    private static final float EXIT_SECONDS = 0.42F;
    private static final float CARD_SCALE = 1.16F;

    private static Texture glowTex;
    private static Texture sparkleTex;
    private static BitmapFont titleFont;
    private static BitmapFont bodyFont;
    private static BitmapFont hintFont;
    private static boolean assetsAttempted;

    private static final class Spark {
        float angle;
        float radius;
        float speed;
        float size;
        float phase;
        float spin;
        float offset;
    }

    private final AbstractCard card;
    private final String title;
    private final String subtitle;
    private final List<Spark> sparks = new ArrayList<>();
    private float elapsed;
    private float closeTimer = -1.0F;

    public ArtworkRevealEffect(AbstractCard card) {
        this.card = card;
        this.title = FangaoText.get(40, "收录名画");
        this.subtitle = String.format(FangaoText.get(48, "《%s》已加入著作收藏"),
                card == null ? "" : ArtworkRewards.nameOf(card.cardID));
        this.duration = 0.0F;
        this.startingDuration = 0.0F;
        ensureAssets();
        prepareCard();
        Random rng = new Random(20261222L + (card == null ? 0 : card.cardID.hashCode()));
        for (int i = 0; i < 28; i++) {
            Spark s = new Spark();
            s.angle = rng.nextFloat() * MathUtils.PI2;
            s.radius = 120.0F + rng.nextFloat() * 250.0F;
            s.speed = 0.25F + rng.nextFloat() * 0.65F;
            s.size = 10.0F + rng.nextFloat() * 22.0F;
            s.phase = rng.nextFloat() * MathUtils.PI2;
            s.spin = (rng.nextFloat() - 0.5F) * 80.0F;
            s.offset = rng.nextFloat() * 1.4F;
            sparks.add(s);
        }
        try {
            CardCrawlGame.sound.play("CARD_OBTAIN");
        } catch (Throwable ignored) {
        }
    }

    private static void ensureAssets() {
        if (assetsAttempted) {
            return;
        }
        assetsAttempted = true;
        glowTex = ImageMaster.loadImage(GLOW_PATH);
        sparkleTex = ImageMaster.loadImage(SPARKLE_PATH);
        try {
            FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                    Gdx.files.internal(FONT_PATH));
            titleFont = makeFont(generator, 72, 3.2F, new Color(0.98F, 0.86F, 0.54F, 1.0F));
            bodyFont = makeFont(generator, 34, 1.6F, new Color(0.93F, 0.90F, 0.82F, 1.0F));
            hintFont = makeFont(generator, 26, 1.2F, new Color(0.82F, 0.78F, 0.68F, 1.0F));
            generator.dispose();
        } catch (Throwable t) {
            titleFont = null;
            bodyFont = null;
            hintFont = null;
        }
    }

    private static BitmapFont makeFont(FreeTypeFontGenerator generator, int size,
                                       float border, Color color) {
        FreeTypeFontGenerator.FreeTypeFontParameter p =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size;
        p.color = color;
        p.borderWidth = border;
        p.borderColor = new Color(0.10F, 0.07F, 0.06F, 0.95F);
        p.borderStraight = false;
        p.borderGamma = 0.9F;
        p.hinting = FreeTypeFontGenerator.Hinting.Slight;
        p.kerning = true;
        p.incremental = true;
        p.characters = "";
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        return generator.generateFont(p);
    }

    private void prepareCard() {
        if (card == null) {
            return;
        }
        card.unhover();
        card.current_x = Settings.WIDTH / 2.0F;
        card.current_y = Settings.HEIGHT * 0.53F;
        card.target_x = card.current_x;
        card.target_y = card.current_y;
        card.angle = 0.0F;
        card.drawScale = 0.35F;
        card.targetDrawScale = CARD_SCALE;
        card.transparency = 1.0F;
        card.isGlowing = false;
        if (card.hb != null) {
            card.hb.hovered = false;
            card.hb.clicked = false;
            card.hb.clickStarted = false;
        }
    }

    @Override
    public void update() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1F);
        elapsed += dt;
        if (closeTimer < 0.0F) {
            boolean input = elapsed >= INPUT_GUARD_SECONDS
                    && (InputHelper.justClickedLeft
                    || CInputActionSet.select.isJustPressed()
                    || CInputActionSet.proceed.isJustPressed());
            if (input || elapsed >= AUTO_CLOSE_SECONDS) {
                closeTimer = 0.0F;
            }
        } else {
            closeTimer += dt;
            if (closeTimer >= EXIT_SECONDS) {
                isDone = true;
            }
        }
    }

    @Override
    public void render(SpriteBatch sb) {
        float exit = closeTimer < 0.0F
                ? 0.0F : MathUtils.clamp(closeTimer / EXIT_SECONDS, 0.0F, 1.0F);
        float fadeIn = MathUtils.clamp(elapsed / 0.22F, 0.0F, 1.0F);
        float alpha = fadeIn * (1.0F - exit);
        if (alpha <= 0.001F) {
            return;
        }
        float enter = MathUtils.clamp(elapsed / ENTER_SECONDS, 0.0F, 1.0F);
        float ease = Interpolation.pow3Out.apply(enter);
        float cx = Settings.WIDTH / 2.0F;
        float cy = Settings.HEIGHT * 0.53F;

        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sb.setColor(0.035F, 0.045F, 0.075F, 0.92F * alpha);
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, 0.0F, 0.0F, Settings.WIDTH, Settings.HEIGHT);

        // 暖金径向光晕
        float pulse = 0.86F + 0.14F * MathUtils.sin(elapsed * 2.6F);
        if (glowTex != null) {
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            float gs = 940.0F * Settings.scale * (0.82F + 0.18F * ease) * pulse;
            sb.setColor(1.0F, 0.90F, 0.62F, 0.70F * alpha * pulse);
            sb.draw(glowTex, cx - gs / 2.0F, cy - gs / 2.0F, gs, gs);
            // 环绕星芒
            if (sparkleTex != null) {
                for (Spark s : sparks) {
                    float t = elapsed * (0.65F + s.speed) + s.offset;
                    float ang = s.angle + t * 0.28F * s.speed;
                    float r = s.radius * Settings.scale
                            * (0.85F + 0.15F * MathUtils.sin(elapsed * 1.2F + s.phase));
                    float sx = cx + MathUtils.cos(ang) * r;
                    float sy = cy + MathUtils.sin(ang) * r * 0.72F
                            + MathUtils.sin(elapsed * 1.7F + s.phase) * 12.0F * Settings.scale;
                    float twinkle = 0.45F + 0.55F * (0.5F + 0.5F * MathUtils.sin(elapsed * 3.2F + s.phase));
                    float size = s.size * Settings.scale * (0.75F + 0.35F * twinkle);
                    sb.setColor(1.0F, 0.92F, 0.68F, 0.85F * alpha * twinkle);
                    sb.draw(sparkleTex, sx - size / 2.0F, sy - size / 2.0F,
                            size, size, 0, 0, sparkleTex.getWidth(), sparkleTex.getHeight(),
                            false, false);
                }
            }
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        // 开场金白闪光
        if (elapsed < 0.35F) {
            float fl = 1.0F - MathUtils.clamp(elapsed / 0.35F, 0.0F, 1.0F);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            sb.setColor(1.0F, 0.95F, 0.78F, 0.48F * fl * alpha);
            sb.draw(ImageMaster.WHITE_SQUARE_IMG, 0.0F, 0.0F, Settings.WIDTH, Settings.HEIGHT);
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        // 卡牌登场：放大 + 轻微浮动
        if (card != null) {
            float scale = MathUtils.lerp(0.35F, CARD_SCALE, ease);
            float bob = MathUtils.sin(elapsed * 2.0F) * 6.0F * Settings.scale;
            card.current_x = cx;
            card.current_y = cy + bob;
            card.drawScale = scale;
            card.angle = MathUtils.sin(elapsed * 1.5F) * 0.7F * (1.0F - enter * 0.6F);
            card.transparency = alpha;
            sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            card.render(sb, false);
            card.transparency = 1.0F;
            card.angle = 0.0F;
        }

        // 标题 / 副标题 / 提示
        float titleAlpha = MathUtils.clamp((elapsed - 0.15F) / 0.32F, 0.0F, 1.0F) * alpha;
        float bodyAlpha = MathUtils.clamp((elapsed - 0.38F) / 0.35F, 0.0F, 1.0F) * alpha;
        float hintAlpha = MathUtils.clamp((elapsed - 0.95F) / 0.45F, 0.0F, 1.0F)
                * 0.78F * alpha * (1.0F - exit);
        if (titleFont != null && titleAlpha > 0.001F) {
            titleFont.getData().setScale(Settings.scale);
            drawCenteredShadowed(sb, titleFont, title, cx,
                    Settings.HEIGHT * 0.865F, new Color(1, 1, 1, titleAlpha));
        }
        if (bodyFont != null && bodyAlpha > 0.001F) {
            bodyFont.getData().setScale(Settings.scale);
            drawCenteredShadowed(sb, bodyFont, subtitle, cx,
                    Settings.HEIGHT * 0.145F, new Color(1, 1, 1, bodyAlpha));
        }
        if (hintFont != null && hintAlpha > 0.001F) {
            hintFont.getData().setScale(Settings.scale);
            drawCenteredShadowed(sb, hintFont, FangaoText.get(49, "点击任意处继续"), cx,
                    Settings.HEIGHT * 0.075F, new Color(1, 1, 1, hintAlpha));
        }
        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawCenteredShadowed(SpriteBatch sb, BitmapFont font, String text,
                                             float x, float y, Color tint) {
        Color shadow = new Color(0.03F, 0.03F, 0.05F, tint.a * 0.72F);
        float off = 3.0F * Settings.scale;
        FontHelper.renderFontCentered(sb, font, text, x + off, y - off, shadow);
        FontHelper.renderFontCentered(sb, font, text, x, y, tint);
    }

    @Override
    public void dispose() {
    }
}
