package com.taskbeacon.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class EventQueue {
    private static final int MAX_SEEN = 512;

    private final Queue<TaskEvent> pending = new ConcurrentLinkedQueue<>();
    private final LinkedHashMap<String, Boolean> seen = new LinkedHashMap<String, Boolean>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > MAX_SEEN;
        }
    };

    public synchronized boolean enqueue(TaskEvent event) {
        if (!event.id().isEmpty() && seen.put(event.id(), Boolean.TRUE) != null) {
            return false;
        }
        return pending.offer(event);
    }

    public List<TaskEvent> drain() {
        List<TaskEvent> drained = new ArrayList<>();
        TaskEvent event;
        while ((event = pending.poll()) != null) {
            drained.add(event);
        }
        return drained;
    }

    public int pendingSize() {
        return pending.size();
    }
}
