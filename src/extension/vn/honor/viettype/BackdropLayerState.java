package vn.honor.viettype;

import java.util.*;

/** Reads SurfaceFlinger's layer metadata, never pixels. Field IDs follow AOSP LayerProto. */
public final class BackdropLayerState {
    static final class Layer {
        int id,uid,width,height; long frame,geometry;
        float left,top,right,bottom;
        boolean buffer,damageKnown;
        final ArrayList<int[]> damage=new ArrayList<>();
        boolean intersects(int l,int t,int r,int b){return right>l && bottom>t && left<r && top<b;}
        boolean damaged(int l,int t,int r,int b){
            if(!damageKnown || damage.isEmpty() || width<=0 || height<=0)return true;
            float sx=(right-left)/width,sy=(bottom-top)/height;
            for(int[] d:damage){
                if(d[2]<d[0] || d[3]<d[1])return true; // Android's invalid/full-damage sentinel.
                if(left+d[2]*sx>l && top+d[3]*sy>t && left+d[0]*sx<r && top+d[1]*sy<b)return true;
            }
            return false;
        }
    }
    private static final class Reader {
        final byte[] bytes;int pos;final int end;
        Reader(byte[] bytes,int start,int end){this.bytes=bytes;pos=start;this.end=end;}
        long varint(){long n=0;for(int shift=0;shift<64 && pos<end;shift+=7){int b=bytes[pos++]&255;n|=(long)(b&127)<<shift;if((b&128)==0)return n;}throw new IllegalArgumentException("Invalid layer metadata");}
        Reader message(){int length=(int)varint();if(length<0 || length>end-pos)throw new IllegalArgumentException("Truncated layer metadata");Reader child=new Reader(bytes,pos,pos+length);pos+=length;return child;}
        float floating(){if(end-pos<4)throw new IllegalArgumentException("Truncated float");int n=(bytes[pos]&255)|((bytes[pos+1]&255)<<8)|((bytes[pos+2]&255)<<16)|((bytes[pos+3]&255)<<24);pos+=4;return Float.intBitsToFloat(n);}
        void skip(int type){switch(type){case 0:varint();break;case 1:pos+=8;break;case 2:message();break;case 5:pos+=4;break;default:throw new IllegalArgumentException("Unknown protobuf wire type");}if(pos>end)throw new IllegalArgumentException("Truncated field");}
    }
    static Map<Integer,Layer> parse(byte[] bytes){
        Reader root=new Reader(bytes,0,bytes.length);Map<Integer,Layer> out=new HashMap<>();
        while(root.pos<root.end){int tag=(int)root.varint();if(tag==18)snapshot(root.message(),out);else root.skip(tag&7);}
        if(out.isEmpty())throw new IllegalStateException("SurfaceFlinger returned no layer metadata");
        return out;
    }
    private static void snapshot(Reader r,Map<Integer,Layer> out){while(r.pos<r.end){int tag=(int)r.varint();if(tag==26)layers(r.message(),out);else r.skip(tag&7);}}
    private static void layers(Reader r,Map<Integer,Layer> out){while(r.pos<r.end){int tag=(int)r.varint();if(tag==10){Layer layer=layer(r.message());out.put(layer.id,layer);}else r.skip(tag&7);}}
    private static Layer layer(Reader r){
        Layer l=new Layer();
        while(r.pos<r.end){int tag=(int)r.varint(),field=tag>>>3,type=tag&7;
            if(field==1)l.id=(int)r.varint();
            else if(field==37)l.frame=r.varint();
            else if(field==53)l.uid=(int)r.varint();
            else if(field==27){l.buffer=true;Reader b=r.message();while(b.pos<b.end){int bt=(int)b.varint();if(bt==8)l.width=(int)b.varint();else if(bt==16)l.height=(int)b.varint();else b.skip(bt&7);}}
            else if(field==46){Reader b=r.message();while(b.pos<b.end){int bt=(int)b.varint();if(bt==13)l.left=b.floating();else if(bt==21)l.top=b.floating();else if(bt==29)l.right=b.floating();else if(bt==37)l.bottom=b.floating();else b.skip(bt&7);}}
            else if(field==8){l.damageKnown=true;Reader b=r.message();while(b.pos<b.end){int bt=(int)b.varint();if(bt==18){Reader rect=b.message();int[] d=new int[4];while(rect.pos<rect.end){int dt=(int)rect.varint();int f=dt>>>3;if((dt&7)==0 && f>=1 && f<=4)d[f-1]=(int)rect.varint();else rect.skip(dt&7);}l.damage.add(d);}else b.skip(bt&7);}}
            else if(field==11 || field==12 || field==20 || field==22 || field==25 || field==26 || field==43 || field==51){
                int start=r.pos;r.skip(type);for(int i=start;i<r.pos;i++)l.geometry=l.geometry*31+(r.bytes[i]&255);l.geometry=l.geometry*31+field;
            }else r.skip(type);
        }
        return l;
    }
    static boolean changed(Map<Integer,Layer> before,Map<Integer,Layer> after,int excludedUid,int left,int top,int right,int bottom){
        if(before==null)return true;
        for(Layer l:after.values()){
            if(!l.buffer || l.uid==excludedUid || !l.intersects(left,top,right,bottom))continue;
            Layer old=before.get(l.id);
            if(old==null || old.geometry!=l.geometry || old.left!=l.left || old.top!=l.top || old.right!=l.right || old.bottom!=l.bottom)return true;
            if(old.frame!=l.frame && l.damaged(left,top,right,bottom))return true;
        }
        for(Layer l:before.values())if(l.buffer && l.uid!=excludedUid && l.intersects(left,top,right,bottom)){
            Layer next=after.get(l.id);
            if(next==null || !next.buffer || next.uid==excludedUid || !next.intersects(left,top,right,bottom))return true;
        }
        return false;
    }
}
