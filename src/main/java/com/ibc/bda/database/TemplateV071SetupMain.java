package com.ibc.bda.database;

import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import com.ibc.bda.document.*;
import com.ibc.bda.foundation.FoundationService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import tools.jackson.databind.json.JsonMapper;

/** Explicit local registration, or offline source inspection by default. No approval or web startup. */
public final class TemplateV071SetupMain {
    public static void main(String[] args) {
        String phase = "source-inspection";
        try {
            LocalG1SetupMain.quietLogs();
            List<String> options = Arrays.asList(args);
            Path root = Path.of(value(options, "--root", ".")).toAbsolutePath().normalize();
            Path input = Path.of(value(options, "--template", ""));
            if (!Files.isRegularFile(input) || Files.size(input) > DocxInspector.MAX_FILE) throw new IllegalArgumentException("BOUNDED_TEMPLATE_REQUIRED");
            byte[] bytes = Files.readAllBytes(input);
            var inspector = new DocxInspector(); var outlines = new DocxOutlineExtractor(inspector);
            var inventory = new TemplateV071Inventory(inspector, outlines); var source = inventory.inspect(bytes);
            if (!source.sourceHash().equals(TemplateV071Service.BASELINE_HASH)) throw new IllegalArgumentException("TEMPLATE_BASELINE_HASH_MISMATCH");
            var report = new LinkedHashMap<String, Object>();
            report.put("recorded_utc", Instant.now().toString()); report.put("sourceHash", source.sourceHash());
            report.put("detectorVersion", source.detectorVersion()); report.put("sourceSummary", source.summary());
            boolean apply = options.contains("--apply");
            report.put("registered", apply); report.put("business_approval", "NOT_PERFORMED");
            if (apply) {
                if (!options.contains("--confirm-local-bda")) throw new IllegalArgumentException("EXPLICIT_LOCAL_BDA_CONFIRMATION_REQUIRED");
                phase = "local-registration";
                var env = LocalG1SetupMain.environment(root); String url = env.getRequiredProperty("spring.datasource.url");
                LocalG1SetupMain.requireLocalTarget(url);
                try (var connection = DriverManager.getConnection(url, env.getRequiredProperty("spring.datasource.username"), env.getProperty("spring.datasource.password", ""))) {
                    if (!"bda".equals(connection.getCatalog())) throw new IllegalArgumentException("LOCAL_BDA_ONLY");
                    String actor = value(options, "--actor", ""); LocalG1SetupMain.requireAdministrator(connection, actor);
                    connection.createStatement().execute("SET time_zone = '+00:00'");
                    var ds = new SingleConnectionDataSource(connection, true); var db = new JdbcTemplate(ds); var manager = new DataSourceTransactionManager(ds);
                    var audit = new AutomationAudit(db);
                    // The inventory path uses only FoundationService.require (DB-backed authorization).
                    // Invitation/mail/account-mutating collaborators are intentionally not constructed or invoked.
                    var foundation = new FoundationService(db, new BCryptPasswordEncoder(), null, null, null);
                    var catalog = new TemplateCatalog(db, inspector, manager);
                    var access = new TemplateReviewAccess(foundation);
                    var service = new TemplateV071Service(db, foundation, catalog, inventory, outlines, audit, manager, access, new TemplateVersionComparison(db, access));
                    String id = service.registerBaseline(actor, bytes);
                    var stored = db.queryForMap("SELECT template_revision,scan_revision,mapping_approval_state,official_release_allowed FROM bda_document_template WHERE template_id=?", id);
                    report.put("templateId", id); report.put("templateState", stored);
                    report.put("storedOccurrences", db.queryForObject("SELECT COUNT(*) FROM bda_template_marker_occurrence WHERE template_id=? AND detector_version=?", Integer.class, id, TemplateV071Inventory.VERSION));
                    report.put("storedFindings", db.queryForObject("SELECT COUNT(*) FROM bda_template_mapping_issue WHERE template_id=? AND detector_version=?", Integer.class, id, TemplateV071Inventory.VERSION));
                    report.put("outlineSections", db.queryForObject("SELECT COUNT(*) FROM bda_template_section WHERE template_id=?", Integer.class, id));
                    report.put("outlineBlocks", db.queryForObject("SELECT COUNT(*) FROM bda_template_block WHERE section_id IN(SELECT section_id FROM bda_template_section WHERE template_id=?)", Integer.class, id));
                }
            }
            Path output = root.resolve("docs/bda/v0.7.1/G1/" + (apply ? "template_registration_result.json" : "template_source_check.json"));
            Files.createDirectories(output.getParent()); Files.writeString(output, JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));
            System.out.println("TEMPLATE_V071_" + (apply ? "REGISTERED_DRAFT" : "SOURCE_CHECKED") + "; report=" + root.relativize(output) + "; original unchanged; no automatic approval");
        } catch (Exception e) {
            System.err.println("TEMPLATE_V071_SETUP_FAILED; phase=" + phase + "; type=" + e.getClass().getSimpleName() + "; source/credentials hidden");
            System.exit(1);
        }
    }
    private static String value(List<String> args, String key, String fallback) {
        int at = args.indexOf(key); if (at < 0) return fallback;
        if (at + 1 >= args.size()) throw new IllegalArgumentException("MISSING_ARGUMENT"); return args.get(at + 1);
    }
}
