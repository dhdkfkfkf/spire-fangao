package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.derived.FractalAfterimage;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.powers.VincentBuffPower;
import com.fangao.sts.state.VincentBuffs;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** Rare 能力牌（5 张）。 */
public final class RarePowers {

    private RarePowers() {
    }

    /** 无限分形：理性每次触发倍数生成 1 张分形残影（5，升级 8 伤害）；狂热每回合前 1（升级 2）次攻击生成 1 张。 */
    public static class InfiniteFractal extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("InfiniteFractal");

        public InfiniteFractal() {
            super(ID, "InfiniteFractal", 12, HUE_BLUE, 2, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
            // 与风云《创刀》一致：用原版 cardsToPreview 在长按/预览时展示会生成的构件。
            this.cardsToPreview = new FractalAfterimage(5);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.infiniteFractal = Math.max(VincentBuffs.infiniteFractal, this.upgraded ? 2 : 1);
            VincentBuffPower.apply(p, ID, this.upgraded ? 2 : 1);
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            activate(p);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            activate(p);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                applyUpgradeDescription();
                this.cardsToPreview = new FractalAfterimage(8);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            InfiniteFractal c = new InfiniteFractal();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 自画像铭刻：每次从狂热切回理性回复 5（升级 7）生命；每场战斗最多触发 2 次。 */
    public static class SelfPortraitEngraving extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("SelfPortraitEngraving");

        public SelfPortraitEngraving() {
            super(ID, "SelfPortraitEngraving", 1, HUE_YELLOW, 2, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.selfPortraitEngraving = Math.max(VincentBuffs.selfPortraitEngraving, this.upgraded ? 2 : 1);
            VincentBuffPower.apply(p, ID, this.upgraded ? 2 : 1);
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            activate(p);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            activate(p);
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
            SelfPortraitEngraving c = new SelfPortraitEngraving();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 失控共鸣：每次因狂热出牌失去生命时，对随机敌人造成 4（升级 6）伤害；狂热中翻倍为 8（升级 12）。 */
    public static class LossOfControlResonance extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("LossOfControlResonance");

        public LossOfControlResonance() {
            super(ID, "LossOfControlResonance", 5, HUE_RED, 1, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.lossResonance = Math.max(VincentBuffs.lossResonance, this.upgraded ? 2 : 1);
            VincentBuffPower.apply(p, ID, this.upgraded ? 2 : 1);
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            activate(p);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            activate(p);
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
            LossOfControlResonance c = new LossOfControlResonance();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 公理之眼：固有。理性每回合第 1 张牌（升级后前 2 张）判定视为同时满足约数与倍数；狂热每回合首次攻击额外 6（升级 9）伤害。 */
    public static class AxiomEye extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("AxiomEye");

        public AxiomEye() {
            super(ID, "AxiomEye", 6, HUE_YELLOW, 3, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
            this.isInnate = true;
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.axiomEye = Math.max(VincentBuffs.axiomEye, this.upgraded ? 2 : 1);
            VincentBuffPower.apply(p, ID, this.upgraded ? 2 : 1);
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            activate(p);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            activate(p);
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
            AxiomEye c = new AxiomEye();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 永燃画室：理性每回合首次有牌进入消耗堆获得 1 能量；狂热每回合首次攻击获得 1 能量；升级后每回合最多触发 2 次。 */
    public static class EverBurningStudio extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("EverBurningStudio");

        public EverBurningStudio() {
            super(ID, "EverBurningStudio", 3, HUE_RED, 2, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.everBurningStudio = Math.max(VincentBuffs.everBurningStudio, this.upgraded ? 2 : 1);
            VincentBuffPower.apply(p, ID, this.upgraded ? 2 : 1);
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            activate(p);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            activate(p);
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
            EverBurningStudio c = new EverBurningStudio();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
