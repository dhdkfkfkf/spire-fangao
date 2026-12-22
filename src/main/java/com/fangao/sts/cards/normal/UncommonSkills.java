package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.ExhaustToDrawPileAction;
import com.fangao.sts.actions.FoldCardsAction;
import com.fangao.sts.actions.PhaseShuffleAction;
import com.fangao.sts.actions.SetHandCardNumberAction;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.ExhaustAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.WeakPower;

/** Uncommon 技能牌（9 张；《留白止血》《双轨切换》在 switchcards 中）。 */
public final class UncommonSkills {

    private UncommonSkills() {
    }

    /** 模数重定向：0 费；理性选 1（升级至多 2）张手牌，将号数改为当前 X；狂热抽 2（升级 3）。 */
    public static class ModulusRedirect extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ModulusRedirect");

        public ModulusRedirect() {
            super(ID, "ModulusRedirect", 12, HUE_YELLOW, 0, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            int oldX = VincentState.getX();
            addToBot(new SetHandCardNumberAction(oldX, this.upgraded ? 2 : 1, this.upgraded));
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
                applyUpgradeDescription();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            ModulusRedirect c = new ModulusRedirect();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 公倍补给：理性 6（升级 9）格挡，触发倍数获得 1 能量；狂热 3（升级 4）格挡。 */
    public static class CommonSupply extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("CommonSupply");

        public CommonSupply() {
            super(ID, "CommonSupply", 6, HUE_YELLOW, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.rationalBlock = 6;
            this.frenzyBlock = 3;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            if (triggeredMultiple()) {
                addToBot(new GainEnergyAction(1));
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
                this.rationalBlock = 9;
                this.frenzyBlock = 4;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            CommonSupply c = new CommonSupply();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 裱框回收：将消耗堆最多 2（升级 3）张牌洗回抽牌堆；理性下可将其中 1 张号数改为 6。 */
    public static class FrameRecycle extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("FrameRecycle");

        public FrameRecycle() {
            super(ID, "FrameRecycle", 8, HUE_BLUE, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new ExhaustToDrawPileAction(this.magicNumber, true));
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new ExhaustToDrawPileAction(this.magicNumber, false));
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
            FrameRecycle c = new FrameRecycle();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 调色增幅：抽 2（升级 3）；本回合下一次调色盘只需投入 1 张牌。 */
    public static class TuningAmplifier extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("TuningAmplifier");

        public TuningAmplifier() {
            super(ID, "TuningAmplifier", 3, HUE_YELLOW, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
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
            addToBot(new DrawCardAction(p, this.magicNumber));
            VincentBuffs.nextPaletteSingle = true;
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
            TuningAmplifier c = new TuningAmplifier();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 对称护体：理性 12（升级 16）格挡；若 X 为偶数再获得 6（升级 8）格挡；狂热 6（升级 8）格挡。 */
    public static class SymmetricGuard extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("SymmetricGuard");

        public SymmetricGuard() {
            super(ID, "SymmetricGuard", 4, HUE_BLUE, 2, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.rationalBlock = 12;
            this.frenzyBlock = 6;
            this.baseMagicNumber = 6;
            this.magicNumber = 6;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new GainBlockAction(p, p, this.block));
            if (VincentState.getX() % 2 == 0) {
                addToBot(new GainBlockAction(p, p, this.magicNumber));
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
                this.rationalBlock = 16;
                this.frenzyBlock = 8;
                upgradeMagicNumber(2);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            SymmetricGuard c = new SymmetricGuard();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 相位洗牌：弃掉所有手牌，抽取等量（升级额外 +1）牌；理性将 X 设为 6。 */
    public static class PhaseShuffle extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("PhaseShuffle");

        public PhaseShuffle() {
            super(ID, "PhaseShuffle", 5, HUE_BLUE, 0, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new PhaseShuffleAction(this.upgraded ? 1 : 0, true));
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new PhaseShuffleAction(this.upgraded ? 1 : 0, false));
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
            PhaseShuffle c = new PhaseShuffle();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 余烬续命：消耗 1 张手牌，获得 10（升级 13）/ 狂热 5（升级 6）格挡并抽 1（升级 2）张。 */
    public static class EmberRenewal extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("EmberRenewal");

        public EmberRenewal() {
            super(ID, "EmberRenewal", 9, HUE_RED, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.rationalBlock = 10;
            this.frenzyBlock = 5;
            this.baseMagicNumber = 1;
            this.magicNumber = 1;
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
            addToBot(new ExhaustAction(p, p, 1, false));
            addToBot(new GainBlockAction(p, p, this.block));
            addToBot(new DrawCardAction(p, this.magicNumber));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalBlock = 13;
                this.frenzyBlock = 6;
                upgradeMagicNumber(1);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            EmberRenewal c = new EmberRenewal();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 网格封锁：施加 2（升级 3）层虚弱；理性若本牌触发约数或倍数再施加 1 层。 */
    public static class GridLockdown extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("GridLockdown");

        public GridLockdown() {
            super(ID, "GridLockdown", 10, HUE_BLUE, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            if (m == null) return;
            int layers = this.magicNumber;
            if (triggeredEither()) {
                layers++;
            }
            addToBot(new ApplyPowerAction(m, p, new WeakPower(m, layers, false), layers));
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            if (m == null) return;
            addToBot(new ApplyPowerAction(m, p, new WeakPower(m, this.magicNumber, false), this.magicNumber));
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
            GridLockdown c = new GridLockdown();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 画布折叠：保留 1（升级 2）张手牌；该牌下回合耗能 -1。 */
    public static class CanvasFold extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("CanvasFold");

        public CanvasFold() {
            super(ID, "CanvasFold", 2, HUE_YELLOW, 0, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
            this.baseMagicNumber = 1;
            this.magicNumber = 1;
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            addToBot(new FoldCardsAction(this.magicNumber));
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            addToBot(new FoldCardsAction(this.magicNumber));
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
            CanvasFold c = new CanvasFold();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
