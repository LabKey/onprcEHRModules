ALTER TABLE ehr_compliancedb.requirements
    ADD CONSTRAINT uq_requirementname UNIQUE (requirementname);

GO

ALTER TABLE ehr_compliancedb.requirements
ALTER COLUMN type varchar(255) NOT NULL;

GO
