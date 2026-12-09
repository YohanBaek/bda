package com.ibc.bda.database;

import com.ibc.bda.document.*;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;

/** Operator-only setup. Preview by default. No web server, mail, AI clients, or automatic template approval. */
public class DocumentSetupMain {
    private static final Map<String,String> FILES=new LinkedHashMap<>();
    static {
        FILES.put("METHOD_VALIDATION_PROTOCOL","BPF-ANA-D-023_05 분석법밸리데이션 계획서_발효일 2026.04.30.docx");
        FILES.put("METHOD_VALIDATION_REPORT","BPF-ANA-D-024_06 분석법밸리데이션 보고서_발효일 2026.04.30.docx");
        FILES.put("SAMPLE_ANALYSIS_PROTOCOL","BPF-ANA-D-031_05 분석계획서_발효일 2026.04.30.docx");
        FILES.put("SAMPLE_ANALYSIS_REPORT","BPF-ANA-D-032_06 임상시험검체분석성적서_발효일 2026.04.30.docx");
    }
    public static void main(String[] args){String phase="preflight";try{
        List<String> options=Arrays.asList(args);Path root=Path.of(option(options,"--root",".")).toAbsolutePath().normalize();
        Path dir=Path.of(option(options,"--template-dir","")).toAbsolutePath().normalize();if(!Files.isDirectory(dir))throw new IllegalArgumentException("Template directory missing");
        var inspector=new DocxInspector();var originals=new LinkedHashMap<String,byte[]>();
        for(var file:FILES.entrySet()) {
            Path path=dir.resolve(file.getValue());if(Files.size(path)>DocxInspector.MAX_FILE)throw new IllegalArgumentException("File size limit");
            byte[] bytes=Files.readAllBytes(path);var report=inspector.inspect(bytes);originals.put(file.getKey(),bytes);
            if(!((Collection<?>)report.summary().get("formNumbers")).contains(TemplateCatalog.FORMS.get(file.getKey()))||!Boolean.TRUE.equals(report.summary().get("effectiveDateObserved")))throw new IllegalArgumentException("Form metadata mismatch");
            System.out.println(file.getKey()+": SHA256="+DocxInspector.hash(bytes)+"; bodyTables="+report.summary().get("bodyTables")+"; allTables="+report.summary().get("allTables")+"; sections="+report.summary().get("sections")+"; externalHyperlinks="+report.summary().get("externalHyperlinks")+"; quarantined="+(((Number)report.summary().get("unsafeHyperlinks")).intValue()>0));
        }
        if(!options.contains("--apply")){System.out.println("Preview only. Originals unchanged. Add --apply --migrate --actor <existing-admin> to register DRAFT templates.");return;}
        phase="configuration";var env=new StandardEnvironment();var loader=new YamlPropertySourceLoader();
        for(Path file:List.of(root.resolve("src/main/resources/application.yaml"),root.resolve("application-local.yaml")))if(Files.exists(file))for(var source:loader.load(file.toString(),new FileSystemResource(file)))env.getPropertySources().addFirst(source);
        String url=env.getRequiredProperty("spring.datasource.url"),username=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");
        if(!url.startsWith("jdbc:mariadb:"))throw new IllegalArgumentException("Explicit setup expects MariaDB bda");
        try(var connection=DriverManager.getConnection(url,username,password)) {
            if(!"bda".equalsIgnoreCase(connection.getCatalog()))throw new IllegalArgumentException("Target catalog must be bda");
            connection.createStatement().execute("SET time_zone = '+00:00'");
            var ds=new SingleConnectionDataSource(connection,true);var db=new JdbcTemplate(ds);String actor=option(options,"--actor","");
            Integer allowed=db.queryForObject("SELECT COUNT(*) FROM users u WHERE u.user_id=? AND u.is_active=TRUE AND u.invitation_pending=FALSE AND EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN')",Integer.class,actor);
            if(allowed==null||allowed!=1)throw new IllegalArgumentException("Existing operating administrator required");
            if(options.contains("--migrate")){phase="migration";Flyway.configure().dataSource(url,username,password).baselineOnMigrate(false).cleanDisabled(true).load().migrate();}
            phase="registration";var catalog=new TemplateCatalog(db,inspector,new DataSourceTransactionManager(ds));
            for(var original:originals.entrySet()){String id=catalog.register(actor,original.getKey(),TemplateCatalog.FORMS.get(original.getKey()),LocalDate.of(2026,4,30),1,FILES.get(original.getKey()),original.getValue());
                if(!Arrays.equals(original.getValue(),catalog.original(id)))throw new IllegalStateException("Original round-trip mismatch");
                System.out.println("Registered DRAFT: "+original.getKey()+"; template="+id+"; byte-identical=true");}
        }
        System.out.println("Document setup complete. No template approved; existing functions/data retained.");
    }catch(Exception e){if(phase.equals("preflight")&&e instanceof IllegalArgumentException)System.err.println("Template validation: "+e.getMessage());System.err.println("Document setup failed; phase="+phase+"; type="+e.getClass().getSimpleName()+". Credentials and source contents are hidden.");System.exit(1);}}
    private static String option(List<String> args,String key,String fallback){int n=args.indexOf(key);if(n<0)return fallback;if(n+1>=args.size())throw new IllegalArgumentException("Missing option");return args.get(n+1);}
}
