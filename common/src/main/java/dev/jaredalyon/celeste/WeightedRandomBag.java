package dev.jaredalyon.celeste;
// From https://gamedev.stackexchange.com/a/162987

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class WeightedRandomBag<T> {

    private record Entry<T>(double accumulatedWeight, T object) {}

    private final List<Entry<T>> entries = new ArrayList<>();
    private double accumulatedWeight;

    public void addEntry(T object, double weight) {
        accumulatedWeight += weight;
        entries.add(new Entry<>(accumulatedWeight, object));
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public T getRandom() {
        double r = ThreadLocalRandom.current().nextDouble() * accumulatedWeight;
        for (Entry<T> entry : entries) {
            if (entry.accumulatedWeight() >= r) {
                return entry.object();
            }
        }
        // Should only happen when there are no entries
        return null;
    }
}
