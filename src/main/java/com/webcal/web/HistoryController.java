package com.webcal.web;

import com.webcal.service.HistoryEntry;
import com.webcal.service.HistoryStore;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryStore historyStore;

    public HistoryController(HistoryStore historyStore) {
        this.historyStore = historyStore;
    }

    @GetMapping
    public List<HistoryEntry> list() {
        return historyStore.findAll();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear() {
        historyStore.clear();
    }
}
