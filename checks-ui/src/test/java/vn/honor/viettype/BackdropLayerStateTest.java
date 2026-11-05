package vn.honor.viettype;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import java.io.ByteArrayOutputStream;

public class BackdropLayerStateTest {
    private BackdropLayerState.Layer layer(int uid,long frame,float top){
        BackdropLayerState.Layer l=new BackdropLayerState.Layer();
        l.id=7;l.uid=uid;l.frame=frame;l.buffer=true;l.width=100;l.height=100;
        l.left=0;l.top=top;l.right=100;l.bottom=top+100;return l;
    }
    private Map<Integer,BackdropLayerState.Layer> map(BackdropLayerState.Layer l){return Collections.singletonMap(l.id,l);}
    private boolean changed(BackdropLayerState.Layer a,BackdropLayerState.Layer b){return BackdropLayerState.changed(map(a),map(b),200,0,50,100,150);}
    @Test public void unchangedAndKeyboardFramesDoNotCapture(){
        assertFalse(changed(layer(100,1,0),layer(100,1,0)));
        assertFalse(changed(layer(200,1,0),layer(200,2,0)));
    }
    @Test public void sourceFrameAndGeometryChangesCapture(){
        assertTrue(changed(layer(100,1,0),layer(100,2,0)));
        assertTrue(changed(layer(100,1,0),layer(100,1,10)));
        BackdropLayerState.Layer next=layer(100,1,0);next.geometry=42;
        assertTrue(changed(layer(100,1,0),next));
    }
    @Test public void offCropFramesDoNotCaptureButLeavingCropDoes(){
        assertFalse(changed(layer(100,1,200),layer(100,2,200)));
        assertTrue(changed(layer(100,1,0),layer(100,1,200)));
        assertTrue(changed(layer(100,1,200),layer(100,1,0)));
    }
    @Test public void addedRemovedOrLostBufferCaptures(){
        Map<Integer,BackdropLayerState.Layer> source=map(layer(100,1,0));
        assertTrue(BackdropLayerState.changed(source,Collections.emptyMap(),200,0,50,100,150));
        assertTrue(BackdropLayerState.changed(Collections.emptyMap(),source,200,0,50,100,150));
        BackdropLayerState.Layer next=layer(100,1,0);next.buffer=false;
        assertTrue(changed(layer(100,1,0),next));
    }
    @Test public void knownDamageOutsideCropDoesNotCapture(){
        BackdropLayerState.Layer next=layer(100,2,0);next.damageKnown=true;
        next.damage.add(new int[]{0,0,100,20});
        assertFalse(changed(layer(100,1,0),next));
        next.damage.clear();next.damage.add(new int[]{0,60,100,80});
        assertTrue(changed(layer(100,1,0),next));
    }
    private byte[] wrap(int tag,byte[] bytes){
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(tag);out.write(bytes.length);out.write(bytes,0,bytes.length);return out.toByteArray();
    }
    @Test public void parsesNestedSnapshotAndRejectsTruncation(){
        byte[] fixture=wrap(18,wrap(26,wrap(10,new byte[]{8,7})));
        assertEquals(7,BackdropLayerState.parse(fixture).get(7).id);
        try {BackdropLayerState.parse(Arrays.copyOf(fixture,fixture.length-1));fail("accepted truncated snapshot");}
        catch(IllegalArgumentException expected){}
    }
}
