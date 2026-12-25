package dev.minefy;

import java.util.*;

/** A queue is a snapshot. Editing a playlist or switching tabs does not skip the playing song. */
public final class PlayQueue {
    public enum Repeat { OFF, ALL, ONE;
        public Repeat next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private final Random random;
    private List<Track> original = List.of();
    private final ArrayList<Track> order = new ArrayList<>();
    private int index;
    private boolean shuffle;
    private Repeat repeat;

    public PlayQueue(boolean shuffle, Repeat repeat, Random random) {
        this.shuffle = shuffle;
        this.repeat = repeat;
        this.random = random;
    }

    public Track current() { return order.isEmpty() ? null : order.get(index); }
    public boolean shuffled() { return shuffle; }
    public Repeat repeat() { return repeat; }
    public void cycleRepeat() { repeat = repeat.next(); }
    public void clear() { original = List.of(); order.clear(); index = 0; }

    public void start(List<Track> tracks, Track selected) {
        clear();
        original = List.copyOf(new LinkedHashSet<>(tracks));
        if (original.isEmpty()) return;
        order.addAll(original);
        if (shuffle) {
            Collections.shuffle(order, random);
            if (order.contains(selected)) Collections.swap(order, 0, order.indexOf(selected));
        } else {
            index = Math.max(0, order.indexOf(selected));
        }
    }

    public void toggleShuffle() {
        shuffle = !shuffle;
        if (order.isEmpty()) return;
        if (shuffle) {
            Collections.shuffle(order.subList(index + 1, order.size()), random);
        } else {
            Track selected = current();
            order.clear();
            order.addAll(original);
            index = order.indexOf(selected);
        }
    }

    /** Manual skips ignore repeat-one. Automatic advance respects it. */
    public void advance(boolean manual) {
        if (order.isEmpty() || (!manual && repeat == Repeat.ONE)) return;
        if (index + 1 < order.size()) { index++; return; }
        if (repeat != Repeat.ALL && !manual) { clear(); return; }
        Track previous = current();
        index = 0;
        if (shuffle && order.size() > 1) {
            Collections.shuffle(order, random);
            if (current().equals(previous)) Collections.swap(order, 0, 1);
        }
    }

    public void previous() {
        if (!order.isEmpty()) index = (index + order.size() - 1) % order.size();
    }
}
