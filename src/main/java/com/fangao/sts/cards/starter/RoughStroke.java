package com.fangao.sts.cards.starter;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

import java.util.ArrayList;
import java.util.List;

/**
 * 粗笔打击（红）：号数 2 / 3 / 4 / 6 四个变体。
 * 理性 6 伤害（升级 9）；狂热 12 伤害（升级 18）。
 */
public class RoughStroke extends AbstractVincentCard {

    public static final int[] NUMBERS = {2, 3, 4, 6};

    public static String idFor(int number) {
        return FangaoMod.makeID("RoughStroke" + number);
    }

    public static List<AbstractCard> createAll() {
        List<AbstractCard> cards = new ArrayList<>();
        for (int n : NUMBERS) {
            cards.add(new RoughStroke(n));
        }
        return cards;
    }

    public RoughStroke(int number) {
        super(idFor(number), "RoughStroke" + number, number, HUE_RED,
                1, CardType.ATTACK, CardRarity.BASIC, CardTarget.ENEMY);
        this.rationalDamage = 6;
        this.frenzyDamage = 12;
        this.syncStateStats();
        this.tags.add(CardTags.STRIKE);
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        dealDamage(p, m);
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        dealDamage(p, m);
    }

    private void dealDamage(AbstractPlayer p, AbstractMonster m) {
        AbstractMonster target = (m != null) ? m : AbstractDungeon.getRandomMonster();
        if (target == null) {
            return;
        }
        addToBot(new DamageAction(target,
                new DamageInfo(p, this.damage, DamageInfo.DamageType.NORMAL),
                AbstractGameAction.AttackEffect.SLASH_DIAGONAL));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.rationalDamage = 9;
            this.frenzyDamage = 18;
            this.syncStateStats();
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        RoughStroke copy = new RoughStroke(this.baseNumber);
        if (this.upgraded) {
            copy.upgrade();
        }
        copyNumberTo(copy);
        copy.initializeDescription();
        return copy;
    }
}
