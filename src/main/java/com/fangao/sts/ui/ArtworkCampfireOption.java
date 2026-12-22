package com.fangao.sts.ui;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption;

/** 休息处的「收录名画」选项：不占用营火行动次数，每次营火只能使用一次。 */
public class ArtworkCampfireOption extends AbstractCampfireOption {

    private static boolean usedThisCampfire = false;

    public ArtworkCampfireOption() {
        // 每次重新打开营火都会构造新选项，重置本次营火的使用标记。
        usedThisCampfire = false;
        this.label = FangaoText.get(40, "收录名画");
        this.description = FangaoText.get(41, "从全部 24 幅著作牌中选择一张，加入著作收藏。不占用营火行动次数。");
        this.img = ImageMaster.loadImage(FangaoMod.makeImagePath("ui/campfire_art.png"));
        this.usable = true;
    }

    public static void markUsed() {
        usedThisCampfire = true;
    }

    @Override
    public void update() {
        if (usedThisCampfire) {
            this.usable = false;
        }
        super.update();
    }

    @Override
    public void useOption() {
        if (this.usable) {
            AbstractDungeon.effectList.add(new CampfireArtworkEffect());
        }
    }
}
