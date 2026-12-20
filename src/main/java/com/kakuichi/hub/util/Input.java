package com.kakuichi.hub.util;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.regex.Pattern;

/** 画面と管理ツールの入力をDB保存前に検証する。URLとパスワードは専用処理で扱う。 */
public final class Input {
    private static final Pattern BAD = Pattern.compile("[<>\"'`\\\\;&|\\p{Cc}\\p{Cf}\\p{Cs}]");
    private Input() {}
    // ------------------------------------------------------------
    // 処理概要：form入力値をDB登録前に正規化する
    // 目的　　：表記ゆれ、登録エラー、画面表示不具合を防止する
    // 処理内容：全角英数字・記号・空白を半角化し、連続空白を整理する
    // 注意点　：日本語名称を維持するため、互換漢字の一括NFKC変換はしない
    // ------------------------------------------------------------
    public static String normalize(String raw) {
        if (raw == null) return "";
        StringBuilder out = new StringBuilder();
        raw.codePoints().forEach(c -> out.appendCodePoint(c == 0x3000 ? 32 : c >= 0xff01 && c <= 0xff5e ? c - 0xfee0 : c));
        return out.toString().trim().replaceAll(" +", " ");
    }
    public static String text(String raw, String label, int max, boolean required) {
        String value = normalize(raw);
        if (required && value.isEmpty()) throw new IllegalArgumentException(label + "を入力してください。");
        if (value.length() > max) throw new IllegalArgumentException(label + "は" + max + "文字以内で入力してください。");
        if (BAD.matcher(value).find() || value.codePoints().anyMatch(c -> c > 0xffff))
            throw new IllegalArgumentException(label + "に使用できない記号・制御文字が含まれています。");
        return value;
    }
    /** 将来のカタカナ専用項目向け。名称項目には一律に適用しない。 */
    public static String kana(String raw) {
        String value = normalize(raw);
        for (int c = 0xff61; c <= 0xff9f; c++) {
            String half = Character.toString(c);
            for (String mark : new String[]{"ﾞ", "ﾟ", ""}) {
                String full = Normalizer.normalize(half + mark, Normalizer.Form.NFKC);
                if (!full.equals(half + mark)) value = value.replace(full, half + mark);
            }
        }
        return value;
    }
    public static long number(String raw, String label, long min, long max) {
        String value = normalize(raw);
        if (!value.matches("[0-9]{1,18}")) throw new IllegalArgumentException(label + "は半角数字で入力してください。");
        long n = Long.parseLong(value);
        if (n < min || n > max) throw new IllegalArgumentException(label + "が範囲外です。");
        return n;
    }
    public static String date(String raw) {
        String value = normalize(raw);
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new IllegalArgumentException("日付はyyyy-MM-dd形式で入力してください。");
        try { return LocalDate.parse(value).toString(); }
        catch (RuntimeException e) { throw new IllegalArgumentException("日付が正しくありません。"); }
    }
}
