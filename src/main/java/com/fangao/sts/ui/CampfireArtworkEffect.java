package com.fangao.sts.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.fangao.sts.state.ArtworkCollection;
import com.fangao.sts.state.ArtworkPool;
import com.fangao.sts.state.ArtworkRegistry;
import com.fangao.sts.state.ArtworkRewards;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.rooms.CampfireUI;
import com.megacrit.cardcrawl.rooms.RestRoom;
import com.megacrit.cardcrawl.vfx.AbstractGameEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * 休息处收录名画：不占用营火行动次数。
 * 淡出后打开候选选择，选完后回到营火界面，玩家仍可继续休息 / 锻造。
 */
public class CampfireArtworkEffect extends AbstractGameEffect {

    private float duration = 1.0F;
    private boolean opened = false;
    private boolean picked = false;
    private CardGroup choices = null;

    public CampfireArtworkEffect() {
        this.duration = 1.0F;
    }

    @Override
    public void update() {
        if (!AbstractDungeon.isScreenUp) {
            duration -= Gdx.graphics.getDeltaTime();
        }
        if (!opened && duration < 0.7F) {
            opened = true;
            // 收录名画：展示全部 24 幅著作牌供玩家自由挑选（按六池顺序排列，可滚动浏览）。
            List<String> ids = new ArrayList<>();
            for (ArtworkPool pool : ArtworkPool.values()) {
                ids.addAll(ArtworkRegistry.ids(pool));
            }
            if (ids.isEmpty()) {
                this.isDone = true;
                returnToCampfire();
                return;
            }
            CardGroup group = new CardGroup(CardGroup.CardGroupType.UNSPECIFIED);
            for (String id : ids) {
                AbstractCard c = ArtworkRegistry.createCopy(id, false);
                if (c != null) {
                    group.addToTop(c);
                }
            }
            choices = group;
            AbstractDungeon.gridSelectScreen.open(group, 1,
                    FangaoText.get(36, "选择 1 张著作牌收录"), false, false, false, false);
            return;
        }
        if (opened && !picked && choices != null && !AbstractDungeon.isScreenUp
                && !AbstractDungeon.gridSelectScreen.selectedCards.isEmpty()) {
            AbstractCard card = AbstractDungeon.gridSelectScreen.selectedCards.get(0);
            AbstractDungeon.gridSelectScreen.selectedCards.clear();
            choices.group.remove(card);
            picked = true;
            if (card != null) {
                ArtworkPool pool = ArtworkRegistry.poolOf(card.cardID);
                boolean duplicate = pool != null && ArtworkCollection.contains(pool, card.cardID);
                if (duplicate) {
                    // 选到已收录作品：仅提示，不消耗本次营火的收录机会。
                    ArtworkRewards.acquireFromReward(card.cardID, card.upgraded);
                } else {
                    ArtworkCampfireOption.markUsed();
                    ArtworkRewards.acquireFromReward(card.cardID, card.upgraded);
                }
            }
            if (AbstractDungeon.getCurrRoom() instanceof RestRoom) {
                ((RestRoom) AbstractDungeon.getCurrRoom()).fadeIn();
            }
            duration = 0.6F;
            return;
        }
        if (picked && duration < 0.0F) {
            this.isDone = true;
            returnToCampfire();
        }
    }

    private static void returnToCampfire() {
        if (!(AbstractDungeon.getCurrRoom() instanceof RestRoom)) {
            return;
        }
        RestRoom room = (RestRoom) AbstractDungeon.getCurrRoom();
        AbstractRoom.waitTimer = 0.0F;
        if (room.campfireUI != null) {
            if (CampfireUI.hidden || room.campfireUI.somethingSelected) {
                room.campfireUI.somethingSelected = false;
                room.campfireUI.reopen();
            }
        }
        room.cutFireSound();
    }

    @Override
    public void render(SpriteBatch sb) {
    }

    @Override
    public void dispose() {
    }
}
