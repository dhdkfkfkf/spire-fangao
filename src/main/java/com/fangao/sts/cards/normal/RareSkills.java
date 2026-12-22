package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.RecolorAction;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.EndTurnAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

import java.util.ArrayList;

/** Rare 技能牌（5 张）。 */
public final class RareSkills {

    private RareSkills() {
    }

    /** 全谱重绘：0 费 12 号。抽 1（升级 2）；理性改抽牌堆顶 3（升级 5）张牌色相；狂热改手牌至多 3（升级 5）张牌色相。 */
    public static class FullSpectrumRepaint extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("FullSpectrumRepaint");

        public FullSpectrumRepaint() {
            super(ID, "FullSpectrumRepaint", 11, HUE_YELLOW, 0, CardType.SKILL, CardRarity.RARE, CardTarget.SELF);
            this.baseMagicNumber = 1;
            this.magicNumber = 1;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            boolean fr = this.isFrenzy();
            addToBot(new DrawCardAction(p, this.magicNumber));
            addToBot(new RecolorAction(this.upgraded ? 5 : 3, fr));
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
                applyUpgradeDescription();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            FullSpectrumRepaint c = new FullSpectrumRepaint();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 时间留白：2 费 6 号。理性 18（升级 24）格挡；狂热 9（升级 12）格挡，切回理性并结束回合。 */
    public static class TimeWhitespace extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("TimeWhitespace");

        public TimeWhitespace() {
            super(ID, "TimeWhitespace", 6, HUE_BLUE, 2, CardType.SKILL, CardRarity.RARE, CardTarget.SELF);
            this.rationalBlock = 18;
            this.frenzyBlock = 9;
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
            VincentState.switchToRational(6);
            addToBot(new EndTurnAction());
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 24;
                this.frenzyBlock = 12;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            TimeWhitespace c = new TimeWhitespace();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 万象归零：1 费 1 号。将消耗堆所有牌洗回抽牌堆；本场战斗移除此牌（purge）。升级：理性额外 5 格挡，狂热 2 格挡。 */
    public static class MyriadReset extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("MyriadReset");

        public MyriadReset() {
            super(ID, "MyriadReset", 1, HUE_BLUE, 1, CardType.SKILL, CardRarity.RARE, CardTarget.SELF);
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
            ArrayList<AbstractCard> exhaust = new ArrayList<>(p.exhaustPile.group);
            for (AbstractCard c : exhaust) {
                p.exhaustPile.group.remove(c);
                p.drawPile.addToRandomSpot(c);
            }
            p.drawPile.shuffle();
            if (this.upgraded) {
                int block = this.isFrenzy() ? 2 : 5;
                addToBot(new GainBlockAction(p, p, block));
            }
            this.purgeOnUse = true;
            this.exhaust = true;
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
            MyriadReset c = new MyriadReset();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 疯狂共振：0 费 11 号。进入狂热（若已在狂热不重复切换），抽 3（升级 4）张；本回合下一次狂热出牌不扣生命。 */
    public static class CrazyResonance extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("CrazyResonance");

        public CrazyResonance() {
            super(ID, "CrazyResonance", 11, HUE_RED, 0, CardType.SKILL, CardRarity.RARE, CardTarget.SELF);
            this.baseMagicNumber = 3;
            this.magicNumber = 3;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new DrawCardAction(p, this.magicNumber));
            VincentBuffs.skipNextFrenzyHpCost = true;
            VincentState.enterFrenzy();
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new DrawCardAction(p, this.magicNumber));
            VincentBuffs.skipNextFrenzyHpCost = true;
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
            CrazyResonance c = new CrazyResonance();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 几何圣殿：2 费 8 号。理性 16（升级 22）格挡；狂热 8（升级 11）格挡；本回合免疫减益。 */
    public static class GeometrySanctuary extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("GeometrySanctuary");

        public GeometrySanctuary() {
            super(ID, "GeometrySanctuary", 8, HUE_YELLOW, 2, CardType.SKILL, CardRarity.RARE, CardTarget.SELF);
            this.rationalBlock = 16;
            this.frenzyBlock = 8;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            VincentBuffs.debuffImmuneThisTurn = true;
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            VincentBuffs.debuffImmuneThisTurn = true;
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 22;
                this.frenzyBlock = 11;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            GeometrySanctuary c = new GeometrySanctuary();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
