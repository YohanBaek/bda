package com.ibc.bda.document;

import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** New plan versions inherit their project's pinned conditions in the same transaction. */
@Service
public class ProjectDocumentService {
    private final DocumentService documents;
    private final AnalysisCodeAssignmentService conditions;
    private final TemplateDraftUsePolicy templateUse;
    public ProjectDocumentService(DocumentService documents,AnalysisCodeAssignmentService conditions,TemplateDraftUsePolicy templateUse){this.documents=documents;this.conditions=conditions;this.templateUse=templateUse;}
    @Transactional public String save(String actor,String study,Map<String,String> form){
        if(form.getOrDefault("documentId","").isBlank()&&form.getOrDefault("documentType",DocumentService.ORDER.get(0)).endsWith("PROTOCOL")){
            var checked=new java.util.HashMap<>(form);
            boolean temporary=templateUse.requireCreation(actor,form.getOrDefault("templateId",""),form.getOrDefault("documentType",DocumentService.ORDER.get(0)));
            checked.put("templateUseMode",temporary?TemplateDraftUsePolicy.MODE:"");form=checked;
        }
        String id=documents.saveDocument(actor,study,form);
        if(form.getOrDefault("documentId","").isBlank()&&documents.document(actor,id).get("document_type").toString().endsWith("PROTOCOL"))conditions.inheritLatest(actor,id,"신규저장");
        return id;
    }
}
