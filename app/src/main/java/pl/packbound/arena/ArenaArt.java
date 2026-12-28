package pl.packbound.arena;

import android.content.Context;
import android.graphics.*;
import static pl.packbound.arena.Catalog.*;

final class ArenaArt {
    final Bitmap arena,creatures,creatures2,creatures3,items,items2,legendaries;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final Rect src=new Rect();final RectF dst=new RectF();
    ArenaArt(Context c){arena=BitmapFactory.decodeResource(c.getResources(),R.drawable.arena);creatures=BitmapFactory.decodeResource(c.getResources(),R.drawable.creatures);creatures2=BitmapFactory.decodeResource(c.getResources(),R.drawable.creatures2);creatures3=BitmapFactory.decodeResource(c.getResources(),R.drawable.creatures3);items=BitmapFactory.decodeResource(c.getResources(),R.drawable.items);items2=BitmapFactory.decodeResource(c.getResources(),R.drawable.items2);legendaries=BitmapFactory.decodeResource(c.getResources(),R.drawable.legendaries);if(arena==null||creatures==null||creatures2==null||creatures3==null||items==null||items2==null||legendaries==null)throw new IllegalStateException("Missing art");}
    void background(Canvas c){dst.set(0,0,1100,650);p.setAlpha(255);c.drawBitmap(arena,null,dst,p);}
    void creature(Canvas c,int id,float x,float y,float size,boolean flip,boolean dead){
        Bitmap atlas=id<12?creatures:id<30?creatures2:creatures3;int cols=id<12||id>=30?4:6,idx=id<12?id:id<30?id-12:id-30;int w=atlas.getWidth()/cols,h=atlas.getHeight()/3;src.set(idx%cols*w,idx/cols*h,idx%cols*w+w,idx/cols*h+h);dst.set(x-size/2,y-size/2,x+size/2,y+size/2);
        p.setAlpha(dead?85:255);c.save();if(flip)c.scale(-1,1,x,y);c.drawBitmap(atlas,src,dst,p);c.restore();p.setAlpha(255);
    }
    void item(Canvas c,int id,float x,float y,float size){
        Bitmap atlas=id<44?items:id<48?items2:legendaries;int cols=id<44?8:id<48?2:3,rows=id<44?6:2,idx=id<44?id:id<48?id-44:id-48;int w=atlas.getWidth()/cols,h=atlas.getHeight()/rows;src.set(idx%cols*w,idx/cols*h,idx%cols*w+w,idx/cols*h+h);
        dst.set(x,y,x+size,y+size);p.setAlpha(255);c.drawBitmap(atlas,src,dst,p);
    }
    static int color(Kind k){return switch(k){case BLADE->0xffbf674d;case SHIELD->0xff679cb5;case FOOD->0xffdba653;case HERB->0xff78b86a;case ARCANE->0xffa285d9;case TOOL->0xffa9b5b7;};}
    void icon(Canvas c,Kind k,float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size/40,size/40);Path path=new Path();p.setStyle(Paint.Style.FILL);p.setColor(0xfff8e9be);
        switch(k){
            case BLADE:
                path.moveTo(32,5);path.lineTo(31,15);path.lineTo(15,31);path.lineTo(10,26);path.lineTo(25,11);path.close();c.drawPath(path,p);p.setColor(0xfff4b65e);c.drawRect(7,22,22,26,p);p.setColor(0xff573c28);c.drawRect(6,27,13,35,p);break;
            case SHIELD:
                path.moveTo(7,8);path.lineTo(33,8);path.lineTo(31,25);path.lineTo(20,36);path.lineTo(9,25);path.close();c.drawPath(path,p);p.setColor(0xff5489a4);c.drawRect(18,10,22,29,p);c.drawRect(13,15,27,19,p);break;
            case FOOD:
                p.setColor(0xfff4c778);c.drawOval(5,10,35,34,p);p.setColor(0xffa45b33);c.drawArc(6,11,34,32,220,85,false,p);p.setColor(0xffffefb8);c.drawOval(13,14,20,19,p);break;
            case HERB:
                p.setColor(0xffdef2a9);c.drawOval(8,4,22,22,p);c.drawOval(18,10,35,25,p);p.setColor(0xff255d42);p.setStrokeWidth(3);c.drawLine(18,35,22,15,p);break;
            case ARCANE:
                p.setColor(0xffefe0ff);path.moveTo(20,3);path.lineTo(34,20);path.lineTo(20,37);path.lineTo(6,20);path.close();c.drawPath(path,p);p.setColor(0xff8e68ca);path.reset();path.moveTo(20,9);path.lineTo(27,20);path.lineTo(20,31);path.lineTo(13,20);path.close();c.drawPath(path,p);break;
            case TOOL:
                p.setColor(0xffdbe5e8);c.drawCircle(20,20,14,p);for(int j=0;j<8;j++){c.save();c.rotate(j*45,20,20);c.drawRect(16,3,24,12,p);c.restore();}p.setColor(0xff46545b);c.drawCircle(20,20,6,p);break;
        }
        c.restore();
    }
}



