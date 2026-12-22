package com.fangao.sts.ui;

import basemod.abstracts.CustomCard;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.characters.VincentEnums;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/**
 * 刮刀微调的「号数 +1 / -1」方向选择项，仅用于 customCombatOpen 面板。
 * 不注册进 CardLibrary，也不会进入任何牌池。
 */
public class NumberChoiceCard extends CustomCard {

    public static final String UP_ID = FangaoMod.makeID("NumberUp");
    public static final String DOWN_ID = FangaoMod.makeID("NumberDown");

    public NumberChoiceCard(boolean plus) {
        super(plus ? UP_ID : DOWN_ID,
                plus ? FangaoText.get(13, "号数 +1") : FangaoText.get(14, "号数 -1"),
                FangaoMod.makeImagePath("ui/placeholder.png"),
                0,
                plus ? FangaoText.get(15, "使所选牌的号数 +1") : FangaoText.get(16, "使所选牌的号数 -1"),
                CardType.SKILL,
                VincentEnums.VINCENT_COLOR,
                CardRarity.SPECIAL,
                CardTarget.SELF);
    }

    public static boolean isPlus(AbstractCard card) {
        return card != null && UP_ID.equals(card.cardID);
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
        return new NumberChoiceCard(UP_ID.equals(this.cardID));
    }
}
