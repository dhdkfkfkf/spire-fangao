package com.fangao.sts.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.HealAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.Settings;

/** 按目标上一次受到的未被格挡伤害比例回复生命（用于红色葡萄园），设有上限。 */
public class HealByLastDamageAction extends AbstractGameAction {

    private final AbstractPlayer player;
    private final AbstractCreature target;
    private final float ratio;
    private final int cap;

    public HealByLastDamageAction(AbstractPlayer player, AbstractCreature target, float ratio, int cap) {
        this.player = player;
        this.target = target;
        this.ratio = ratio;
        this.cap = cap;
        this.actionType = ActionType.HEAL;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    @Override
    public void update() {
        int dealt = (target != null) ? Math.max(0, target.lastDamageTaken) : 0;
        int heal = Math.min(cap, (int) Math.floor(dealt * ratio));
        if (heal > 0) {
            addToTop(new HealAction(player, player, heal));
        }
        this.isDone = true;
    }
}
