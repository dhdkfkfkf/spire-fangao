package com.fangao.sts.ui;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 全谱重绘的颜色选择项（仅用于 customCombatOpen 面板，不注册进 CardLibrary）。 */
public class ColorChoiceCard extends AbstractVincentCard {

    public static final String RED_ID = FangaoMod.makeID("HueRed");
    public static final String YELLOW_ID = FangaoMod.makeID("HueYellow");
    public static final String BLUE_ID = FangaoMod.makeID("HueBlue");

    public ColorChoiceCard(int hue) {
        super(idFor(hue),
                imgFor(hue),
                FangaoText.hueName(hue),
                FangaoText.get(32, "将所选牌的色相改为：") + FangaoText.hueName(hue),
                0,
                hue,
                0,
                CardType.SKILL,
                CardRarity.SPECIAL,
                CardTarget.SELF);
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

    private static String imgFor(int hue) {
        if (hue == AbstractVincentCard.HUE_RED) {
            return "HueRed";
        }
        if (hue == AbstractVincentCard.HUE_YELLOW) {
            return "HueYellow";
        }
        return "HueBlue";
    }

    public static int hueOf(AbstractCard card) {
        if (card instanceof ColorChoiceCard) {
            return ((ColorChoiceCard) card).getHue();
        }
        return AbstractVincentCard.HUE_NONE;
    }

    @Override
    protected void refreshMetaSuffix() {
        // 选择项不追加号数 / 色相后缀，rawDescription 在构造时已给定。
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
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
        return new ColorChoiceCard(getHue());
    }
}
