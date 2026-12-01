CREATE INDEX IF NOT EXISTS idx_estudiantes_nombres ON estudiantes(nombres);
CREATE INDEX IF NOT EXISTS idx_estudiantes_apellidos ON estudiantes(apellidos);
CREATE INDEX IF NOT EXISTS idx_estudiantes_codigo ON estudiantes(codigo);
CREATE INDEX IF NOT EXISTS idx_estudiantes_grado_seccion ON estudiantes(grado,seccion);
CREATE INDEX IF NOT EXISTS idx_estudiantes_activo ON estudiantes(activo);

CREATE INDEX IF NOT EXISTS idx_cursos_codigo ON cursos(codigo);
CREATE INDEX IF NOT EXISTS idx_cursos_nombre ON cursos(nombre);
CREATE INDEX IF NOT EXISTS idx_cursos_grado_seccion ON cursos(grado,seccion);
CREATE INDEX IF NOT EXISTS idx_cursos_activo ON cursos(activo);

CREATE INDEX IF NOT EXISTS idx_matriculas_student ON matriculas_curso(estudiante_id);
CREATE INDEX IF NOT EXISTS idx_matriculas_course ON matriculas_curso(curso_id);
CREATE INDEX IF NOT EXISTS idx_matriculas_activo ON matriculas_curso(activo);

CREATE INDEX IF NOT EXISTS idx_calificaciones_evaluacion ON calificaciones(evaluacion_id);
CREATE INDEX IF NOT EXISTS idx_calificaciones_estudiante ON calificaciones(estudiante_id);
CREATE INDEX IF NOT EXISTS idx_asistencias_course_fecha ON asistencias(curso_id,fecha);
CREATE INDEX IF NOT EXISTS idx_asistencias_student_fecha ON asistencias(estudiante_id,fecha);

CREATE INDEX IF NOT EXISTS idx_cuentas_student ON cuentas_por_cobrar(estudiante_id);
CREATE INDEX IF NOT EXISTS idx_cuentas_concepto ON cuentas_por_cobrar(concepto_id);
CREATE INDEX IF NOT EXISTS idx_cuentas_periodo ON cuentas_por_cobrar(periodo);
CREATE INDEX IF NOT EXISTS idx_pagos_fecha ON pagos_blenkir(fecha DESC);
