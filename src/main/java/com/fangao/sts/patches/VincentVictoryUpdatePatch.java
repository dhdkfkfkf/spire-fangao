package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.cutscene.VincentVictoryPoem;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/**
 * 心脏结局文案页的兜底驱动，参考字修的 PoemHoldPreUpdatePatch / PoemClickAnywherePatch：
 *
 * <p>1. 更新前：VictoryScreen 已建好但玩家还没进入结算时，强制 screen = VICTORY，
 * 防止结局房间/场景在同一帧把屏幕抢回去，导致 VictoryScreen.update()/render() 不执行。
 *
 * <p>2. 更新后：独立推进文案淡入/淡出与任意位置点击，不依赖 VictoryScreen.update()
 * 是否被原版调度；点击后手动调用一次 VictoryScreen.update() 进入原版结算。
 */
@SpirePatch(clz = AbstractDungeon.class, method = "update")
public class VincentVictoryUpdatePatch {

    @SpirePrefixPatch
    public static void Prefix() {
        if (VincentVictoryPoem.isWaitingForStats()) {
            AbstractDungeon.screen = AbstractDungeon.CurrentScreen.VICTORY;
            AbstractDungeon.isScreenUp = true;
        }
    }

    @SpirePostfixPatch
    public static void Postfix() {
        VincentVictoryPoem.tick();
    }
}
