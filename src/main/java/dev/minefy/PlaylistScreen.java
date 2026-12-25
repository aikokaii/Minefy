package dev.minefy;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import static dev.minefy.Widgets.*;

final class PlaylistScreen extends GameUi.Panel {
    private enum Mode { PICK, NAME, CONFIRM }
    private final MinefyScreen parent;
    private final Track track;
    private final String oldName;
    private final Library lib = Player.get().library;
    private Mode mode;
    private int x, y, h, offset, slots;
    private static final int WIDTH = 252;
    private EditBox input;
    private String message = "";
    private String value;
    private boolean rebuild;

    PlaylistScreen(MinefyScreen parent, Track track, String edit) {
        super(Component.literal("Playlist"));
        this.parent = parent;
        this.track = track;
        oldName = edit;
        value = edit == null ? "" : edit;
        mode = track == null ? Mode.NAME : Mode.PICK;
    }

    @Override public boolean isPauseScreen() { return parent.isPauseScreen(); }
    private void back() { GameAccess.open(parent); }
    @Override public void onClose() {
        if (mode == Mode.CONFIRM) change(Mode.NAME);
        else if (mode == Mode.NAME && track != null) change(Mode.PICK);
        else back();
    }
    private void change(Mode next) {
        mode = next;
        message = "";
        rebuild = true;
    }
    @Override public void tick() {
        super.tick();
        if (rebuild) { rebuild = false; rebuildWidgets(); }
    }
    @Override protected void setInitialFocus() {
        if (mode == Mode.NAME) setInitialFocus(input);
        else super.setInitialFocus();
    }

    @Override protected void init() {
        x = (width-WIDTH)/2;
        var names = lib.names();
        slots = Math.clamp(names.size(), 1, Math.max(1, Math.min(8,(height-102)/22)));
        h = mode == Mode.PICK ? 80+22*slots : 108;
        y = (height-h)/2;
        int fy = y+h-30;
        if (mode == Mode.PICK) {
            offset = Math.clamp(offset,0,Math.max(0,names.size()-slots));
            for (int i=0; i<slots && i+offset<names.size(); i++) {
                String name = names.get(i+offset);
                addRenderableWidget(new Tile(x+10,y+40+22*i,WIDTH-22,20,name,() -> lib.toggle(name,track),
                        (g,t,hot) -> {
                            boolean in = lib.ids(name).contains(track.path());
                            t.fill(g,hot ? OVER : in ? SELECT : SOFT);
                            (in ? Icon.YES : Icon.ADD).draw(g,t.getX()+12,t.cy(),in ? MINT : SUB);
                            g.text(font,fit(font,name,t.getWidth()-32),t.getX()+25,t.cy()-4,in ? MINT : TEXT,false);
                        }));
            }
            addRenderableWidget(textButton(x+10,fy,111,"+ New Playlist",SOFT,() -> change(Mode.NAME)));
            addRenderableWidget(textButton(x+130,fy,112,"Done",MINT,this::back));
        } else if (mode == Mode.NAME) {
            input = addRenderableWidget(new EditBox(font,x+11,y+34,WIDTH-22,20,Component.literal("Playlist name")));
            input.setMaxLength(32);
            input.setHint(Component.literal("Playlist name"));
            input.setValue(value);
            input.setResponder(s -> { value = s; message = ""; });
            if (oldName != null) addRenderableWidget(textButton(x+10,fy,66,"Delete",0xff78374a,() -> change(Mode.CONFIRM)));
            addRenderableWidget(textButton(x+86,fy,70,"Cancel",SOFT,this::onClose));
            addRenderableWidget(textButton(x+164,fy,78,"Save",MINT,this::submit));
        } else {
            addRenderableWidget(textButton(x+10,fy,111,"Cancel",SOFT,this::onClose));
            addRenderableWidget(textButton(x+130,fy,112,"Delete",0xff923d53,() -> {
                lib.delete(oldName);
                parent.openPlaylist(null);
                back();
            }));
        }
    }

    private void submit() {
        String name = value.strip();
        if (!lib.renameOrCreate(oldName,name)) {
            message = name.isEmpty() ? "Enter a playlist name" : "That name is already in use";
            return;
        }
        if (track != null) lib.toggle(name,track);
        else parent.openPlaylist(name);
        back();
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (mode == Mode.NAME && input.isFocused() && e.isConfirmation()) { submit(); return true; }
        return super.keyPressed(e);
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mode != Mode.PICK || dy == 0) return super.mouseScrolled(mx,my,dx,dy);
        offset += dy < 0 ? 1 : -1;
        rebuild = true;
        return true;
    }

    @Override protected void drawPanel(GuiGraphicsExtractor g) {
        frame(g,x,y,WIDTH,h);
        String label = switch(mode) {
            case PICK -> "Manage playlists";
            case NAME -> oldName == null ? "New Playlist" : "Edit playlist";
            case CONFIRM -> "Delete playlist?";
        };
        g.text(font,label,x+11,y+11,MINT,false);
        if (mode == Mode.PICK) {
            g.text(font,fit(font,track.title()+" • "+track.artist(),WIDTH-22),x+11,y+24,TEXT,false);
            if (lib.names().isEmpty()) g.text(font,"No playlists yet",x+11,y+46,SUB,false);
            scrollBar(g,x+WIDTH-7,y+40,slots*22,offset,slots,lib.names().size());
        } else if (mode == Mode.CONFIRM) {
            g.text(font,fit(font,oldName,WIDTH-22),x+11,y+31,TEXT,false);
            g.text(font,"Your songs will stay in your library.",x+11,y+49,SUB,false);
        } else g.text(font,message,x+11,y+60,PINK,false);
    }
}
