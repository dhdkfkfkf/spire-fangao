package com.fangao.sts.cards.starter;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.actions.TuneCardNumberAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/**
 * 刮刀微调（初始技能，黄）：号数 1。
 * 理性：抽 1 张；选择手牌 1 张，使其号数 +1 或 -1。
 * 狂热：抽 1 张。
 * 升级：抽牌数 +1。
 *
 * <p>M1 先接通抽牌与状态/能量管线；改号选择 UI 在 M2 接入 HandCardSelectScreen。</p>
 */
public class SpatulaTuning extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("SpatulaTuning");
    private static final String IMG = "SpatulaTuning";

    public SpatulaTuning() {
        super(ID, IMG, 1, HUE_YELLOW,
                0, CardType.SKILL, CardRarity.BASIC, CardTarget.SELF);
        this.baseMagicNumber = 1;
        this.magicNumber = 1;
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        addToBot(new DrawCardAction(p, this.magicNumber));
        // 刮刀微调：先选要改号的手牌，再选择 +1 / -1。
        addToBot(new TuneCardNumberAction(1, false, true));
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        addToBot(new DrawCardAction(p, this.magicNumber));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(1);
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        SpatulaTuning copy = new SpatulaTuning();
        if (this.upgraded) {
            copy.upgrade();
        }
        copyNumberTo(copy);
        copy.initializeDescription();
        return copy;
    }
}
