package dev.minefy;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

import static dev.minefy.Widgets.*;

/** Compact layout down to the game's 320 x 240 minimum scaled resolution. */
public final class MinefyScreen extends GameUi.Panel {
    private final Screen parent;
    private final Player player = Player.get();
    private final Library library = player.library;
    private final PlayQueue queue = library.queue;
    private final Map<String,Track> all = player.scan();
    private enum View { ALL, LIKED, DISCS, PLAYLIST }
    private View view = View.ALL;
    private String playlist, query = "";
    private List<Track> visible = List.of();
    private int left, top, right, bottom, split, content, foot, rowH, rows, offset, navRows, navOffset;
    private EditBox search;
    private final List<Tile> dynamic = new ArrayList<>();
    private Tile shuffle, previous, play, next, repeat, stop;
    private SeekBar seekBar;
    private VolumeBar volume;
    private Tile mute, notifications;
    private boolean dirty;

    public MinefyScreen(Screen parent) {
        super(Component.literal("Minefy"));
        this.parent = parent;
    }

    public static Button noteButton(Screen parent, int x, int y) {
        class NoteButton extends GameUi.Note {
            NoteButton(int px, int py) {
                super(px, py, 20, 20, Component.literal("Minefy"),
                        b -> GameAccess.open(new MinefyScreen(parent)));
                setTooltip(Tooltip.create(Component.literal("Minefy • Music Player")));
            }
            @Override protected void drawNote(GuiGraphicsExtractor g) {
                extractDefaultSprite(g);
                Icon.NOTE.draw(g, getX()+10, getY()+11, 0xff19202a);
                Icon.NOTE.draw(g, getX()+10, getY()+10, Player.active() ? MINT : TEXT);
            }
        }
        return new NoteButton(x,y);
    }

    @Override public void onClose() { GameAccess.open(parent); }
    @Override public boolean isPauseScreen() { return parent.isPauseScreen(); }

    @Override protected void init() {
        if (volume != null) volume.save();
        dynamic.clear();
        int w = Math.min(510, width-12), h = Math.min(364, height-12);
        left = (width-w)/2; top = (height-h)/2;
        right = left+w; bottom = top+h;
        split = left + Math.clamp(w/4, 96, 127);
        content = top+32; foot = bottom-60;
        rowH = h < 265 ? 23 : 26;
        rows = Math.max(1, (foot-content-25)/rowH);
        navRows = Math.max(1, (foot-content-116)/19);
        search = addRenderableWidget(new EditBox(font, split+7, top+7, right-split-42, 18, Component.literal("Search songs")));
        search.setMaxLength(80);
        search.setHint(Component.literal("Search by title or artist"));
        search.setValue(query);
        search.setResponder(s -> { query = s; offset = 0; dirty = true; });
        addRenderableWidget(new Tile(right-28, top+6, 22, 20, "Back", this::onClose, (g,t,hot) -> {
            if (hot) t.fill(g, OVER);
            Icon.CLOSE.draw(g,t.cx(),t.cy(),hot ? MINT : TEXT);
        }));
        nav(View.ALL, 0, Icon.NOTE, "All Songs");
        nav(View.LIKED, 1, Icon.HEART, "Liked Songs");
        nav(View.DISCS, 2, Icon.DISC, "Music Discs");
        addRenderableWidget(new Tile(split-25, content+69, 19, 18, "New Playlist",
                () -> GameAccess.open(new PlaylistScreen(this, null, null)), (g,t,hot) -> {
                    t.fill(g, hot ? OVER : SOFT);
                    Icon.ADD.draw(g,t.cx(),t.cy(),MINT);
                }));
        notifications = addRenderableWidget(new Tile(left+5,foot-24,split-left-10,20,"",
                () -> { player.toggleNowPlaying(); syncControls(); }, (g,t,hot) -> {
                    if (hot) t.fill(g, OVER);
                    boolean on = library.nowPlaying();
                    int x = t.getRight()-23, y = t.cy();
                    g.text(font,"Now Playing",t.getX()+4,y-4,hot ? MINT : TEXT,false);
                    g.fill(x,y-5,x+19,y+5,on ? MINT : EDGE);
                    int knob = on ? x+10 : x+2;
                    g.fill(knob,y-3,knob+7,y+3,on ? INK : TEXT);
                }));
        controls();
        refresh();
    }

