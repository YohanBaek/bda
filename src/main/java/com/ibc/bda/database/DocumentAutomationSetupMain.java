package com.ibc.bda.database;

import com.ibc.bda.document.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;

/** Explicit v0.7 expansion. Inventories first; no retirement, cleanup, mail or Provider calls. */
public class DocumentAutomationSetupMain {
    public static void main(String[] args){String phase="configuration";try{
        var options=Arrays.asList(args);Path root=Path.of(option(options,"--root",".")).toAbsolutePath().normalize();Path output=root.resolve(options.contains("--refresh-numbers")?"docs/v07-inventory/numbering-refresh":"docs/v07-inventory").normalize();
        var env=new StandardEnvironment();var loader=new YamlPropertySourceLoader();for(Path file:List.of(root.resolve("src/main/resources/application.yaml"),root.resolve("application-local.yaml")))if(Files.exists(file))for(var source:loader.load(file.toString(),new FileSystemResource(file)))env.getPropertySources().addFirst(source);
        String url=env.getRequiredProperty("spring.datasource.url"),username=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");
        if(!url.startsWith("jdbc:mariadb:"))throw new IllegalArgumentException("Separate MariaDB bda target required");
        try(var connection=DriverManager.getConnection(url,username,password)){
            if(!"bda".equalsIgnoreCase(connection.getCatalog()))throw new IllegalArgumentException("Target catalog must be bda");connection.createStatement().execute("SET time_zone = '+00:00'");
            phase="read-only-inventory";inventory(connection,root,output);
            if(!options.contains("--apply")){System.out.println("Inventory complete; preview only. No database changes.");return;}
            var ds=new SingleConnectionDataSource(connection,true);var db=new JdbcTemplate(ds);String actor=option(options,"--actor","");
            int allowed=db.queryForObject("SELECT COUNT(*) FROM users u WHERE u.user_id=? AND u.is_active=TRUE AND u.invitation_pending=FALSE AND u.must_change_password=FALSE AND EXISTS(SELECT 1 FROM user_system_roles r WHERE r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN')",Integer.class,actor);
            if(allowed!=1)throw new IllegalArgumentException("Existing operating administrator required");
            phase="expand-migration";Flyway.configure().dataSource(url,username,password).baselineOnMigrate(false).cleanDisabled(true).load().migrate();
            phase="outline-candidates";var inspector=new DocxInspector();var catalog=new TemplateCatalog(db,inspector,new DataSourceTransactionManager(ds));var outline=new OutlineCatalog(db,catalog,new DocxOutlineExtractor(inspector),new AutomationAudit(db),new DataSourceTransactionManager(ds));
            for(var template:db.queryForList("SELECT template_id,document_type FROM bda_document_template WHERE status='DRAFT' AND inspection_status='CLEARED' AND document_type IN ('METHOD_VALIDATION_PROTOCOL','SAMPLE_ANALYSIS_PROTOCOL') ORDER BY document_type,template_id")){
                String id=(String)template.get("template_id");int count=outline.importCandidates(actor,id,"v0.7 실제 원본 목차·표지·블록 조사 후보");System.out.println("Outline candidate: type="+template.get("document_type")+"; sections/scopes="+count+"; approved=false");
                if(options.contains("--refresh-numbers"))System.out.println("Untouched number candidates corrected: type="+template.get("document_type")+"; count="+outline.refreshUntouchedNumbers(actor,id,"번호 추출기의 하위 목록 선행 상위 카운터 초기화 보완"));
            }
            System.out.println("v0.7 expansion complete. Prior sources/data/originals/audit retained; no retirement performed.");
        }
    }catch(Exception e){System.err.println("Document automation setup failed; phase="+phase+"; type="+e.getClass().getSimpleName()+". Credentials and business values hidden.");System.exit(1);}}
    private static void inventory(Connection c,Path root,Path output)throws Exception{
        Files.createDirectories(output);c.setAutoCommit(false);c.createStatement().execute("START TRANSACTION READ ONLY");
        try {
            var tables=new TreeSet<String>();try(var r=c.getMetaData().getTables(c.getCatalog(),null,"%",new String[]{"TABLE","BASE TABLE"})){while(r.next()){String name=r.getString("TABLE_NAME");if(name.matches("[a-z0-9_]+"))tables.add(name);}}
            var inventory=new ArrayList<String>();inventory.add("kind,full_identifier,row_count,decision");var classes=new ArrayList<String>();classes.add("table,row_count,data_classification,retention_decision");var references=new StringBuilder("# Actual dependency inventory\n\nRead-only metadata and static source references; not an approval to remove objects.\n\n");
            var sourceFiles=new TreeMap<Path,String>();try(var files=Files.walk(root.resolve("src"))){for(Path p:files.filter(Files::isRegularFile).toList())if(p.toString().matches(".*\\.(java|sql|html|js|css|yaml)$"))sourceFiles.put(p,Files.readString(p));}
            var sourceManifest=new ArrayList<String>();sourceManifest.add("path,sha256");for(var source:sourceFiles.entrySet())sourceManifest.add(csv(source.getKey().toString())+","+DocxInspector.hash(Files.readAllBytes(source.getKey())));
            for(String table:tables){long count;try(var s=c.createStatement();var r=s.executeQuery("SELECT COUNT(*) FROM `"+table+"`")){r.next();count=r.getLong(1);}String decision=table.startsWith("bda_")?"RECONCILE_PRESERVE":"KEEP_PRESERVE";
                inventory.add("TABLE,"+csv(c.getCatalog()+"."+table)+","+count+","+decision);classes.add(csv(c.getCatalog()+"."+table)+","+count+","+(count==0?"EMPTY_SCHEMA_NOT_APPROVED_FOR_REMOVAL":"UNCLASSIFIED_NONEMPTY_PRESERVE")+",PRESERVE");
                references.append("## ").append(c.getCatalog()).append('.').append(table).append("\n\nRows: ").append(count).append(". Decision: ").append(decision).append(".\n\n");
                try(var r=c.getMetaData().getImportedKeys(c.getCatalog(),null,table)){while(r.next())references.append("- FK: ").append(r.getString("FKTABLE_NAME")).append('.').append(r.getString("FKCOLUMN_NAME")).append(" → ").append(r.getString("PKTABLE_NAME")).append('.').append(r.getString("PKCOLUMN_NAME")).append('\n');}
                for(var file:sourceFiles.entrySet())if(java.util.regex.Pattern.compile("(?<![A-Za-z0-9_])"+java.util.regex.Pattern.quote(table)+"(?![A-Za-z0-9_])").matcher(file.getValue()).find())references.append("- Static reference: `").append(file.getKey()).append("`\n");references.append('\n');
            }
            for(var file:sourceFiles.keySet())inventory.add("SOURCE,"+csv(file.toString())+",,REUSE_OR_REPLACE_AFTER_REVIEW");
            var manifest=new ArrayList<String>();manifest.add("template_id,document_type,sha256,byte_identical,inspection_status");
            try(var s=c.createStatement();var r=s.executeQuery("SELECT t.template_id,t.document_type,t.sha256,t.inspection_status,s.content FROM bda_document_template t JOIN bda_storage_object s ON s.object_id=t.storage_object_id")){while(r.next()){boolean match=DocxInspector.hash(r.getBytes(5)).equals(r.getString(3));if(!match)throw new IllegalStateException("Original integrity mismatch");manifest.add(String.join(",",r.getString(1),r.getString(2),r.getString(3),"true",r.getString(4)));}}
            var menus=new ArrayList<String>();menus.add("menu_id,url,group_name,required_role,explicit_grants");try(var s=c.createStatement();var r=s.executeQuery("SELECT m.menu_id,m.menu_url,m.menu_group,m.required_role,(SELECT COUNT(*) FROM user_menu_action_permissions p WHERE p.menu_id=m.menu_id) FROM system_menus m ORDER BY m.menu_id")){while(r.next())menus.add(csv(r.getString(1))+","+csv(r.getString(2))+","+csv(r.getString(3))+","+csv(r.getString(4))+","+r.getInt(5));}
            Files.write(output.resolve("legacy_inventory.csv"),inventory,StandardCharsets.UTF_8);Files.write(output.resolve("data_classification.csv"),classes,StandardCharsets.UTF_8);Files.write(output.resolve("source_manifest.csv"),sourceManifest,StandardCharsets.UTF_8);Files.write(output.resolve("object_manifest.csv"),manifest,StandardCharsets.UTF_8);Files.write(output.resolve("menu_inventory.csv"),menus,StandardCharsets.UTF_8);Files.writeString(output.resolve("dependency_matrix.md"),references,StandardCharsets.UTF_8);
            System.out.println("Read-only inventory: tables="+tables.size()+"; sources="+sourceFiles.size()+"; originals="+(manifest.size()-1)+"; removals=0");
        }finally{c.rollback();c.setAutoCommit(true);}
    }
    private static String csv(String text){return "\""+text.replace("\"","\"\"")+"\"";}
    private static String option(List<String> args,String key,String fallback){int n=args.indexOf(key);if(n<0)return fallback;if(n+1>=args.size())throw new IllegalArgumentException("Missing option");return args.get(n+1);}
}
