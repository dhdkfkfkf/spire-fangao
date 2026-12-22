package com.fangao.sts.cards.derived;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 分形残影：由《无限分形》生成的 0 费消耗衍生牌，造成 damage 点伤害。 */
public class FractalAfterimage extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("FractalAfterimage");

    public FractalAfterimage(int damage) {
        super(ID, "FractalAfterimage", 0, HUE_NONE,
                0, CardType.ATTACK, CardRarity.SPECIAL, CardTarget.ENEMY);
        this.baseDamage = damage;
        this.exhaust = true;
        this.initializeDescription();
    }

    public FractalAfterimage() {
        this(5);
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        if (m != null) {
            addToBot(new DamageAction(m,
                    new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                    AbstractGameAction.AttackEffect.SLASH_HORIZONTAL));
        }
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        useRational(p, m);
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
        return new FractalAfterimage(this.baseDamage);
    }
}
