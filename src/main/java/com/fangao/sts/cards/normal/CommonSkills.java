package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.SetHandCardNumberAction;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.DiscardAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.unique.RetainCardsAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** Common 技能牌（10 张；其余 5 张在 starter / switchcards 中）。 */
public final class CommonSkills {

    private CommonSkills() {
    }

    /** 网格护盾：理性 7（升级 10）格挡，触发约数抽 1；狂热 3（升级 5）格挡。 */
    public static class GridShield extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("GridShield");

        public GridShield() {
            super(ID, "GridShield", 4, HUE_BLUE, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.rationalBlock = 7;
            this.frenzyBlock = 3;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            if (triggeredDivisor()) {
                addToBot(new DrawCardAction(p, 1));
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 10;
                this.frenzyBlock = 5;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            GridShield c = new GridShield();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 基准校准：理性 6（升级 9）格挡并将 X 设为 12；狂热 3（升级 4）格挡。 */
    public static class BaseCalibration extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("BaseCalibration");

        public BaseCalibration() {
            super(ID, "BaseCalibration", 12, HUE_YELLOW, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.rationalBlock = 6;
            this.frenzyBlock = 3;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            VincentState.setX(12);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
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
            BaseCalibration c = new BaseCalibration();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 调墨取样（重设计）：抽 1（升级 2）；理性：本回合下一次理性调色盘返还 1 张被弃牌。 */
    public static class InkSample extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("InkSample");

        public InkSample() {
            super(ID, "InkSample", 2, HUE_YELLOW, 0, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.baseMagicNumber = 1;
            this.magicNumber = 1;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new DrawCardAction(p, this.magicNumber));
            VincentBuffs.inkSampleActive = true;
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
            InkSample c = new InkSample();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 洗笔缓冲：8（升级 11）/ 狂热 4（升级 5）格挡，弃 1 抽 1。 */
    public static class BrushWash extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("BrushWash");

        public BrushWash() {
            super(ID, "BrushWash", 3, HUE_BLUE, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.rationalBlock = 8;
            this.frenzyBlock = 4;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            apply(p);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            apply(p);
        }

        private void apply(AbstractPlayer p) {
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new DiscardAction(p, p, 1, false));
            addToBot(new DrawCardAction(p, 1));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 11;
                this.frenzyBlock = 5;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            BrushWash c = new BrushWash();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 投影屏障：理性 14（升级 20）格挡；狂热 7（升级 10）格挡。 */
    public static class ProjectionBarrier extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ProjectionBarrier");

        public ProjectionBarrier() {
            super(ID, "ProjectionBarrier", 8, HUE_BLUE, 2, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.rationalBlock = 14;
            this.frenzyBlock = 7;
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
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 20;
                this.frenzyBlock = 10;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            ProjectionBarrier c = new ProjectionBarrier();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 残响格挡：5（升级 7）/ 狂热 2（升级 3）格挡；若本回合有牌进入消耗堆，再获得同等格挡。 */
    public static class EchoGuard extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("EchoGuard");

        public EchoGuard() {
            super(ID, "EchoGuard", 5, HUE_BLUE, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.rationalBlock = 5;
            this.frenzyBlock = 2;
            this.rationalMagic = 5;
            this.frenzyMagic = 2;
            this.baseMagicNumber = 5;
            this.magicNumber = 5;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            apply(p);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            apply(p);
        }

        private void apply(AbstractPlayer p) {
            addToBot(new GainBlockAction(p, p, this.block));
            if (VincentBuffs.cardsExhaustedThisTurn > 0) {
                addToBot(new GainBlockAction(p, p, this.magicNumber));
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 7;
                this.frenzyBlock = 3;
                this.rationalMagic = 7;
                this.frenzyMagic = 3;
                this.baseMagicNumber = 7;
                this.magicNumber = 7;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            EchoGuard c = new EchoGuard();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 落款止损：理性 9（升级 12）格挡并清空失控计数；狂热 4（升级 6）格挡。 */
    public static class SealStopLoss extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("SealStopLoss");

        public SealStopLoss() {
            super(ID, "SealStopLoss", 10, HUE_BLUE, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.rationalBlock = 9;
            this.frenzyBlock = 4;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            VincentState.setBroken(0);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 12;
                this.frenzyBlock = 6;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            SealStopLoss c = new SealStopLoss();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 定稿屏息：保留至多 2（升级 3）张手牌。 */
    public static class FinalBreath extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("FinalBreath");

        public FinalBreath() {
            super(ID, "FinalBreath", 9, HUE_YELLOW, 0, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new RetainCardsAction(p, this.magicNumber));
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new RetainCardsAction(p, this.magicNumber));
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
            FinalBreath c = new FinalBreath();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 透视换位：抽 2（升级 3），弃 1。 */
    public static class PerspectiveSwap extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("PerspectiveSwap");

        public PerspectiveSwap() {
            super(ID, "PerspectiveSwap", 7, HUE_BLUE, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new DrawCardAction(p, this.magicNumber));
            addToBot(new DiscardAction(p, p, 1, false));
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            useRational(p, m);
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
            PerspectiveSwap c = new PerspectiveSwap();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 归零微光：理性 4（升级 7）格挡，选择手牌 1 张号数改为 1；狂热 2（升级 3）格挡。 */
    public static class ZeroReset extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ZeroReset");

        public ZeroReset() {
            super(ID, "ZeroReset", 1, HUE_BLUE, 0, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
            this.rationalBlock = 4;
            this.frenzyBlock = 2;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new SetHandCardNumberAction(1));
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 7;
                this.frenzyBlock = 3;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            ZeroReset c = new ZeroReset();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
