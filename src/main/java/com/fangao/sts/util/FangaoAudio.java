package com.fangao.sts.util;

import basemod.BaseMod;
import com.badlogic.gdx.Gdx;
import com.fangao.sts.FangaoMod;
import com.megacrit.cardcrawl.core.CardCrawlGame;

/** 梵高专属战斗短音效的注册与播放。 */
public final class FangaoAudio {

    public static final String ENTER_FRENZY = "FangaoEnterFrenzy";
    public static final String SWITCH_RATIONAL = "FangaoSwitchRational";
    public static final String PALETTE_CLICK = "FangaoPaletteClick";
    public static final String PALETTE_CONFIRM = "FangaoPaletteConfirm";

    private FangaoAudio() {
    }

    public static void registerAll() {
        register(ENTER_FRENZY, "audio/sfx/enter_frenzy.ogg");
        register(SWITCH_RATIONAL, "audio/sfx/switch_rational.ogg");
        register(PALETTE_CLICK, "audio/sfx/palette_click.ogg");
        register(PALETTE_CONFIRM, "audio/sfx/palette_confirm.ogg");
    }

    private static void register(String key, String relPath) {
        try {
            String path = FangaoMod.makePath(relPath);
            if (Gdx.files != null && Gdx.files.internal(path).exists()) {
                BaseMod.addAudio(key, path);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void play(String key) {
        if (CardCrawlGame.sound == null) {
            return;
        }
        try {
            CardCrawlGame.sound.play(key);
        } catch (Throwable ignored) {
        }
    }
}
