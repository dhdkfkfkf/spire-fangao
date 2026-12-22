package com.fangao.sts.util;

import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.GameDictionary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 中文卡面的词条归一化。
 *
 * <p>游戏的中文描述解析（{@code AbstractCard.initializeDescriptionCN}）按空格切词，
 * 再用整词查 {@code GameDictionary.keywords}，且不会自动剥掉词尾标点。
 * 因此中文卡面里的「狂热」「理性」「保留」「格挡」等词条必须两侧单独成词。
 * 这里在解析前把已注册的中文词条两侧补空格；长词优先，避免
 * {@code fangao:消耗堆} / {@code fangao:红} 被更短的词条拆开。
 */
public final class FangaoKeywordSpacing {

    private FangaoKeywordSpacing() {
    }

    public static String normalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        if (Settings.language != Settings.GameLanguage.ZHS) {
            return text;
        }
        return normalize(text, GameDictionary.keywords.keySet());
    }

    static String normalize(String text, Iterable<String> keywords) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        List<String> names = new ArrayList<String>();
        for (String keyword : keywords) {
            if (keyword != null && !keyword.isEmpty()
                    && keyword.charAt(0) != '[' && containsCjk(keyword)) {
                names.add(keyword);
            }
        }
        if (names.isEmpty()) {
            return text;
        }
        Collections.sort(names, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return b.length() - a.length();
            }
        });

        StringBuilder out = new StringBuilder(text.length() + 24);
        int index = 0;
        while (index < text.length()) {
            String matched = null;
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i);
                if (text.startsWith(name, index)) {
                    matched = name;
                    break;
                }
            }
            if (matched == null) {
                out.append(text.charAt(index));
                index++;
                continue;
            }
            appendSpace(out);
            out.append(matched);
            appendSpace(out);
            index += matched.length();
        }
        return out.toString().replaceAll(" {2,}", " ").replaceAll(" +$", "");
    }

    private static void appendSpace(StringBuilder out) {
        if (out.length() > 0 && out.charAt(out.length() - 1) != ' ') {
            out.append(' ');
        }
    }

    private static boolean containsCjk(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u4e00' && c <= '\u9fff') {
                return true;
            }
        }
        return false;
    }
}
