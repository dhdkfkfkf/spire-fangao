package com.fangao.sts.powers;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.fangao.sts.FangaoMod;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.powers.AbstractPower;

import java.util.HashMap;
import java.util.Map;

/**
 * 文森特自己绘制的能力图标加载器。
 * AbstractPower.loadRegion 只在原版 powers.atlas 里找图，这里自行构造 AtlasRegion。
 * 图标资源位于 fangaoResources/images/powers/<iconKey>.png（128x128 RGBA）。
 */
public final class PowerIcons {

    private static final int SMALL = 48;
    private static final int LARGE = 128;

    private static final Map<String, Texture> CACHE = new HashMap<>();

    private PowerIcons() {
    }

    public static void apply(AbstractPower power, String key) {
        Texture texture = texture(key);
        if (texture == null) {
            return;
        }
        power.region48 = region(texture, SMALL);
        power.region128 = region(texture, LARGE);
    }

    private static Texture texture(String key) {
        Texture cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Texture loaded = ImageMaster.loadImage(FangaoMod.makeImagePath("powers/" + key + ".png"));
        if (loaded != null) {
            CACHE.put(key, loaded);
        }
        return loaded;
    }

    private static TextureAtlas.AtlasRegion region(Texture texture, int size) {
        TextureAtlas.AtlasRegion region =
                new TextureAtlas.AtlasRegion(texture, 0, 0, texture.getWidth(), texture.getHeight());
        region.packedWidth = size;
        region.packedHeight = size;
        region.originalWidth = size;
        region.originalHeight = size;
        return region;
    }
}