    private void nav(View tab, int row, Icon icon, String label) {
        addRenderableWidget(new Tile(left+5,content+4+row*21,split-left-10,20,label,
                () -> choose(tab, null), (g,t,hot) -> {
                    boolean on = view == tab;
                    if (hot || on) t.fill(g, hot ? OVER : SELECT);
                    int color = on ? MINT : TEXT;
                    icon.draw(g,t.getX()+10,t.cy(),tab==View.LIKED ? PINK : color);
                    g.text(font,fit(font,label,t.getWidth()-22),t.getX()+20,t.cy()-4,color,false);
                }));
    }

    private void choose(View tab, String name) {
        view = tab; playlist = name; offset = 0;
        query = "";
        if (search != null) search.setValue("");
        dirty = true;
    }

    void openPlaylist(String name) {
        if (name == null) choose(View.ALL, null);
        else {
            choose(View.PLAYLIST, name);
            navOffset = Math.max(0, library.names().indexOf(name)-navRows+1);
        }
    }

    private String heading() {
        return switch (view) {
            case ALL -> "All Songs";
            case LIKED -> "Liked Songs";
            case DISCS -> "Music Discs";
            case PLAYLIST -> playlist;
        };
    }

    private void addDynamic(Tile tile) { dynamic.add(addRenderableWidget(tile)); }

    private void refresh() {
        dirty = false;
        if (dynamic.contains(getFocused())) clearFocus();
        dynamic.forEach(this::removeWidget);
        dynamic.clear();
        var names = library.names();
        navOffset = Math.clamp(navOffset, 0, Math.max(0,names.size()-navRows));
        for (int i=0; i<navRows && navOffset+i<names.size(); i++) {
            String name = names.get(navOffset+i);
            addDynamic(new Tile(left+5, content+90+i*19, split-left-11, 18, name,
                    () -> choose(View.PLAYLIST, name), (g,t,hot) -> {
                        boolean on = name.equals(playlist);
                        if (on || hot) t.fill(g, hot ? OVER : SELECT);
                        g.text(font, fit(font,name,t.getWidth()-10),t.getX()+5,t.cy()-4,on ? MINT : SUB,false);
                    }));
        }
        if (playlist != null) addDynamic(new Tile(right-25,content+2,19,18,"Rename or delete playlist",
                () -> GameAccess.open(new PlaylistScreen(this, null, playlist)), (g,t,hot) -> {
                    if (hot) t.fill(g,OVER);
                    Icon.EDIT.draw(g,t.cx(),t.cy(),hot ? MINT : SUB);
                }));

        var songs = switch (view) {
            case ALL -> all.values().stream();
            case DISCS -> all.values().stream().filter(Track::disc);
            case LIKED, PLAYLIST -> library.ids(playlist).stream().map(all::get).filter(Objects::nonNull);
        };
        visible = songs.filter(s -> s.matches(query)).toList();
        offset = Math.clamp(offset, 0, Math.max(0,visible.size()-rows));
        for (int i=0; i<rows && i+offset<visible.size(); i++) {
            addRow(visible.get(i+offset),content+23+i*rowH,i+offset);
        }
        syncControls();
    }

