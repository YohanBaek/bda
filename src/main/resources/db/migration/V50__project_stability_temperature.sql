-- Consultation item 6 (2026-12-11): the room-temperature / refrigerated choice of the analysis method (Word 4.),
-- reused by 9.14 Stability once the Word template is revised. Table work only; the template is not changed here.
-- NULL means "not entered". Existing projects keep NULL; no existing data is changed.
-- CASE form as in V49 (an IN-list check is rejected by H2 in MariaDB mode).
ALTER TABLE bda_project ADD COLUMN stability_temperature VARCHAR(20) NULL;
ALTER TABLE bda_project ADD CONSTRAINT ck_project_stability_temperature CHECK(stability_temperature IS NULL OR CASE stability_temperature WHEN 'ROOM_TEMPERATURE' THEN 1 WHEN 'REFRIGERATED' THEN 1 ELSE 0 END=1);
