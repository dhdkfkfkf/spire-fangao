package com.fangao.sts.state;

import basemod.interfaces.PostUpdateSubscriber;
import com.fangao.sts.ui.FangaoToast;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.List;

/**
 * 第四张著作牌替换流程：对应池已满 3 张时，待当前奖励/选择界面关闭后，
 * 用原版 GridCardSelectScreen 展示「现有 3 张 + 新 1 张」，选择 1 张移出收藏。
 */
public final class ArtworkReplacementHandler implements PostUpdateSubscriber {

    private static ArtworkPool pendingPool = null;
    private static String pendingId = null;
    private static boolean pendingUpgraded = false;

    private static boolean opened = false;
    private static CardGroup choices = null;

    public ArtworkReplacementHandler() {
    }

    public static void schedule(ArtworkPool pool, String cardId, boolean upgraded) {
        pendingPool = pool;
        pendingId = cardId;
        pendingUpgraded = upgraded;
        opened = false;
        choices = null;
    }

    public static boolean hasPending() {
        return pendingPool != null;
    }

    @Override
    public void receivePostUpdate() {
        if (pendingPool == null || pendingId == null || AbstractDungeon.player == null) {
            return;
        }
        if (!opened) {
            if (AbstractDungeon.isScreenUp || AbstractDungeon.screen != AbstractDungeon.CurrentScreen.NONE) {
                return;
            }
            CardGroup group = new CardGroup(CardGroup.CardGroupType.UNSPECIFIED);
            List<ArtworkCollection.Entry> entries = ArtworkCollection.get(pendingPool);
            for (ArtworkCollection.Entry e : entries) {
                AbstractCard c = ArtworkRegistry.createCopy(e.cardId, e.upgraded);
                if (c != null) {
                    group.addToTop(c);
                }
            }
            AbstractCard fresh = ArtworkRegistry.createCopy(pendingId, pendingUpgraded);
            if (fresh != null) {
                group.addToTop(fresh);
            }
            choices = group;
            AbstractDungeon.gridSelectScreen.open(group, 1,
                    FangaoText.get(35, "选择 1 张著作牌移出收藏"), false, false, false, false);
            opened = true;
            return;
        }

        if (AbstractDungeon.gridSelectScreen.selectedCards.isEmpty()) {
            return;
        }
        AbstractCard picked = AbstractDungeon.gridSelectScreen.selectedCards.get(0);
        AbstractDungeon.gridSelectScreen.selectedCards.clear();
        if (choices != null && picked != null) {
            choices.group.remove(picked);
        }
        if (picked != null && !pendingId.equals(picked.cardID)) {
            String removedId = picked.cardID;
            ArtworkCollection.remove(pendingPool, removedId);
            ArtworkCollection.add(pendingPool, pendingId, pendingUpgraded);
            FangaoToast.show(String.format(FangaoText.get(43, "收录《%s》，移出《%s》"),
                    ArtworkRewards.nameOf(pendingId), ArtworkRewards.nameOf(removedId)));
        } else {
            FangaoToast.show(FangaoText.get(44, "保留原有收藏"));
        }
        pendingPool = null;
        pendingId = null;
        pendingUpgraded = false;
        opened = false;
        choices = null;
    }
}
