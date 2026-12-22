package com.fangao.sts.cutscene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.Vincent;
import com.megacrit.cardcrawl.core.GameCursor;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.cutscenes.Cutscene;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.controller.CInputActionSet;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.screens.VictoryScreen;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Locale;

/**
 * 文森特·梵高心脏结局的通关视频播放器。
 *
 * <p>游戏本身没有视频解码能力，所以视频被预处理成 24fps 的 JPEG 帧序列 + OGG 音频。
 * 这里在 {@link Cutscene} 的生命周期上接管播放：按真实时间推进帧号、只保留当前帧纹理，
 * 播完（或点击跳过）后淡出到黑场并打开原版 {@link VictoryScreen}，由
 * {@link VincentVictoryPoem} 接着做文案淡入淡出。
 *
 * <p>缺少视频资源时 {@link #shouldOverride(Cutscene)} 返回 false，自动回退到
 * {@code Vincent.getCutsceneBg()/getCutscenePanels()} 的静态分镜。
 */
public final class VincentCutscenePlayback {

    private static final Logger logger = LogManager.getLogger(VincentCutscenePlayback.class);

    private static final String FRAME_PREFIX = FangaoMod.makeImagePath("scenes/video/f_");
    private static final String FRAME_SUFFIX = ".jpg";
    private static final String AUDIO_PATH = FangaoMod.makePath("audio/victory_ending.ogg");

    /** 与 scripts/process_cutscene_video.py 的输出保持一致。 */
    private static final int FRAME_COUNT = 693;
    private static final float FPS = 24.0F;
    private static final float VIDEO_DURATION = FRAME_COUNT / FPS;
    /** 视频结束/跳过后淡出到黑场的时长。 */
    private static final float FADE_OUT_SECONDS = 0.9F;
    /** 刚进入结局后短暂锁住跳过，避免上一场战斗的点击误触。 */
    private static final float SKIP_LOCK_SECONDS = 0.7F;
    /** 长按跳过所需时间（鼠标左键 / 触摸 / 确认键）。 */
    private static final float SKIP_HOLD_SECONDS = 1.2F;
    private static final String SKIP_HINT = "长按跳过";

    private static final int PHASE_IDLE = 0;
    private static final int PHASE_VIDEO = 1;
    private static final int PHASE_FADE_OUT = 2;
    private static final int PHASE_DONE = 3;

    private static boolean assetsChecked;
    private static boolean assetsAvailable;

    private static Cutscene owner;
    /** 已播放完毕的 Cutscene：之后房间仍会每帧 render/renderAbove，必须保持静默，避免重播或盖住结算页。 */
    private static Cutscene finishedOwner;
    private static int phase = PHASE_IDLE;
    private static float elapsed;
    private static float fadeTimer;
    private static float skipHold;
    private static int frameIndex = -1;
    private static Texture frame;
    private static Music music;
    private static float musicBaseVolume;

    private VincentCutscenePlayback() {
    }

    /** 当前 Cutscene 是否应替换为梵高视频通关（仅梵高且视频资源存在时）。 */
    public static boolean shouldOverride(Cutscene cutscene) {
        if (cutscene == null || !(AbstractDungeon.player instanceof Vincent)) {
            return false;
        }
        if (!assetsChecked) {
            assetsChecked = true;
            try {
                assetsAvailable = Gdx.files != null
                        && Gdx.files.internal(FRAME_PREFIX + "0001" + FRAME_SUFFIX).exists();
            } catch (Throwable t) {
                assetsAvailable = false;
            }
            logger.info("[fangao] victory video assets available: " + assetsAvailable);
        }
        return assetsAvailable;
    }

    public static boolean isFinished(Cutscene cutscene) {
        return cutscene != null && finishedOwner == cutscene && owner == null;
    }

