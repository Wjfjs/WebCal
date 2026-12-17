package com.webcal.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HistoryStore {

    static final int MAX_SIZE = 50;

    /** 앞쪽이 최신. */
    private final LinkedList<HistoryEntry> entries = new LinkedList<>();

    public synchronized void add(HistoryEntry entry) {
        entries.addFirst(entry);
        if (entries.size() > MAX_SIZE) {
            entries.removeLast();
        }
    }

    public synchronized List<HistoryEntry> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public synchronized void clear() {
        entries.clear();
    }
}
