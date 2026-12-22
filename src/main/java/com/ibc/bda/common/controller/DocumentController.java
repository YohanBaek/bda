package com.ibc.bda.common.controller;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;

@Controller
public class DocumentController {
    @org.springframework.beans.factory.annotation.Autowired private ProjectDocumentPage projectPage;
    @org.springframework.beans.factory.annotation.Autowired private PlanDocumentHistory planHistory;
    private final ProjectDocumentService projectDocuments;private final DocumentService docs;private final TemplateCatalog catalog;private final FoundationService foundation;private final MvWorkspaceService workspaces;private final ProjectRegistry projects;private final TemplateV071Service inventory;private final TemplateMappingReviewService reviews;private final DocumentWritingService writing;private final TemplateVersionComparison comparisons;
    public DocumentController(DocumentService docs,TemplateCatalog catalog,FoundationService foundation,MvWorkspaceService workspaces,ProjectRegistry projects,TemplateV071Service inventory,TemplateMappingReviewService reviews,DocumentWritingService writing,TemplateVersionComparison comparisons,ProjectDocumentService projectDocuments){this.projectDocuments=projectDocuments;this.comparisons=comparisons;this.writing=writing;this.docs=docs;this.catalog=catalog;this.foundation=foundation;this.workspaces=workspaces;this.projects=projects;this.inventory=inventory;this.reviews=reviews;}
    @GetMapping("/help/documents") public String guide(){return "documents/guide";}
    @GetMapping("/admin/document-templates") public String templates(Authentication auth,Model model,@RequestParam(name="templateId",defaultValue="")String id,
            @RequestParam(defaultValue="info") String tab,@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="")String kind,
            @RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="")String occurrenceId){
        if(!id.isBlank()&&inventory.manages(auth.getName(),id)){
            model.addAttribute("templates",docs.templateRows());model.addAttribute("types",docs.types());
            model.addAllAttributes(reviews.model(auth.getName(),id,tab,q,kind,page,occurrenceId));if("versions".equals(tab))model.addAttribute("versionComparison",comparisons.compare(auth.getName(),id));
            boolean sourceDownload=true;try{foundation.require(auth.getName(),"document-templates","VIEW");}catch(org.springframework.web.server.ResponseStatusException e){if(e.getStatusCode().value()!=403)throw e;sourceDownload=false;}
            model.addAttribute("canSourceDownload",sourceDownload);
            return "documents/template-review";
        }
        var rows=docs.templates(auth.getName());model.addAttribute("templates",rows);model.addAttribute("types",docs.types());
        if(id.isBlank()&&!rows.isEmpty())id=(String)rows.get(0).get("template_id");
        var selected=id.isBlank()?null:docs.template(auth.getName(),id);model.addAttribute("selected",selected);
        if(selected!=null&&TemplateV071Service.CONTRACT.equals(selected.get("contract_version"))){
            model.addAllAttributes(reviews.model(auth.getName(),id,tab,q,kind,page,occurrenceId));if("versions".equals(tab))model.addAttribute("versionComparison",comparisons.compare(auth.getName(),id));
            model.addAttribute("canSourceDownload",true);
            return "documents/template-review";
        }
        model.addAttribute("inspection",id.isBlank()?null:catalog.inspect(id));model.addAttribute("bindings",id.isBlank()?List.of():docs.bindings(auth.getName(),id));model.addAttribute("paths",new TreeSet<>(DocumentService.PATHS));
        return "documents/templates";
    }
    @PostMapping("/admin/document-templates/register") public String register(Authentication auth,@RequestParam Map<String,String> f,@RequestParam("file")MultipartFile file)throws java.io.IOException{
        foundation.require(auth.getName(),"document-templates","WRITE");
        if(file.getSize()>DocxInspector.MAX_FILE)throw new org.springframework.web.server.ResponseStatusException(HttpStatusCode.valueOf(413),"DOCX 원본은 2MB 이하로 선택하세요.");
        String id=inventory.registerOriginal(auth.getName(),DocumentService.required(f,"documentType",40),DocumentService.required(f,"formNo",80),DocumentService.date(f,"effectiveDate"),DocumentService.positive(f,"templateRevision"),file.getOriginalFilename(),file.getBytes());return "redirect:/admin/document-templates?templateId="+id+"&tab=info&saved";
    }
    @GetMapping("/admin/document-templates/{id}/original") public ResponseEntity<byte[]> original(Authentication auth,@PathVariable String id){
        var row=docs.template(auth.getName(),id);byte[] content=TemplateV071Service.CONTRACT.equals(row.get("contract_version"))?inventory.originalDownload(auth.getName(),id):catalog.original(id);return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename((String)row.get("file_name"),java.nio.charset.StandardCharsets.UTF_8).build().toString()).header(HttpHeaders.CACHE_CONTROL,"no-store").contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")).body(content);
    }
    @PostMapping("/admin/document-templates/{id}/bindings") public String binding(Authentication auth,@PathVariable String id,@RequestParam Map<String,String> f){docs.saveBinding(auth.getName(),id,f);return "redirect:/admin/document-templates?templateId="+id+"&saved";}
    @GetMapping("/admin/organizations") public String organizations(Authentication auth,Model model){model.addAttribute("organizations",docs.organizations(auth.getName()));return "documents/organizations";}
    @PostMapping("/admin/organizations/save") public String organization(Authentication auth,@RequestParam Map<String,String> f){docs.saveOrganization(auth.getName(),f);return "redirect:/admin/organizations?saved";}
    @PostMapping("/admin/organizations/{id}/delete") public String deleteOrganization(Authentication auth,@PathVariable String id,@RequestParam(name="revision") long revision,@RequestParam(name="reason") String reason){docs.deleteOrganization(auth.getName(),id,revision,reason);return "redirect:/admin/organizations?deleted";}
    @GetMapping("/studies/legacy-new") public String newStudy(Authentication auth,Model model){foundation.require(auth.getName(),"studies","WRITE");var s=new HashMap<String,Object>();for(String k:List.of("study_id","study_no","title","specimen_test_no","service_code","clinical_study_no","clinical_study_title","design_summary","analysis_start","experiment_start","experiment_end","analysis_end"))s.put(k,"");s.put("row_revision",0);model.addAttribute("study",s);options(auth.getName(),model);model.addAttribute("selectedOrgs",Map.of());model.addAttribute("selectedPeople",Map.of());model.addAttribute("documents",List.of());return "documents/study";}
    @GetMapping("/studies/{id}") public String study(Authentication auth,@PathVariable String id,Model model){var p=docs.study(auth.getName(),id);if(p.get("project17_id")!=null)return "redirect:/studies/workspaces/"+p.get("project17_id");model.addAttribute("study",docs.study(auth.getName(),id));options(auth.getName(),model);
        model.addAttribute("organizations",docs.organizationOptions(auth.getName(),id));model.addAttribute("people",docs.peopleOptions(auth.getName(),id));
        var orgs=new HashMap<String,String>();for(var r:docs.studyOrganizations(auth.getName(),id))orgs.put((String)r.get("role_code"),(String)r.get("organization_id"));model.addAttribute("selectedOrgs",orgs);
        var people=new HashMap<String,String>();for(var r:docs.studyPeople(auth.getName(),id))people.put((String)r.get("role_code"),(String)r.get("user_id"));model.addAttribute("selectedPeople",people);
        model.addAttribute("documents",docs.documents(auth.getName(),id));model.addAttribute("workspace",workspaces.forStudy(auth.getName(),id));return "documents/study";
    }
    private void options(String actor,Model model){model.addAttribute("organizations",docs.selectableOrganizations(actor));model.addAttribute("people",docs.selectableUsers(actor));model.addAttribute("templates",docs.templateRows().stream().filter(t->t.get("document_type").equals(DocumentService.ORDER.get(0))&&!t.get("status").equals("RETIRED")&&t.get("inspection_status").equals("CLEARED")).toList());}
    @PostMapping("/studies/save") public String saveStudy(Authentication auth,@RequestParam Map<String,String> f){if(f.getOrDefault("studyId","").isBlank())throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,"PROJECT_REGISTRATION_REQUIRED: 최초 과제 등록 화면을 사용하세요.");return "redirect:/studies/"+docs.saveStudy(auth.getName(),f)+"?saved";}
    @PostMapping("/studies/{id}/documents/save") public String saveDocument(Authentication auth,@PathVariable String id,@RequestParam Map<String,String> f){return "redirect:/studies/documents/"+projectDocuments.save(auth.getName(),id,f)+"?saved";}
    @GetMapping("/studies/documents/{id}") public String document(Authentication auth,@PathVariable String id,Model model,@RequestParam(defaultValue="document")String tab){
        String actor=auth.getName();var d=docs.document(actor,id);var study=docs.study(actor,(String)d.get("study_id"));model.addAttribute("writingScreen",writing.supports(actor,id));
        var storedPayload=docs.payload(actor,id);Map<String,Object> payload=storedPayload==null?Map.of():storedPayload;
        String projectId=Objects.toString(study.get("project17_id"),"");boolean projectOwned=!projectId.isBlank();
        if(projectOwned)return projectPage.populate(actor,projectId,id,tab,Map.of(),model);
        // Project-owned analytes are intentionally absent from the legacy document payload.
        Object analyte=projectOwned?projects.project(actor,projectId,false).get("analyte_name"):payload.get("analyteDisplayName");
        model.addAttribute("document",d);model.addAttribute("study",study);model.addAttribute("payload",payload);
        model.addAttribute("projectOwnedAnalyte",projectOwned);model.addAttribute("analyteDisplayName",Objects.toString(analyte,""));
        model.addAttribute("snapshots",docs.snapshots(actor,id));return "documents/document";
    }
    @PostMapping("/studies/documents/{id}/number") public String correctNumber(Authentication auth,@PathVariable String id,@RequestParam Map<String,String> form){planHistory.correct(auth.getName(),id,form);return "redirect:/studies/documents/"+id+"?tab="+("report".equals(form.get("returnTab"))?"report":"document")+"&saved";}
    @PostMapping("/studies/documents/{id}/snapshots") public String snapshot(Authentication auth,@PathVariable String id,@RequestParam Map<String,String> f){docs.snapshot(auth.getName(),id,DocumentService.revision(f),f.get("reason"));return "redirect:/studies/documents/"+id+"?saved";}
    @GetMapping("/studies/documents/{id}/snapshots/{sid}") public ResponseEntity<String> snapshotDownload(Authentication auth,@PathVariable String id,@PathVariable String sid){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"draft-input-snapshot.json\"").header(HttpHeaders.CACHE_CONTROL,"no-store").contentType(MediaType.APPLICATION_JSON).body(docs.snapshotJson(auth.getName(),id,sid));}
    @GetMapping("/studies/documents/{id}/snapshots/{sid}/mapping") public ResponseEntity<String> mappingDownload(Authentication auth,@PathVariable String id,@PathVariable String sid){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"draft-mapping-snapshot.json\"").header(HttpHeaders.CACHE_CONTROL,"no-store").contentType(MediaType.APPLICATION_JSON).body(docs.mappingSnapshotJson(auth.getName(),id,sid));}
}
