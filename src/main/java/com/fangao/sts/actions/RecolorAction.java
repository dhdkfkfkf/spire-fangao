package com.fangao.sts.actions;

import com.badlogic.gdx.Gdx;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.ui.ColorChoiceCard;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.List;

/**
 * 全谱重绘：先选颜色（红 / 黄 / 蓝），
 * 理性态直接修改抽牌堆顶 count 张牌的色相；
 * 狂热态再用 HandCardSelectScreen 选至多 count 张手牌改色相。
 */
public class RecolorAction extends AbstractGameAction {

    private final int count;
    private final boolean frenzyMode;
    private int phase = 0;
    private int chosenHue = AbstractVincentCard.HUE_NONE;
    private float delay = 0.0F;
    private boolean hueOpened = false;
    private boolean handOpened = false;
    private final List<AbstractCard> excluded = new ArrayList<>();

    public RecolorAction(int count, boolean frenzyMode) {
        this.count = Math.max(1, count);
        this.frenzyMode = frenzyMode;
        this.actionType = ActionType.CARD_MANIPULATION;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    private static boolean isRecolorable(AbstractCard c) {
        return c instanceof AbstractVincentCard && ((AbstractVincentCard) c).getHue() != AbstractVincentCard.HUE_NONE;
    }

    @Override
    public void update() {
        AbstractPlayer p = AbstractDungeon.player;
        if (p == null) {
            this.isDone = true;
            return;
        }

        if (phase == 0) {
            if (!hueOpened) {
                if (!frenzyMode) {
                    // 理性态需要抽牌堆顶有牌才值得选颜色。
                    if (p.drawPile.group.isEmpty()) {
                        this.isDone = true;
                        return;
                    }
                } else if (!hasRecolorableInHand(p)) {
                    this.isDone = true;
                    return;
                }
                ArrayList<AbstractCard> options = new ArrayList<>();
                options.add(new ColorChoiceCard(AbstractVincentCard.HUE_RED));
                options.add(new ColorChoiceCard(AbstractVincentCard.HUE_YELLOW));
                options.add(new ColorChoiceCard(AbstractVincentCard.HUE_BLUE));
                AbstractDungeon.cardRewardScreen.customCombatOpen(
                        options, FangaoText.get(33, "选择要改成的色相"), false);
                hueOpened = true;
                return;
            }
            if (AbstractDungeon.cardRewardScreen.discoveryCard == null) {
                return;
            }
            AbstractCard picked = AbstractDungeon.cardRewardScreen.discoveryCard;
            AbstractDungeon.cardRewardScreen.discoveryCard = null;
            chosenHue = ColorChoiceCard.hueOf(picked);
            if (chosenHue == AbstractVincentCard.HUE_NONE) {
                this.isDone = true;
                return;
            }
            if (!frenzyMode) {
                recolorDrawPileTop(p);
                this.isDone = true;
                return;
            }
            delay = 0.25F;
            phase = 1;
            return;
        }

        if (phase == 1) {
            if (delay > 0.0F) {
                delay -= Gdx.graphics.getDeltaTime();
                return;
            }
            if (!handOpened) {
                excluded.clear();
                for (AbstractCard c : p.hand.group) {
                    if (!isRecolorable(c)) {
                        excluded.add(c);
                    }
                }
                int eligible = p.hand.size() - excluded.size();
                if (eligible <= 0) {
                    this.isDone = true;
                    return;
                }
                if (!excluded.isEmpty()) {
                    p.hand.group.removeAll(excluded);
                }
                int n = Math.min(count, eligible);
                AbstractDungeon.handCardSelectScreen.open(
                        FangaoText.get(34, "选择要改色相的手牌"), n, false, false, false, false, true);
                handOpened = true;
                return;
            }
            if (AbstractDungeon.handCardSelectScreen.wereCardsRetrieved) {
                restoreExcluded(p);
                this.isDone = true;
                return;
            }
            if (AbstractDungeon.handCardSelectScreen.selectedCards.group.isEmpty()) {
                return;
            }
            List<AbstractCard> picked = new ArrayList<>(AbstractDungeon.handCardSelectScreen.selectedCards.group);
            AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
            AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();
            for (AbstractCard c : picked) {
                p.hand.addToTop(c);
                if (c instanceof AbstractVincentCard) {
                    ((AbstractVincentCard) c).setHue(chosenHue);
                    c.applyPowers();
                    c.superFlash();
                }
            }
            restoreExcluded(p);
            p.hand.refreshHandLayout();
            this.isDone = true;
        }
    }

    private boolean hasRecolorableInHand(AbstractPlayer p) {
        for (AbstractCard c : p.hand.group) {
            if (isRecolorable(c)) {
                return true;
            }
        }
        return false;
    }

    private void recolorDrawPileTop(AbstractPlayer p) {
        int changed = 0;
        for (int i = p.drawPile.group.size() - 1; i >= 0 && changed < count; i--) {
            AbstractCard c = p.drawPile.group.get(i);
            if (isRecolorable(c)) {
                ((AbstractVincentCard) c).setHue(chosenHue);
                changed++;
            }
        }
    }

    private void restoreExcluded(AbstractPlayer p) {
        if (excluded.isEmpty()) {
            return;
        }
        for (AbstractCard c : excluded) {
            p.hand.addToTop(c);
        }
        excluded.clear();
        p.hand.refreshHandLayout();
    }
}
