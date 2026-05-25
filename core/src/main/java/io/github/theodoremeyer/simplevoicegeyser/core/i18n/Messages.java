package io.github.theodoremeyer.simplevoicegeyser.core.i18n;

import io.github.theodoremeyer.simplevoicegeyser.core.SvgCore;

import java.util.Locale;
import java.util.Map;

/**
 * Small server-side message helper for Geyser forms and in-game hints.
 */
public final class Messages {

    private static final Map<String, String> EN = Map.ofEntries(
            Map.entry("form.main.title", "Simple Voice Chat (SVG)"),
            Map.entry("form.main.groups", "Groups"),
            Map.entry("form.main.setPassword", "Set Password"),
            Map.entry("form.main.options", "Options"),
            Map.entry("form.main.adminMenu", "Admin Menu"),
            Map.entry("form.groups.noPermission", "You do not have permission to use groups."),
            Map.entry("form.groups.title", "Groups"),
            Map.entry("form.groups.groupName", "Group Name: {name}"),
            Map.entry("form.groups.notInGroup", "Player Not in Group"),
            Map.entry("form.groups.invite", "Invite"),
            Map.entry("form.groups.leave", "Leave"),
            Map.entry("form.groups.join", "Join"),
            Map.entry("form.groups.create", "Create"),
            Map.entry("form.common.workInProgress", "Work in progress"),
            Map.entry("form.options.title", "Options"),
            Map.entry("form.create.noPermission", "You do not have permission to create groups."),
            Map.entry("form.create.typeNoPermission", "You do not have permission to create this group type."),
            Map.entry("form.create.title", "Create a Group"),
            Map.entry("form.create.groupName", "Group Name"),
            Map.entry("form.create.groupNamePlaceholder", "name"),
            Map.entry("form.create.password", "password"),
            Map.entry("form.create.passwordOptional", "password (Optional)"),
            Map.entry("form.create.groupType", "Group Type"),
            Map.entry("form.create.persistent", "Persistent"),
            Map.entry("form.type.open", "Open"),
            Map.entry("form.type.normal", "Normal"),
            Map.entry("form.type.isolated", "Isolated"),
            Map.entry("form.join.title", "Join Group"),
            Map.entry("form.join.groupName", "Group Name"),
            Map.entry("form.join.password", "password"),
            Map.entry("form.password.title", "Set SVG Password"),
            Map.entry("form.password.input", "Password (between 8-32 characters)"),
            Map.entry("form.password.placeholder", "password"),
            Map.entry("password.lengthInvalid", "Password must be between 8 and 32 characters."),
            Map.entry("password.setSuccess", "Password set successfully."),
            Map.entry("form.admin.commands", "Commands"),
            Map.entry("form.admin.reloadConfig", "Reload Config"),
            Map.entry("form.admin.checkUpdates", "Check for Updates"),
            Map.entry("form.admin.title", "Admin Menu"),
            Map.entry("form.admin.selectCommand", "Select a command to execute."),
            Map.entry("hint.serverUses", "This Server Uses SimpleVoice-Geyser"),
            Map.entry("hint.setup", "To set it up, run /svg pswd [password]"),
            Map.entry("hint.joinWebsite", "Then join Via the server's SVG website")
    );

    private static final Map<String, String> ZH = Map.ofEntries(
            Map.entry("form.main.title", "Simple Voice Chat (SVG)"),
            Map.entry("form.main.groups", "群组"),
            Map.entry("form.main.setPassword", "设置密码"),
            Map.entry("form.main.options", "选项"),
            Map.entry("form.main.adminMenu", "管理员菜单"),
            Map.entry("form.groups.noPermission", "你没有使用群组的权限。"),
            Map.entry("form.groups.title", "群组"),
            Map.entry("form.groups.groupName", "群组名称：{name}"),
            Map.entry("form.groups.notInGroup", "玩家未加入群组"),
            Map.entry("form.groups.invite", "邀请"),
            Map.entry("form.groups.leave", "离开"),
            Map.entry("form.groups.join", "加入"),
            Map.entry("form.groups.create", "创建"),
            Map.entry("form.common.workInProgress", "功能开发中"),
            Map.entry("form.options.title", "选项"),
            Map.entry("form.create.noPermission", "你没有创建群组的权限。"),
            Map.entry("form.create.typeNoPermission", "你没有创建此群组类型的权限。"),
            Map.entry("form.create.title", "创建群组"),
            Map.entry("form.create.groupName", "群组名称"),
            Map.entry("form.create.groupNamePlaceholder", "名称"),
            Map.entry("form.create.password", "密码"),
            Map.entry("form.create.passwordOptional", "密码（可选）"),
            Map.entry("form.create.groupType", "群组类型"),
            Map.entry("form.create.persistent", "常驻群组"),
            Map.entry("form.type.open", "开放"),
            Map.entry("form.type.normal", "普通"),
            Map.entry("form.type.isolated", "隔离"),
            Map.entry("form.join.title", "加入群组"),
            Map.entry("form.join.groupName", "群组名称"),
            Map.entry("form.join.password", "密码"),
            Map.entry("form.password.title", "设置 SVG 密码"),
            Map.entry("form.password.input", "密码（8-32 个字符）"),
            Map.entry("form.password.placeholder", "密码"),
            Map.entry("password.lengthInvalid", "密码长度必须在 8 到 32 个字符之间。"),
            Map.entry("password.setSuccess", "密码设置成功。"),
            Map.entry("form.admin.commands", "命令"),
            Map.entry("form.admin.reloadConfig", "重载配置"),
            Map.entry("form.admin.checkUpdates", "检查更新"),
            Map.entry("form.admin.title", "管理员菜单"),
            Map.entry("form.admin.selectCommand", "选择要执行的命令。"),
            Map.entry("hint.serverUses", "此服务器使用 SimpleVoice-Geyser"),
            Map.entry("hint.setup", "请使用 /svg pswd [password] 设置密码"),
            Map.entry("hint.joinWebsite", "然后通过服务器的 SVG 网页加入语音")
    );

    private Messages() {}

    /**
     * Resolve a localized message and replace named placeholders.
     * @param key message key
     * @param params name/value placeholder pairs
     * @return localized message
     */
    public static String msg(String key, Object... params) {
        String template = activeDictionary().getOrDefault(key, EN.getOrDefault(key, key));
        if (params.length % 2 != 0) {
            return template;
        }

        for (int i = 0; i < params.length; i += 2) {
            template = template.replace(
                    "{" + params[i] + "}",
                    String.valueOf(params[i + 1])
            );
        }
        return template;
    }

    private static Map<String, String> activeDictionary() {
        return switch (configuredLanguage()) {
            case "zh_cn" -> ZH;
            default -> EN;
        };
    }

    private static String configuredLanguage() {
        String configured = SvgCore.getConfig().LANGUAGE.get();
        if (configured == null || configured.isBlank() || "auto".equalsIgnoreCase(configured)) {
            return Locale.getDefault().getLanguage().equalsIgnoreCase("zh") ? "zh_cn" : "en_us";
        }

        String normalized = configured.toLowerCase(Locale.ROOT).replace('-', '_');
        if (normalized.startsWith("zh")) {
            return "zh_cn";
        }
        return "en_us";
    }
}
