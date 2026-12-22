package com.fangao.sts.cards;

import basemod.ReflectionHacks;
import basemod.abstracts.CustomCard;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.artwork.AbstractArtworkCard;
import com.fangao.sts.characters.VincentEnums;
import com.fangao.sts.state.VincentState;
import com.fangao.sts.ui.VincentFonts;
import com.fangao.sts.ui.VincentNumbers;
import com.fangao.sts.util.FangaoKeywordSpacing;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.screens.SingleCardViewPopup;

/**
 * 文森特卡牌基类：号数 / 色相，以及理性 / 狂热两套面板数值。
 * 号数是实例级可变值（±1、归零、重定向等），卡面末尾自动附加号数与色相。
 */
public abstract class AbstractVincentCard extends CustomCard {

    public static final int HUE_NONE = 0;
    public static final int HUE_RED = 1;
    public static final int HUE_YELLOW = 2;
    public static final int HUE_BLUE = 3;

    /** 暖米白底图上的正文/牌名墨色。 */
    public static final Color INK_COLOR = new Color(0.19F, 0.12F, 0.08F, 1.0F);
    public static final Color UPGRADED_INK_COLOR = new Color(0.11F, 0.33F, 0.15F, 1.0F);
    /** 卡面词条颜色：暖米白底上的高对比深靛蓝，避免原版浅金色与背景融合。 */
    public static final Color KEYWORD_COLOR = new Color(0.08F, 0.22F, 0.44F, 1.0F);
    private static final Color TYPE_LABEL_COLOR = new Color(0.24F, 0.16F, 0.11F, 1.0F);
    private static final String TRANSPARENT_IMG = FangaoMod.makeImagePath("cardui/transparent.png");

    private static TextureAtlas.AtlasRegion transparentRegion;

    /** 卡牌注册时的基础号数：1~12；0 表示无号数（著作牌 / 衍生牌等）。 */
    protected final int baseNumber;
    /** 当前实例号数（可被改号效果修改）。 */
    protected int currentNumber;
    /** 色相：HUE_*（可被全谱重绘修改）。 */
    protected int hue;

    protected int rationalDamage = -1;
    protected int frenzyDamage = -1;
    protected int rationalBlock = -1;
    protected int frenzyBlock = -1;
    /** 若 >= 0，则 !M! 按状态在 rationalMagic / frenzyMagic 之间切换。 */
    protected int rationalMagic = -1;
    protected int frenzyMagic = -1;

    /** 构造时从本地化读到的原始效果文本（不含号数/色相/保留后缀）。 */
    private String baseDescription;
    /** 当前卡面是否已包含动态追加的「保留」词条行。 */
    private boolean retainHintShown;

    protected AbstractVincentCard(String id, String imgName, int number, int hue,
                                  int cost, CardType type, CardRarity rarity, CardTarget target) {
        this(id, imgName,
                CardCrawlGame.languagePack.getCardStrings(id).NAME,
                CardCrawlGame.languagePack.getCardStrings(id).DESCRIPTION,
                number, hue, cost, type, rarity, target);
    }

    /** 供未注册进 CardStrings 的临时选择卡（如号数 / 色相选择项）复用梵高卡面样式。 */
    protected AbstractVincentCard(String id, String imgName, String name, String description,
                                  int number, int hue, int cost, CardType type,
                                  CardRarity rarity, CardTarget target) {
        super(id, name, cardImage(imgName), cost, description,
                type, VincentEnums.VINCENT_COLOR, rarity, target);
        this.baseNumber = number;
        this.currentNumber = number;
        this.hue = hue;
        this.baseDescription = this.rawDescription;
        // 暖色浅底：牌名/描述用深墨色，底边类型文字用浅米色。
        ReflectionHacks.setPrivate(this, AbstractCard.class, "textColor", INK_COLOR.cpy());
        ReflectionHacks.setPrivate(this, AbstractCard.class, "typeColor", TYPE_LABEL_COLOR.cpy());
        ReflectionHacks.setPrivate(this, AbstractCard.class, "goldColor", KEYWORD_COLOR.cpy());
        suppressStockOverlays();
        applyCardBackground();
        refreshMetaSuffix();
    }

    /** 用透明图块屏蔽原版稀有度横幅与卡框，避免覆盖自定义底图边框。 */
    private void suppressStockOverlays() {
        TextureAtlas.AtlasRegion transparent = transparentRegion();
        this.frameSmallRegion = transparent;
        this.frameLargeRegion = transparent;
        this.frameMiddleRegion = null;
        this.frameMiddleLargeRegion = null;
        this.frameLeftRegion = null;
        this.frameRightRegion = null;
        this.frameLeftLargeRegion = null;
        this.frameRightLargeRegion = null;
        setBannerTexture(TRANSPARENT_IMG, TRANSPARENT_IMG);
    }

