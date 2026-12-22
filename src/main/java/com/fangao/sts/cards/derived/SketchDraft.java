package com.fangao.sts.cards.derived;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/**
 * 素描草稿：理性调色盘找不到号数 Y 时生成的 0 费消耗衍生牌。
 * 无实际效果，只用于接上 X 链；无色相（不能投入狂热调色盘）。
 */
public class SketchDraft extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("SketchDraft");

    public SketchDraft(int number) {
        super(ID, "SketchDraft", number, HUE_NONE,
                0, CardType.SKILL, CardRarity.SPECIAL, CardTarget.SELF);
        this.exhaust = true;
        this.syncStateStats();
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        // 无实际效果。
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        // 无实际效果。
    }

    @Override
    public boolean canUpgrade() {
        return false;
    }

    @Override
    public void upgrade() {
        // 衍生牌不可升级。
    }

    @Override
    public AbstractCard makeCopy() {
        SketchDraft copy = new SketchDraft(this.baseNumber);
        copyNumberTo(copy);
        copy.initializeDescription();
        return copy;
    }
}
