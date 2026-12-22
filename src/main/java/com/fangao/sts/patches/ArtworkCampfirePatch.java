package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.ui.ArtworkCampfireOption;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rooms.CampfireUI;
import com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption;

import java.lang.reflect.Field;
import java.util.List;

/** 休息处新增「收录名画」选项（仅文森特）。 */
@SpirePatch(clz = CampfireUI.class, method = "initializeButtons")
public class ArtworkCampfirePatch {

    @SpirePostfixPatch
    public static void Postfix(CampfireUI __instance) {
        if (!(AbstractDungeon.player instanceof Vincent)) {
            return;
        }
        try {
            Field f = CampfireUI.class.getDeclaredField("buttons");
            f.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<AbstractCampfireOption> buttons = (List<AbstractCampfireOption>) f.get(__instance);
            for (AbstractCampfireOption o : buttons) {
                if (o instanceof ArtworkCampfireOption) {
                    return;
                }
            }
            buttons.add(new ArtworkCampfireOption());
        } catch (Exception ignored) {
        }
    }
}
