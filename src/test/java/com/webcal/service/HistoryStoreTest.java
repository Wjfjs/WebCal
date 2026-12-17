package com.webcal.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HistoryStoreTest {

    private final HistoryStore store = new HistoryStore();

    @Test
    void startsEmpty() {
        assertThat(store.findAll()).isEmpty();
    }

    @Test
    void returnsNewestFirst() {
        store.add(new HistoryEntry("1+1", "2"));
        store.add(new HistoryEntry("2+2", "4"));

        assertThat(store.findAll()).containsExactly(
                new HistoryEntry("2+2", "4"),
                new HistoryEntry("1+1", "2"));
    }

    // 테스트 15
    @Test
    void keepsAtMost50EntriesDroppingTheOldest() {
        for (int i = 1; i <= 51; i++) {
            store.add(new HistoryEntry("expr" + i, String.valueOf(i)));
        }

        assertThat(store.findAll()).hasSize(50);
        assertThat(store.findAll().getFirst().expression()).isEqualTo("expr51");
        assertThat(store.findAll().getLast().expression()).isEqualTo("expr2");
    }

    @Test
    void clearRemovesEverything() {
        store.add(new HistoryEntry("1+1", "2"));

        store.clear();

        assertThat(store.findAll()).isEmpty();
    }
}
