package com.fangao.sts.cards.starter;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

import java.util.ArrayList;
import java.util.List;

/**
 * 素描防御（蓝）：号数 2 / 3 / 4 / 6 四个变体。
 * 理性 5 格挡（升级 8）；狂热 2 格挡（升级 4）。
 */
public class SketchDefense extends AbstractVincentCard {

    public static final int[] NUMBERS = {2, 3, 4, 6};

    public static String idFor(int number) {
        return FangaoMod.makeID("SketchDefense" + number);
    }

    public static List<AbstractCard> createAll() {
        List<AbstractCard> cards = new ArrayList<>();
        for (int n : NUMBERS) {
            cards.add(new SketchDefense(n));
        }
        return cards;
    }

    public SketchDefense(int number) {
        super(idFor(number), "SketchDefense" + number, number, HUE_BLUE,
                1, CardType.SKILL, CardRarity.BASIC, CardTarget.SELF);
        this.rationalBlock = 5;
        this.frenzyBlock = 2;
        this.syncStateStats();
        this.tags.add(CardTags.STARTER_DEFEND);
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        addToBot(new GainBlockAction(p, p, this.block));
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        addToBot(new GainBlockAction(p, p, this.block));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.rationalBlock = 8;
            this.frenzyBlock = 4;
            this.syncStateStats();
            this.initializeDescription();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        SketchDefense copy = new SketchDefense(this.baseNumber);
        if (this.upgraded) {
            copy.upgrade();
        }
        copyNumberTo(copy);
        copy.initializeDescription();
        return copy;
    }
}
