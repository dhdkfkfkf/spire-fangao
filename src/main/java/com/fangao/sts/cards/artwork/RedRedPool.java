package com.fangao.sts.cards.artwork;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.DamageIfTargetBelowHalfAction;
import com.fangao.sts.actions.GainEnergyIfDeadAction;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;

/** 红红池：攻击与毁灭。 */
public final class RedRedPool {

    private RedRedPool() {
    }

    /** 《向日葵》：对所有敌人造成 24 伤害，施加 2 层易伤。升级 32 伤害 + 3 易伤。 */
    public static class Sunflowers extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("Sunflowers");

        public Sunflowers() {
            super("Sunflowers", CardType.ATTACK, CardTarget.ALL_ENEMY);
            this.baseDamage = 24;
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    addToBot(new DamageAction(mo,
                            new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                            AbstractGameAction.AttackEffect.FIRE));
                }
            }
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    addToBot(new ApplyPowerAction(mo, p,
                            new VulnerablePower(mo, this.magicNumber, false), this.magicNumber));
                }
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeDamage(8);
                upgradeMagicNumber(1);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            Sunflowers c = new Sunflowers();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《麦田群鸦》：对生命值最低的敌人造成 36 伤害；击杀时获得 2 能量。升级 48 伤害。 */
    public static class WheatfieldWithCrows extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("WheatfieldWithCrows");

        public WheatfieldWithCrows() {
            super("WheatfieldWithCrows", CardType.ATTACK, CardTarget.ENEMY);
            this.baseDamage = 36;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            AbstractMonster lowest = null;
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo == null || mo.isDeadOrEscaped()) {
                    continue;
                }
                if (lowest == null || mo.currentHealth < lowest.currentHealth) {
                    lowest = mo;
                }
            }
            if (lowest == null) {
                return;
            }
            addToBot(new DamageAction(lowest,
                    new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                    AbstractGameAction.AttackEffect.SLASH_HEAVY));
            addToBot(new GainEnergyIfDeadAction(lowest, 2));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeDamage(12);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            WheatfieldWithCrows c = new WheatfieldWithCrows();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《播种者》：对所有敌人造成 14 伤害，施加 2 层虚弱。升级 18 伤害 + 3 虚弱。 */
    public static class TheSower extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("TheSower");

        public TheSower() {
            super("TheSower", CardType.ATTACK, CardTarget.ALL_ENEMY);
            this.baseDamage = 14;
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    addToBot(new DamageAction(mo,
                            new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                            AbstractGameAction.AttackEffect.SMASH));
                }
            }
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    addToBot(new ApplyPowerAction(mo, p,
                            new WeakPower(mo, this.magicNumber, false), this.magicNumber));
                }
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeDamage(4);
                upgradeMagicNumber(1);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            TheSower c = new TheSower();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《叼着香烟的骷髅》：造成 20 伤害；若目标生命低于一半，再造成 20 伤害。升级 26 + 26。 */
    public static class SkullWithCigarette extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("SkullWithCigarette");

        public SkullWithCigarette() {
            super("SkullWithCigarette", CardType.ATTACK, CardTarget.ENEMY);
            this.baseDamage = 20;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            if (m == null) {
                return;
            }
            addToBot(new DamageAction(m,
                    new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                    AbstractGameAction.AttackEffect.SLASH_HEAVY));
            addToBot(new DamageIfTargetBelowHalfAction(p, m, this.damage,
                    AbstractGameAction.AttackEffect.SLASH_HEAVY));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeDamage(6);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            SkullWithCigarette c = new SkullWithCigarette();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }
}
