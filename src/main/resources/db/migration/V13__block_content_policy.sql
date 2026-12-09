-- Explicit content review per immutable template-version block; no automatic classification.
CREATE TABLE bda_block_content_policy (code VARCHAR(20) PRIMARY KEY);
INSERT INTO bda_block_content_policy VALUES ('UNCLASSIFIED'),('FIXED'),('INPUT'),('SELECT'),('MIXED');
ALTER TABLE bda_template_block ADD COLUMN content_policy VARCHAR(20) NOT NULL DEFAULT 'UNCLASSIFIED' REFERENCES bda_block_content_policy(code);
