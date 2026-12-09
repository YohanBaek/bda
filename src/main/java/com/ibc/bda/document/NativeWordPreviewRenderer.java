package com.ibc.bda.document;

import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Isolated local Word process; no Python, remote conversion, shell interpolation or browser automation. */
@Component
public class NativeWordPreviewRenderer implements WordPreviewRenderer {
    private final WordPreviewLinks links;private final WordPreviewPdf pdf;private final boolean enabled;private final int timeout;
    private static final JsonMapper JSON=JsonMapper.builder().build();
    public NativeWordPreviewRenderer(WordPreviewLinks links,WordPreviewPdf pdf,@Value("${bda.word-preview.enabled:true}")boolean enabled,@Value("${bda.word-preview.timeout-seconds:300}")int timeout){this.links=links;this.pdf=pdf;this.enabled=enabled;this.timeout=Math.max(30,Math.min(timeout,600));}
    public boolean available(){return enabled&&System.getProperty("os.name","").toLowerCase(Locale.ROOT).startsWith("windows");}
    public Rendered render(Input input,BiConsumer<Integer,Integer> progress)throws Exception{
        if(!available())throw new IllegalStateException("WORD_PREVIEW_ENGINE_UNAVAILABLE");
        Path work=Files.createTempDirectory("bda-word-preview-").toAbsolutePath().normalize();Process process=null;
        try{
            String originalHash=DocxInspector.hash(input.bytes());var prepared=input.mode().equals("SOURCE")?links.source(input.bytes()):input.manifest().isEmpty()?new WordPreviewLinks.Prepared(input.bytes(),"https://bda-preview.invalid/"+UUID.randomUUID()+"/",List.of()):links.working(input.bytes(),input.manifest());
            Path source=work.resolve("input.docx"),script=work.resolve("render.ps1"),manifest=work.resolve("manifest.json"),output=work.resolve("preview.pdf"),geometry=work.resolve("native.json"),owner=work.resolve("owner.json");
            Files.write(source,prepared.bytes());try(var in=new ClassPathResource("word-preview/render-word.ps1").getInputStream()){Files.copy(in,script);}
            Files.writeString(manifest,JSON.writeValueAsString(Map.of("targets",prepared.targets())));
            var command=List.of("powershell.exe","-NoProfile","-NonInteractive","-WindowStyle","Hidden","-ExecutionPolicy","Bypass","-File",script.toString(),"-InputPath",source.toString(),"-OutputPdf",output.toString(),"-ManifestPath",manifest.toString(),"-GeometryPath",geometry.toString(),"-OwnerPath",owner.toString());
            process=new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(work.resolve("native.log").toFile()).start();
            if(!process.waitFor(timeout,TimeUnit.SECONDS)){process.destroyForcibly();stopOwnedWord(owner);throw new IllegalStateException("WORD_PREVIEW_TIMEOUT");}
            if(process.exitValue()!=0||!Files.isRegularFile(output)||!Files.isRegularFile(geometry))throw new IllegalStateException("WORD_PREVIEW_RENDER_FAILED");
            if(Files.size(output)>50L*1024*1024||!DocxInspector.hash(prepared.bytes()).equals(DocxInspector.hash(Files.readAllBytes(source))))throw new IllegalStateException("WORD_PREVIEW_INTEGRITY");
            var nativeInfo=JSON.readValue(Files.readString(geometry),Map.class);int count=((Number)nativeInfo.get("pages")).intValue();progress.accept(0,count);
            var rendered=pdf.read(output,prepared,count,n->progress.accept(n,count));
            var evidence=new TreeMap<String,Object>();evidence.put("sourceHash",originalHash);evidence.put("instrumentedHash",DocxInspector.hash(prepared.bytes()));evidence.put("nativeWordVersion",nativeInfo.get("wordVersion"));evidence.put("coordinateMethod","NATIVE_PDF_LINK_ANNOTATIONS");evidence.put("temporaryLinksRemoved",true);evidence.put("originalUnchanged",originalHash.equals(DocxInspector.hash(input.bytes())));
            return new Rendered(rendered,prepared.targets(),PROFILE+"/Word"+nativeInfo.get("wordVersion")+"/PDFBox3.0.8",evidence);
        }catch(InterruptedException ex){if(process!=null)process.destroyForcibly();stopOwnedWord(work.resolve("owner.json"));Thread.currentThread().interrupt();throw ex;}
        finally{if(process!=null&&process.isAlive()){process.destroyForcibly();stopOwnedWord(work.resolve("owner.json"));}cleanup(work);}
    }
    private static void stopOwnedWord(Path owner){
        try{if(!Files.isRegularFile(owner))return;var data=JSON.readValue(Files.readString(owner),Map.class);long pid=((Number)data.get("pid")).longValue(),birth=((Number)data.get("startedEpochMs")).longValue();
            ProcessHandle.of(pid).ifPresent(p->{var info=p.info();String name=info.command().orElse("").toLowerCase(Locale.ROOT);if(name.endsWith("\\winword.exe")&&info.startInstant().isPresent()&&Math.abs(info.startInstant().get().toEpochMilli()-birth)<1500)p.destroyForcibly();});
        }catch(Exception ignored){}
    }
    private static void cleanup(Path directory){
        if(!directory.getFileName().toString().startsWith("bda-word-preview-"))return;
        try(var paths=Files.walk(directory)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())if(path.toAbsolutePath().normalize().startsWith(directory))try{Files.deleteIfExists(path);}catch(Exception ignored){path.toFile().deleteOnExit();}}catch(Exception ignored){}
    }
}
