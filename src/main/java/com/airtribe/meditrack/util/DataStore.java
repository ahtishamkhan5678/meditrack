package com.airtribe.meditrack.util;

import com.airtribe.meditrack.entity.MedicalEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Generic in-memory store keyed by entity ID (generics + bounded type).
 * Insertion order is preserved so listings are stable.
 */
public class DataStore<T extends MedicalEntity> {

    private final Map<String, T> items = new LinkedHashMap<>();

    public void save(T item) {
        items.put(item.getId(), item);
    }

    public Optional<T> findById(String id) {
        return Optional.ofNullable(items.get(id));
    }

    public List<T> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(items.values()));
    }

    public boolean exists(String id) {
        return items.containsKey(id);
    }

    public boolean delete(String id) {
        return items.remove(id) != null;
    }

    public int size() {
        return items.size();
    }

    public void clear() {
        items.clear();
    }
}
