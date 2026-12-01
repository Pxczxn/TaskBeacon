package com.taskbeacon.common;

import java.util.Set;

public record BeaconConfig(int port, String token, boolean toast, boolean chat, boolean title, Set<String> whitelist) {
    public boolean isAppAllowed(String app) {
        return whitelist == null || whitelist.isEmpty() || whitelist.contains(app.toLowerCase());
    }
}
