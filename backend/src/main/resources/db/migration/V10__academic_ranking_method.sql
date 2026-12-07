ALTER TABLE academic_years
    ADD COLUMN IF NOT EXISTS ranking_method VARCHAR(20) NOT NULL DEFAULT 'WEIGHTED';

ALTER TABLE academic_years
    ADD CONSTRAINT ck_academic_year_ranking_method
    CHECK (ranking_method IN ('WEIGHTED', 'ARITHMETIC'));
