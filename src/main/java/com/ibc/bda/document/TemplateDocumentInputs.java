package com.ibc.bda.document;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Only explicit output mappings make the legacy free-text document inputs necessary. */
@Component
public class TemplateDocumentInputs {
    private final JdbcTemplate db;
    public TemplateDocumentInputs(JdbcTemplate db){this.db=db;}
    public Set<String> fields(String template){
        if(template==null||template.isBlank())return Set.of();
        var keys=new HashSet<>(db.queryForList("SELECT DISTINCT g.field_key FROM bda_template_binding_group g JOIN bda_template_marker_occurrence o ON o.template_id=g.template_id AND o.binding_group_id=g.binding_group_id WHERE g.template_id=?",String.class,template));
        keys.addAll(db.queryForList("SELECT entity_path FROM bda_template_binding WHERE template_id=?",String.class,template));
        keys.addAll(db.queryForList("SELECT field_key FROM bda_word_program_map WHERE template_id=? AND field_key IS NOT NULL AND is_active=TRUE",String.class,template));
        var result=new HashSet<String>();if(keys.contains("document.purpose"))result.add("purpose");if(keys.contains("document.validation_scope"))result.add("validationScope");return Set.copyOf(result);
    }
    public Map<String,Object> summary(Map<String,Object> document){
        if(document.isEmpty())return Map.of("templateLabel","","protocolNo","","version","");
        var t=db.queryForMap("SELECT form_no,template_revision,file_name FROM bda_document_template WHERE template_id=?",document.get("template_id"));
        return Map.of("templateLabel",t.get("form_no")+" · 버전 "+t.get("template_revision")+" · "+t.get("file_name"),"protocolNo",document.get("protocol_no"),"version",DocumentVersions.label(document));
    }
}
