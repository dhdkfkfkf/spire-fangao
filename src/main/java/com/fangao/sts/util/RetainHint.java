package com.fangao.sts.util;

import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.state.VincentBuffs;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.List;

/**
 * 给牌添加「保留」时，同时在卡面末尾补上「保留」词条（类似风云的 RetainHint）。
 * 原版关键词 RETAIN（保留 / Retain）已在 GameDictionary 中，单独成词即可高亮并显示悬停说明。
 * 下一回合开始时由 {@link #clearAll()} 恢复上一回合的临时提示。
 */
public final class RetainHint {

    private RetainHint() {
    }

    /** 让牌本回合保留，并在卡面显示「保留」词条。 */
    public static void grant(AbstractCard card) {
        if (card == null) {
            return;
        }
        card.retain = true;
        sync(card);
    }

    /** 根据当前 retain / selfRetain 状态刷新卡面「保留」提示。 */
    public static void sync(AbstractCard card) {
        if (card == null) {
            return;
        }
        if (card instanceof AbstractVincentCard) {
            ((AbstractVincentCard) card).refreshRetainHint();
            return;
        }
        if (!card.retain) {
            return;
        }
        String suffix = FangaoText.retainKeywordSuffix();
        if (card.rawDescription == null || card.rawDescription.endsWith(suffix)) {
            return;
        }
        if (containsIdentity(VincentBuffs.retainHintCards, card)) {
            return;
        }
        VincentBuffs.retainHintCards.add(card);
        VincentBuffs.retainHintDescriptions.add(card.rawDescription);
        card.rawDescription = card.rawDescription + suffix;
        card.initializeDescription();
    }

    /** 玩家回合开始时调用：恢复上一回合临时补在非梵高牌上的「保留」提示，并刷新梵高牌。 */
    public static void clearAll() {
        for (int i = 0; i < VincentBuffs.retainHintCards.size(); i++) {
            AbstractCard card = VincentBuffs.retainHintCards.get(i);
            String description = i < VincentBuffs.retainHintDescriptions.size()
                    ? VincentBuffs.retainHintDescriptions.get(i) : null;
            if (card != null && description != null) {
                card.rawDescription = description;
                card.initializeDescription();
            }
        }
        VincentBuffs.retainHintCards.clear();
        VincentBuffs.retainHintDescriptions.clear();

        AbstractPlayer p = AbstractDungeon.player;
        if (p == null) {
            return;
        }
        refreshGroup(p.hand);
        refreshGroup(p.drawPile);
        refreshGroup(p.discardPile);
        refreshGroup(p.exhaustPile);
        refreshGroup(p.limbo);
    }

    /** 战斗重置时只清空追踪表（不需要操作旧战斗的卡牌）。 */
    public static void clearTracking() {
        VincentBuffs.retainHintCards.clear();
        VincentBuffs.retainHintDescriptions.clear();
    }

    private static void refreshGroup(CardGroup group) {
        if (group == null || group.group == null) {
            return;
        }
        for (AbstractCard card : group.group) {
            if (card instanceof AbstractVincentCard) {
                ((AbstractVincentCard) card).refreshRetainHint();
            }
        }
    }

    private static boolean containsIdentity(List<AbstractCard> cards, AbstractCard card) {
        for (AbstractCard other : cards) {
            if (other == card) {
                return true;
            }
        }
        return false;
    }
}
