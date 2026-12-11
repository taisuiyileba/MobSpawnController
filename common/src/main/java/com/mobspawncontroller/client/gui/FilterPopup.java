package com.mobspawncontroller.client.gui;

/** Geometry in scaled GUI pixels, shared by dropdown rendering and all pointer paths. */
record FilterPopup(int top, int visible, int total, int row) {
    static FilterPopup place(int screen, int y, int buttonHeight, int total, int row, int cap) {
        int below=Math.max(0,(screen-2-y-buttonHeight)/row), above=Math.max(0,(y-2)/row);
        int desired=Math.min(cap,total);
        boolean up=below<desired && above>below;
        int count=Math.min(desired,up?above:below);
        return new FilterPopup(up?y-count*row:y+buttonHeight,count,total,row);
    }
    int bottom(){return top+visible*row;}
    int max(){return Math.max(0,total-visible);}
    int clamp(int offset){return Math.max(0,Math.min(offset,max()));}
    boolean scrollable(){return visible>0 && max()>0;}
    int trackTop(){return top+1;}
    int trackHeight(){return Math.max(0,bottom()-top-2);}
    int thumb(){return Math.min(trackHeight(),Math.max(8,(int)((long)trackHeight()*visible/Math.max(1,total))));}
    int travel(){return trackHeight()-thumb();}
    int thumbTop(int offset){return trackTop()+(max()==0?0:(int)Math.round(travel()*(double)clamp(offset)/max()));}
    int drag(double pointer,double grip){return travel()==0?0:clamp((int)Math.round((pointer-grip-trackTop())*max()/travel()));}
}
