package dev.minefy;

import java.nio.file.*;
import java.util.*;

public final class Checks {
    private static int checks;
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Check failed: " + (checks + 1));
        checks++;
    }

    private static void checkToastMotion() {
        ToastMotion animation = new ToastMotion();
        long slide = ToastMotion.SLIDE_NS, exit = ToastMotion.EXIT_AFTER_NS;
        check(!animation.showing() && animation.opacity(0) == 0);
        animation.setShowing(true, 0);
        check(animation.showing() && animation.opacity(0) == 0);
        check(animation.opacity(slide / 2) == 0.5f);
        check(animation.opacity(slide) == 1 && animation.opacity(exit) == 1);
        check(ToastMotion.slide(0) == 0 && ToastMotion.slide(1) == 1);
        check(ToastMotion.tint(0xffedf6fa, 0.5f) == 0x80edf6fa);
        check(ToastMotion.tint(0x90000000, 0.5f) == 0x48000000);
        check(ToastMotion.tint(0xff70edbe, 1) == 0xff70edbe);
        check(ToastMotion.tint(0xff70edbe, 0) >>> 24 == 0);
        animation.setShowing(false, exit);
        check(!animation.showing() && animation.opacity(exit) == 1);
        check(animation.opacity(exit + slide / 2) == 0.5f);
        check(animation.opacity(exit + slide) == 0);
        float last = 1;
        for (int i = 1; i <= 60; i++) {
            float a = animation.opacity(exit + i * slide / 60);
            check(a >= 0 && a <= last && ToastMotion.slide(a) <= ToastMotion.slide(last));
            last = a;
        }
        // A second song during the exit reverses the motion without flashing.
        animation.setShowing(true, exit + slide / 2);
        check(animation.opacity(exit + slide / 2) == 0.5f);
        check(animation.opacity(exit + slide) == 1);
        animation.setShowing(true, exit + slide);
        check(animation.opacity(exit + slide) == 1);
    }

    public static void main(String[] args) throws Exception {
        checkToastMotion();
        check(Timeline.format(198000).equals("3:18"));
        check(Timeline.remaining(198000,208000).equals("-0:10"));
        check(Timeline.remaining(198500,208000).equals("-0:10"));
        check(Timeline.remaining(208000,208000).equals("-0:00"));
        check(Timeline.format(0).equals("0:00"));
        check(Timeline.format(-1).equals("0:00"));
        check(Timeline.target(8,10,218,208000) == 0);
        check(Timeline.target(114,10,218,208000) == 104000);
        check(Timeline.target(208,10,218,208000) == 198000);
        check(Timeline.target(270,10,218,208000) == 208000);
        check(Timeline.target(10,10,10,208000) == 0);
        check(Timeline.pixel(0,0,10,218) == 10);
        check(Timeline.pixel(198000,208000,10,218) == 208);
        check(Timeline.pixel(300000,208000,10,218) == 218);
        // The volume control reuses the timeline coordinate math on a 0 to 100 scale.
        // Check both the smallest supported layout and the full-size panel.
        for (int width : new int[] {50, 94}) {
            int left = 32, right = left + width;
            check(Timeline.target(left - 1, left, right, 100) == 0);
            check(Timeline.target(right + 1, left, right, 100) == 100);
            check(Timeline.pixel(-1, 100, left, right) == left);
            check(Timeline.pixel(101, 100, left, right) == right);
            for (int x = left; x <= right; x++) {
                long value = Timeline.target(x, left, right, 100);
                check(Timeline.pixel(value, 100, left, right) == x);
            }
        }
        Track a = Track.from("sounds/music/game/sweden.ogg", "C418 - Sweden");
        Track b = Track.from("sounds/records/pigstep.ogg", "Lena Raine - Pigstep");
        Track c = Track.from("sounds/music/menu/mutation.ogg", "C418 - Mutation");
        var songs = List.of(a,b,c);
        check(Track.key(a.path()).equals("music.game.sweden"));
        check(Track.key(b.path()).equals("jukebox_song.minecraft.pigstep"));
        check(b.disc() && !a.disc() && b.matches(" LENA ") && a.matches("SwE"));
        var q = new PlayQueue(false,PlayQueue.Repeat.OFF,new Random(42));
        q.start(List.of(),null);
        q.previous(); q.advance(false);
        check(q.current() == null);
        q.start(songs,b);
        check(q.current() == b);
        q.advance(false); check(q.current() == c);
        q.advance(false); check(q.current() == null);
        q.start(songs,c);
        q.cycleRepeat();
        q.advance(false); check(q.current() == a);
        q.previous(); check(q.current() == c);
        q.cycleRepeat();
        q.advance(false); check(q.current() == c);
        q.advance(true); check(q.current() == a);
        q.toggleShuffle(); check(q.current() == a);
        q.advance(true);
        Track same = q.current();
        q.previous(); check(q.current() == a);
        q.advance(true); check(q.current() == same);
        q.toggleShuffle(); check(q.current() == same);
        q.cycleRepeat();
        q.cycleRepeat();
        q.toggleShuffle();
        q.start(List.of(a,b,c,b),b); check(q.current() == b);
        for(int i=0; i<100; i++) {
            var seen = new HashSet<Track>();
            Track last = null;
            for(int j=0; j<3; j++) {
                last = q.current();
                check(seen.add(last));
                q.advance(false);
            }
            check(q.current() != last);
        }
        q.start(List.of(c),null);
        q.advance(false); check(q.current() == c);
        q.clear(); check(q.current() == null);
        Path folder = Files.createTempDirectory("minefy-checks");
        Path file = folder.resolve("minefy.json");
        try {
            var lib = new Library(file);
            check(!lib.renameOrCreate(null,"  "));
            check(lib.renameOrCreate(null,"Dusk"));
            check(!lib.renameOrCreate(null,"dusk"));
            check(lib.renameOrCreate(null,"Chill"));
            lib.toggle(null,c);
            lib.toggle("Dusk",b); lib.toggle("Dusk",a);
            check(lib.renameOrCreate("Dusk","Golden Hour"));
            check(!lib.renameOrCreate("Golden Hour","Chill"));
            lib.queue.toggleShuffle();
            lib.queue.cycleRepeat(); lib.save();
            lib = new Library(file);
            check(lib.names().equals(List.of("Golden Hour","Chill")));
            check(new ArrayList<>(lib.ids("Golden Hour")).equals(List.of(b.path(),a.path())));
            check(lib.ids(null).contains(c.path()));
            check(lib.queue.shuffled() && lib.queue.repeat() == PlayQueue.Repeat.ALL);
            lib.toggle("Golden Hour",b); lib.toggle(null,c);
            lib.delete("Chill");
            lib = new Library(file);
            check(lib.names().equals(List.of("Golden Hour")) && lib.ids("Golden Hour").equals(Set.of(a.path())));
            check(lib.ids(null).isEmpty());
            check(lib.nowPlaying());
            lib.toggleNowPlaying();
            check(!lib.nowPlaying());
            lib = new Library(file);
            check(!lib.nowPlaying());
            check(lib.names().equals(List.of("Golden Hour")) && lib.ids("Golden Hour").contains(a.path()));
            check(lib.queue.shuffled() && lib.queue.repeat() == PlayQueue.Repeat.ALL);
            lib.toggleNowPlaying();
            check(new Library(file).nowPlaying());
            Files.writeString(file, "{}");
            check(new Library(file).nowPlaying());
            Files.writeString(file,"{bad");
            lib = new Library(file); lib.save();
            check(!lib.warning.isEmpty() && Files.readString(file).equals("{bad"));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(folder);
        }
        System.out.println("PASS: " + checks + " assertions");
    }
}
