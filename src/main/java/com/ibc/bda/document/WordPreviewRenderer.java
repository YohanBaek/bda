package com.ibc.bda.document;

import java.util.*;
import java.util.function.BiConsumer;

public interface WordPreviewRenderer {
    String PROFILE="WORD_PDF_LINKS_V1";
    record Input(byte[] bytes,String mode,Map<String,Object> manifest){}
    record Rendered(WordPreviewPdf.Result result,List<Map<String,Object>> targets,String engineVersion,Map<String,Object> evidence){}
    boolean available();
    Rendered render(Input input,BiConsumer<Integer,Integer> progress)throws Exception;
}
