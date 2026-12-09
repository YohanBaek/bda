-- Append-only page artifacts; all XML/field mappings and existing business rows stay unchanged.
ALTER TABLE bda_template_render_snapshot ADD COLUMN source_mode VARCHAR(16) NOT NULL DEFAULT 'SOURCE';
ALTER TABLE bda_template_render_snapshot ADD COLUMN source_object_id VARCHAR(36) NULL REFERENCES bda_storage_object(object_id);
ALTER TABLE bda_template_render_snapshot ADD COLUMN source_compile_id VARCHAR(36) NULL REFERENCES bda_word_program_compile(compile_id);
ALTER TABLE bda_template_render_snapshot ADD COLUMN source_output_id VARCHAR(36) NULL REFERENCES bda_snapshot_word_output(output_id);
ALTER TABLE bda_template_render_snapshot ADD COLUMN source_document_id VARCHAR(36) NULL REFERENCES bda_study_document(document_id);
ALTER TABLE bda_template_render_snapshot ADD COLUMN request_key VARCHAR(64) NULL;
ALTER TABLE bda_template_render_snapshot ADD COLUMN requested_by VARCHAR(50) NULL REFERENCES users(user_id);
ALTER TABLE bda_template_render_snapshot ADD COLUMN job_state VARCHAR(16) NOT NULL DEFAULT 'LEGACY';
ALTER TABLE bda_template_render_snapshot ADD COLUMN worker_token VARCHAR(36) NULL;
ALTER TABLE bda_template_render_snapshot ADD COLUMN progress_pages INT NOT NULL DEFAULT 0;
ALTER TABLE bda_template_render_snapshot ADD COLUMN page_count INT NOT NULL DEFAULT 0;
ALTER TABLE bda_template_render_snapshot ADD COLUMN error_code VARCHAR(60) NULL;
ALTER TABLE bda_template_render_snapshot ADD COLUMN error_message VARCHAR(300) NULL;
ALTER TABLE bda_template_render_snapshot ADD COLUMN heartbeat_at_utc TIMESTAMP NULL;
ALTER TABLE bda_template_render_snapshot ADD COLUMN completed_at_utc TIMESTAMP NULL;
ALTER TABLE bda_template_render_snapshot ADD COLUMN pdf_object_id VARCHAR(36) NULL REFERENCES bda_storage_object(object_id);
ALTER TABLE bda_template_render_snapshot ADD COLUMN manifest_json LONGTEXT NULL;
ALTER TABLE bda_template_render_snapshot ADD COLUMN manifest_hash VARCHAR(64) NULL;
CREATE INDEX idx_word_preview_queue ON bda_template_render_snapshot(job_state,created_at_utc);
CREATE INDEX idx_word_preview_cache ON bda_template_render_snapshot(request_key,job_state);
ALTER TABLE bda_template_render_page ADD COLUMN image_width INT NULL;
ALTER TABLE bda_template_render_page ADD COLUMN image_height INT NULL;
CREATE TABLE bda_word_preview_target (
 render_snapshot_id VARCHAR(36) NOT NULL REFERENCES bda_template_render_snapshot(render_snapshot_id),
 target_key VARCHAR(64) NOT NULL,story_part VARCHAR(150) NOT NULL,target_kind VARCHAR(24) NOT NULL,
 source_path VARCHAR(1000) NOT NULL,location_state VARCHAR(24) NOT NULL,location_message VARCHAR(300) NOT NULL DEFAULT '',
 PRIMARY KEY(render_snapshot_id,target_key)
);
CREATE TABLE bda_word_preview_box (
 render_snapshot_id VARCHAR(36) NOT NULL,target_key VARCHAR(64) NOT NULL,page_index INT NOT NULL,ordinal INT NOT NULL,
 box_x DECIMAL(9,6) NOT NULL,box_y DECIMAL(9,6) NOT NULL,box_width DECIMAL(9,6) NOT NULL,box_height DECIMAL(9,6) NOT NULL,
 PRIMARY KEY(render_snapshot_id,target_key,page_index,ordinal),
 FOREIGN KEY(render_snapshot_id,target_key) REFERENCES bda_word_preview_target(render_snapshot_id,target_key),
 FOREIGN KEY(render_snapshot_id,page_index) REFERENCES bda_template_render_page(render_snapshot_id,page_index),
 CHECK(box_x>=0 AND box_y>=0 AND box_width>0 AND box_height>0 AND box_x+box_width<=1 AND box_y+box_height<=1)
);
