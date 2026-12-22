package com.fangao.sts.relics;

import basemod.abstracts.CustomRelic;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.VincentEnums;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.relics.AbstractRelic;

/**
 * 洗笔水罐：狂热下每回合首次消耗牌时，返还 1 点能量。
 * 触发逻辑在 EternalGateExhaustPatch 中。
 */
public class WashJarRelic extends CustomRelic {

    public static final String ID = FangaoMod.makeID("WashJar");

    public WashJarRelic() {
        super(ID,
                ImageMaster.loadImage(FangaoMod.makeRelicPath("WashJar.png")),
                ImageMaster.loadImage(FangaoMod.makeRelicPath("WashJarOutline.png")),
                RelicTier.UNCOMMON,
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
        return new WashJarRelic();
    }
}
