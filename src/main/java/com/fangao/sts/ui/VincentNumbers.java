package com.fangao.sts.ui;

import com.badlogic.gdx.graphics.Texture;
import com.fangao.sts.FangaoMod;
import com.megacrit.cardcrawl.helpers.ImageMaster;

/** 卡面右下角用的 1–12 手绘数字贴图（Z-Image Turbo 生成，透明底）。 */
public final class VincentNumbers {

    private static final Texture[] TEXTURES = new Texture[13];

    private VincentNumbers() {
    }

    /** 主菜单初始化完成后预热 1~12 号数贴图，避免在图鉴/战斗渲染中途创建纹理。 */
    public static void preload() {
        for (int i = 1; i <= 12; i++) {
            get(i);
        }
    }

    public static Texture get(int number) {
        if (number < 1 || number > 12) {
            return null;
        }
        if (TEXTURES[number] == null) {
            try {
                Texture tex = ImageMaster.loadImage(FangaoMod.makeImagePath(
                        "cardui/numbers/" + number + ".png"));
                if (tex != null) {
                    tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                    TEXTURES[number] = tex;
                }
            } catch (Throwable ignored) {
            }
        }
        return TEXTURES[number];
    }
}
