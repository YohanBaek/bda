package com.ibc.bda.common.controller;

import java.util.*;
import com.ibc.bda.document.*;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;

@Component
public class ProjectDocumentPage {
    @org.springframework.beans.factory.annotation.Autowired private TemplateDocumentInputs templateInputs;
    private final ProjectRegistry projects;private final DocumentService docs;private final DocumentWritingService writing;private final PlanDocumentHistory history;private final JdbcTemplate db;
    public ProjectDocumentPage(ProjectRegistry projects,DocumentService docs,DocumentWritingService writing,PlanDocumentHistory history,JdbcTemplate db){this.projects=projects;this.docs=docs;this.writing=writing;this.history=history;this.db=db;}
    public String populate(String actor,String project,String selected,String tab,Map<String,String> form,Model model){
        var editor=projects.editor(actor,project,form);var study=(Map<?,?>)editor.get("study");String studyId=Objects.toString(study.get("study_id"),"");
        String plan="MV".equals(((Map<?,?>)editor.get("form")).get("projectType"))?DocumentService.ORDER.get(0):DocumentService.ORDER.get(2),report=plan.replace("PROTOCOL","REPORT");
        var documents=docs.documents(actor,studyId);var entries=new ArrayList<Map<String,Object>>();
        if(!selected.isBlank()){String id=selected;var selectedRow=documents.stream().filter(d->id.equals(d.get("document_id"))).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"이 과제의 문서가 아닙니다."));if("document".equals(tab)&&report.equals(selectedRow.get("document_type")))tab="report";}
        var sources=ReportDocumentPolicy.sources(db,studyId,plan);
        var templates=docs.templateRows();
        for(String type:List.of(plan,report)){
            boolean isReport=type.equals(report);var h=history.model(actor,studyId,type);var versions=(List<Map<String,Object>>)h.get("versions");
            String id=selected;var chosen=versions.stream().filter(d->id.equals(d.get("document_id"))).findFirst().orElse(versions.isEmpty()?Map.of():versions.get(0));
            var entry=new LinkedHashMap<String,Object>();entry.put("tab",isReport?"report":"document");entry.put("type",type);entry.put("label",isReport?"보고서":"계획서");entry.put("title",type.equals(DocumentService.ORDER.get(0))?"MVP 계획서":type.equals(DocumentService.ORDER.get(1))?"MVR 보고서":isReport?"SAR 성적서":"SAP 분석계획서");entry.put("history",h);entry.put("document",chosen);entry.put("payload",chosen.isEmpty()?Map.of():docs.payload(actor,chosen.get("document_id").toString()));
            entry.put("snapshots",chosen.isEmpty()?List.of():docs.snapshots(actor,chosen.get("document_id").toString()));entry.put("writing",!isReport&&!chosen.isEmpty()&&writing.supports(actor,chosen.get("document_id").toString()));entry.put("report",isReport);entry.put("sources",sources);var reference=isReport&&!chosen.isEmpty()?db.queryForList("SELECT r.plan_approval_id,a.document_id plan_document_id,d.protocol_no,d.version_no,d.version_label FROM bda_report_plan_reference r JOIN bda_document_approval a ON a.approval_id=r.plan_approval_id JOIN bda_study_document d ON d.document_id=a.document_id WHERE r.document_id=?",chosen.get("document_id")):List.<Map<String,Object>>of();entry.put("legacyReport",isReport&&!chosen.isEmpty()&&reference.isEmpty());entry.put("source",reference.isEmpty()?Map.of():reference.get(0));
            entry.put("templates",templates.stream().filter(t->type.equals(t.get("document_type"))&&"CLEARED".equals(t.get("inspection_status"))&&!"RETIRED".equals(t.get("status"))&&(!isReport||ReportDocumentPolicy.templateReady(t))).map(t->{var choice=new LinkedHashMap<>(t);var inputs=templateInputs.fields(t.get("template_id").toString());choice.put("purposeInput",inputs.contains("purpose"));choice.put("scopeInput",inputs.contains("validationScope"));return choice;}).toList());
            entries.add(entry);
            entry.put("inputFields",chosen.isEmpty()?Set.of():templateInputs.fields(chosen.get("template_id").toString()));
            entry.put("temporary",TemplateDraftUsePolicy.MODE.equals(((Map<?,?>)entry.get("payload")).get("templateUseMode")));
        }
        var planDocument=(Map<String,Object>)entries.get(0).get("document");
        model.addAttribute("projectDocumentInfo",templateInputs.summary(planDocument));
        model.addAttribute("resourceDocument",planDocument);model.addAttribute("editor",editor);model.addAttribute("study",study);model.addAttribute("projectDocuments",documents);model.addAttribute("documentEntries",entries);
        if("history".equals(tab))tab="document";
        model.addAttribute("activeProjectTab",Set.of("common","document","report","resources").contains(tab)?tab:"common");
        return "documents/project17";
    }
}
