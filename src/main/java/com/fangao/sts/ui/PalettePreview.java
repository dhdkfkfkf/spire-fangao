package com.fangao.sts.ui;

import basemod.interfaces.PostRenderSubscriber;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.fangao.sts.actions.PaletteAction;
import com.fangao.sts.state.ArtworkCollection;
import com.fangao.sts.state.ArtworkPool;
import com.fangao.sts.state.ArtworkRegistry;
import com.fangao.sts.state.ArtworkRewards;
import com.fangao.sts.state.VincentState;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.localization.CardStrings;

import java.util.ArrayList;
import java.util.List;

/**
 * 调色盘选牌预览（参考字修「合字预知」）：
 * 狂热时在选牌界面右侧显示色相牌会进入的著作池、池内已收录著作及效果；
 * 理性时在相同位置显示规则说明、已选牌的号数之和与目标号数 Y。
 */
public final class PalettePreview implements PostRenderSubscriber {

    private static final Color TITLE_COLOR = new Color(0.86F, 0.73F, 0.42F, 1.0F);
    private static final Color BODY_COLOR = new Color(0.95F, 0.92F, 0.85F, 1.0F);
    private static final float PAD = 18.0F;
    private static final float TITLE_GAP = 8.0F;
    private static final float DROP = 36.0F;
    private static final float LINE_HEIGHT = 34.0F;

    private static boolean active = false;
    private static boolean frenzyMode = false;
    private static int required = 2;
    private static int maxSelect = 2;

    public PalettePreview() {
    }

    public static void begin(int requiredCount) {
        begin(requiredCount, requiredCount);
    }

    public static void begin(int requiredCount, int maxSelectCount) {
        begin(requiredCount, maxSelectCount, VincentState.isFrenzy());
    }

    public static void begin(int requiredCount, int maxSelectCount, boolean frenzy) {
        active = true;
        frenzyMode = frenzy;
        required = Math.max(1, requiredCount);
        maxSelect = Math.max(required, maxSelectCount);
    }

    public static void end() {
        active = false;
    }

    public static boolean isActive() {
        return active;
    }

    @Override
    public void receivePostRender(SpriteBatch sb) {
        if (!active) {
            return;
        }
        if (AbstractDungeon.screen != AbstractDungeon.CurrentScreen.HAND_SELECT
                || AbstractDungeon.handCardSelectScreen == null) {
            return;
        }
        List<AbstractCard> selected = AbstractDungeon.handCardSelectScreen.selectedCards.group;
        if (!frenzyMode) {
            drawRationalRules(sb);
            return;
        }
        if (selected.size() >= required) {
            ArtworkPool pool = poolFor(selected);
            if (pool == null) {
                List<String> lines = new ArrayList<String>();
                lines.add(FangaoText.get(65, "无法确定著作池"));
                drawPanel(sb, FangaoText.get(53, "狂热混色"), lines);
            } else {
                drawPoolDetail(sb, pool, selected);
            }
            return;
        }
        drawPoolOverview(sb, selected);
    }

    private static void drawRationalRules(SpriteBatch sb) {
        List<String> lines = new ArrayList<String>();
        lines.add(String.format(FangaoText.get(73,
                "从手牌中选择 %d 张牌弃置，计算所选牌的号数之和。"), required));
        lines.add(FangaoText.get(74,
                "点数之和对 12 取余得到目标号数 Y；余数为 0 时 Y=12。"));
        lines.add(FangaoText.get(75,
                "从抽牌堆随机获得一张号数为 Y 的牌；若没有，再从弃牌堆随机获得。"));
        lines.add(FangaoText.get(76,
                "两处都没有时，生成一张号数为 Y 的草稿加入手牌。"));
        drawPanel(sb, FangaoText.get(72, "调色盘 · 理性"), lines);
    }

    private static ArtworkPool poolFor(List<AbstractCard> selected) {
        if (selected.isEmpty()) {
            return null;
        }
        int hueA = PaletteAction.hueOf(selected.get(0));
        if (selected.size() == 1) {
            if (required > 1) {
                return null;
            }
            return ArtworkPool.fromHues(hueA, hueA);
        }
        int hueB = PaletteAction.hueOf(selected.get(1));
        return ArtworkPool.fromHues(hueA, hueB);
    }

