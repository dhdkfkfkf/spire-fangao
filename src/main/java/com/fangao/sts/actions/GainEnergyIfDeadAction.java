package com.fangao.sts.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.Settings;

/** 若目标已死亡（用于「击杀时获得能量」），获得能量。需排在其伤害动作之后。 */
public class GainEnergyIfDeadAction extends AbstractGameAction {

    private final AbstractCreature target;
    private final int energy;

    public GainEnergyIfDeadAction(AbstractCreature target, int energy) {
        this.target = target;
        this.energy = energy;
        this.actionType = ActionType.ENERGY;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    @Override
    public void update() {
        if (target != null && (target.isDying || target.currentHealth <= 0 || target.isDeadOrEscaped())) {
            addToTop(new GainEnergyAction(energy));
        }
        this.isDone = true;
    }
}
