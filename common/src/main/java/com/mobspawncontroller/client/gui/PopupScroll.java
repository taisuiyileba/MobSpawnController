package com.mobspawncontroller.client.gui;

/** Shared by drawing and input. Coordinates and offsets are in scaled UI pixels and whole rows. */
record PopupScroll(int top,int rows,int height,int offset,int max,int thumb) {
    static PopupScroll layout(int screen,int headerY,int headerH,int rowH,int cap,int count,int requested) {
        int down=Math.max(0,screen-3-headerY-headerH)/rowH, up=Math.max(0,headerY-3)/rowH;
        int desired=Math.min(count,cap);
        boolean above=down<desired && up>down;
        int rows=Math.min(desired,above?up:down), height=rows*rowH, max=Math.max(0,count-rows);
        int track=Math.max(0,height-2);
        int thumb=count==0?0:Math.min(track,Math.max(8,(int)((long)track*rows/count)));
        return new PopupScroll(above?headerY-height:headerY+headerH,rows,height,Math.clamp(requested,0,max),max,thumb);
    }
    private int travel(){return Math.max(0,height-2-thumb);}
    int thumbTop(){return top+1+(max==0?0:(int)Math.round((double)travel()*offset/max));}
    double grab(double y){return y>=thumbTop()&&y<thumbTop()+thumb ? y-thumbTop():thumb/2.0;}
    int fromPointer(double y,double grab){return travel()==0?0:(int)Math.round(Math.clamp((y-top-1-grab)/travel(),0,1)*max);}
}
