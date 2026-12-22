package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.powers.VincentBuffPower;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** Uncommon 能力牌（5 张）。 */
public final class UncommonPowers {

    private UncommonPowers() {
    }

    /** 同心圆阵：理性每回合首次触发约数获得 4（升级 6）格挡；狂热每回合首次技能获得 2（升级 3）格挡。 */
    public static class ConcentricRings extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ConcentricRings");

        public ConcentricRings() {
            super(ID, "ConcentricRings", 9, HUE_BLUE, 1, CardType.POWER, CardRarity.UNCOMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.concentricRings = Math.max(VincentBuffs.concentricRings, this.upgraded ? 2 : 1);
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
            ConcentricRings c = new ConcentricRings();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 颜料沉淀：每次使用调色盘抽 1 张；升级后狂热每次额外抽 1（共 2 张）。 */
    public static class PigmentPrecipitation extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("PigmentPrecipitation");

        public PigmentPrecipitation() {
            super(ID, "PigmentPrecipitation", 10, HUE_YELLOW, 1, CardType.POWER, CardRarity.UNCOMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.pigmentPrecipitation = Math.max(VincentBuffs.pigmentPrecipitation, this.upgraded ? 2 : 1);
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
            PigmentPrecipitation c = new PigmentPrecipitation();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 燃点阈值：失控阈值变为 4（升级 5）；狂热每回合首次攻击额外造成 4（升级 6）伤害。 */
    public static class IgnitionThreshold extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("IgnitionThreshold");

        public IgnitionThreshold() {
            super(ID, "IgnitionThreshold", 12, HUE_RED, 1, CardType.POWER, CardRarity.UNCOMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentState.setFrenzyThreshold(this.upgraded ? 5 : 4);
            VincentBuffs.ignitionThreshold = Math.max(VincentBuffs.ignitionThreshold, this.upgraded ? 2 : 1);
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
            IgnitionThreshold c = new IgnitionThreshold();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 耗材再利用：每场战斗消耗堆首次达到 5 张时获得 1 能量与 6/3 格挡；升级 2 能量与 9/4 格挡。 */
    public static class MaterialReuse extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("MaterialReuse");

        public MaterialReuse() {
            super(ID, "MaterialReuse", 8, HUE_BLUE, 2, CardType.POWER, CardRarity.UNCOMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.materialReuse = Math.max(VincentBuffs.materialReuse, this.upgraded ? 2 : 1);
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
            MaterialReuse c = new MaterialReuse();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 逆光笔触：理性每回合首次触发约数对所有敌人造成 4（升级 6）伤害；狂热每回合首次攻击造成 6（升级 8）伤害。 */
    public static class InverseLight extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("InverseLight");

        public InverseLight() {
            super(ID, "InverseLight", 4, HUE_RED, 1, CardType.POWER, CardRarity.UNCOMMON, CardTarget.SELF);
            this.initializeDescription();
        }

        private void activate(AbstractPlayer p) {
            VincentBuffs.inverseLight = Math.max(VincentBuffs.inverseLight, this.upgraded ? 2 : 1);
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
            InverseLight c = new InverseLight();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
