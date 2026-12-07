CREATE INDEX IF NOT EXISTS idx_cursos_year_grade_section
    ON cursos (academic_year_id, grado, seccion);

CREATE INDEX IF NOT EXISTS idx_matriculas_course_student_active
    ON matriculas_curso (curso_id, estudiante_id, activo);

CREATE INDEX IF NOT EXISTS idx_evaluaciones_course_period_date
    ON evaluaciones (curso_id, academic_period_id, fecha);

CREATE INDEX IF NOT EXISTS idx_competency_result_period_student
    ON logros_competencias_blenkir (academic_period_id, estudiante_id);

CREATE INDEX IF NOT EXISTS idx_competency_result_student_competency_period
    ON logros_competencias_blenkir (estudiante_id, competencia_id, academic_period_id);

CREATE INDEX IF NOT EXISTS idx_attendance_course_student_date
    ON asistencias (curso_id, estudiante_id, fecha);
