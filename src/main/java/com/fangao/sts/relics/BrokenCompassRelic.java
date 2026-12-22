package com.fangao.sts.relics;

import basemod.abstracts.CustomRelic;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.VincentEnums;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.relics.AbstractRelic;

/**
 * 断弦圆规：理性下若本回合未触发约数/倍数，下张攻击牌额外造成 3 点伤害。
 * 武装与消费逻辑在 VincentState / VincentBuffs 中统一处理（回合结束判定早于回合标记清理）。
 */
public class BrokenCompassRelic extends CustomRelic {

    public static final String ID = FangaoMod.makeID("BrokenCompass");

    public BrokenCompassRelic() {
        super(ID,
                ImageMaster.loadImage(FangaoMod.makeRelicPath("BrokenCompass.png")),
                ImageMaster.loadImage(FangaoMod.makeRelicPath("BrokenCompassOutline.png")),
                RelicTier.COMMON,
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
        return new BrokenCompassRelic();
    }
}
