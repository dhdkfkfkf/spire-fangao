package com.fangao.sts.cards.artwork;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.ExhaustToHandZeroCostAction;
import com.fangao.sts.actions.ReduceHandCostAction;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.unique.RemoveDebuffsAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 蓝蓝池：防御与控制。 */
public final class BlueBluePool {

    private BlueBluePool() {
    }

    /** 《星月夜》：抽 4 张牌；手牌中所有牌本回合耗能减少 1。升级抽 5 张。 */
    public static class TheStarryNight extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("TheStarryNight");

        public TheStarryNight() {
            super("TheStarryNight", CardType.SKILL, CardTarget.SELF);
            this.baseMagicNumber = 4;
            this.magicNumber = 4;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new DrawCardAction(p, this.magicNumber));
            addToBot(new ReduceHandCostAction(1));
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
            TheStarryNight c = new TheStarryNight();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《鸢尾花》：抽 3 张牌；从消耗堆随机将 2 张牌加入手牌，本回合耗能为 0。升级抽 4 张。 */
    public static class Irises extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("Irises");

        public Irises() {
            super("Irises", CardType.SKILL, CardTarget.SELF);
            this.baseMagicNumber = 3;
            this.magicNumber = 3;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new DrawCardAction(p, this.magicNumber));
            addToBot(new ExhaustToHandZeroCostAction(2, true));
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
            Irises c = new Irises();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《盛开的杏花》：解除所有负面状态，获得 12 格挡，抽 2 张牌。升级 16 格挡，抽 3 张。 */
    public static class AlmondBlossom extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("AlmondBlossom");

        public AlmondBlossom() {
            super("AlmondBlossom", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 12;
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new RemoveDebuffsAction(p));
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new DrawCardAction(p, this.magicNumber));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeBlock(4);
                upgradeMagicNumber(1);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            AlmondBlossom c = new AlmondBlossom();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《永恒之门》：获得 20 格挡；本回合每有一张牌进入消耗堆，再获得 3 格挡。升级 24 格挡，每张 +4。 */
    public static class EternalGate extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("EternalGate");

        public EternalGate() {
            super("EternalGate", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 20;
            this.baseMagicNumber = 3;
            this.magicNumber = 3;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            VincentState.setEternalGateBlock(this.magicNumber);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeBlock(4);
                upgradeMagicNumber(1);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            EternalGate c = new EternalGate();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }
}
