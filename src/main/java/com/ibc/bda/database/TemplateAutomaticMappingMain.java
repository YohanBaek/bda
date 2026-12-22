package com.ibc.bda.database;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.nio.file.*;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local technical mapping only. No application startup, migration, seed, reset or business approval. */
public final class TemplateAutomaticMappingMain {
    public static void main(String[] args) {
        try {
            LocalG1SetupMain.quietLogs();var options=Arrays.asList(args);
            Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();
            boolean apply=options.contains("--apply");
            if(apply&&!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("LOCAL_CONFIRMATION_REQUIRED");
            var env=LocalG1SetupMain.environment(root);String url=env.getRequiredProperty("spring.datasource.url");LocalG1SetupMain.requireLocalTarget(url);
            try(var c=DriverManager.getConnection(url,env.getRequiredProperty("spring.datasource.username"),env.getProperty("spring.datasource.password",""))){
                if(!"bda".equals(c.getCatalog()))throw new IllegalArgumentException("LOCAL_BDA_REQUIRED");
                String actor=value(options,"--actor","admin");LocalG1SetupMain.requireAdministrator(c,actor);
                try(var s=c.createStatement()){s.execute("SET time_zone = '+00:00'");}
                var ds=new SingleConnectionDataSource(c,true);var db=new JdbcTemplate(ds);var manager=new DataSourceTransactionManager(ds);
                var foundation=new FoundationService(db,new BCryptPasswordEncoder(),null,null,null);
                var inspector=new DocxInspector();var outlines=new DocxOutlineExtractor(inspector);var inventory=new TemplateV071Inventory(inspector,outlines);
                var service=new TemplateMappingReviewService(db,foundation,new TemplateCatalog(db,inspector,manager),inventory,inspector,new AutomationAudit(db),new TemplateReviewAccess(foundation));
                String template=value(options,"--template-id","");
                if(template.isBlank())template=db.queryForObject("SELECT template_id FROM bda_document_template WHERE sha256=? AND contract_version=? ORDER BY template_revision DESC LIMIT 1",String.class,TemplateV071Service.BASELINE_HASH,TemplateV071Service.CONTRACT);
                final String id=template;
                var tx=new TransactionTemplate(manager);tx.setReadOnly(!apply);
                var report=tx.execute(status->{
                    var timings=new ArrayList<Map<String,Object>>();
                    if(options.contains("--benchmark"))for(String tab:List.of("info","mapping","findings","versions","mapping-selected"))for(int run=1;run<=3;run++){
                        String occurrence=tab.equals("mapping-selected")?db.queryForObject("SELECT occurrence_id FROM bda_template_marker_occurrence WHERE template_id=? ORDER BY occurrence_id LIMIT 1",String.class,id):"";
                        long start=System.nanoTime();var model=service.model(actor,id,tab.equals("mapping-selected")?"mapping":tab,"","",0,occurrence);
                        timings.add(Map.of("tab",tab,"run",run,"milliseconds",(System.nanoTime()-start)/1_000_000.0,"loadedRows",((List<?>)model.get("rows")).size(),"loadedFields",((List<?>)model.get("fields")).size()));
                    }
                    long started=System.nanoTime();
                    var plan=new LinkedHashMap<>(service.automaticPlan(actor,id));
                    plan.put("verificationMilliseconds",(System.nanoTime()-started)/1_000_000.0);
                    if(!timings.isEmpty())plan.put("readPerformance",timings);
                    if(apply)plan.put("applied",service.confirmAutomatic(actor,id,((Number)plan.get("revision")).longValue(),"사용자 요청에 따른 원천·역할 검증 자동 기술 매핑 확정"));
                    plan.put("stateAfter",db.queryForMap("SELECT status,mapping_approval_state,official_release_allowed FROM bda_document_template WHERE template_id=?",id));
                    plan.put("recordedUtc",Instant.now().toString());plan.put("businessApprovalPerformed",false);plan.put("applicationStarted",false);return plan;
                });
                Path output=root.resolve("docs/bda/v0.7.3/G1/automatic_mapping_"+(apply?"result":"plan")+".json");Files.createDirectories(output.getParent());Files.writeString(output,JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));
                System.out.println("AUTOMATIC_MAPPING_"+(apply?"APPLIED":"PREVIEW")+"; total="+report.get("total")+"; ready="+report.get("ready")+"; businessApproval=false");
            }
        } catch(Exception e){
            System.err.println("AUTOMATIC_MAPPING_FAILED; type="+e.getClass().getSimpleName());
            if(e instanceof org.springframework.web.server.ResponseStatusException r)System.err.println(Objects.toString(r.getReason(),"REQUEST_REJECTED"));
            System.exit(1);
        }
    }
    private static String value(List<String> args,String key,String fallback){int i=args.indexOf(key);return i<0?fallback:args.get(i+1);}
}
