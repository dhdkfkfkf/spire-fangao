package com.fangao.sts.cards.switchcards;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 《双轨切换》：0 费 / 1 号 / 红。理性切到狂热；狂热切回理性（X=1）；失控计数归零。升级切换后获得 3 格挡。 */
public class DualTrackSwitch extends AbstractVincentCard {

    public static final String ID = FangaoMod.makeID("DualTrackSwitch");

    public DualTrackSwitch() {
        super(ID, "DualTrackSwitch", 5, HUE_RED,
                0, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
        this.initializeDescription();
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        VincentState.enterFrenzy();
        if (this.upgraded) {
            addToBot(new GainBlockAction(p, p, 3));
        }
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        VincentState.switchToRational(1);
        if (this.upgraded) {
            addToBot(new GainBlockAction(p, p, 3));
        }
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
        DualTrackSwitch c = new DualTrackSwitch();
        if (this.upgraded) {
            c.upgrade();
        }
        copyNumberTo(c);
        c.initializeDescription();
        return c;
    }
}
