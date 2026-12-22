package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cutscene.VincentCutscenePlayback;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rooms.TrueVictoryRoom;

/**
 * 结局 Cutscene 播完后会 openVictoryScreen()；如果 TrueVictoryRoom.update() 继续被调用，
 * Cutscene.updateIfDone() 会每帧重建 VictoryScreen，导致文案页始终从黑场重新开始。
 * 一旦 VictoryScreen 已存在就把房间更新停掉并锁定 VICTORY 屏幕。
 *
 * <p>只拦梵高并且当前 Cutscene 已经播完的那一次：victoryScreen 是静态字段，同进程里
 * 上一次通关留下的旧 VictoryScreen 不会自动清空，否则第二次通关会直接卡在旧结算。
 */
@SpirePatch(clz = TrueVictoryRoom.class, method = "update")
public class TrueVictoryRoomGuardPatch {

    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(TrueVictoryRoom __instance) {
        if (AbstractDungeon.victoryScreen == null
                || __instance == null
                || !VincentCutscenePlayback.isFinished(__instance.cutscene)) {
            return SpireReturn.Continue();
        }
        AbstractDungeon.screen = AbstractDungeon.CurrentScreen.VICTORY;
        AbstractDungeon.isScreenUp = true;
        return SpireReturn.Return(null);
    }
}
