package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.powers.VincentBuffPower;
import com.fangao.sts.state.VincentBuffs;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** Common 能力牌（2 张）。 */
public final class CommonPowers {

    private CommonPowers() {
    }

    /** 黄金构图：理性每回合首次触发倍数获得 3（升级 5）格挡；狂热每回合首次攻击获得 2（升级 3）格挡。 */
    public static class GoldenComposition extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("GoldenComposition");

        public GoldenComposition() {
            super(ID, "GoldenComposition", 12, HUE_YELLOW, 1, CardType.POWER, CardRarity.COMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.goldenComposition = Math.max(VincentBuffs.goldenComposition, this.upgraded ? 2 : 1);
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
            GoldenComposition c = new GoldenComposition();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 画室灯火：理性回合开始若 X 为偶数抽 1（升级 2）；狂热每回合首次攻击抽 1（升级 2）。 */
    public static class StudioLamp extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("StudioLamp");

        public StudioLamp() {
            super(ID, "StudioLamp", 9, HUE_YELLOW, 1, CardType.POWER, CardRarity.COMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.studioLamp = Math.max(VincentBuffs.studioLamp, this.upgraded ? 2 : 1);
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
            StudioLamp c = new StudioLamp();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
