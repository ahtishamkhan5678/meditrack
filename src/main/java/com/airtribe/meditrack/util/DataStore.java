package com.airtribe.meditrack.util;

import com.airtribe.meditrack.entity.MedicalEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Generic in-memory store keyed by entity ID (generics with a bounded type).
 *
 * <p>Backed by a {@link LinkedHashMap} (a {@link HashMap} that keeps insertion order), so lookup
 * by ID is O(1) and listings are stable. Methods are synchronized because the reminder thread
 * reads appointments while the menu thread changes them. Lists and iterators are snapshots, so
 * looping over the store while adding to it never throws ConcurrentModificationException.
 *
 * @param <T> type of entity stored
 */
public class DataStore<T extends MedicalEntity> implements Iterable<T> {

    private final Map<String, T> items = new LinkedHashMap<>();

    /** Adds the item, or replaces the one with the same ID. */
    public synchronized void save(T item) {
        items.put(item.getId(), item);
    }

    public synchronized Optional<T> findById(String id) {
        return Optional.ofNullable(items.get(id));
    }

    /** All items in insertion order. */
    public synchronized List<T> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(items.values()));
    }

    /** All items sorted by the given comparator. */
    public List<T> findAll(Comparator<? super T> order) {
        List<T> sorted = new ArrayList<>(findAll());
        sorted.sort(order);
        return sorted;
    }

    public synchronized boolean exists(String id) {
        return items.containsKey(id);
    }

    public synchronized boolean delete(String id) {
        return items.remove(id) != null;
    }

    /** Swaps the whole content in one step (used when loading saved data). */
    public synchronized void replaceAll(Collection<? extends T> newItems) {
        items.clear();
        for (T item : newItems) {
            items.put(item.getId(), item);
        }
    }

    public synchronized int size() {
        return items.size();
    }

    public synchronized void clear() {
        items.clear();
    }

    /** Read-only iterator over a snapshot, which makes {@code for (T item : store)} work. */
    @Override
    public Iterator<T> iterator() {
        return findAll().iterator();
    }
}
