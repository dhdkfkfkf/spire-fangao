package com.fangao.sts.cards.artwork;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.PutHandCardOnDrawPileTopAction;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.EndTurnAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.fangao.sts.util.RetainHint;

/** 黄蓝池：运营与攻防转换。 */
public final class YellowBluePool {

    private YellowBluePool() {
    }

    /** 《罗纳河上的星夜》：造成 20 伤害，获得 16 格挡。升级 26 伤害、20 格挡。 */
    public static class StarryNightOverRhone extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("StarryNightOverRhone");

        public StarryNightOverRhone() {
            super("StarryNightOverRhone", CardType.ATTACK, CardTarget.ENEMY);
            this.baseDamage = 20;
            this.baseBlock = 16;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            if (m != null) {
                addToBot(new DamageAction(m,
                        new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                        AbstractGameAction.AttackEffect.SLASH_VERTICAL));
            }
            addToBot(new GainBlockAction(p, p, this.block));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeDamage(6);
                upgradeBlock(4);
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            StarryNightOverRhone c = new StarryNightOverRhone();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《阿尔勒的卧室》：获得 24 格挡；保留全部手牌；结束回合。升级 32 格挡。 */
    public static class BedroomInArles extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("BedroomInArles");

        public BedroomInArles() {
            super("BedroomInArles", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 24;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            for (AbstractCard c : p.hand.group) {
                RetainHint.grant(c);
            }
            addToBot(new EndTurnAction());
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
            BedroomInArles c = new BedroomInArles();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《橄榄树》：获得 12 格挡；抽 2 张牌；将手牌中 1 张牌放回抽牌堆顶。升级 18 格挡。 */
    public static class OliveTrees extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("OliveTrees");

        public OliveTrees() {
            super("OliveTrees", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 12;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new DrawCardAction(p, 2));
            addToBot(new PutHandCardOnDrawPileTopAction());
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
            OliveTrees c = new OliveTrees();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }

    /** 《柏树》：获得 16 格挡；本回合受到的下一次攻击伤害减少 50%。升级 24 格挡，减伤 60%。 */
    public static class Cypresses extends AbstractArtworkCard {
        public static final String ID = FangaoMod.makeID("Cypresses");

        private int reducePercent = 50;

        public Cypresses() {
            super("Cypresses", CardType.SKILL, CardTarget.SELF);
            this.baseBlock = 16;
            this.initializeDescription();
        }

        @Override
        protected void applyArtworkEffect(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            VincentState.setCypress(this.reducePercent);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                upgradeBlock(8);
                this.reducePercent = 60;
                applyUpgradeDescription();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            Cypresses c = new Cypresses();
            if (this.upgraded) {
                c.upgrade();
            }
            return c;
        }
    }
}
