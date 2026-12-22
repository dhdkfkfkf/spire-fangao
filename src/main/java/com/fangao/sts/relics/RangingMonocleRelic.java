package com.fangao.sts.relics;

import basemod.abstracts.CustomRelic;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.VincentEnums;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.relics.AbstractRelic;

/**
 * 测距单片镜：理性下每回合第一张未触发约数/倍数的牌，视为同时触发约数与倍数。
 * 触发逻辑在 VincentState.beforeCardPlayed 中。
 */
public class RangingMonocleRelic extends CustomRelic {

    public static final String ID = FangaoMod.makeID("RangingMonocle");

    public RangingMonocleRelic() {
        super(ID,
                ImageMaster.loadImage(FangaoMod.makeRelicPath("RangingMonocle.png")),
                ImageMaster.loadImage(FangaoMod.makeRelicPath("RangingMonocleOutline.png")),
                RelicTier.UNCOMMON,
                LandingSound.CLINK);
    }

    @Override
    public boolean canSpawn() {
        if (AbstractDungeon.player == null) {
            return true;
        }
        return AbstractDungeon.player.getCardColor() == VincentEnums.VINCENT_COLOR;
    }

    @Override
    public String getUpdatedDescription() {
        return this.DESCRIPTIONS[0];
    }

    @Override
    public AbstractRelic makeCopy() {
        return new RangingMonocleRelic();
    }
}
