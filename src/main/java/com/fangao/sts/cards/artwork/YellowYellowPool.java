package com.fangao.sts.cards.artwork;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.ExhaustToHandZeroCostAction;
import com.fangao.sts.actions.GainEnergyPerDeadAction;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

import java.util.ArrayList;
import java.util.List;

/** 黄黄池：资源与构筑。 */
public final class YellowYellowPool {

    private YellowYellowPool() {
    }

    /** 《麦田里的收割者》：对所有敌人造成 18 伤害；每击杀一名敌人获得 1 能量。升级 24 伤害。 */
    public static class ReaperInWheatfield extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("ReaperInWheatfield");

        public ReaperInWheatfield() {
            super("ReaperInWheatfield", CardType.ATTACK, CardTarget.ALL_ENEMY);
            this.baseDamage = 18;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            List<AbstractMonster> targets = new ArrayList<>();
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    targets.add(mo);
                    addToBot(new DamageAction(mo,
                            new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                            AbstractGameAction.AttackEffect.SLASH_DIAGONAL));
                }
            }
            if (!targets.isEmpty()) {
                addToBot(new GainEnergyPerDeadAction(targets, 1));
            }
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
            ReaperInWheatfield c = new ReaperInWheatfield();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《黄房子》：获得 24 格挡；你下一张打出的牌额外结算一次。升级 32 格挡。 */
    public static class TheYellowHouse extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("TheYellowHouse");

        public TheYellowHouse() {
            super("TheYellowHouse", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 24;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            VincentState.setNextCardDouble(true);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeBlock(8);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            TheYellowHouse c = new TheYellowHouse();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《花瓶中的十二朵向日葵》：获得 2 能量，抽 2 张牌。升级抽 3 张。 */
    public static class SunflowersInVase extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("SunflowersInVase");

        public SunflowersInVase() {
            super("SunflowersInVase", CardType.SKILL, CardTarget.SELF);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainEnergyAction(2));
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
            SunflowersInVase c = new SunflowersInVase();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《桑树》：获得 20 格挡；从消耗堆选择 1 张牌加入手牌，本回合耗能为 0。升级 26 格挡。 */
    public static class TheMulberryTree extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("TheMulberryTree");

        public TheMulberryTree() {
            super("TheMulberryTree", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 20;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new ExhaustToHandZeroCostAction(1));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeBlock(6);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            TheMulberryTree c = new TheMulberryTree();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }
}
