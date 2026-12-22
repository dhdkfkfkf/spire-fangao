package com.fangao.sts.cards.artwork;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.HealAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.WeakPower;

/** 红蓝池：状态切换与极限操作。 */
public final class RedBluePool {

    private RedBluePool() {
    }

    /** 《自画像》：切回理性，将 X 重置为 12，抽 2 张牌。升级抽 4 张。 */
    public static class SelfPortrait extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("SelfPortrait");

        public SelfPortrait() {
            super("SelfPortrait", CardType.SKILL, CardTarget.SELF);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            VincentState.switchToRational(12);
            addToBot(new DrawCardAction(p, this.magicNumber));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeMagicNumber(2);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            SelfPortrait c = new SelfPortrait();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《包扎耳朵的自画像》：回复 8 生命；切回理性；将 X 设为 6。升级回复 12 生命。 */
    public static class SelfPortraitBandagedEar extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("SelfPortraitBandagedEar");

        public SelfPortraitBandagedEar() {
            super("SelfPortraitBandagedEar", CardType.SKILL, CardTarget.SELF);
            this.baseMagicNumber = 8;
            this.magicNumber = 8;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new HealAction(p, p, this.magicNumber));
            VincentState.switchToRational(6);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeMagicNumber(4);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            SelfPortraitBandagedEar c = new SelfPortraitBandagedEar();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《夜间露天咖啡座》：对所有敌人造成 16 伤害；抽 2 张牌；本回合下一张打出的牌耗能为 0。升级 20 伤害、抽 3。 */
    public static class CafeTerraceAtNight extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("CafeTerraceAtNight");

        public CafeTerraceAtNight() {
            super("CafeTerraceAtNight", CardType.ATTACK, CardTarget.ALL_ENEMY);
            this.baseDamage = 16;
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
            addToBot(new DrawCardAction(p, this.magicNumber));
            VincentState.setNextCardFree(true);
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
            CafeTerraceAtNight c = new CafeTerraceAtNight();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《雷雨下的麦田》：对所有敌人造成 20 伤害；施加 2 层虚弱；切回理性（X 设为 6）。升级 26 伤害、3 虚弱。 */
    public static class WheatfieldUnderThunderclouds extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("WheatfieldUnderThunderclouds");

        public WheatfieldUnderThunderclouds() {
            super("WheatfieldUnderThunderclouds", CardType.ATTACK, CardTarget.ALL_ENEMY);
            this.baseDamage = 20;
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
                            AbstractGameAction.AttackEffect.LIGHTNING));
                }
            }
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    addToBot(new ApplyPowerAction(mo, p,
                            new WeakPower(mo, this.magicNumber, false), this.magicNumber));
                }
            }
            VincentState.switchToRational(6);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeDamage(6);
                upgradeMagicNumber(1);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            WheatfieldUnderThunderclouds c = new WheatfieldUnderThunderclouds();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }
}
