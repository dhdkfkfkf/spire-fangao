package com.fangao.sts.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

import java.util.ArrayList;
import java.util.List;

/** 每击杀一个目标获得能量（用于麦田里的收割者）。需排在所有伤害动作之后。 */
public class GainEnergyPerDeadAction extends AbstractGameAction {

    private final List<AbstractMonster> targets;
    private final int energyPerKill;

    public GainEnergyPerDeadAction(List<AbstractMonster> targets, int energyPerKill) {
        this.targets = new ArrayList<>(targets);
        this.energyPerKill = energyPerKill;
        this.actionType = ActionType.ENERGY;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    @Override
    public void update() {
        int kills = 0;
        for (AbstractMonster m : targets) {
            if (m != null && (m.isDying || m.currentHealth <= 0 || m.isDeadOrEscaped())) {
                kills++;
            }
        }
        if (kills > 0) {
            addToTop(new GainEnergyAction(kills * energyPerKill));
        }
        this.isDone = true;
    }
}
