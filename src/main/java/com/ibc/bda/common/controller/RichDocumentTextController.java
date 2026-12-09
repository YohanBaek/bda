package com.ibc.bda.common.controller;

import java.util.Map;
import com.ibc.bda.document.RichDocumentTextService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/studies/documents/{document}/rich-text")
public class RichDocumentTextController {
    private final RichDocumentTextService texts;
    public RichDocumentTextController(RichDocumentTextService texts){this.texts=texts;}
    @GetMapping public String page(Authentication auth,@PathVariable String document,Model model){model.addAttribute("inputs",texts.read(auth.getName(),document));return "documents/rich-text";}
    @GetMapping("/data") @ResponseBody public Map<String,Object> read(Authentication auth,@PathVariable String document){return texts.read(auth.getName(),document);}
    @PostMapping("/preview") @ResponseBody public Map<String,Object> preview(Authentication auth,@PathVariable String document,@RequestBody Map<String,Object> body){return texts.preview(auth.getName(),document,body);}
    @PostMapping @ResponseBody public Map<String,Object> save(Authentication auth,@PathVariable String document,@RequestBody Map<String,Object> body){return texts.save(auth.getName(),document,body);}
}
