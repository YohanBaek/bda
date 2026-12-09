package com.ibc.bda.common.controller;

import com.ibc.bda.document.WordPreviewService;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class WordPreviewController {
    private final WordPreviewService service;
    public WordPreviewController(WordPreviewService service){this.service=service;}
    @GetMapping("/admin/document-mappings/{id}/preview") public String page(Authentication a,@PathVariable String id,@RequestParam(defaultValue="SOURCE")String mode,Model model){model.addAttribute("preview",service.model(a.getName(),id,mode,null,null));return "documents/word-preview";}
    @GetMapping("/admin/document-mappings/{id}/preview/model") @ResponseBody public Map<String,Object> model(Authentication a,@PathVariable String id,@RequestParam(defaultValue="SOURCE")String mode){return service.model(a.getName(),id,mode,null,null);}
    @PostMapping("/admin/document-mappings/{id}/preview/render") @ResponseBody public Map<String,Object> render(Authentication a,@PathVariable String id,@RequestParam(defaultValue="SOURCE")String mode,@RequestParam(defaultValue="false")boolean force){return service.request(a.getName(),id,mode,null,null,force);}
    @GetMapping("/admin/document-mappings/{id}/preview/{render}/{page}.png") public ResponseEntity<byte[]> image(Authentication a,@PathVariable String id,@PathVariable String render,@PathVariable int page){return image(service.image(a.getName(),id,render,page,null,null));}
    @GetMapping("/admin/document-mappings/{id}/preview/{render}/{page}/boxes") @ResponseBody public List<Map<String,Object>> boxes(Authentication a,@PathVariable String id,@PathVariable String render,@PathVariable int page){return service.boxes(a.getName(),id,render,page,null,null);}
    @GetMapping("/admin/document-mappings/{id}/preview/{render}/file.pdf") public ResponseEntity<byte[]> pdf(Authentication a,@PathVariable String id,@PathVariable String render){return pdf(service.pdf(a.getName(),id,render,null,null));}

    @GetMapping("/studies/documents/{document}/word-output/{output}/preview") public String output(Authentication a,@PathVariable String document,@PathVariable String output,Model model){String id=scope(a,document,output);model.addAttribute("preview",service.model(a.getName(),id,"OUTPUT",document,output));return "documents/word-preview";}
    @GetMapping("/studies/documents/{document}/word-output/{output}/preview/model") @ResponseBody public Map<String,Object> outputModel(Authentication a,@PathVariable String document,@PathVariable String output){return service.model(a.getName(),scope(a,document,output),"OUTPUT",document,output);}
    @PostMapping("/studies/documents/{document}/word-output/{output}/preview/render") @ResponseBody public Map<String,Object> outputRender(Authentication a,@PathVariable String document,@PathVariable String output,@RequestParam(defaultValue="false")boolean force){return service.request(a.getName(),scope(a,document,output),"OUTPUT",document,output,force);}
    @GetMapping("/studies/documents/{document}/word-output/{output}/preview/{render}/{page}.png") public ResponseEntity<byte[]> outputImage(Authentication a,@PathVariable String document,@PathVariable String output,@PathVariable String render,@PathVariable int page){return image(service.image(a.getName(),scope(a,document,output),render,page,document,output));}
    @GetMapping("/studies/documents/{document}/word-output/{output}/preview/{render}/{page}/boxes") @ResponseBody public List<Map<String,Object>> outputBoxes(Authentication a,@PathVariable String document,@PathVariable String output,@PathVariable String render,@PathVariable int page){return service.boxes(a.getName(),scope(a,document,output),render,page,document,output);}
    @GetMapping("/studies/documents/{document}/word-output/{output}/preview/{render}/file.pdf") public ResponseEntity<byte[]> outputPdf(Authentication a,@PathVariable String document,@PathVariable String output,@PathVariable String render){return pdf(service.pdf(a.getName(),scope(a,document,output),render,document,output));}
    private String scope(Authentication a,String document,String output){return service.outputScope(a.getName(),document,output).get("template_id").toString();}
    private static ResponseEntity<byte[]> image(byte[] data){return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).header("Cache-Control","private, no-store").header("X-Content-Type-Options","nosniff").body(data);}
    private static ResponseEntity<byte[]> pdf(byte[] data){return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Cache-Control","private, no-store").header("Content-Disposition","inline; filename=word-preview.pdf").header("X-Content-Type-Options","nosniff").body(data);}
}