    private void addRow(Track song, int y, int index) {
        int x = split+6;
        addDynamic(new Tile(x,y,right-50-x,rowH-1,song.title()+" • "+song.artist(),
                () -> {
                    if (song.equals(queue.current())) player.pauseOrResume();
                    else player.play(visible,song);
                }, (g,t,hot) -> {
                    boolean current = song.equals(queue.current());
                    if (hot || current) t.fill(g,hot ? OVER : SELECT);
                    if (hot || current) {
                        (current && !player.paused ? Icon.PAUSE : Icon.PLAY).draw(g,x+10,t.cy(),MINT);
                    } else {
                        String n = Integer.toString(index+1);
                        g.text(font,n,x+10-font.width(n)/2,t.cy()-4,SUB,false);
                    }
                    g.text(font,fit(font,song.title(),t.getWidth()-23),x+20,t.cy()-9,current ? MINT : TEXT,false);
                    g.text(font,fit(font,song.artist(),t.getWidth()-23),x+20,t.cy()+1,SUB,false);
                }));
        boolean liked = library.ids(null).contains(song.path());
        addDynamic(new Tile(right-49,y,20,rowH-1, liked ? "Remove from Liked Songs" : "Like song",
                () -> { library.toggle(null,song); dirty = true; }, (g,t,hot) -> {
                    if (hot) t.fill(g,OVER);
                    (liked ? Icon.HEART : Icon.EMPTY).draw(g,t.cx(),t.cy(),liked || hot ? PINK : SUB);
                }));
        addDynamic(new Tile(right-28,y,20,rowH-1,"Manage playlists",
                () -> GameAccess.open(new PlaylistScreen(this,song,null)), (g,t,hot) -> {
                    if (hot) t.fill(g,OVER);
                    Icon.ADD.draw(g,t.cx(),t.cy(),hot ? MINT : SUB);
                }));
    }

    private Tile control(int x, int w, Runnable action, Icon icon) {
        return addRenderableWidget(new Tile(x,foot+7,w,26,"",action,(g,t,hot) -> {
            boolean main = icon == Icon.PLAY;
            boolean on = (icon == Icon.SHUFFLE && queue.shuffled())
                    || (icon == Icon.REPEAT && queue.repeat()!=PlayQueue.Repeat.OFF);
            t.fill(g, main ? (hot ? 0xffaeffdf : MINT) : (hot ? OVER : on ? SELECT : SOFT));
            Icon shape = main && Player.active() && !player.paused ? Icon.PAUSE : icon;
            shape.draw(g,t.cx(),t.cy(),!t.active ? EDGE : main ? INK : on ? MINT : TEXT);
            if (icon == Icon.REPEAT && queue.repeat()==PlayQueue.Repeat.ONE)
                g.text(font,"1",t.getRight()-6,t.getY()+1,MINT,false);
        }));
    }

    private void controls() {
        int x = right-160;
        shuffle = control(x,22,() -> { queue.toggleShuffle(); library.save(); }, Icon.SHUFFLE);
        previous = control(x+25,22,() -> player.skip(false),Icon.PREV);
        play = control(x+50,29,() -> {
            if (Player.active()) player.pauseOrResume();
            else player.play(visible,null);
        },Icon.PLAY);
        next = control(x+82,22,() -> player.skip(true),Icon.NEXT);
        repeat = control(x+107,22,() -> { queue.cycleRepeat(); library.save(); },Icon.REPEAT);
        stop = control(x+132,22,player::stop,Icon.STOP);
        int speakerX = right - Math.clamp((right-left)/3, 114, 158);
        seekBar = addRenderableWidget(new SeekBar(player,left+8,foot+37,speakerX-left-16));
        mute = addRenderableWidget(new Tile(speakerX,foot+37,20,18,"",() -> volume.toggleMute(),
                (g,t,hot) -> {
                    if (hot) t.fill(g, OVER);
                    boolean muted = volume.percent() == 0;
                    (muted ? Icon.MUTED : Icon.SPEAKER).draw(g,t.cx(),t.cy(),hot ? MINT : muted ? PINK : TEXT);
                }));
        volume = addRenderableWidget(new VolumeBar(player,speakerX+21,foot+37,right-speakerX-29));
    }

    @Override public void removed() {
        if (volume != null) volume.save();
        super.removed();
    }

