package com.ibc.bda.database;

import com.ibc.bda.document.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.sql.*;import java.util.*;
import org.flywaydb.core.Flyway;import org.springframework.boot.env.YamlPropertySourceLoader;import org.springframework.core.env.StandardEnvironment;import org.springframework.core.io.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.jdbc.datasource.*;

/** Explicit setup only. Never starts HTTP, scheduled jobs, email, AI, or official document generation. */
public class AnalysisConditionSetupMain {
 public static void main(String[]args){String phase="configuration";try{
  var options=Arrays.asList(args);Path root=Path.of(value(options,"--root",".")).toAbsolutePath().normalize();var env=new StandardEnvironment();var yaml=new YamlPropertySourceLoader();for(Path path:List.of(root.resolve("src/main/resources/application.yaml"),root.resolve("application-local.yaml")))if(Files.exists(path))for(var source:yaml.load(path.toString(),new FileSystemResource(path)))env.getPropertySources().addFirst(source);
  String url=env.getRequiredProperty("spring.datasource.url"),user=env.getRequiredProperty("spring.datasource.username"),password=env.getProperty("spring.datasource.password","");if(!url.startsWith("jdbc:mariadb:"))throw new IllegalArgumentException("MariaDB bda target required");
  try(var connection=DriverManager.getConnection(url,user,password)){if(!"bda".equalsIgnoreCase(connection.getCatalog()))throw new IllegalArgumentException("Target catalog must be bda");connection.createStatement().execute("SET time_zone = '+00:00'");var ds=new SingleConnectionDataSource(connection,true);var db=new JdbcTemplate(ds);String actor=value(options,"--actor","");
   if(options.contains("--migrate")){if(!options.contains("--apply"))throw new IllegalArgumentException("--migrate requires explicit --apply");phase="migration-authorization";int count=db.queryForObject("SELECT COUNT(*) FROM users u JOIN user_system_roles r ON r.user_id=u.user_id WHERE u.user_id=? AND r.role_code='SYSTEM_ADMIN' AND u.is_active=TRUE AND u.invitation_pending=FALSE AND u.must_change_password=FALSE",Integer.class,actor);if(count!=1)throw new IllegalArgumentException("Operating system administrator required");phase="expand-and-unit-migration";Flyway.configure().dataSource(url,user,password).initSql("SET time_zone = '+00:00'").baselineOnMigrate(false).cleanDisabled(true).load().migrate();}
   phase="source-backed-catalog-and-comments";var manager=new DataSourceTransactionManager(ds);var inspector=new DocxInspector();var templates=new TemplateCatalog(db,inspector,manager);var setup=new AnalysisConditionBootstrap(db,templates,new DocxCommentInventory(inspector),manager);
   String seed=read("analysis-conditions/seed-v02.json"),classification=read("analysis-conditions/comment-classification-v02.json");var result=setup.run(actor,seed,classification,options.contains("--apply"));String output=new tools.jackson.databind.json.JsonMapper().writeValueAsString(result);
   Path report=root.resolve("build/analysis/conditions/"+(options.contains("--apply")?"setup-applied.json":"setup-preview.json"));Files.createDirectories(report.getParent());Files.writeString(report,output,StandardCharsets.UTF_8);System.out.println(output);
  }
 }catch(Exception e){System.err.println("Analysis condition setup failed; phase="+phase+"; type="+e.getClass().getSimpleName()+"; credentials/source values hidden");System.exit(1);}}
 private static String read(String path)throws Exception{try(var in=new ClassPathResource(path).getInputStream()){return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
 private static String value(List<String>args,String key,String fallback){int n=args.indexOf(key);if(n<0)return fallback;if(n+1>=args.size())throw new IllegalArgumentException("Missing argument");return args.get(n+1);}
}
