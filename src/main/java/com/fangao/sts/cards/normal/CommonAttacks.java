package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.DamageIfTargetBelowHalfAction;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.VulnerablePower;

/** Common 攻击牌（11 张）。 */
public final class CommonAttacks {

    private CommonAttacks() {
    }

    private static void hit(AbstractPlayer p, AbstractMonster m, int damage, AbstractGameAction.AttackEffect effect) {
        if (m != null) {
            AbstractDungeon.actionManager.addToBottom(new DamageAction(m,
                    new DamageInfo(p, damage, DamageInfo.DamageType.NORMAL), effect));
        }
    }

    /** 标尺直击：理性 7（触发倍数抽 1）；狂热 14。升级 10 / 20。 */
    public static class RulerStrike extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("RulerStrike");

        public RulerStrike() {
            super(ID, "RulerStrike", 2, HUE_RED, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 7;
            this.frenzyDamage = 14;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            if (triggeredMultiple()) {
                addToBot(new DrawCardAction(p, 1));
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
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            RulerStrike c = new RulerStrike();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 公差割裂：造成 7（升级 9）伤害并施加 2（升级 3）层易伤；狂热 14 / 18 伤害与相同易伤。 */
    public static class ToleranceCleave extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ToleranceCleave");

        public ToleranceCleave() {
            super(ID, "ToleranceCleave", 3, HUE_RED, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 7;
            this.frenzyDamage = 14;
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
            addToBot(new DamageAction(m, new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL), AbstractGameAction.AttackEffect.SLASH_HEAVY));
            addToBot(new ApplyPowerAction(m, p, new VulnerablePower(m, this.magicNumber, false), this.magicNumber));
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
            ToleranceCleave c = new ToleranceCleave();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 整除穿刺：理性 12 伤害，触发约数额外 6；狂热 24。升级 15+8 / 30。 */
    public static class DivisionPierce extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("DivisionPierce");

        public DivisionPierce() {
            super(ID, "DivisionPierce", 4, HUE_RED, 2, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 12;
            this.frenzyDamage = 24;
            this.baseMagicNumber = 6;
            this.magicNumber = 6;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_VERTICAL);
            if (triggeredDivisor()) {
                hit(p, m, this.magicNumber, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_VERTICAL);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 15;
                this.frenzyDamage = 30;
                upgradeMagicNumber(2);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            DivisionPierce c = new DivisionPierce();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 刻度连击：造成 2 次 4（升级 5）伤害；狂热 2 次 8（升级 10）。 */
    public static class TickCombo extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("TickCombo");

        public TickCombo() {
            super(ID, "TickCombo", 11, HUE_YELLOW, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 4;
            this.frenzyDamage = 8;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            useRational(p, m);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 5;
                this.frenzyDamage = 10;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            TickCombo c = new TickCombo();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 炭笔挑刺：理性 4（升级 6）；若本回合已打出攻击牌额外 3（达成 7/9）。狂热 8（升级 12），升级后若已打出攻击牌再 +6。 */
    public static class CharcoalJab extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("CharcoalJab");

        public CharcoalJab() {
            super(ID, "CharcoalJab", 1, HUE_RED, 0, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 4;
            this.frenzyDamage = 8;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            if (VincentBuffs.attacksPlayedThisTurn > 0) {
                hit(p, m, 3, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            if (this.upgraded && VincentBuffs.attacksPlayedThisTurn > 0) {
                hit(p, m, 6, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 6;
                this.frenzyDamage = 12;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            CharcoalJab c = new CharcoalJab();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 失焦重击：理性 10（升级 13）；若 X 与 5 有约数/倍数关系额外 5（升级 6）。狂热 20（升级 26）。 */
    public static class BlurredStrike extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("BlurredStrike");

        public BlurredStrike() {
            super(ID, "BlurredStrike", 5, HUE_RED, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 10;
            this.frenzyDamage = 20;
            this.baseMagicNumber = 5;
            this.magicNumber = 5;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SMASH);
            int x = VincentState.getX();
            if (x % 5 == 0 || 5 % x == 0) {
                hit(p, m, this.magicNumber, AbstractGameAction.AttackEffect.SMASH);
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
                this.rationalDamage = 13;
                this.frenzyDamage = 26;
                upgradeMagicNumber(1);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            BlurredStrike c = new BlurredStrike();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 灼烧横扫：对所有敌人造成 5（升级 7）伤害；狂热 10（升级 14）。 */
    public static class ScorchSweep extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("ScorchSweep");

        public ScorchSweep() {
            super(ID, "ScorchSweep", 7, HUE_RED, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ALL_ENEMY);
            this.rationalDamage = 5;
            this.frenzyDamage = 10;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            for (AbstractMonster mo : com.megacrit.cardcrawl.dungeons.AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    hit(p, mo, this.damage, AbstractGameAction.AttackEffect.FIRE);
                }
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            useRational(p, m);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 7;
                this.frenzyDamage = 14;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            ScorchSweep c = new ScorchSweep();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 对称斩击：理性 8（升级 10）；若本回合打出过技能牌额外 4（升级 5）。狂热 16（升级 20）。 */
    public static class SymmetricSlash extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("SymmetricSlash");

        public SymmetricSlash() {
            super(ID, "SymmetricSlash", 8, HUE_YELLOW, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 8;
            this.frenzyDamage = 16;
            this.baseMagicNumber = 4;
            this.magicNumber = 4;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
            if (VincentBuffs.skillsPlayedThisTurn > 0) {
                hit(p, m, this.magicNumber, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
            }
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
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
            SymmetricSlash c = new SymmetricSlash();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 余数补刀：理性 5（升级 7）；目标生命低于一半时额外 5（升级 7）。狂热 10（升级 14）。 */
    public static class RemainderStrike extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("RemainderStrike");

        public RemainderStrike() {
            super(ID, "RemainderStrike", 11, HUE_YELLOW, 0, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 5;
            this.frenzyDamage = 10;
            this.baseMagicNumber = 5;
            this.magicNumber = 5;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
            if (m != null) {
                addToBot(new DamageIfTargetBelowHalfAction(p, m, this.magicNumber, AbstractGameAction.AttackEffect.SLASH_HEAVY));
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
                this.rationalDamage = 7;
                this.frenzyDamage = 14;
                upgradeMagicNumber(2);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            RemainderStrike c = new RemainderStrike();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 过载突刺：理性 15（升级 20）伤害，失控计数 +1；狂热 30（升级 40）。 */
    public static class OverloadThrust extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("OverloadThrust");

        public OverloadThrust() {
            super(ID, "OverloadThrust", 9, HUE_RED, 2, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 15;
            this.frenzyDamage = 30;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
            VincentBuffs.pendingBrokenAdd += 1;
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 20;
                this.frenzyDamage = 40;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            OverloadThrust c = new OverloadThrust();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 底稿挥击：理性 9（升级 12）；下一张牌触发约数时抽 1。狂热 18（升级 24）。 */
    public static class DraftSwing extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("DraftSwing");

        public DraftSwing() {
            super(ID, "DraftSwing", 10, HUE_YELLOW, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
            this.rationalDamage = 9;
            this.frenzyDamage = 18;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            VincentBuffs.pendingNextCardDivisorDraw = true;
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
            DraftSwing c = new DraftSwing();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
