package com.fangao.sts.cards.switchcards;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 《留白呼吸》：1 费 / 6 号 / 蓝。理性 6 格挡；狂热 3 格挡并切回理性（X=6）。升级 9 / 4 格挡。 */
public class BlankBreath extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("BlankBreath");

    public BlankBreath() {
        super(ID, "BlankBreath", 6, HUE_BLUE,
                1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.rationalBlock = 6;
        this.frenzyBlock = 3;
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
        VincentState.switchToRational(6);
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.rationalBlock = 9;
            this.frenzyBlock = 4;
            this.syncStateStats();
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        BlankBreath c = new BlankBreath();
        if (this.upgraded) {
            c.upgrade();
        }
        copyNumberTo(c);
        c.initializeDescription();
        return c;
    }
}