    private void syncControls() {
        seekBar.refresh();
        notifications.describe(library.nowPlaying() ? "Now Playing notifications on" : "Now Playing notifications off",true);
        mute.describe(volume.percent() == 0 ? "Unmute music" : "Mute music",true);
        boolean active = Player.active();
        previous.active = next.active = stop.active = active;
        play.active = active || !visible.isEmpty();
        previous.describe("Previous",true);
        next.describe("Next",true);
        play.describe(active ? player.paused ? "Resume" : "Pause" : "Play",true);
        stop.describe("Stop and restore Minecraft music",true);
        shuffle.describe(queue.shuffled() ? "Shuffle on" : "Shuffle off", true);
        repeat.describe(switch (queue.repeat()) {
            case OFF -> "Repeat off"; case ALL -> "Repeat all"; case ONE -> "Repeat one";
        },true);
    }

    @Override public void tick() {
        super.tick();
        if (dirty) refresh();
        else syncControls();
    }

    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if (dy == 0 || y < content || y >= foot || x < left || x >= right) return super.mouseScrolled(x,y,dx,dy);
        int step = dy < 0 ? 1 : -1;
        if (x < split) navOffset += step;
        else offset += step * 2;
        dirty = true;
        return true;
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (e.isEscape() && search.isFocused() && !query.isEmpty()) {
            search.setValue("");
            clearFocus();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override protected void drawPanel(GuiGraphicsExtractor g) {
        frame(g,left,top,right-left,bottom-top);
        g.fill(left,top,right,content,PANEL);
        g.fill(left,content,split,foot,PANEL);
        g.fill(left,top,left+3,content,MINT);
        Icon.NOTE.draw(g,left+16,top+16,MINT);
        g.text(font,"M I N E F Y",left+28,top+12,TEXT,false);
        g.text(font,"PLAYLISTS",left+10,content+74,SUB,false);
        g.fill(left+7,foot-27,split-7,foot-26,SOFT);
        int navCount = library.names().size();
        scrollBar(g,split-4,content+90,navRows*19,navOffset,navRows,navCount);

        int limit = right-(playlist==null ? 9 : 29);
        String count = visible.size() + (visible.size() == 1 ? " song" : " songs");
        g.text(font,fit(font,heading(),limit-split-font.width(count)-21),split+10,content+7,TEXT,false);
        g.text(font,count,limit-font.width(count),content+7,SUB,false);
        g.fill(split+7,content+20,right-7,content+21,SOFT);
        scrollBar(g,right-5,content+23,rows*rowH,offset,rows,visible.size());
        if (visible.isEmpty()) {
            String hint = all.isEmpty() ? "No music assets found" :
                    !query.isBlank() ? "No matching songs" :
                    view == View.LIKED ? "Tap a heart in All Songs" : "Click + beside a song to add it";
            g.centeredText(font, hint, (split+right)/2,(content+foot)/2+5, SUB);
        }
        g.fill(left,foot,right,bottom,PANEL);
        g.fill(left,foot,right,foot+1,EDGE);
        g.fill(mute.getX()-5,foot+40,mute.getX()-4,foot+52,EDGE);
        Track current = queue.current();
        disc(g,left+8,foot+6,current == null ? SUB : current.disc() ? WARM : MINT);
        int x = left+43, available = right-166-x;
        String line1 = current == null ? "Minecraft Music" : current.title();
        String line2 = current == null ? "Choose a song" : (player.paused ? "Paused • " : "")+current.artist();
        if (current != null && volume.percent() == 0) line2 = "Music muted";
        if (current != null && minecraft.options.getSoundSourceVolume(SoundSource.MASTER) == 0) line2 = "Master volume muted";
        String warning = !library.warning.isEmpty() ? library.warning : player.error;
        if (!warning.isEmpty()) line2 = warning;
        g.text(font,fit(font,line1,available),x,foot+10,TEXT,false);
        g.text(font,fit(font,line2,available),x,foot+22,warning.isEmpty()?SUB:PINK,false);
    }
}
