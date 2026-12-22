package com.fangao.sts.cards.starter;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/**
 * 黄金比例（初始攻击牌，黄）：号数 12。
 * 理性 8 伤害（升级 11）；狂热 16 伤害（升级 22）。
 */
public class GoldenRatio extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("GoldenRatio");
    private static final String IMG = "GoldenRatio";

    public GoldenRatio() {
        super(ID, IMG, 12, HUE_YELLOW,
                1, CardType.ATTACK, CardRarity.BASIC, CardTarget.ENEMY);
        this.rationalDamage = 8;
        this.frenzyDamage = 16;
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
    }

    private void dealDamage(AbstractPlayer p, AbstractMonster m) {
        AbstractMonster target = (m != null) ? m : AbstractDungeon.getRandomMonster();
        if (target == null) {
            return;
        }
        addToBot(new DamageAction(target,
                new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                AbstractGameAction.AttackEffect.SLASH_VERTICAL));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.rationalDamage = 11;
            this.frenzyDamage = 22;
            this.syncStateStats();
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        GoldenRatio copy = new GoldenRatio();
        if (this.upgraded) {
            copy.upgrade();
        }
        copyNumberTo(copy);
        copy.initializeDescription();
        return copy;
    }
}
