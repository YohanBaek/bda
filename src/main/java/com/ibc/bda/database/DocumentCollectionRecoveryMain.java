package com.ibc.bda.database;

import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import java.nio.file.*;
import java.sql.DriverManager;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Narrow explicit local recovery; credentials stay in memory; no startup, DDL or approvals. */
public final class DocumentCollectionRecoveryMain {
    public static void main(String[] args){try{
        LocalG1SetupMain.quietLogs();var options=Arrays.asList(args);boolean apply=options.contains("--apply");
        if(apply&&!options.contains("--confirm-local-bda"))throw new IllegalArgumentException("EXPLICIT_LOCAL_CONFIRMATION_REQUIRED");
        Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();var env=LocalG1SetupMain.environment(root);String url=env.getRequiredProperty("spring.datasource.url");LocalG1SetupMain.requireLocalTarget(url);
        try(var c=DriverManager.getConnection(url,env.getRequiredProperty("spring.datasource.username"),env.getProperty("spring.datasource.password",""))){
            String actor=value(options,"--actor","admin");LocalG1SetupMain.requireAdministrator(c,actor);try(var s=c.createStatement()){s.execute("SET time_zone = '+00:00'");}
            var ds=new SingleConnectionDataSource(c,true);var db=new JdbcTemplate(ds);var f=new FoundationService(db,new BCryptPasswordEncoder(),null,null,null);
            var recovery=new DocumentCollectionRecovery(db,f,new DocumentService(db,f,null,null,null),new AutomationAudit(db));
            var tx=new TransactionTemplate(new DataSourceTransactionManager(ds));tx.setReadOnly(!apply);
            var result=tx.execute(status->{var candidates=recovery.preview(actor);var rows=new ArrayList<Map<String,Object>>();if(apply)for(var candidate:candidates)rows.add(recovery.recover(actor,candidate.get("document_id").toString(),"사용자 요청: 기존 기기·시약 선택의 출력 원천 복구; 선택 당시 개정과 값 보존"));return Map.of("apply",apply,"candidates",candidates,"results",rows,"applicationStarted",false,"ddlExecuted",false,"businessApprovalPerformed",false);});
            Path out=root.resolve("docs/bda/v0.7.3/G1/document_collection_recovery_"+(apply?"result":"preview")+".json");Files.writeString(out,JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(result));
            System.out.println("DOCUMENT_COLLECTION_RECOVERY_"+(apply?"APPLIED":"PREVIEW")+"; candidateDocuments="+((List<?>)result.get("candidates")).size());
        }
    }catch(Exception e){System.err.println("DOCUMENT_COLLECTION_RECOVERY_FAILED; type="+e.getClass().getSimpleName());if(e instanceof org.springframework.web.server.ResponseStatusException r)System.err.println(Objects.toString(r.getReason(),"REJECTED"));System.exit(1);}}
    private static String value(List<String> args,String key,String fallback){int i=args.indexOf(key);return i<0?fallback:args.get(i+1);}
}
