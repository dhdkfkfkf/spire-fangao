package com.fangao.sts.patches;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.characters.Vincent;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.input.InputActionSet;

/**
 * 手牌上方的号数显示：复刻原版「显示快速选牌按键」的数字位置、字体与颜色，
 * 但由梵高模组一直绘制，不要求玩家开启原版快速选牌按键设置。
 * 有号数的牌显示当前号数；著作牌 / 衍生牌等无号数牌不显示任何顶部数字。
 * 若玩家开启了快速选牌，则把按键数字做成小号描金角标放在号数右侧，与号数区分。
 */
@SpirePatch(clz = AbstractPlayer.class, method = "renderCardHotKeyText",
        paramtypez = {SpriteBatch.class})
public class VincentHotkeyNumberPatch {

    private static final Color HOTKEY_TEXT_COLOR = new Color(1.0F, 0.93F, 0.75F, 1.0F);
    private static final Color HOTKEY_BORDER_COLOR = new Color(0.88F, 0.73F, 0.42F, 0.92F);
    private static final Color HOTKEY_BG_COLOR = new Color(0.12F, 0.10F, 0.07F, 0.88F);

    /** 原版 renderCardHotKeyText 的绘制由下方 renderHand 后置补丁接管，避免两套数字重叠。 */
    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix(AbstractPlayer player, SpriteBatch sb) {
        if (player instanceof Vincent) {
            return SpireReturn.Return(null);
        }
        return SpireReturn.Continue();
    }

    @SpirePatch(clz = AbstractPlayer.class, method = "renderHand",
            paramtypez = {SpriteBatch.class})
    public static class RenderHandNumbersPatch {
        @SpirePostfixPatch
        public static void Postfix(AbstractPlayer player, SpriteBatch sb) {
            renderNumbers(player, sb);
        }
    }

    private static void renderNumbers(AbstractPlayer player, SpriteBatch sb) {
        if (!(player instanceof Vincent)
                || player.hand == null || player.hand.group == null || player.hand.group.isEmpty()) {
            return;
        }
        int hotkeyCount = InputActionSet.selectCardActions == null
                ? 0 : InputActionSet.selectCardActions.length;
        BitmapFont font = FontHelper.buttonLabelFont;
        for (int i = 0; i < player.hand.group.size(); i++) {
            AbstractCard card = player.hand.group.get(i);
            if (card == null) {
                continue;
            }
            if (!(card instanceof AbstractVincentCard)
                    || !((AbstractVincentCard) card).hasNumber()
                    || !card.isSeen || card.isLocked) {
                continue;
            }
            String numberText = String.valueOf(((AbstractVincentCard) card).getNumber());
            if (numberText.isEmpty()) {
                continue;
            }

            float halfW = AbstractCard.IMG_WIDTH * card.drawScale * 0.5F;
            float halfH = AbstractCard.IMG_HEIGHT * card.drawScale * 0.5F;
            float y = card.current_y + halfH + 50.0F * Settings.scale;
            float sin = (float) Math.sin(card.angle / 180.0F * Math.PI);
            float x = card.current_x - sin * halfW;

            // 号数保持原版快速选牌数字的样式与位置
            FontHelper.renderFontCentered(sb, font, numberText, x, y, Settings.CREAM_COLOR);

            if (!Settings.SHOW_CARD_HOTKEYS || i >= hotkeyCount) {
                continue;
            }
            String keyText = InputActionSet.selectCardActions[i].getKeyString();
            if (keyText == null || keyText.isEmpty()) {
                continue;
            }

            float oldScaleX = font.getScaleX();
            float oldScaleY = font.getScaleY();
            GlyphLayout numberLayout = new GlyphLayout(font, numberText);
            font.getData().setScale(oldScaleX * 0.56F, oldScaleY * 0.56F);
            GlyphLayout keyLayout = new GlyphLayout(font, keyText);

            float padX = Math.max(4.0F * Settings.scale, keyLayout.height * 0.22F);
            float padY = Math.max(2.0F * Settings.scale, keyLayout.height * 0.12F);
            float keyW = keyLayout.width + padX * 2.0F;
            float keyH = keyLayout.height + padY * 2.0F;
            float gap = Math.max(6.0F * Settings.scale, numberLayout.height * 0.20F);
            float keyCx = x + numberLayout.width * 0.5F + gap + keyW * 0.5F;
            float keyCy = y;
            float border = Math.max(1.5F * Settings.scale, keyLayout.height * 0.08F);

            sb.setColor(HOTKEY_BORDER_COLOR);
            sb.draw(ImageMaster.WHITE_SQUARE_IMG,
                    keyCx - keyW * 0.5F - border, keyCy - keyH * 0.5F - border,
                    keyW + border * 2.0F, keyH + border * 2.0F);
            sb.setColor(HOTKEY_BG_COLOR);
            sb.draw(ImageMaster.WHITE_SQUARE_IMG,
                    keyCx - keyW * 0.5F, keyCy - keyH * 0.5F, keyW, keyH);
            FontHelper.renderFontCentered(sb, font, keyText, keyCx, keyCy, HOTKEY_TEXT_COLOR);
            sb.setColor(Color.WHITE);
            font.getData().setScale(oldScaleX, oldScaleY);
        }
    }
}
