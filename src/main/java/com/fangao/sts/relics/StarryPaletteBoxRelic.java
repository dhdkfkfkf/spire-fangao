package com.fangao.sts.relics;

import basemod.abstracts.CustomRelic;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.VincentEnums;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.actions.common.RelicAboveCreatureAction;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.relics.AbstractRelic;

/**
 * 星空调色盒：每回合额外获得 1 点能量；狂热下调色盘只需投入 1 张牌（按该牌色相进入同色池）。
 * 调色盘本身无使用次数限制，能量逻辑在此，投入数量逻辑在 VincentState.getPaletteRequired()。
 */
public class StarryPaletteBoxRelic extends CustomRelic {

    public static final String ID = FangaoMod.makeID("StarryPaletteBox");

    public StarryPaletteBoxRelic() {
        super(ID,
                ImageMaster.loadImage(FangaoMod.makeRelicPath("StarryPaletteBox.png")),
                ImageMaster.loadImage(FangaoMod.makeRelicPath("StarryPaletteBoxOutline.png")),
                RelicTier.BOSS,
                LandingSound.CLINK);
    }

    @Override
    public void atTurnStart() {
        flash();
        addToBot(new RelicAboveCreatureAction(AbstractDungeon.player, this));
        addToBot(new GainEnergyAction(1));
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
        return new StarryPaletteBoxRelic();
    }
}
