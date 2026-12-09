-- Preserve existing institution identifiers and study snapshots. No inferred reclassification.
ALTER TABLE bda_organization ADD COLUMN organization_type VARCHAR(1) NULL;
ALTER TABLE bda_organization ADD COLUMN organization_number VARCHAR(3) NULL;
ALTER TABLE bda_organization ADD CONSTRAINT uq_bda_organization_type_number UNIQUE (organization_type,organization_number);
ALTER TABLE bda_organization ADD CONSTRAINT ck_bda_organization_typed_code CHECK (
 (organization_type IS NULL AND organization_number IS NULL)
 OR (organization_type IS NOT NULL AND organization_number IS NOT NULL
     -- CASE avoids an H2 string IN/OR constant-set retaining the closed migration session.
     AND CASE organization_type WHEN 'S' THEN 1 WHEN 'B' THEN 1 ELSE 0 END=1
     AND CHAR_LENGTH(organization_number)=3
     AND SUBSTRING(organization_number,1,1) BETWEEN '0' AND '9'
     AND SUBSTRING(organization_number,2,1) BETWEEN '0' AND '9'
     AND SUBSTRING(organization_number,3,1) BETWEEN '0' AND '9'
     AND organization_code=CONCAT(organization_type,organization_number))
);
