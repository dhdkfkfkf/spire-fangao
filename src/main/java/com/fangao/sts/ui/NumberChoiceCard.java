package com.fangao.sts.ui;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/**
 * 刮刀微调的「号数 +1 / -1」方向选择项，仅用于 customCombatOpen 面板。
 * 不注册进 CardLibrary，也不会进入任何牌池；使用梵高卡框与卡图风格。
 */
public class NumberChoiceCard extends AbstractVincentCard {

    public static final String UP_ID = FangaoMod.makeID("NumberUp");
    public static final String DOWN_ID = FangaoMod.makeID("NumberDown");

    public NumberChoiceCard(boolean plus) {
        super(plus ? UP_ID : DOWN_ID,
                plus ? "NumberUp" : "NumberDown",
                plus ? FangaoText.get(13, "号数 +1") : FangaoText.get(14, "号数 -1"),
                plus ? FangaoText.get(15, "使所选牌的号数 +1") : FangaoText.get(16, "使所选牌的号数 -1"),
                0,
                plus ? HUE_YELLOW : HUE_BLUE,
                0,
                CardType.SKILL,
                CardRarity.SPECIAL,
                CardTarget.SELF);
    }

    public static boolean isPlus(AbstractCard card) {
        return card != null && UP_ID.equals(card.cardID);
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
        return new NumberChoiceCard(UP_ID.equals(this.cardID));
    }
}
