package com.ibc.bda.database;

import java.nio.file.*;import java.sql.*;import java.util.*;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import org.flywaydb.core.Flyway;
import com.ibc.bda.ai.*;

/** Explicit operator command; never runs on application startup and never writes CRM. */
public class AiCrmImportMain {
    private static StandardEnvironment environment(Path root)throws Exception{
        var env=new StandardEnvironment();var loader=new YamlPropertySourceLoader();
        for(Path file:List.of(root.resolve("src/main/resources/application.yaml"),root.resolve("application-local.yaml")))if(Files.exists(file))for(var source:loader.load(file.toString(),new FileSystemResource(file)))env.getPropertySources().addFirst(source);
        return env;
    }
    private static Connection connection(StandardEnvironment env)throws SQLException{var connection=DriverManager.getConnection(env.getRequiredProperty("spring.datasource.url"),env.getRequiredProperty("spring.datasource.username"),env.getProperty("spring.datasource.password",""));try(var statement=connection.createStatement()){statement.execute("SET time_zone = '+00:00'");}return connection;}
    public static void main(String[] args){String phase="configuration";try{
        var options=Arrays.asList(args);boolean apply=options.contains("--apply"),migrate=options.contains("--migrate");
        Path sourceRoot=Path.of(option(options,"--source-root","D:/WORKSPACE/crm/crm")).toAbsolutePath().normalize();
        Path targetRoot=Path.of(option(options,"--target-root",".")).toAbsolutePath().normalize();
        var sourceEnv=environment(sourceRoot);var targetEnv=environment(targetRoot);
        String file=targetEnv.getProperty("bda.ai.master-key-file","./data/secrets/ai-master.key");Path key=Path.of(file);if(!key.isAbsolute())key=targetRoot.resolve(key).normalize();
        var credentials=new AiCredentials(targetEnv.getProperty("bda.ai.master-key",""),key.toString(),targetEnv);
        var endpoints=new AiEndpointPolicy(targetEnv.getProperty("bda.ai.ollama-urls","http://192.168.2.121:11434,http://localhost:11434,http://127.0.0.1:11434"),targetEnv.getProperty("bda.ai.compatible-urls","https://api.groq.com/openai/v1,https://openrouter.ai/api/v1,https://api.mistral.ai/v1,https://api.deepseek.com,https://api.deepseek.com/v1"));
        phase="database-connect";
        try(var source=connection(sourceEnv);var target=connection(targetEnv)){
            if(!"bda".equalsIgnoreCase(target.getCatalog())||Objects.equals(source.getCatalog(),target.getCatalog()))throw new IllegalArgumentException("Target must be separate bda database");
            source.setReadOnly(true);source.setAutoCommit(false);source.createStatement().execute("START TRANSACTION READ ONLY");
            var importer=new AiCrmImporter(credentials,endpoints);
            phase="preflight";System.out.println("CRM AI preflight: "+importer.transfer(source,target,source.getCatalog(),"SYSTEM_CRM_IMPORT",false,sourceEnv::getProperty));
            if(migrate){
                if(!apply)throw new IllegalArgumentException("--migrate requires --apply");phase="target-migration";
                var flyway=Flyway.configure().dataSource(targetEnv.getRequiredProperty("spring.datasource.url"),targetEnv.getRequiredProperty("spring.datasource.username"),targetEnv.getProperty("spring.datasource.password","")).baselineOnMigrate(false).baselineVersion("5").baselineDescription("Existing BDA V5 verified before CRM AI import").load();
                if(options.contains("--baseline-verified-v5")){
                    boolean history;try(var query=target.createStatement();var rows=query.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='flyway_schema_history'")){rows.next();history=rows.getInt(1)>0;}
                    if(!history){phase="target-schema-verification";AiExistingSchemaVerifier.verifyV5(target);flyway.baseline();}
                }
                phase="target-migration";flyway.migrate();
            }
            if(apply){phase="target-import";System.out.println("CRM AI import complete: "+importer.transfer(source,target,source.getCatalog(),"SYSTEM_CRM_IMPORT",true,sourceEnv::getProperty));phase="target-verification";System.out.println("CRM AI verification: "+importer.verify(source,target,source.getCatalog(),sourceEnv::getProperty));}
            source.rollback();
        }
    }catch(Exception e){
        if(phase.equals("target-schema-verification")&&e.getMessage()!=null&&e.getMessage().matches("(Missing table|Column mismatch|Primary key mismatch|Unique key mismatch|Foreign key mismatch): [a-z0-9_.]+"))System.err.println(e.getMessage());
        System.err.println("CRM AI import failed; phase="+phase+"; type="+e.getClass().getSimpleName()+". Secret values are hidden.");System.exit(1);
    }}
    private static String option(List<String> args,String key,String fallback){int at=args.indexOf(key);return at<0?fallback:args.get(at+1);}
}
