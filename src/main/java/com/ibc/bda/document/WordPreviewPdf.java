package com.ibc.bda.document;

import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.IntConsumer;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.*;
import org.apache.pdfbox.rendering.*;
import org.springframework.stereotype.Component;
import static com.ibc.bda.document.FrozenWordValues.*;

/** Coordinates come exclusively from Word's PDF annotations, never text search or page-number guesses. */
@Component
public class WordPreviewPdf {
    public record Page(int index,String label,int width,int height,byte[] png){}
    public record Box(String targetKey,int page,double x,double y,double width,double height){}
    public record Result(byte[] pdf,List<Page> pages,List<Box> boxes){}
    public Result read(Path file,WordPreviewLinks.Prepared prepared,int nativePages,IntConsumer progress)throws IOException{
        var allowed=new HashSet<String>();for(var target:prepared.targets())allowed.add(str(target.get("targetKey")));
        var pages=new ArrayList<Page>();var boxes=new ArrayList<Box>();long bytes=0;
        try(var doc=Loader.loadPDF(file.toFile())){
            int count=doc.getNumberOfPages();if(count<1||count>200||count!=nativePages)throw new IllegalArgumentException("WORD_PREVIEW_PAGE_COUNT");
            var renderer=new PDFRenderer(doc);String[] labels=doc.getDocumentCatalog().getPageLabels()==null?null:doc.getDocumentCatalog().getPageLabels().getLabelsByPageIndices();
            for(int index=0;index<count;index++){
                var page=doc.getPage(index);var retained=new ArrayList<PDAnnotation>();
                for(var annotation:page.getAnnotations()){
                    if(annotation instanceof PDAnnotationLink link&&link.getAction() instanceof PDActionURI action&&action.getURI()!=null&&action.getURI().startsWith(prepared.uriPrefix())){
                        String key=action.getURI().substring(prepared.uriPrefix().length());if(!allowed.contains(key))throw new IllegalArgumentException("WORD_PREVIEW_UNKNOWN_TARGET");
                        float[] quad=link.getQuadPoints();
                        if(quad!=null&&quad.length>0&&quad.length%8==0&&quad.length<=8192){
                            for(int offset=0;offset<quad.length;offset+=8){var points=new double[8];for(int n=0;n<8;n++)points[n]=quad[offset+n];add(boxes,key,index,page,points);}
                        }else if(link.getRectangle()!=null){var b=link.getRectangle();add(boxes,key,index,page,new double[]{b.getLowerLeftX(),b.getLowerLeftY(),b.getUpperRightX(),b.getLowerLeftY(),b.getUpperRightX(),b.getUpperRightY(),b.getLowerLeftX(),b.getUpperRightY()});}
                    }else retained.add(annotation);
                }
                page.setAnnotations(retained);
                double area=page.getCropBox().getWidth()*page.getCropBox().getHeight();float scale=(float)Math.min(120d/72,Math.sqrt(4_000_000d/area));
                var image=renderer.renderImage(index,scale,ImageType.RGB);var buffer=new ByteArrayOutputStream();if(!ImageIO.write(image,"png",buffer))throw new IOException("PNG encoder unavailable");byte[] png=buffer.toByteArray();bytes+=png.length;
                if(png.length>8*1024*1024||bytes>256L*1024*1024||boxes.size()>50_000)throw new IllegalArgumentException("WORD_PREVIEW_OUTPUT_LIMIT");
                String label=labels!=null&&index<labels.length?labels[index]:"";if(label==null||label.isBlank()||label.length()>40)label=(index+1)+"쪽";
                pages.add(new Page(index,label,image.getWidth(),image.getHeight(),png));image.flush();progress.accept(index+1);
            }
            var direct=List.copyOf(boxes);
            for(var target:prepared.targets()){
                Object members=target.get("relatedTargets");if(!(members instanceof List<?> list))continue;var keys=new HashSet<>(list);
                for(var b:direct)if(keys.contains(b.targetKey())){if(boxes.size()>=50_000)throw new IllegalArgumentException("WORD_PREVIEW_OUTPUT_LIMIT");boxes.add(new Box(str(target.get("targetKey")),b.page(),b.x(),b.y(),b.width(),b.height()));}
            }
            var buffer=new ByteArrayOutputStream();doc.save(buffer);if(buffer.size()>50*1024*1024)throw new IllegalArgumentException("WORD_PREVIEW_OUTPUT_LIMIT");
            return new Result(buffer.toByteArray(),List.copyOf(pages),List.copyOf(new LinkedHashSet<>(boxes)));
        }
    }
    private static void add(List<Box> result,String key,int pageIndex,PDPage page,double[] points){
        var crop=page.getCropBox();int rotation=Math.floorMod(page.getRotation(),360);double w=crop.getWidth(),h=crop.getHeight(),viewW=rotation%180==0?w:h,viewH=rotation%180==0?h:w;
        double minX=Double.POSITIVE_INFINITY,minY=minX,maxX=Double.NEGATIVE_INFINITY,maxY=maxX;
        for(int n=0;n<points.length;n+=2){double x=points[n]-crop.getLowerLeftX(),y=crop.getUpperRightY()-points[n+1],rx=x,ry=y;
            switch(rotation){case 90-> {rx=h-y;ry=x;}case 180->{rx=w-x;ry=h-y;}case 270->{rx=y;ry=w-x;}case 0->{}default->throw new IllegalArgumentException("WORD_PREVIEW_ROTATION");}
            minX=Math.min(minX,rx);minY=Math.min(minY,ry);maxX=Math.max(maxX,rx);maxY=Math.max(maxY,ry);
        }
        double x=Math.max(0,Math.min(1,minX/viewW)),y=Math.max(0,Math.min(1,minY/viewH)),right=Math.max(0,Math.min(1,maxX/viewW)),bottom=Math.max(0,Math.min(1,maxY/viewH));
        if(!Double.isFinite(x+y+right+bottom)||right<=x||bottom<=y)return;
        result.add(new Box(key,pageIndex,x,y,right-x,bottom-y));
    }
}
