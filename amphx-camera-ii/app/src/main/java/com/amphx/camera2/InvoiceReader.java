package com.amphx.camera2;

import android.graphics.Bitmap;
import android.content.SharedPreferences;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.android.gms.tasks.Tasks;
import java.util.*;
import java.util.concurrent.TimeUnit;

final class InvoiceReader {
    static Supplier read(Bitmap image, SharedPreferences preferences) throws Exception {
        TextRecognizer engine=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        try {
            int w=image.getWidth(),h=image.getHeight();
            double scale=Math.min(1,2400.0/Math.max(w,h));
            Bitmap small=Bitmap.createScaledBitmap(image,Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),true);
            Text page=Tasks.await(engine.process(InputImage.fromBitmap(small,0)),25,TimeUnit.SECONDS);
            ArrayList<Text.Line> header=new ArrayList<>();
            for(Text.TextBlock block:page.getTextBlocks())for(Text.Line line:block.getLines())
                if(line.getBoundingBox()!=null&&line.getBoundingBox().top<small.getHeight()*.48)header.add(line);
            header.sort(Comparator.comparingInt(l->l.getBoundingBox().top));
            ArrayList<String> lines=new ArrayList<>();
            for(Text.Line line:header)lines.add(line.getText());
            return new Supplier(lines,preferences.getAll());
        } finally {engine.close();}
    }
}
