-- Preserve the legacy PROPOSED/CONFIRMED states while enabling the v0.7.1 state vocabulary.
-- This does not promote any mapping, template, or business record to an approved state.
INSERT INTO bda_binding_status(code) VALUES ('UNMAPPED'),('REVIEW_REQUIRED'),('AUTO_CONFIRMED'),('DEFERRED');
