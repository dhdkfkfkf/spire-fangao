package com.fangao.sts.actions;

import com.badlogic.gdx.Gdx;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.ui.NumberChoiceCard;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.List;

/**
 * 选择手牌，号数 +1 或 -1（1~12 循环）。
 * 先选方向（customCombatOpen 两个选项），再选目标手牌（HandCardSelectScreen）。
 * 默认选 1 张；maxTargets > 1 且 upTo=true 时可选 1~maxTargets 张（《刮刀修边》升级）。
 */
public class TuneCardNumberAction extends AbstractGameAction {

    private final int maxTargets;
    private final boolean upTo;
    private int phase = 0;
    private int delta = 0;
    private boolean directionOpened = false;
    private boolean handOpened = false;
    private float selectDelay = 0.0F;
    private final List<AbstractCard> excluded = new ArrayList<>();

    public TuneCardNumberAction() {
        this(1, false);
    }

    public TuneCardNumberAction(int maxTargets, boolean upTo) {
        this.maxTargets = Math.max(1, maxTargets);
        this.upTo = upTo;
        this.actionType = ActionType.CARD_MANIPULATION;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    private static boolean isTunable(AbstractCard c) {
        return c instanceof AbstractVincentCard && ((AbstractVincentCard) c).getNumber() > 0;
    }

    private boolean hasTunableCard() {
        AbstractPlayer p = AbstractDungeon.player;
        if (p == null) {
            return false;
        }
        for (AbstractCard c : p.hand.group) {
            if (isTunable(c)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void update() {
        if (AbstractDungeon.player == null) {
            this.isDone = true;
            return;
        }

        if (phase == 0) {
            if (!directionOpened) {
                if (!hasTunableCard()) {
                    this.isDone = true;
                    return;
                }
                ArrayList<AbstractCard> options = new ArrayList<>();
                options.add(new NumberChoiceCard(true));
                options.add(new NumberChoiceCard(false));
                AbstractDungeon.cardRewardScreen.customCombatOpen(
                        options, FangaoText.get(12, "选择要调整的方向"), false);
                directionOpened = true;
                return;
            }
            if (AbstractDungeon.cardRewardScreen.discoveryCard == null) {
                return;
            }
            AbstractCard picked = AbstractDungeon.cardRewardScreen.discoveryCard;
            AbstractDungeon.cardRewardScreen.discoveryCard = null;
            delta = NumberChoiceCard.isPlus(picked) ? 1 : -1;
            phase = 1;
            // 等方向选择面板收起后再打开选牌界面。
            selectDelay = 0.25F;
            return;
        }

        if (phase == 1) {
            if (selectDelay > 0.0F) {
                selectDelay -= Gdx.graphics.getDeltaTime();
                return;
            }
            AbstractPlayer p = AbstractDungeon.player;
            if (!handOpened) {
                excluded.clear();
                for (AbstractCard c : p.hand.group) {
                    if (!isTunable(c)) {
                        excluded.add(c);
                    }
                }
                int eligible = p.hand.size() - excluded.size();
                if (eligible <= 0) {
                    restoreExcluded(p);
                    this.isDone = true;
                    return;
                }
                p.hand.group.removeAll(excluded);
                int selectCount = Math.min(maxTargets, eligible);
                String prompt = FangaoText.get(17, "选择 1 张手牌调整号数");
                AbstractDungeon.handCardSelectScreen.open(prompt, selectCount,
                        false, false, false, false, upTo);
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

            for (AbstractCard chosen : picked) {
                p.hand.addToTop(chosen);
                if (chosen instanceof AbstractVincentCard) {
                    ((AbstractVincentCard) chosen).changeNumber(delta);
                    chosen.applyPowers();
                    chosen.superFlash();
                }
            }
            restoreExcluded(p);
            p.hand.refreshHandLayout();
            this.isDone = true;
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
