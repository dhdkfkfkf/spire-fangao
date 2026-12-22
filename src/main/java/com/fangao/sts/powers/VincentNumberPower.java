package com.fangao.sts.powers;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.state.VincentState;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.powers.AbstractPower;

/**
 * 常驻显示的「基准号数 X」状态 Buff：图标右下角直接显示当前 X，
 * 悬停说明里同步展示失控计数与当前状态（狂热时提示号数暂不生效）。
 * 仅用于显示，不改动任何结算逻辑。
 */
public class VincentNumberPower extends AbstractPower {

    public static final String POWER_ID = FangaoMod.makeID("BaseNumber");
    private static final String ICON_KEY = "BaseNumber";

    private int lastX = -1;
    private int lastBroken = -1;
    private int lastThreshold = -1;
    private boolean lastFrenzy;

    public VincentNumberPower(AbstractCreature owner) {
        this.ID = POWER_ID;
        this.name = FangaoText.get(45, "基准号数");
        this.owner = owner;
        this.type = PowerType.BUFF;
        PowerIcons.apply(this, ICON_KEY);
        syncFromState(true);
    }

    @Override
    public void update(int slot) {
        super.update(slot);
        syncFromState(false);
    }

    @Override
    public void updateDescription() {
        this.name = FangaoText.get(45, "基准号数");
        if (VincentState.isFrenzy()) {
            this.description = FangaoText.get(47,
                    "当前处于【狂热】，号数暂不生效。 NL 切回理性后会按切换牌重新确定基准号数 X。")
                    .replace(" NL ", "\n");
        } else {
            String fmt = FangaoText.get(46,
                    "当前基准号数 X = %d。 NL 失控计数：%d/%d。 NL 理性时打出的牌为 X 的约数：摸 1 张牌；为 X 的倍数：返还 1 点能量。");
            this.description = String.format(fmt, VincentState.getX(),
                    VincentState.getBroken(), VincentState.getFrenzyThreshold()).replace(" NL ", "\n");
        }
    }

    private void syncFromState(boolean force) {
        int x = VincentState.getX();
        int broken = VincentState.getBroken();
        int threshold = VincentState.getFrenzyThreshold();
        boolean frenzy = VincentState.isFrenzy();
        if (!force && x == lastX && broken == lastBroken
                && threshold == lastThreshold && frenzy == lastFrenzy) {
            return;
        }
        lastX = x;
        lastBroken = broken;
        lastThreshold = threshold;
        lastFrenzy = frenzy;
        // 狂热态号数不生效：不显示数字，仅保留图标提示当前状态。
        this.amount = frenzy ? 0 : x;
        updateDescription();
    }

    /** 纯显示 Buff，不参与叠加。 */
    @Override
    public void stackPower(int stackAmount) {
    }

    /** 战斗开始时确保玩家身上有基准号数显示 Buff。 */
    public static void applyTo(AbstractPlayer p) {
        if (p == null) {
            return;
        }
        AbstractPower existing = p.getPower(POWER_ID);
        if (existing instanceof VincentNumberPower) {
            ((VincentNumberPower) existing).syncFromState(true);
            return;
        }
        p.addPower(new VincentNumberPower(p));
    }

    /** 状态改变时同步数值与说明；未添加时静默跳过。 */
    public static void sync(AbstractPlayer p) {
        if (p == null) {
            return;
        }
        AbstractPower existing = p.getPower(POWER_ID);
        if (existing instanceof VincentNumberPower) {
            ((VincentNumberPower) existing).syncFromState(false);
        }
    }
}
