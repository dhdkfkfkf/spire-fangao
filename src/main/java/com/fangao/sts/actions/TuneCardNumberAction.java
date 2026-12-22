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
 *
 * <p>默认流程（《刮刀修边》沿用）：先选方向（customCombatOpen 两个选项），再选目标手牌（HandCardSelectScreen）；
 * targetFirst=true 时（《刮刀微调》）：先选目标手牌，再选 +1 / -1。
 * 默认选 1 张；maxTargets > 1 且 upTo=true 时可选 1~maxTargets 张。</p>
 */
public class TuneCardNumberAction extends AbstractGameAction {

    private final int maxTargets;
    private final boolean upTo;
    private final boolean targetFirst;
    private int phase = 0;
    private int delta = 0;
    private boolean directionOpened = false;
    private boolean handOpened = false;
    private float selectDelay = 0.0F;
    private final List<AbstractCard> excluded = new ArrayList<>();
    private final List<AbstractCard> targets = new ArrayList<>();

    public TuneCardNumberAction() {
        this(1, false, false);
    }

    public TuneCardNumberAction(int maxTargets, boolean upTo) {
        this(maxTargets, upTo, false);
    }

    public TuneCardNumberAction(int maxTargets, boolean upTo, boolean targetFirst) {
        this.maxTargets = Math.max(1, maxTargets);
        this.upTo = upTo;
        this.targetFirst = targetFirst;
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
        if (targetFirst) {
            updateTargetFirst(AbstractDungeon.player);
        } else {
            updateDirectionFirst(AbstractDungeon.player);
        }
    }

    /** 原流程：选方向 → 等面板收起 → 选牌 → 应用。 */
    private void updateDirectionFirst(AbstractPlayer p) {
        if (phase == 0) {
            if (!directionOpened) {
                if (!hasTunableCard()) {
                    this.isDone = true;
                    return;
                }
                openDirection();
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
            if (!handOpened) {
                if (!openHandSelect(p)) {
                    return;
                }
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

            targets.clear();
            targets.addAll(AbstractDungeon.handCardSelectScreen.selectedCards.group);
            AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
            AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();

            for (AbstractCard chosen : targets) {
                p.hand.addToTop(chosen);
            }
            restoreExcluded(p);
            applyDeltaToTargets(p);
        }
    }

    /** 《刮刀微调》流程：选牌 → 等界面收起 → 选方向 → 应用到已选手牌。 */
    private void updateTargetFirst(AbstractPlayer p) {
        if (phase == 0) {
            if (!handOpened) {
                if (!hasTunableCard()) {
                    this.isDone = true;
                    return;
                }
                if (!openHandSelect(p)) {
                    return;
                }
                handOpened = true;
                return;
            }

            if (AbstractDungeon.handCardSelectScreen.wereCardsRetrieved) {
                restoreExcluded(p);
                targets.clear();
                this.isDone = true;
                return;
            }
            if (AbstractDungeon.handCardSelectScreen.selectedCards.group.isEmpty()) {
                return;
            }

            targets.clear();
            targets.addAll(AbstractDungeon.handCardSelectScreen.selectedCards.group);
            AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
            AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();

            for (AbstractCard chosen : targets) {
                p.hand.addToTop(chosen);
            }
            restoreExcluded(p);
            phase = 1;
            selectDelay = 0.25F;
            return;
        }

        if (phase == 1) {
            if (selectDelay > 0.0F) {
                selectDelay -= Gdx.graphics.getDeltaTime();
                return;
            }
            if (!directionOpened) {
                if (targets.isEmpty()) {
                    this.isDone = true;
                    return;
                }
                openDirection();
                directionOpened = true;
                return;
            }
            if (AbstractDungeon.cardRewardScreen.discoveryCard == null) {
                return;
            }
            AbstractCard picked = AbstractDungeon.cardRewardScreen.discoveryCard;
            AbstractDungeon.cardRewardScreen.discoveryCard = null;
            delta = NumberChoiceCard.isPlus(picked) ? 1 : -1;
            applyDeltaToTargets(p);
        }
    }

    private void openDirection() {
        ArrayList<AbstractCard> options = new ArrayList<>();
        options.add(new NumberChoiceCard(true));
        options.add(new NumberChoiceCard(false));
        AbstractDungeon.cardRewardScreen.customCombatOpen(
                options, FangaoText.get(12, "选择要调整的方向"), false);
    }

    /** 暂存不可调整的牌并打开改号选牌界面；无合法目标时返回 false 并直接结束动作。 */
    private boolean openHandSelect(AbstractPlayer p) {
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
            return false;
        }
        p.hand.group.removeAll(excluded);
        int selectCount = Math.min(maxTargets, eligible);
        String prompt = FangaoText.get(17, "选择 1 张手牌调整号数");
        AbstractDungeon.handCardSelectScreen.open(prompt, selectCount,
                false, false, false, false, upTo);
        return true;
    }

    private void applyDeltaToTargets(AbstractPlayer p) {
        for (AbstractCard chosen : targets) {
            if (chosen instanceof AbstractVincentCard && p.hand.group.contains(chosen)) {
                ((AbstractVincentCard) chosen).changeNumber(delta);
                chosen.applyPowers();
                chosen.superFlash();
            }
        }
        targets.clear();
        p.hand.refreshHandLayout();
        this.isDone = true;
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
