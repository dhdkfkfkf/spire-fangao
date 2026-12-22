package com.fangao.sts.cards.switchcards;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 《收笔一击》：1 费 / 1 号 / 黄。理性 6 伤害；狂热 12 伤害并切回理性（X=1）。升级 8 / 16。 */
public class FinishingBlow extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("FinishingBlow");

    public FinishingBlow() {
        super(ID, "FinishingBlow", 1, HUE_YELLOW,
                1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.rationalDamage = 6;
        this.frenzyDamage = 12;
        this.syncStateStats();
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        dealDamage(p, m);
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        dealDamage(p, m);
        VincentState.switchToRational(1);
    }

    private void dealDamage(AbstractPlayer p, AbstractMonster m) {
        if (m != null) {
            addToBot(new DamageAction(m,
                    new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                    AbstractGameAction.AttackEffect.SLASH_HEAVY));
        }
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.rationalDamage = 8;
            this.frenzyDamage = 16;
            this.syncStateStats();
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        FinishingBlow c = new FinishingBlow();
        if (this.upgraded) {
            c.upgrade();
        }
        copyNumberTo(c);
        c.initializeDescription();
        return c;
    }
}
