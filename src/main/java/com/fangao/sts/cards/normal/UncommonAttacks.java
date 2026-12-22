package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.VulnerablePower;

/** Uncommon 攻击牌（9 张；《收笔一击》在 switchcards 中）。 */
public final class UncommonAttacks {

    private UncommonAttacks() {
    }

    private static void hit(AbstractPlayer p, AbstractMonster m, int damage, AbstractGameAction.AttackEffect effect) {
        if (m != null) {
            AbstractDungeon.actionManager.addToBottom(new DamageAction(m,
                    new DamageInfo(p, damage, DamageInfo.DamageType.NORMAL), effect));
        }
    }

    /** 因数绞杀：理性 8（升级 10），触发约数再造成 4（升级 5）；狂热 16（升级 20）。 */
    public static class FactorStrangle extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("FactorStrangle");

        public FactorStrangle() {
            super(ID, "FactorStrangle", 6, HUE_RED, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 8;
            this.frenzyDamage = 16;
            this.baseMagicNumber = 4;
            this.magicNumber = 4;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            if (triggeredDivisor()) {
                hit(p, m, this.magicNumber, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 10;
                this.frenzyDamage = 20;
                upgradeMagicNumber(1);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            FactorStrangle c = new FactorStrangle();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 倍频重炮：理性 16（升级 21），触发倍数返还 1 能量；狂热 32（升级 42）。 */
    public static class FrequencyCannon extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("FrequencyCannon");

        public FrequencyCannon() {
            super(ID, "FrequencyCannon", 12, HUE_YELLOW, 2, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 16;
            this.frenzyDamage = 32;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SMASH);
            if (triggeredMultiple()) {
                addToBot(new GainEnergyAction(1));
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SMASH);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 21;
                this.frenzyDamage = 42;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            FrequencyCannon c = new FrequencyCannon();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 剖面穿心：理性 10 其中 4 无视格挡（升级 13 / 6）；狂热 20 / 8（升级 26 / 12）。 */
    public static class CrossSection extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("CrossSection");

        public CrossSection() {
            super(ID, "CrossSection", 4, HUE_RED, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 10;
            this.frenzyDamage = 20;
            this.rationalMagic = 4;
            this.frenzyMagic = 8;
            this.baseMagicNumber = 4;
            this.magicNumber = 4;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            apply(p, m);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            apply(p, m);
        }

        private void apply(AbstractPlayer p, AbstractMonster m) {
            if (m == null) {
                return;
            }
            int ignore = Math.min(this.magicNumber, this.damage);
            int normal = Math.max(0, this.damage - ignore);
            if (normal > 0) {
                addToBot(new DamageAction(m,
                        new DamageInfo(p, normal, DamageInfo.DamageType.NORMAL),
                        AbstractGameAction.AttackEffect.SLASH_VERTICAL));
            }
            if (ignore > 0) {
                addToBot(new DamageAction(m,
                        new DamageInfo(p, ignore, DamageInfo.DamageType.HP_LOSS),
                        AbstractGameAction.AttackEffect.SLASH_HORIZONTAL));
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 13;
                this.frenzyDamage = 26;
                this.rationalMagic = 6;
                this.frenzyMagic = 12;
                this.baseMagicNumber = 6;
                this.magicNumber = 6;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            CrossSection c = new CrossSection();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 素数裂隙：理性 11（升级 14）；若 X 为质数额外 5（升级 7）；狂热 22（升级 28）。 */
    public static class PrimeRift extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("PrimeRift");

        public PrimeRift() {
            super(ID, "PrimeRift", 7, HUE_RED, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 11;
            this.frenzyDamage = 22;
            this.baseMagicNumber = 5;
            this.magicNumber = 5;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            if (VincentState.isPrime(VincentState.getX())) {
                hit(p, m, this.magicNumber, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 14;
                this.frenzyDamage = 28;
                upgradeMagicNumber(2);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            PrimeRift c = new PrimeRift();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 色阶斩击：理性 7（升级 9）；手牌每种不同色相额外 2（升级 3）伤害，最多额外 6（升级 9）；狂热 14（升级 18）。 */
    public static class HueSlash extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("HueSlash");

        public HueSlash() {
            super(ID, "HueSlash", 3, HUE_YELLOW, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 7;
            this.frenzyDamage = 14;
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.syncStateStats();
            this.initializeDescription();
        }

        private int handHueKinds(AbstractPlayer p) {
            if (p == null || p.hand == null) {
                return 0;
            }
            boolean red = false;
            boolean yellow = false;
            boolean blue = false;
            for (AbstractCard c : p.hand.group) {
                if (c instanceof AbstractVincentCard) {
                    int h = ((AbstractVincentCard) c).getHue();
                    if (h == HUE_RED) red = true;
                    else if (h == HUE_YELLOW) yellow = true;
                    else if (h == HUE_BLUE) blue = true;
                }
            }
            return Math.min(3, (red ? 1 : 0) + (yellow ? 1 : 0) + (blue ? 1 : 0));
        }

        private int dynamicRationalDamage(int base) {
            if (!VincentState.isInCombat() || isFrenzy() || AbstractDungeon.player == null) {
                return base;
            }
            return base + handHueKinds(AbstractDungeon.player) * Math.max(0, this.magicNumber);
        }

        @Override
        protected void syncStateStats() {
            super.syncStateStats();
            if (this.rationalDamage >= 0) {
                boolean useFrenzy = isFrenzy() && VincentState.isInCombat();
                this.baseDamage = useFrenzy ? this.frenzyDamage : dynamicRationalDamage(this.rationalDamage);
            }
        }

        @Override
        public void update() {
            super.update();
            if (VincentState.isInCombat() && this.rationalDamage >= 0) {
                int desired = isFrenzy() ? this.frenzyDamage : dynamicRationalDamage(this.rationalDamage);
                if (this.baseDamage != desired) {
                    this.applyPowers();
                }
            }
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 9;
                this.frenzyDamage = 18;
                upgradeMagicNumber(1);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            HueSlash c = new HueSlash();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 涡流突袭：理性 13（升级 17）伤害并施加 2（升级 3）易伤；狂热 26（升级 34）与同样易伤。 */
    public static class VortexRaid extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("VortexRaid");

        public VortexRaid() {
            super(ID, "VortexRaid", 5, HUE_RED, 2, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 13;
            this.frenzyDamage = 26;
            this.baseMagicNumber = 2;
            this.magicNumber = 2;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            apply(p, m);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            apply(p, m);
        }

        private void apply(AbstractPlayer p, AbstractMonster m) {
            if (m == null) return;
            addToBot(new DamageAction(m, new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL), AbstractGameAction.AttackEffect.SMASH));
            addToBot(new ApplyPowerAction(m, p, new VulnerablePower(m, this.magicNumber, false), this.magicNumber));
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 17;
                this.frenzyDamage = 34;
                upgradeMagicNumber(1);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            VortexRaid c = new VortexRaid();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 对角线劈砍：理性 9（升级 12）；若 X 为奇数则对所有敌人造成伤害；狂热 18（升级 24）。 */
    public static class DiagonalCleave extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("DiagonalCleave");

        public DiagonalCleave() {
            super(ID, "DiagonalCleave", 8, HUE_YELLOW, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 9;
            this.frenzyDamage = 18;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            if (VincentState.getX() % 2 != 0) {
                for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                    if (mo != null && !mo.isDeadOrEscaped()) {
                        hit(p, mo, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
                    }
                }
            } else {
                hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 12;
                this.frenzyDamage = 24;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            DiagonalCleave c = new DiagonalCleave();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 残稿连刺：理性 3（升级 4）伤害 3 次，消耗堆每有 3 张牌额外 +1 段；狂热 6（升级 8）伤害 3 次。 */
    public static class ScrapFlurry extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ScrapFlurry");
        private static final int BASE_HITS = 3;

        public ScrapFlurry() {
            super(ID, "ScrapFlurry", 2, HUE_RED, 0, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 3;
            this.frenzyDamage = 6;
            this.baseMagicNumber = BASE_HITS;
            this.magicNumber = BASE_HITS;
            this.syncStateStats();
            this.initializeDescription();
        }

        private int currentHits() {
            AbstractPlayer p = AbstractDungeon.player;
            if (p == null || !VincentState.isInCombat() || VincentState.isFrenzy()) {
                return BASE_HITS;
            }
            return BASE_HITS + (p.exhaustPile.size() / 3);
        }

        private void refreshHitsDisplay() {
            int hits = currentHits();
            if (this.magicNumber != hits) {
                this.baseMagicNumber = hits;
                this.magicNumber = hits;
                this.initializeDescription();
            }
        }

        @Override
        public void update() {
            super.update();
            refreshHitsDisplay();
        }

        @Override
        public void applyPowers() {
            refreshHitsDisplay();
            super.applyPowers();
        }

        @Override
        public void calculateCardDamage(AbstractMonster mo) {
            refreshHitsDisplay();
            super.calculateCardDamage(mo);
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            int hits = BASE_HITS + (p.exhaustPile.size() / 3);
            for (int i = 0; i < hits; i++) {
                hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            for (int i = 0; i < BASE_HITS; i++) {
                hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 4;
                this.frenzyDamage = 8;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            ScrapFlurry c = new ScrapFlurry();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 断链处决：理性 18（升级 23）；失控计数至少 2 时额外 9（升级 12）；狂热 36（升级 46）。 */
    public static class ChainBreakExecution extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ChainBreakExecution");

        public ChainBreakExecution() {
            super(ID, "ChainBreakExecution", 11, HUE_RED, 2, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
            this.rationalDamage = 18;
            this.frenzyDamage = 36;
            this.baseMagicNumber = 9;
            this.magicNumber = 9;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
            if (VincentState.getBroken() >= 2) {
                hit(p, m, this.magicNumber, AbstractGameAction.AttackEffect.SLASH_HEAVY);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 23;
                this.frenzyDamage = 46;
                upgradeMagicNumber(3);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            ChainBreakExecution c = new ChainBreakExecution();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
