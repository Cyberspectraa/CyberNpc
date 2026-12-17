package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.network.LetterReadPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import java.util.List;

/** Vanilla book parchment, Minecraft font and native controls. No generated artwork. */
public final class LetterReadingScreen extends Screen {
    private static final ResourceLocation BOOK = new ResourceLocation("minecraft", "textures/gui/book.png");
    private final LetterReadPacket letter;
    private List<FormattedCharSequence> lines = List.of();
    private int left, top, page, pages;
    private static final int ROWS = 8;
    private Button prev, next;
    public LetterReadingScreen(LetterReadPacket letter) {
        super(Component.literal("Letter")); this.letter = letter;
    }
    public static void open(LetterReadPacket letter) {
        Minecraft.getInstance().setScreen(new LetterReadingScreen(letter));
    }
    @Override protected void init() {
        left=(width-192)/2; top=Math.max(0,(height-220)/2);
        lines=font.split(Component.literal(letter.message()),114);
        pages=Math.max(1,(lines.size()+ROWS-1)/ROWS); page=Math.min(page,pages-1);
        prev=addRenderableWidget(Button.builder(Component.literal("<"), b -> change(-1)).bounds(left+35,top+163,24,18).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"), b -> change(1)).bounds(left+133,top+163,24,18).build());
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose()).bounds((width-90)/2,Math.min(height-21,top+196),90,20).build());
        change(0);
    }
    private void change(int amount) { page=Math.max(0,Math.min(pages-1,page+amount)); prev.active=page>0; next.active=page+1<pages; prev.visible=next.visible=pages>1; }
    private void center(GuiGraphics g,String value,int y,int color) {
        String text=font.plainSubstrByWidth(value,114);
        g.drawString(font,text,left+96-font.width(text)/2,y,color,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        renderBackground(g);
        g.blit(BOOK,left,top,0,0,192,192);
        center(g,letter.draft()?"Addressed Letter":"Letter",top+14,0x493221);
        g.drawString(font,"From: "+font.plainSubstrByWidth(letter.sender(),86),left+36,top+30,0x493221,false);
        g.drawString(font,"To: "+font.plainSubstrByWidth(letter.recipient(),96),left+36,top+41,0x493221,false);
        g.fill(left+36,top+53,left+150,top+54,0xFFB49A70);
        for(int i=0;i<ROWS&&page*ROWS+i<lines.size();i++) g.drawString(font,lines.get(page*ROWS+i),left+36,top+61+i*11,0x35271B,false);
        center(g,letter.draft()?"Post in a Drop Box.":pages>1?(page+1)+" / "+pages:"",top+151,0x765B3A);
        super.render(g,mx,my,partial);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta) { if(pages>1&&delta!=0){change(delta>0?-1:1);return true;}return super.mouseScrolled(x,y,delta); }
    @Override public boolean isPauseScreen(){return false;}
}
