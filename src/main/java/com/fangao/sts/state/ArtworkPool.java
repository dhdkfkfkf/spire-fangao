package com.fangao.sts.state;

import com.fangao.sts.cards.AbstractVincentCard;
import com.megacrit.cardcrawl.core.Settings;

/** 六个双色著作池。颜色顺序不影响归属；不存在三色混调。 */
public enum ArtworkPool {

    RED_RED(AbstractVincentCard.HUE_RED, AbstractVincentCard.HUE_RED, "红红池", "Red-Red Pool"),
    YELLOW_YELLOW(AbstractVincentCard.HUE_YELLOW, AbstractVincentCard.HUE_YELLOW, "黄黄池", "Yellow-Yellow Pool"),
    BLUE_BLUE(AbstractVincentCard.HUE_BLUE, AbstractVincentCard.HUE_BLUE, "蓝蓝池", "Blue-Blue Pool"),
    RED_YELLOW(AbstractVincentCard.HUE_RED, AbstractVincentCard.HUE_YELLOW, "红黄池", "Red-Yellow Pool"),
    YELLOW_BLUE(AbstractVincentCard.HUE_YELLOW, AbstractVincentCard.HUE_BLUE, "黄蓝池", "Yellow-Blue Pool"),
    RED_BLUE(AbstractVincentCard.HUE_RED, AbstractVincentCard.HUE_BLUE, "红蓝池", "Red-Blue Pool");

    public final int hueA;
    public final int hueB;
    public final String zhName;
    public final String enName;

    ArtworkPool(int hueA, int hueB, String zhName, String enName) {
        this.hueA = hueA;
        this.hueB = hueB;
        this.zhName = zhName;
        this.enName = enName;
    }

    public String displayName() {
        return Settings.language == Settings.GameLanguage.ZHS ? zhName : enName;
    }

    /** 由两张牌的色相确定著作池；任一无效或同色组合不匹配时返回 null。 */
    public static ArtworkPool fromHues(int a, int b) {
        if (a == AbstractVincentCard.HUE_NONE || b == AbstractVincentCard.HUE_NONE) {
            return null;
        }
        if (a == AbstractVincentCard.HUE_RED && b == AbstractVincentCard.HUE_RED) {
            return RED_RED;
        }
        if (a == AbstractVincentCard.HUE_YELLOW && b == AbstractVincentCard.HUE_YELLOW) {
            return YELLOW_YELLOW;
        }
        if (a == AbstractVincentCard.HUE_BLUE && b == AbstractVincentCard.HUE_BLUE) {
            return BLUE_BLUE;
        }
        boolean redYellow = (a == AbstractVincentCard.HUE_RED && b == AbstractVincentCard.HUE_YELLOW)
                || (a == AbstractVincentCard.HUE_YELLOW && b == AbstractVincentCard.HUE_RED);
        if (redYellow) {
            return RED_YELLOW;
        }
        boolean yellowBlue = (a == AbstractVincentCard.HUE_YELLOW && b == AbstractVincentCard.HUE_BLUE)
                || (a == AbstractVincentCard.HUE_BLUE && b == AbstractVincentCard.HUE_YELLOW);
        if (yellowBlue) {
            return YELLOW_BLUE;
        }
        boolean redBlue = (a == AbstractVincentCard.HUE_RED && b == AbstractVincentCard.HUE_BLUE)
                || (a == AbstractVincentCard.HUE_BLUE && b == AbstractVincentCard.HUE_RED);
        if (redBlue) {
            return RED_BLUE;
        }
        return null;
    }
}