    private static TextureAtlas.AtlasRegion transparentRegion() {
        if (transparentRegion == null) {
            Texture tex = ImageMaster.loadImage(TRANSPARENT_IMG);
            tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            transparentRegion = new TextureAtlas.AtlasRegion(tex, 0, 0, tex.getWidth(), tex.getHeight());
        }
        return transparentRegion;
    }

    /** 按当前色相 + 稀有度切换预合成的无字背景（著作牌与无色衍生牌单独处理）。 */
    protected void applyCardBackground() {
        String key;
        if (this instanceof AbstractArtworkCard) {
            key = "artwork";
        } else {
            String hueKey;
            if (hue == HUE_RED) {
                hueKey = "red";
            } else if (hue == HUE_YELLOW) {
                hueKey = "yellow";
            } else if (hue == HUE_BLUE) {
                hueKey = "blue";
            } else {
                // 无色相（衍生/特殊牌）统一使用中性框图，不拼稀有度。
                hueKey = null;
            }
            if (hueKey == null) {
                key = "neutral_common";
            } else {
                String rarityKey;
                if (rarity == CardRarity.UNCOMMON) {
                    rarityKey = "uncommon";
                } else if (rarity == CardRarity.RARE) {
                    rarityKey = "rare";
                } else {
                    rarityKey = "common";
                }
                key = hueKey + "_" + rarityKey;
            }
        }
        String small = FangaoMod.makeImagePath("cardui/bg/" + key + "_512.png");
        String large = FangaoMod.makeImagePath("cardui/bg/" + key + "_1024.png");
        if (!small.equals(this.textureBackgroundSmallImg) || !large.equals(this.textureBackgroundLargeImg)) {
            setBackgroundTexture(small, large);
        }
    }

    /** 512 纹理空间里数字贴图的右下角锚点与高度。 */
    private static final float NUMBER_RIGHT_X = 380.0F;
    private static final float NUMBER_BOTTOM_Y = 438.0F;
    private static final float NUMBER_HEIGHT = 38.0F;

    @Override
    public void render(SpriteBatch sb, boolean selected) {
        super.render(sb, selected);
        if (!Settings.hideCards && this.isSeen && !this.isLocked) {
            renderNumberSprite(sb, this.current_x, this.current_y,
                    this.drawScale * Settings.scale, this.angle);
        }
    }

    @Override
    public void renderInLibrary(SpriteBatch sb) {
        super.renderInLibrary(sb);
        if (!SingleCardViewPopup.isViewingUpgrade && !Settings.hideCards
                && this.isSeen && !this.isLocked) {
            renderNumberSprite(sb, this.current_x, this.current_y,
                    this.drawScale * Settings.scale, this.angle);
        }
    }

    /**
     * 在卡面右下角绘制当前号数贴图。
     * unitScale = 512 纹理 1px 对应的屏幕像素（小卡 drawScale*Settings.scale，大图 2*Settings.scale）。
     */
    public void renderNumberSprite(SpriteBatch sb, float centerX, float centerY,
                                   float unitScale, float angleDeg) {
        if (this.baseNumber <= 0) {
            return;
        }
        Texture tex = VincentNumbers.get(this.currentNumber);
        if (tex == null) {
            return;
        }
        float tw = tex.getWidth();
        float th = tex.getHeight();
        if (tw <= 0.0F || th <= 0.0F) {
            return;
        }
        float h512 = NUMBER_HEIGHT;
        float w512 = h512 * (tw / th);
        float cx512 = NUMBER_RIGHT_X - w512 / 2.0F;
        float cy512 = NUMBER_BOTTOM_Y - h512 / 2.0F;
        float dx = (cx512 - 256.0F) * unitScale;
        float dy = -(cy512 - 256.0F) * unitScale;
        float rad = (float) Math.toRadians(angleDeg);
        float cos = (float) Math.cos(rad);
        float sin = (float) Math.sin(rad);
        float wx = centerX + dx * cos - dy * sin;
        float wy = centerY + dx * sin + dy * cos;
        float drawH = h512 * unitScale;
        float drawW = w512 * unitScale;
        float alpha = 1.0F;
        try {
            Float tr = ReflectionHacks.getPrivate(this, AbstractCard.class, "transparency");
            if (tr != null) {
                alpha = Math.max(0.0F, Math.min(1.0F, tr));
            }
        } catch (Throwable ignored) {
        }
        sb.setColor(1.0F, 1.0F, 1.0F, alpha);
        sb.draw(tex, wx - drawW / 2.0F, wy - drawH / 2.0F,
                drawW / 2.0F, drawH / 2.0F, drawW, drawH,
                1.0F, 1.0F, angleDeg,
                0, 0, (int) tw, (int) th, false, false);
        sb.setColor(Color.WHITE);
    }

