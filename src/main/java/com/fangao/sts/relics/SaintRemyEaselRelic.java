package com.fangao.sts.relics;

import basemod.abstracts.CustomRelic;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.VincentEnums;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.relics.AbstractRelic;

/**
 * 圣雷米画架：每次从狂热切回理性时，回复 4 点生命并抽 1 张牌。
 * 触发逻辑在 VincentState.switchToRational() 中统一排序。
 */
public class SaintRemyEaselRelic extends CustomRelic {

    public static final String ID = FangaoMod.makeID("SaintRemyEasel");

    public SaintRemyEaselRelic() {
        super(ID,
                ImageMaster.loadImage(FangaoMod.makeRelicPath("SaintRemyEasel.png")),
                ImageMaster.loadImage(FangaoMod.makeRelicPath("SaintRemyEaselOutline.png")),
                RelicTier.RARE,
                LandingSound.FLAT);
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
        return new SaintRemyEaselRelic();
    }
}
