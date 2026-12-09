package com.ibc.bda.database;

import com.ibc.bda.document.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;

/** Explicit local mapping data import. Does not start the web app, mail, or AI jobs. */
public class ReferenceMappingImportMain {
    public static void main(String[] args){String phase="configuration";try{
        var options=Arrays.asList(args);Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();
        var env=new StandardEnvironment();var loader=new YamlPropertySourceLoader();
        for(Path file:List.of(root.resolve("src/main/resources/application.yaml"),root.resolve("application-local.yaml")))if(Files.exists(file))for(var source:loader.load(file.toString(),new FileSystemResource(file)))env.getPropertySources().addFirst(source);
        String url=env.getRequiredProperty("spring.datasource.url"),user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");
        if(!url.startsWith("jdbc:mariadb:"))throw new IllegalArgumentException("MariaDB bda target required");
        try(Connection connection=DriverManager.getConnection(url,user,password)){
            if(!"bda".equalsIgnoreCase(connection.getCatalog()))throw new IllegalArgumentException("bda target required");connection.createStatement().execute("SET time_zone = '+00:00'");
            var ds=new SingleConnectionDataSource(connection,true);var db=new JdbcTemplate(ds);
            String actor=value(options,"--actor","");int allowed=db.queryForObject("SELECT COUNT(*) FROM users u JOIN user_system_roles r ON r.user_id=u.user_id AND r.role_code='SYSTEM_ADMIN' WHERE u.user_id=? AND u.is_active=TRUE",Integer.class,actor);if(allowed!=1)throw new IllegalArgumentException("Operating administrator required");
            var originals=new TreeMap<String,String>();for(var row:db.queryForList("SELECT t.template_id,t.sha256,s.content FROM bda_document_template t JOIN bda_storage_object s ON s.object_id=t.storage_object_id")){String hash=DocxInspector.hash((byte[])row.get("content"));if(!hash.equals(row.get("sha256")))throw new IllegalStateException("Original hash mismatch");originals.put((String)row.get("template_id"),hash);}
            if(options.contains("--migrate")){phase="expand-migration";Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").cleanDisabled(true).baselineOnMigrate(false).load().migrate();}
            phase="mapping-validation";var importer=new ReferenceMappingImporter(db,new DataSourceTransactionManager(ds));String manifest=Files.readString(Path.of(value(options,"--manifest","")));
            var result=importer.run(actor,manifest,options.contains("--apply"));System.out.println(result);
            phase="post-validation";for(var row:db.queryForList("SELECT t.template_id,t.sha256,s.content FROM bda_document_template t JOIN bda_storage_object s ON s.object_id=t.storage_object_id"))if(!Objects.equals(originals.get(row.get("template_id")),DocxInspector.hash((byte[])row.get("content"))))throw new IllegalStateException("Original changed");
            System.out.println("Originals verified="+originals.size()+"; original files unchanged; study input values not imported; no approval/signature/AI/mail execution.");
            var report=new TreeMap<String,Object>(result);report.put("originalsVerified",originals.size());
            Files.writeString(root.resolve("build/analysis/mvp/"+(options.contains("--apply")?"import-result.json":"preview-result.json")),new tools.jackson.databind.json.JsonMapper().writeValueAsString(report));
        }
    }catch(Exception e){System.err.println("Reference mapping import failed; phase="+phase+"; type="+e.getClass().getSimpleName()+"; "+(e instanceof IllegalArgumentException||e instanceof IllegalStateException?e.getMessage():"credentials and source values hidden"));System.exit(1);}}
    private static String value(List<String> args,String key,String fallback){int i=args.indexOf(key);return i<0?fallback:args.get(i+1);}
}
