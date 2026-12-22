package com.fangao.sts.relics;

import basemod.abstracts.CustomRelic;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.VincentEnums;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.relics.AbstractRelic;

/**
 * 黄房子里的黄金尺：战斗开始时将基准号数 X 设为 6；
 * 理性下每回合首次触发约数或倍数时获得 4 点格挡（在 VincentState 中结算）。
 */
public class GoldenRulerRelic extends CustomRelic {

    public static final String ID = FangaoMod.makeID("GoldenRuler");

    public GoldenRulerRelic() {
        super(ID,
                ImageMaster.loadImage(FangaoMod.makeRelicPath("GoldenRuler.png")),
                ImageMaster.loadImage(FangaoMod.makeRelicPath("GoldenRulerOutline.png")),
                RelicTier.STARTER,
                LandingSound.CLINK);
    }

    @Override
    public void atBattleStart() {
        // 战斗状态重置统一由 VincentBattleStartPatch 在 atBattleStart 之前完成。
        flash();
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
        return new GoldenRulerRelic();
    }
}