    @Override
    protected void renderTitle(SpriteBatch sb) {
        if (this.isLocked || !this.isSeen) {
            // 不调用 super.renderTitle：BaseMod CustomCard 会为子类生成 incremental 标题字体，
            // 在图鉴/启动器环境下可能触发 Pixmap/纹理生命周期异常。这里直接用已烘焙字体画“?”。
            com.badlogic.gdx.graphics.g2d.BitmapFont hiddenFont = VincentFonts.small(false);
            float hiddenScale = this.drawScale;
            String hiddenText = "? ? ?";
            if (hiddenFont != null) {
                hiddenFont.getData().setScale(hiddenScale);
                FontHelper.renderRotatedText(sb, hiddenFont, hiddenText,
                        this.current_x, this.current_y, 0.0F,
                        175.0F * this.drawScale * Settings.scale,
                        this.angle, false, Color.WHITE);
                return;
            }
            FontHelper.menuBannerFont.getData().setScale(this.drawScale * 1.25F);
            FontHelper.renderRotatedText(sb, FontHelper.menuBannerFont, hiddenText,
                    this.current_x, this.current_y, 0.0F,
                    175.0F * this.drawScale * Settings.scale,
                    this.angle, false, INK_COLOR);
            FontHelper.menuBannerFont.getData().setScale(1.0F);
            return;
        }
        com.badlogic.gdx.graphics.g2d.BitmapFont titleFont = VincentFonts.small(this.upgraded);
        if (titleFont == null) {
            Color color = this.upgraded ? UPGRADED_INK_COLOR : INK_COLOR;
            float scale = this.drawScale;
            if (this.name != null && this.name.length() > 6) {
                scale *= 0.85F;
            }
            FontHelper.cardTitleFont.getData().setScale(scale);
            FontHelper.renderRotatedText(sb, FontHelper.cardTitleFont, this.name,
                    this.current_x, this.current_y, 0.0F,
                    175.0F * this.drawScale * Settings.scale,
                    this.angle, false, color);
            return;
        }
        float scale = this.drawScale;
        if (this.name != null && this.name.length() > 6) {
            scale *= 0.85F;
        }
        titleFont.getData().setScale(scale);
        // 字体纹理已烘焙成深墨字 + 浅色细描边，这里用白色 tint 保持原色。
        FontHelper.renderRotatedText(sb, titleFont, this.name,
                this.current_x, this.current_y, 0.0F,
                175.0F * this.drawScale * Settings.scale,
                this.angle, false, Color.WHITE);
    }

    private static String cardImage(String imgName) {
        String path = FangaoMod.makeCardPath(imgName + ".png");
        return Gdx.files.internal(path).exists() ? path : FangaoMod.makeImagePath("ui/placeholder.png");
    }

    public int getNumber() {
        return currentNumber;
    }

    public int getBaseNumber() {
        return baseNumber;
    }

    public int getHue() {
        return hue;
    }

    public boolean hasNumber() {
        return baseNumber > 0;
    }

    public boolean isFrenzy() {
        return VincentState.isFrenzy();
    }

    /** 本次出牌是否触发约数（按旧 X 判定，供牌效内部判断）。 */
    protected boolean triggeredDivisor() {
        return currentNumber > 0 && VincentState.getX() % currentNumber == 0;
    }

    /** 本次出牌是否触发倍数（按旧 X 判定，供牌效内部判断）。 */
    protected boolean triggeredMultiple() {
        return currentNumber > 0 && currentNumber % VincentState.getX() == 0;
    }

    protected boolean triggeredEither() {
        return triggeredDivisor() || triggeredMultiple();
    }

    /** 少数卡牌在判定时视为同时满足约数与倍数（绝对整除）。 */
    public boolean treatsAsBothTriggers() {
        return false;
    }

    /** 修改当前实例的号数（仅对有号数的牌生效；1~12 循环）。 */
    public void setNumber(int value) {
        if (baseNumber <= 0) {
            return;
        }
        this.currentNumber = VincentState.wrapNumber(value);
        refreshMetaSuffix();
        this.initializeDescription();
    }

