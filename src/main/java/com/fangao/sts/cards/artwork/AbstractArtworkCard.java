package com.fangao.sts.cards.artwork;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.ArtworkPool;
import com.fangao.sts.state.ArtworkRegistry;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.common.LoseHPAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/**
 * 著作牌基类：0 费、无号数、无色相、带保留、使用后消耗。
 * 效果数值即狂热最终值，不再受普通牌翻倍 / 减半影响。
 *
 * 说明：V2 设计稿里著作牌没有「理性效果」与「狂热效果」之分；若被保留到理性态打出，
 * 仍结算同一套效果并额外失去 1 点生命（在 use 中补扣），同时不会改变 X。
 */
public abstract class AbstractArtworkCard extends AbstractVincentCard {

    protected AbstractArtworkCard(String key, CardType type, CardTarget target) {
        super(FangaoMod.makeID(key), key, 0, HUE_NONE, 0, type, CardRarity.SPECIAL, target);
        this.exhaust = true;
        this.selfRetain = true;
    }

    @Override
    protected String extraMetaSuffix() {
        ArtworkPool pool = ArtworkRegistry.poolOf(this.cardID);
        return FangaoText.artworkPoolKeyword(pool);
    }

    @Override
    public void use(AbstractPlayer p, AbstractMonster m) {
        if (!isFrenzy()) {
            // 理性态打出保留的著作牌：仍失去 1 点生命，且在狂热补扣之外单独结算。
            addToBot(new LoseHPAction(p, p, 1));
        }
        applyArtworkEffect(p, m);
    }

    @Override
    public void useRational(AbstractPlayer p, AbstractMonster m) {
        applyArtworkEffect(p, m);
    }

    @Override
    public void useFrenzy(AbstractPlayer p, AbstractMonster m) {
        applyArtworkEffect(p, m);
    }

    protected abstract void applyArtworkEffect(AbstractPlayer p, AbstractMonster m);
}
