package com.fangao.sts.cards.normal;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.VulnerablePower;

import java.util.ArrayList;
import java.util.List;

/** Rare 攻击牌（6 张）。 */
public final class RareAttacks {

    private RareAttacks() {
    }

    private static void hit(AbstractPlayer p, AbstractMonster m, int damage, AbstractGameAction.AttackEffect effect) {
        if (m != null) {
            AbstractDungeon.actionManager.addToBottom(new DamageAction(m,
                    new DamageInfo(p, damage, DamageInfo.DamageType.NORMAL), effect));
        }
    }

    /** 星月终章斩：3 费 12 号。理性 24（升级 32）；若本回合同时触发过约数和倍数，改为对所有敌人生效。狂热 48（升级 64）。 */
    public static class StarMoonFinale extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("StarMoonFinale");

        public StarMoonFinale() {
            super(ID, "StarMoonFinale", 12, HUE_RED, 3, CardType.ATTACK, CardRarity.RARE, CardTarget.ENEMY);
            this.rationalDamage = 24;
            this.frenzyDamage = 48;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            if (VincentBuffs.triggeredDivisorThisTurn && VincentBuffs.triggeredMultipleThisTurn) {
                for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                    if (mo != null && !mo.isDeadOrEscaped()) {
                        hit(p, mo, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
                    }
                }
            } else {
                hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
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
                this.rationalDamage = 32;
                this.frenzyDamage = 64;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            StarMoonFinale c = new StarMoonFinale();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 超限解构：2 费 1 号。对所有敌人造成 12（升级 16）+ 消耗非 1 号牌每张 3（升级 4）；狂热 24 + 每张 6（升级 32 + 8）。 */
    public static class OverlimitDeconstruct extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("OverlimitDeconstruct");

        public OverlimitDeconstruct() {
            super(ID, "OverlimitDeconstruct", 1, HUE_RED, 2, CardType.ATTACK, CardRarity.RARE, CardTarget.ALL_ENEMY);
            this.rationalDamage = 12;
            this.frenzyDamage = 24;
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
            int bonusPer = this.upgraded
                    ? (this.isFrenzy() ? 8 : 4)
                    : (this.isFrenzy() ? 6 : 3);
            int exhausted = 0;
            List<AbstractCard> hand = new ArrayList<>(p.hand.group);
            for (AbstractCard c : hand) {
                // 出牌结算时打出的牌仍在手牌快照里；跳过自己，避免在 use 期间把自己移入消耗堆，
                // 触发原版 GameActionManager.removeFromQueue 删除正在处理的队列项，导致 cardQueue 越界。
                if (c == this) {
                    continue;
                }
                boolean isOne = c instanceof AbstractVincentCard && ((AbstractVincentCard) c).getNumber() == 1;
                if (!isOne) {
                    p.hand.moveToExhaustPile(c);
                    exhausted++;
                }
            }
            p.hand.refreshHandLayout();
            int total = this.damage + exhausted * bonusPer;
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    hit(p, mo, total, AbstractGameAction.AttackEffect.SMASH);
                }
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 16;
                this.frenzyDamage = 32;
                this.syncStateStats();
                applyUpgradeDescription();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            OverlimitDeconstruct c = new OverlimitDeconstruct();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 绝对整除：2 费 6 号。理性 18（升级 24）；本次出牌视为同时触发约数和倍数。狂热 36（升级 48）。 */
    public static class AbsoluteDivision extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("AbsoluteDivision");

        public AbsoluteDivision() {
            super(ID, "AbsoluteDivision", 6, HUE_YELLOW, 2, CardType.ATTACK, CardRarity.RARE, CardTarget.ENEMY);
            this.rationalDamage = 18;
            this.frenzyDamage = 36;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public boolean treatsAsBothTriggers() {
            return true;
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_VERTICAL);
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_VERTICAL);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 24;
                this.frenzyDamage = 48;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            AbsoluteDivision c = new AbsoluteDivision();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 献祭画卷：1 费 9 号。对随机敌人造成消耗堆牌数 ×3（升级 4）的伤害；狂热 ×6（升级 8）。 */
    public static class SacrificialScroll extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("SacrificialScroll");

        public SacrificialScroll() {
            super(ID, "SacrificialScroll", 9, HUE_RED, 1, CardType.ATTACK, CardRarity.RARE, CardTarget.ALL_ENEMY);
            this.rationalMagic = 3;
            this.frenzyMagic = 6;
            this.baseMagicNumber = 3;
            this.magicNumber = 3;
            this.baseDamage = 0;
            this.damage = 0;
            this.syncStateStats();
            this.initializeDescription();
        }

        private int formulaDamage() {
            if (!VincentState.isInCombat() || AbstractDungeon.player == null) {
                return 0;
            }
            return AbstractDungeon.player.exhaustPile.size() * Math.max(0, this.magicNumber);
        }

        private void refreshFormulaDisplay() {
            int d = formulaDamage();
            if (this.baseDamage != d || this.damage != d || this.isDamageModified) {
                this.baseDamage = d;
                this.damage = d;
                this.isDamageModified = false;
            }
        }

        @Override
        public void applyPowers() {
            super.applyPowers();
            refreshFormulaDisplay();
        }

        @Override
        public void calculateCardDamage(AbstractMonster mo) {
            super.calculateCardDamage(mo);
            refreshFormulaDisplay();
        }

        @Override
        public void update() {
            super.update();
            syncStateStats();
            refreshFormulaDisplay();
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
            List<AbstractMonster> alive = new ArrayList<>();
            for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
                if (mo != null && !mo.isDeadOrEscaped()) {
                    alive.add(mo);
                }
            }
            if (alive.isEmpty()) {
                return;
            }
            int dmg = p.exhaustPile.size() * this.magicNumber;
            AbstractMonster target = alive.get(AbstractDungeon.cardRandomRng.random(alive.size() - 1));
            if (dmg > 0) {
                hit(p, target, dmg, AbstractGameAction.AttackEffect.FIRE);
            }
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalMagic = 4;
                this.frenzyMagic = 8;
                this.baseMagicNumber = 4;
                this.magicNumber = 4;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            SacrificialScroll c = new SacrificialScroll();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 深渊漩涡：2 费 7 号。理性 15（升级 20）伤害并施加 3（升级 4）易伤；狂热 30（升级 40）与同样易伤。 */
    public static class AbyssVortex extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("AbyssVortex");

        public AbyssVortex() {
            super(ID, "AbyssVortex", 7, HUE_BLUE, 2, CardType.ATTACK, CardRarity.RARE, CardTarget.ENEMY);
            this.rationalDamage = 15;
            this.frenzyDamage = 30;
            this.baseMagicNumber = 3;
            this.magicNumber = 3;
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
                this.rationalDamage = 20;
                this.frenzyDamage = 40;
                upgradeMagicNumber(1);
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            AbyssVortex c = new AbyssVortex();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }

    /** 定稿处决：3 费 10 号。理性 28（升级 36）；打出后切回理性并清空失控计数。狂热 56（升级 72）。 */
    public static class FinalExecution extends AbstractVincentCard {
        public static final String ID = FangaoMod.makeID("FinalExecution");

        public FinalExecution() {
            super(ID, "FinalExecution", 10, HUE_YELLOW, 3, CardType.ATTACK, CardRarity.RARE, CardTarget.ENEMY);
            this.rationalDamage = 28;
            this.frenzyDamage = 56;
            this.syncStateStats();
            this.initializeDescription();
        }

        @Override
        public void useRational(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
            VincentBuffs.forceBrokenZeroAfterPlay = true;
        }

        @Override
        public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
            hit(p, m, this.damage, AbstractGameAction.AttackEffect.SLASH_HEAVY);
            VincentState.switchToRational(10);
        }

        @Override
        public void upgrade() {
            if (!this.upgraded) {
                upgradeName();
                this.rationalDamage = 36;
                this.frenzyDamage = 72;
                this.syncStateStats();
                this.initializeDescription();
            }
        }

        @Override
        public AbstractCard makeCopy() {
            FinalExecution c = new FinalExecution();
            if (this.upgraded) c.upgrade();
            copyNumberTo(c);
            return c;
        }
    }
}
