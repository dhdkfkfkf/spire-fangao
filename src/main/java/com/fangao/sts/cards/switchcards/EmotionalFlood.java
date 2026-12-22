package com.fangao.sts.cards.switchcards;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 《情绪决堤》：0 费 / 1 号 / 红。理性进入狂热；狂热抽 2；升级理性附带抽 1、狂热抽 3。 */
public class EmotionalFlood extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("EmotionalFlood");

    public EmotionalFlood() {
        super(ID, "EmotionalFlood", 1, HUE_RED,
                0, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        if (this.upgraded) {
            addToBot(new DrawCardAction(p, 1));
        }
        VincentState.enterFrenzy();
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        addToBot(new DrawCardAction(p, this.upgraded ? 3 : 2));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            applyUpgradeDescription();
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        EmotionalFlood c = new EmotionalFlood();
        if (this.upgraded) {
            c.upgrade();
        }
        copyNumberTo(c);
        c.initializeDescription();
        return c;
    }
}
