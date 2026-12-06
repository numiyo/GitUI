package com.gitui.core;

/** README 末尾的「本仓库由 GitUI 管理」署名行，幂等追加。 */
public final class ReadmeSignature {

    public static final String MARKER = "本仓库使用 **GitUI**";
    private static final String BLOCK = "\n---\n\n> " + MARKER + " 桌面客户端进行版本管理。\n";

    private ReadmeSignature() {
    }

    public static boolean present(String markdown) {
        return markdown != null && markdown.contains(MARKER);
    }

    public static String apply(String markdown) {
        if (markdown == null) {
            return null;
        }
        if (present(markdown)) {
            return markdown;
        }
        String text = markdown.replace("\r\n", "\n");
        if (!text.endsWith("\n")) {
            text = text + "\n";
        }
        return text + BLOCK;
    }

    public static String remove(String markdown) {
        if (markdown == null) {
            return null;
        }
        return markdown.replace(BLOCK, "").replace("\n---\n\n> " + MARKER + " 桌面客户端进行版本管理。", "")
                .replace(MARKER + " 桌面客户端进行版本管理。", "").trim() + "\n";
    }
}
