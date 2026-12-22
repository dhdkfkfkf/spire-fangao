package com.fangao.sts.ui;

import basemod.abstracts.CustomCard;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.characters.VincentEnums;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 全谱重绘的颜色选择项（仅用于 customCombatOpen 面板，不注册进 CardLibrary）。 */
public class ColorChoiceCard extends CustomCard {

    public static final String RED_ID = FangaoMod.makeID("HueRed");
    public static final String YELLOW_ID = FangaoMod.makeID("HueYellow");
    public static final String BLUE_ID = FangaoMod.makeID("HueBlue");

    private final int hue;

    public ColorChoiceCard(int hue) {
        super(idFor(hue),
                FangaoText.hueName(hue),
                FangaoMod.makeImagePath("ui/placeholder.png"),
                0,
                FangaoText.get(32, "将所选牌的色相改为：") + FangaoText.hueName(hue),
                CardType.SKILL,
                VincentEnums.VINCENT_COLOR,
                CardRarity.SPECIAL,
                CardTarget.SELF);
        this.hue = hue;
    }

    private static String idFor(int hue) {
        if (hue == AbstractVincentCard.HUE_RED) {
            return RED_ID;
        }
        if (hue == AbstractVincentCard.HUE_YELLOW) {
            return YELLOW_ID;
        }
        return BLUE_ID;
    }

    public static int hueOf(AbstractCard card) {
        if (card instanceof ColorChoiceCard) {
            return ((ColorChoiceCard) card).hue;
        }
        return AbstractVincentCard.HUE_NONE;
    }

    @Override
    public void use(AbstractPlayer p, AbstractMonster m) {
    }

    @Override
    public boolean canUpgrade() {
        return false;
    }

    @Override
    public void upgrade() {
    }

    @Override
    public AbstractCard makeCopy() {
        return new ColorChoiceCard(this.hue);
    }
}
