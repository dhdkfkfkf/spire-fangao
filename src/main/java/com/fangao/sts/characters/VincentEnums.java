package com.fangao.sts.characters;

import com.evacipated.cardcrawl.modthespire.lib.SpireEnum;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.helpers.CardLibrary;

/** 文森特的职业、卡牌颜色与卡牌库分类枚举。 */
public final class VincentEnums {

    private VincentEnums() {
    }

    @SpireEnum
    public static AbstractPlayer.PlayerClass VINCENT;

    @SpireEnum(name = "VINCENT_COLOR")
    public static AbstractCard.CardColor VINCENT_COLOR;

    @SpireEnum(name = "VINCENT_COLOR")
    public static CardLibrary.LibraryType VINCENT_LIBRARY;
}