    public void changeNumber(int delta) {
        if (baseNumber <= 0) {
            return;
        }
        setNumber(this.currentNumber + delta);
    }

    /** 修改当前实例的色相（全谱重绘）。 */
    public void setHue(int newHue) {
        if (newHue < HUE_RED || newHue > HUE_BLUE) {
            return;
        }
        this.hue = newHue;
        applyCardBackground();
        refreshMetaSuffix();
        this.initializeDescription();
    }

    /** 把本牌的当前号数与色相复制给另一张同类型卡（用于 makeCopy）。 */
    public void copyNumberTo(AbstractVincentCard target) {
        if (target == null) {
            return;
        }
        if (target.baseNumber > 0 && this.currentNumber != target.baseNumber) {
            target.setNumber(this.currentNumber);
        }
        if (this.hue >= HUE_RED && this.hue <= HUE_BLUE && target.hue != this.hue) {
            target.setHue(this.hue);
        }
    }

    /** 追加「色相词条」与「保留」词条到卡面描述末尾。 */
    protected void refreshMetaSuffix() {
        if (this.baseDescription == null) {
            return;
        }
        StringBuilder sb = new StringBuilder(this.baseDescription);
        String meta = FangaoText.cardMeta(this.currentNumber, this.hue);
        if (!meta.isEmpty()) {
            sb.append(" NL ").append(meta);
        }
        String extraMeta = extraMetaSuffix();
        if (extraMeta != null && !extraMeta.isEmpty()) {
            sb.append(" NL ").append(extraMeta);
        }
        boolean showRetain = this.selfRetain || this.retain;
        this.retainHintShown = showRetain;
        if (showRetain) {
            sb.append(FangaoText.retainKeywordSuffix());
        }
        this.rawDescription = sb.toString();
    }

    /** 子类可追加到卡面元信息行的内容（例如著作牌显示所属著作池）。 */
    protected String extraMetaSuffix() {
        return "";
    }

    /** 动态赋予/失去保留时刷新卡面「保留」词条（类似风云的 RetainHint）。 */
    public void refreshRetainHint() {
        boolean want = this.selfRetain || this.retain;
        if (want != this.retainHintShown) {
            this.retainHintShown = want;
            this.initializeDescription();
        }
    }

    @Override
    public void initializeDescription() {
        if (this.baseDescription != null) {
            refreshMetaSuffix();
        }
        if (Settings.language == Settings.GameLanguage.ZHS && this.rawDescription != null) {
            this.rawDescription = FangaoKeywordSpacing.normalize(this.rawDescription);
        }
        super.initializeDescription();
    }

    /** 用本地化的 UPGRADE_DESCRIPTION 替换效果正文，同时保留末尾号数/色相元信息。 */
    protected void applyUpgradeDescription() {
        com.megacrit.cardcrawl.localization.CardStrings cs =
                CardCrawlGame.languagePack.getCardStrings(this.cardID);
        if (cs != null && cs.UPGRADE_DESCRIPTION != null && !cs.UPGRADE_DESCRIPTION.isEmpty()) {
            this.baseDescription = cs.UPGRADE_DESCRIPTION;
            refreshMetaSuffix();
        }
    }

    /** 根据当前状态把 baseDamage / baseBlock / magicNumber 切到对应数值（战斗外一律显示理性数值）。 */
    protected void syncStateStats() {
        boolean useFrenzy = isFrenzy() && VincentState.isInCombat();
        if (rationalDamage >= 0) {
            baseDamage = useFrenzy ? frenzyDamage : rationalDamage;
        }
        if (rationalBlock >= 0) {
            baseBlock = useFrenzy ? frenzyBlock : rationalBlock;
        }
        if (rationalMagic >= 0) {
            magicNumber = useFrenzy ? frenzyMagic : rationalMagic;
        }
    }

    @Override
    public void applyPowers() {
        syncStateStats();
        super.applyPowers();
    }

    @Override
    public void calculateCardDamage(AbstractMonster mo) {
        syncStateStats();
        super.calculateCardDamage(mo);
    }

    @Override
    public void use(AbstractPlayer p, AbstractMonster m) {
        if (isFrenzy()) {
            useFrenzy(p, m);
        } else {
            useRational(p, m);
        }
    }

    public abstract void useRational(AbstractPlayer p, AbstractMonster m);

    public abstract void useFrenzy(AbstractPlayer p, AbstractMonster m);
}
