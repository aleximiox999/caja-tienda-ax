package com.amphx.camera2;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.content.SharedPreferences;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.android.gms.tasks.Tasks;
import java.util.*;
import java.util.concurrent.TimeUnit;

final class InvoiceReader {
    static Bitmap rotate(Bitmap b,int degrees){
        if(degrees==0)return b;
        Matrix m=new Matrix();m.postRotate(degrees);
        return Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,false);
    }
    static Supplier read(Document doc, SharedPreferences preferences) throws Exception {
        TextRecognizer engine=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        try {
            Bitmap image=doc.result;
            int w=image.getWidth(),h=image.getHeight();
            double scale=Math.min(1,2100.0/Math.max(w,h));
            Bitmap small=Bitmap.createScaledBitmap(image,Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),true);
            int best=-1,turn=0;
            Supplier result=new Supplier(Collections.emptyList(),preferences.getAll());
            for(int angle:new int[]{0,270,90,180}){
                Bitmap candidate=rotate(small,angle);
                Text page=Tasks.await(engine.process(InputImage.fromBitmap(candidate,0)),10,TimeUnit.SECONDS);
                ArrayList<Text.Line> header=new ArrayList<>();
                int score=0;
                for(Text.TextBlock block:page.getTextBlocks())for(Text.Line line:block.getLines()){
                    android.graphics.Rect rect=line.getBoundingBox();
                    if(rect==null||rect.width()<rect.height()||Math.abs(line.getAngle())>40)continue;
                    if(rect.top<candidate.getHeight()*.48)header.add(line);
                    String words=Supplier.norm(line.getText());
                    if(words.matches(".*\\b(EMBOL|FECHA|CLIENTE|PEDIDO|FACTURA|CANTIDAD|TOTAL|PRODUCTO|DESCUENTO|PRECIO|VENTA|NIT|DIRECCION|DISTRIBUIDORA|IMPORTE|ENTREGA|CODIGO)\\b.*"))score+=5;
                }
                header.sort(Comparator.comparingInt(l->l.getBoundingBox().top));
                ArrayList<String> lines=new ArrayList<>();
                for(Text.Line line:header)lines.add(line.getText());
                Supplier match=new Supplier(lines,preferences.getAll());
                if(!match.name.isEmpty())score+=14;
                if(score>best){best=score;turn=angle;result=match;}
                if(candidate!=small)candidate.recycle();
                if(best>=14)break;
            }
            if(turn!=0)doc.result=rotate(image,turn);
            return result;
        } finally {engine.close();}
    }
}