    private static void drawPoolOverview(SpriteBatch sb, List<AbstractCard> selected) {
        String title = FangaoText.get(53, "狂热混色");
        List<String> lines = new ArrayList<String>();
        if (selected.isEmpty()) {
            if (maxSelect > required) {
                lines.add(String.format(FangaoText.get(71,
                        "从手牌中选择 %d~%d 张色相牌进行混色"), required, maxSelect));
            } else {
                lines.add(String.format(FangaoText.get(54,
                        "从手牌中选择 %d 张色相牌进行混色"), required));
            }
        } else {
            StringBuilder hues = new StringBuilder();
            for (int i = 0; i < selected.size(); i++) {
                if (i > 0) {
                    hues.append(" + ");
                }
                hues.append(fullHueName(PaletteAction.hueOf(selected.get(i))));
            }
            lines.add(String.format(FangaoText.get(55,
                    "已选：%s；再从手牌中选择 %d 张，确定著作池"),
                    hues.toString(), required - selected.size()));
        }
        lines.add(FangaoText.get(56, "著作池一览"));
        for (ArtworkPool pool : ArtworkPool.values()) {
            List<ArtworkCollection.Entry> entries = ArtworkCollection.get(pool);
            if (entries.isEmpty()) {
                lines.add(String.format(FangaoText.get(58, "%s（%d/%d）：暂无收录"),
                        pool.displayName(), entries.size(), ArtworkCollection.MAX_PER_POOL));
                continue;
            }
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < entries.size(); i++) {
                names.append("《").append(ArtworkRewards.nameOf(entries.get(i).cardId)).append("》");
            }
            lines.add(String.format(FangaoText.get(57, "%s（%d/%d）：%s"),
                    pool.displayName(), entries.size(), ArtworkCollection.MAX_PER_POOL,
                    names.toString()));
        }
        drawPanel(sb, title, lines);
    }

    private static void drawPoolDetail(SpriteBatch sb, ArtworkPool pool, List<AbstractCard> selected) {
        List<ArtworkCollection.Entry> entries = ArtworkCollection.get(pool);
        boolean upgradeResult = PaletteAction.shouldUpgradeResult(selected);
        String title = String.format(FangaoText.get(59, "混色预览：%s（%d/%d）"),
                pool.displayName(), entries.size(), ArtworkCollection.MAX_PER_POOL);
        List<String> lines = new ArrayList<String>();

        StringBuilder hues = new StringBuilder();
        for (int i = 0; i < Math.min(selected.size(), maxSelect); i++) {
            if (i > 0) {
                hues.append(" + ");
            }
            hues.append(fullHueName(PaletteAction.hueOf(selected.get(i))));
        }
        lines.add(String.format(FangaoText.get(66, "%s → %s"),
                hues.toString(), pool.displayName()));

        if (entries.isEmpty()) {
            lines.add(FangaoText.get(60,
                    "这个著作池暂无收录的著作牌。确认后仍会消耗所选手牌，但不会获得著作牌。"));
            drawPanel(sb, title, lines);
            return;
        }

        for (ArtworkCollection.Entry entry : entries) {
            String name = ArtworkRewards.nameOf(entry.cardId);
            AbstractCard preview = ArtworkRegistry.createCopy(entry.cardId, entry.upgraded || upgradeResult);
            String desc = preview == null ? "" : describe(preview);
            lines.add(String.format(FangaoText.get(64, "《%s》：%s"), name, desc));
        }
        if (entries.size() == 1) {
            lines.add(String.format(FangaoText.get(62, "混色后将直接获得《%s》"),
                    ArtworkRewards.nameOf(entries.get(0).cardId)));
        } else {
            lines.add(FangaoText.get(63, "混色后从以上著作牌中选择 1 张加入手牌"));
        }
        drawPanel(sb, title, lines);
    }

    private static String fullHueName(int hue) {
        String name = FangaoText.hueName(hue);
        if (Settings.language == Settings.GameLanguage.ZHS && hue > 0) {
            return name + "色";
        }
        return name;
    }

    /** 将卡面描述中的数值占位符与扩展关键词前缀替换为可读文本。 */
    private static String describe(AbstractCard card) {
        CardStrings strings = CardCrawlGame.languagePack.getCardStrings(card.cardID);
        String desc = strings == null ? "" : strings.DESCRIPTION;
        if (card.upgraded && strings != null
                && strings.UPGRADE_DESCRIPTION != null && !strings.UPGRADE_DESCRIPTION.isEmpty()) {
            desc = strings.UPGRADE_DESCRIPTION;
        }
        if (desc == null) {
            return "";
        }
        desc = desc.replace("!D!", String.valueOf(card.baseDamage))
                .replace("!B!", String.valueOf(card.baseBlock))
                .replace("!M!", String.valueOf(card.baseMagicNumber));
        if (Settings.language == Settings.GameLanguage.ZHS) {
            desc = desc.replace("fangao:", "").replace(" NL ", "，");
        } else {
            desc = desc.replace("fangao:exhaust-pile", "Exhaust Pile")
                    .replace("fangao:reason", "Rational")
                    .replace("fangao:frenzy", "Frenzy")
                    .replace("fangao:number", "Number")
                    .replace("fangao:divisor", "Divisor")
                    .replace("fangao:multiple", "Multiple")
                    .replace("fangao:", "")
                    .replace(" NL ", " ");
        }
        return desc.replace(" 。", "。")
                .replace(" ，", "，")
                .replaceAll("[ ]{2,}", " ")
                .trim();
    }

    private static void drawPanel(SpriteBatch sb, String title, List<String> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        float x = Settings.WIDTH * 0.700F;
        float w = Settings.WIDTH * 0.275F;
        float top = Settings.HEIGHT * 0.760F - DROP * Settings.scale;
        float pad = PAD * Settings.scale;
        float wrap = w - pad * 2.0F;
        float lineH = LINE_HEIGHT * Settings.scale;

        StringBuilder body = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                body.append(" NL ");
            }
            body.append(items.get(i));
        }
        String bodyText = body.toString();

        BitmapFont bodyFont = FontHelper.tipBodyFont;
        BitmapFont titleFont = FontHelper.tipHeaderFont;
        float titleH = title == null || title.isEmpty()
                ? 0.0F
                : countWrappedLines(titleFont, title, wrap) * lineH;
        float bodyH = countWrappedLines(bodyFont, bodyText, wrap) * lineH;
        float height = pad * 2.0F + titleH
                + (titleH > 0.0F ? TITLE_GAP * Settings.scale : 0.0F) + bodyH;

        sb.setColor(new Color(0.0F, 0.0F, 0.0F, 0.68F));
        sb.draw(ImageMaster.WHITE_SQUARE_IMG, x, top - height, w, height);
        sb.setColor(Color.WHITE);

        float y = top - pad;
        if (titleH > 0.0F) {
            FontHelper.renderSmartText(sb, titleFont, title,
                    x + pad, y, wrap, lineH, TITLE_COLOR);
            y -= titleH + TITLE_GAP * Settings.scale;
        }
        FontHelper.renderSmartText(sb, bodyFont, bodyText,
                x + pad, y, wrap, lineH, BODY_COLOR);
    }

    /** 自行按字符宽度估算换行行数，避免 FontHelper.getSmartHeight 返回负高度导致背景向上盖住提示。 */
    private static int countWrappedLines(BitmapFont font, String text, float wrapWidth) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        String normalized = text.replace(" NL ", "\n");
        int lines = 0;
        for (String paragraph : normalized.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                lines++;
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < paragraph.length(); i++) {
                char ch = paragraph.charAt(i);
                line.append(ch);
                if (line.length() > 1
                        && FontHelper.getWidth(font, line.toString(), 1.0F) > wrapWidth) {
                    lines++;
                    line.setLength(0);
                    line.append(ch);
                }
            }
            if (line.length() > 0) {
                lines++;
            }
        }
        return Math.max(1, lines);
    }
}
