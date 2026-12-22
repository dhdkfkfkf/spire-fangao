package com.fangao.sts.cards.artwork;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.ExhaustToDrawPileAction;
import com.fangao.sts.actions.HealByLastDamageAction;
import com.fangao.sts.actions.ReduceHandCardCostAction;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.unique.RetainCardsAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 红黄池：生命、续航、攻防转换。 */
public final class RedYellowPool {

    private RedYellowPool() {
    }

    /** 《夜间咖啡馆》：获得 20 格挡，保留至多 2 张手牌。升级 26 格挡，保留至多 3 张。 */
    public static class NightCafe extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("NightCafe");

        public NightCafe() {
            super("NightCafe", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 20;
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new RetainCardsAction(p, this.magicNumber));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeBlock(6);
                upgradeMagicNumber(1);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            NightCafe c = new NightCafe();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《红色葡萄园》：造成 20 伤害；回复等同于未被格挡伤害 30% 的生命，最多 8 点。升级 26 伤害，最多 10 点。 */
    public static class RedVineyard extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("RedVineyard");

        private int healCap = 8;

        public RedVineyard() {
            super("RedVineyard", CardType.ATTACK, CardTarget.ENEMY);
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
            addToBot(new HealByLastDamageAction(p, m, 0.30F, this.healCap));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeDamage(6);
                this.healCap = 10;
                applyUpgradeDescription();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            RedVineyard c = new RedVineyard();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《吃土豆的人》：从消耗堆选择 2 张牌洗回抽牌堆；获得 6 格挡。升级选 3 张、8 格挡。 */
    public static class ThePotatoEaters extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("ThePotatoEaters");

        public ThePotatoEaters() {
            super("ThePotatoEaters", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 6;
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new ExhaustToDrawPileAction(this.magicNumber));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeBlock(2);
                upgradeMagicNumber(1);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            ThePotatoEaters c = new ThePotatoEaters();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《加歇医生肖像》：抽 3 张牌；选择 1 张手牌，使其本场战斗耗能减少 1。升级抽 4 张。 */
    public static class PortraitOfDrGachet extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("PortraitOfDrGachet");

        public PortraitOfDrGachet() {
            super("PortraitOfDrGachet", CardType.SKILL, CardTarget.SELF);
            this.baseMagicNumber = 3;
            this.magicNumber = 3;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new DrawCardAction(p, this.magicNumber));
            addToBot(new ReduceHandCardCostAction());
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
            PortraitOfDrGachet c = new PortraitOfDrGachet();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }
}
