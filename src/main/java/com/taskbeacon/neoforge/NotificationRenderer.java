package com.taskbeacon.neoforge;

import com.taskbeacon.common.BeaconConfig;
import com.taskbeacon.common.TaskEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class NotificationRenderer {
    private NotificationRenderer() {
    }

    public static void show(TaskEvent event, BeaconConfig config) {
        if (!config.isAppAllowed(event.app())) {
            TaskBeaconMod.LOGGER.info("TaskBeacon skipped (not in whitelist): {}", event.app());
            return;
        }
        TaskBeaconMod.LOGGER.info("TaskBeacon notifying: {} - {} ({})", event.app(), event.task(), event.status());
        Minecraft minecraft = Minecraft.getInstance();
        Component status = statusText(event.status());
        // Toast 副标题支持多行渲染（font.split 按行绘制），三行结构化文案
        Component toastBody = Component.translatable("taskbeacon.toast.body", event.app(), event.task(), status);

        if (config.toast()) {
            // add() 不分行（\n 会画成缺字形方块），必须用 multiline() 走 font.split 预分行，再手动入队
            SystemToast toast = SystemToast.multiline(minecraft, new SystemToast.SystemToastId(),
                    Component.translatable("taskbeacon.toast.title"), toastBody);
            minecraft.getToasts().addToast(toast);
        }
        if (config.chat()) {
            LocalPlayer player = minecraft.player;
            if (player != null) {
                player.sendSystemMessage(Component.translatable("taskbeacon.chat", event.app(), event.task(), status));
            }
        }
        if (config.title()) {
            // 屏幕标题是单行渲染，副标题用紧凑格式
            minecraft.gui.setTitle(Component.translatable("taskbeacon.title"));
            minecraft.gui.setSubtitle(Component.translatable("taskbeacon.subtitle", event.app(), event.task()));
            minecraft.gui.resetTitleTimes();
        }
    }

    private static Component statusText(String status) {
        return switch (status) {
            case TaskEvent.STATUS_COMPLETED, TaskEvent.STATUS_NEEDS_INPUT ->
                    Component.translatable("taskbeacon.status." + status);
            default -> Component.literal(status);
        };
    }
}
