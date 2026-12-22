package com.fangao.sts.cards.switchcards;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.HealAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 《留白止血》：1 费 / 6 号 / 蓝。理性 9 格挡；狂热 4 格挡、回复 3 生命并切回理性（X=6）。升级 12 / 6 格挡、回复 5。 */
public class BlankStopBleed extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("BlankStopBleed");

    public BlankStopBleed() {
        super(ID, "BlankStopBleed", 7, HUE_BLUE,
                1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
        this.rationalBlock = 9;
        this.frenzyBlock = 4;
        this.baseMagicNumber = 3;
        this.magicNumber = 3;
        this.syncStateStats();
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        addToBot(new GainBlockAction(p, p, this.block));
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        addToBot(new GainBlockAction(p, p, this.block));
        addToBot(new HealAction(p, p, this.magicNumber));
        VincentState.switchToRational(6);
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.rationalBlock = 12;
            this.frenzyBlock = 6;
            upgradeMagicNumber(2);
            this.syncStateStats();
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        BlankStopBleed c = new BlankStopBleed();
        if (this.upgraded) {
            c.upgrade();
        }
        copyNumberTo(c);
        c.initializeDescription();
        return c;
    }
}