    /** 由 Cutscene.update 的 Prefix 调用。 */
    public static void update(Cutscene cutscene) {
        if (!shouldOverride(cutscene) || isFinished(cutscene)) {
            return;
        }
        if (owner != cutscene) {
            start(cutscene);
        }
        if (phase == PHASE_DONE) {
            return;
        }
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1F);
        if (phase == PHASE_VIDEO) {
            elapsed += dt;
            boolean holding = elapsed >= SKIP_LOCK_SECONDS
                    && (InputHelper.isMouseDown || InputHelper.touchDown
                    || CInputActionSet.select.isPressed());
            if (holding) {
                skipHold += dt;
            } else {
                skipHold = 0.0F;
            }
            if (skipHold >= SKIP_HOLD_SECONDS || elapsed >= VIDEO_DURATION) {
                phase = PHASE_FADE_OUT;
                fadeTimer = 0.0F;
                skipHold = 0.0F;
                if (elapsed < VIDEO_DURATION) {
                    // 长按跳过：保持当前帧并淡出，不再加载后续帧。
                    logger.info("[fangao] victory video skipped by hold");
                } else {
                    showFrame(FRAME_COUNT - 1);
                }
                return;
            }
            int target = (int) (elapsed * FPS);
            if (target < 0) {
                target = 0;
            } else if (target >= FRAME_COUNT) {
                target = FRAME_COUNT - 1;
            }
            showFrame(target);
            updateMusicVolume(1.0F);
        } else if (phase == PHASE_FADE_OUT) {
            fadeTimer += dt;
            float k = MathUtils.clamp(1.0F - fadeTimer / FADE_OUT_SECONDS, 0.0F, 1.0F);
            updateMusicVolume(k);
            if (fadeTimer >= FADE_OUT_SECONDS) {
                finish(cutscene);
            }
        }
    }

    /** 黑底：在 Cutscene.render 的 Prefix 里盖住房间与静态场景。 */
    public static void renderBlack(SpriteBatch sb) {
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sb.setColor(Color.BLACK);
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, 0.0F, 0.0F, Settings.WIDTH, Settings.HEIGHT);
        sb.setColor(Color.WHITE);
    }

    /** 视频帧：在 Cutscene.renderAbove 的 Prefix 里绘制，保持 16:9 比例居中。 */
    public static void renderAbove(SpriteBatch sb, Cutscene cutscene) {
        if (!shouldOverride(cutscene) || isFinished(cutscene)) {
            return;
        }
        if (owner != cutscene) {
            start(cutscene);
        }
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sb.setColor(Color.BLACK);
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, 0.0F, 0.0F, Settings.WIDTH, Settings.HEIGHT);

        float alpha = 1.0F;
        if (phase == PHASE_FADE_OUT) {
            alpha = MathUtils.clamp(1.0F - fadeTimer / FADE_OUT_SECONDS, 0.0F, 1.0F);
        } else if (phase == PHASE_DONE) {
            alpha = 0.0F;
        }
        Texture tex = frame;
        if (tex != null && alpha > 0.001F) {
            float vw = Settings.WIDTH;
            float vh = Settings.HEIGHT;
            float texAspect = (float) tex.getWidth() / (float) tex.getHeight();
            float screenAspect = vw / vh;
            float dw;
            float dh;
            if (screenAspect > texAspect) {
                dh = vh;
                dw = vh * texAspect;
            } else {
                dw = vw;
                dh = vw / texAspect;
            }
            float x = (vw - dw) * 0.5F;
            float y = (vh - dh) * 0.5F;
            sb.setColor(1.0F, 1.0F, 1.0F, alpha);
            sb.draw(tex, x, y, dw, dh);
        }
        renderSkipIndicator(sb);
        sb.setColor(Color.WHITE);
        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** 长按时的轻量提示：右下角「长按跳过」+ 进度条，不常驻、不干扰画面。 */
    private static void renderSkipIndicator(SpriteBatch sb) {
        if (phase != PHASE_VIDEO || skipHold <= 0.001F) {
            return;
        }
        float scale = Settings.scale > 0.0F ? Settings.scale : 1.0F;
        float hintAlpha = MathUtils.clamp(skipHold / 0.18F, 0.0F, 1.0F);
        float progress = MathUtils.clamp(skipHold / SKIP_HOLD_SECONDS, 0.0F, 1.0F);
        float margin = 46.0F * scale;
        float barW = 150.0F * scale;
        float barH = Math.max(2.0F, 3.0F * scale);
        float barX = Settings.WIDTH - margin - barW;
        float barY = margin;
        float hintY = barY + 16.0F * scale;

        sb.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        FontHelper.renderFontRightAligned(sb, FontHelper.charDescFont, SKIP_HINT,
                Settings.WIDTH - margin, hintY,
                new Color(0.92F, 0.89F, 0.82F, 0.85F * hintAlpha));
        sb.setColor(1.0F, 1.0F, 1.0F, 0.18F * hintAlpha);
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, barX, barY, barW, barH);
        sb.setColor(0.92F, 0.74F, 0.30F, 0.90F * hintAlpha);
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, barX, barY, barW * progress, barH);
    }

    private static void start(Cutscene cutscene) {
        disposeResources();
        finishedOwner = null;
        owner = cutscene;
        phase = PHASE_VIDEO;
        elapsed = 0.0F;
        fadeTimer = 0.0F;
        skipHold = 0.0F;
        frameIndex = -1;
        showFrame(0);
        try {
            music = Gdx.audio.newMusic(Gdx.files.internal(AUDIO_PATH));
            music.setLooping(false);
            musicBaseVolume = MathUtils.clamp(
                    Settings.MUSIC_VOLUME * Settings.MASTER_VOLUME, 0.0F, 1.0F);
            music.setVolume(musicBaseVolume);
            music.play();
        } catch (Throwable t) {
            music = null;
            logger.warn("[fangao] victory video audio failed: " + t);
        }
    }

    private static void showFrame(int index) {
        if (index == frameIndex) {
            return;
        }
        frameIndex = index;
        Texture old = frame;
        Texture next = null;
        String path = String.format(Locale.US, "%s%04d%s", FRAME_PREFIX, index + 1, FRAME_SUFFIX);
        try {
            next = ImageMaster.loadImage(path);
            if (next != null) {
                next.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
        } catch (Throwable t) {
            next = null;
        }
        frame = next;
        if (old != null) {
            try {
                old.dispose();
            } catch (Throwable ignored) {
                // 帧纹理已由上一帧释放则忽略。
            }
        }
    }

    private static void updateMusicVolume(float multiplier) {
        if (music != null) {
            try {
                music.setVolume(MathUtils.clamp(musicBaseVolume * multiplier, 0.0F, 1.0F));
            } catch (Throwable ignored) {
                // 音频设备异常不影响画面推进。
            }
        }
    }

    private static void finish(Cutscene cutscene) {
        if (phase == PHASE_DONE) {
            return;
        }
        phase = PHASE_DONE;
        disposeResources();
        finishedOwner = cutscene;
        try {
            cutscene.dispose();
        } catch (Throwable t) {
            logger.warn("[fangao] cutscene dispose failed: " + t);
        }
        owner = null;
        openVictoryScreen();
    }

    /**
     * 不通过反射调用 Cutscene.openVictoryScreen：直接创建 VictoryScreen 并显式锁定屏幕状态。
     * 与字修的经验一致，在这种结局房间路径下，VictoryScreen 建好后 screen 仍可能被房间/场景逻辑
     * 改回 NO_INTERACT；这里先设一次，后续 {@code VincentVictoryUpdatePatch} 也会兜底按住 VICTORY。
     */
    private static void openVictoryScreen() {
        try {
            GameCursor.hidden = false;
            AbstractDungeon.victoryScreen = new VictoryScreen(null);
            AbstractDungeon.screen = AbstractDungeon.CurrentScreen.VICTORY;
            AbstractDungeon.isScreenUp = true;
            logger.info("[fangao] victory screen opened after video");
        } catch (Throwable t) {
            logger.error("[fangao] failed to open victory screen", t);
        }
    }

    private static void disposeResources() {
        if (music != null) {
            try {
                music.stop();
            } catch (Throwable ignored) {
            }
            try {
                music.dispose();
            } catch (Throwable ignored) {
            }
            music = null;
        }
        if (frame != null) {
            try {
                frame.dispose();
            } catch (Throwable ignored) {
            }
            frame = null;
        }
        frameIndex = -1;
    }

    /** 由 Cutscene.dispose 的 Postfix 调用。 */
    public static void onDispose(Cutscene cutscene) {
        if (owner == cutscene) {
            disposeResources();
            owner = null;
            if (phase != PHASE_DONE) {
                phase = PHASE_IDLE;
            }
        }
    }

    /** 退出游戏时释放全部资源并还原状态。 */
    public static void disposeAll() {
        disposeResources();
        owner = null;
        finishedOwner = null;
        phase = PHASE_IDLE;
        elapsed = 0.0F;
        fadeTimer = 0.0F;
        skipHold = 0.0F;
        assetsChecked = false;
        assetsAvailable = false;
    }
}
