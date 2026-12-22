package com.fangao.sts.cards.switchcards;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.actions.TuneCardNumberAction;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 《刮刀修边》：0 费 / 1 号 / 黄。理性只调号不抽牌；狂热抽 1；升级可调至多 2 张。 */
public class TrimEdge extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("TrimEdge");

    public TrimEdge() {
        super(ID, "TrimEdge", 10, HUE_YELLOW,
                0, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        if (this.upgraded) {
            addToBot(new TuneCardNumberAction(2, true, true));
        } else {
            // 刮刀修边：先选要改号的手牌，再选择 +1 / -1。
            addToBot(new TuneCardNumberAction(1, false, true));
        }
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        addToBot(new DrawCardAction(p, 1));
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
        TrimEdge c = new TrimEdge();
        if (this.upgraded) {
            c.upgrade();
        }
        copyNumberTo(c);
        c.initializeDescription();
        return c;
    }
}
