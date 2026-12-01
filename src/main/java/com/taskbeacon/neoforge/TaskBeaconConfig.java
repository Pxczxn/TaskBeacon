package com.taskbeacon.neoforge;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public final class TaskBeaconConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue PORT;
    public static final ModConfigSpec.ConfigValue<String> TOKEN;
    public static final ModConfigSpec.BooleanValue TOAST;
    public static final ModConfigSpec.BooleanValue CHAT;
    public static final ModConfigSpec.BooleanValue SCREEN_TITLE;
    public static final ModConfigSpec.ConfigValue<String> WHITELIST;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.translation("taskbeacon.config.section.server").push("server");
        PORT = builder
                .translation("taskbeacon.config.port")
                .comment("Local HTTP port. Requires a game restart to take effect.")
                .defineInRange("port", 18921, 1024, 65535);
        TOKEN = builder
                .translation("taskbeacon.config.token")
                .comment("Optional access token. Requires a game restart to take effect.")
                .define("token", "");
        builder.pop();

        builder.translation("taskbeacon.config.section.notification").push("notification");
        TOAST = builder
                .translation("taskbeacon.config.toast")
                .comment("Show an achievement-style popup in the top-right corner.")
                .define("toast", true);
        CHAT = builder
                .translation("taskbeacon.config.chat")
                .comment("Print a message in the chat log.")
                .define("chat", true);
        SCREEN_TITLE = builder
                .translation("taskbeacon.config.screenTitle")
                .comment("Show a large title in the center of the screen.")
                .define("screenTitle", true);
        builder.pop();

        WHITELIST = builder
                .translation("taskbeacon.config.whitelist")
                .comment("Comma-separated app names. Empty allows every app.")
                .define("whitelist", "");

        SPEC = builder.build();
    }

    public static Set<String> whitelist() {
        return parseWhitelist(WHITELIST.get());
    }

    public static Set<String> parseWhitelist(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
