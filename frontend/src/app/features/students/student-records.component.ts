import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { StudentApiService } from '../../core/services/student-api.service';
import { PedagogyApiService } from '../../core/services/pedagogy-api.service';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-student-records',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="records-page">
      <div class="page-head no-print">
        <div>
          <h2>Ficha académica del estudiante</h2>
          <p>Busca y filtra estudiantes para consultar e imprimir su reporte individual.</p>
        </div>
        <button class="btn btn-orange" type="button" [disabled]="!selected" (click)="printReport()">
          <i class="bi bi-file-earmark-pdf"></i> Imprimir / Guardar PDF
        </button>
      </div>

      <div class="panel records-filters no-print">
        <div>
          <label class="form-label fw-semibold" for="student-search">Buscar estudiante</label>
          <input id="student-search" class="form-control" type="search" [(ngModel)]="search"
            (ngModelChange)="onFiltersChanged()" placeholder="Apellidos, nombres, DNI o código">
        </div>
        <div>
          <label class="form-label fw-semibold" for="student-grade">Grado</label>
          <select id="student-grade" class="form-select" [(ngModel)]="gradeFilter" (ngModelChange)="onFiltersChanged()">
            <option value="">Todos los grados</option>
            <option *ngFor="let grade of availableGrades" [value]="grade">{{grade}}</option>
          </select>
        </div>
        <div>
          <label class="form-label fw-semibold" for="student-section">Sección</label>
          <select id="student-section" class="form-select" [(ngModel)]="sectionFilter" (ngModelChange)="onFiltersChanged()">
            <option value="">Todas las secciones</option>
            <option *ngFor="let section of availableSections" [value]="section">{{section}}</option>
          </select>
        </div>
        <div>
          <label class="form-label fw-semibold" for="student-status">Estado</label>
          <select id="student-status" class="form-select" [(ngModel)]="statusFilter" (ngModelChange)="onFiltersChanged()">
            <option value="all">Todos</option>
            <option value="active">Activo</option>
            <option value="inactive">Inactivo</option>
          </select>
        </div>
        <div>
          <label class="form-label fw-semibold" for="student-select">Estudiante ({{filteredStudents.length}})</label>
          <select id="student-select" class="form-select" [(ngModel)]="studentId"
            (ngModelChange)="loadStudentDetails($event)" [disabled]="loading || filteredStudents.length === 0">
            <option [ngValue]="null">Selecciona un estudiante</option>
            <option *ngFor="let student of filteredStudents" [ngValue]="student.id">
              {{student.apellidos}}, {{student.nombres}} · {{student.grado || 'Sin grado'}} {{student.seccion || ''}}
            </option>
          </select>
        </div>
      </div>

      <div class="alert alert-info no-print" *ngIf="loading">Cargando estudiantes y registros académicos...</div>
      <div class="alert alert-danger no-print" *ngIf="error">{{error}}</div>
      <div class="alert alert-warning no-print" *ngIf="!loading && !error && !filteredStudents.length">
        No hay estudiantes que coincidan con los filtros seleccionados.
      </div>
      <div class="alert alert-info no-print" *ngIf="!loading && !error && filteredStudents.length && !selected">
        Selecciona un estudiante para ver su ficha individual.
      </div>

      <section class="student-report" *ngIf="selected as student">
        <div class="report-heading">
          <div>
            <h2>Reporte académico individual</h2>
            <p>Colegio Blenkir · Sistema de Seguimiento Académico</p>
          </div>
          <small>Emitido: {{printedAt}}</small>
        </div>
        <div class="student-banner">
          <div>
            <h3>{{student.apellidos}}, {{student.nombres}}</h3>
            <p>{{student.grado || 'Grado no registrado'}} · Sección {{student.seccion || '—'}} · Código {{student.codigo}} · DNI {{student.dni}}</p>
          </div>
          <span class="status" [class.ok]="student.activo" [class.warn]="!student.activo">
            {{student.activo ? 'Activo' : 'Inactivo'}}
          </span>
        </div>

        <div class="record-summary">
          <div class="panel">
            <span>Calificaciones registradas</span>
            <strong>{{selectedGrades.length}}</strong>
          </div>
          <div class="panel">
            <span>Promedio de calificaciones</span>
            <strong>{{gradeAverage === null ? '—' : (gradeAverage | number:'1.1-2')}}</strong>
          </div>
          <div class="panel">
            <span>Registros de asistencia</span>
            <strong>{{selectedAttendance.length}}</strong>
          </div>
          <div class="panel">
            <span>Logros por competencias</span>
            <strong>{{selectedCompetencies.length}}</strong>
          </div>
        </div>

        <div class="split">
          <div class="panel">
            <h3>Calificaciones</h3>
            <table class="table table-hover">
              <thead><tr><th>Curso</th><th>Evaluación</th><th>Fecha</th><th>Nota</th></tr></thead>
              <tbody>
                <tr *ngFor="let grade of selectedGrades">
                  <td>{{grade.curso}}</td><td>{{grade.evaluacion}}</td>
                  <td>{{grade.fecha ? (grade.fecha | date:'dd/MM/yyyy') : '—'}}</td>
                  <td><span class="grade-pill">{{grade.nota ?? '—'}}</span></td>
                </tr>
                <tr *ngIf="!selectedGrades.length">
                  <td colspan="4" class="text-muted">No hay calificaciones registradas.</td>
                </tr>
              </tbody>
            </table>
          </div>
          <div class="panel">
            <h3>Asistencia</h3>
            <table class="table table-hover">
              <thead><tr><th>Fecha</th><th>Curso</th><th>Estado</th></tr></thead>
              <tbody>
                <tr *ngFor="let attendance of selectedAttendance">
                  <td>{{attendance.fecha | date:'dd/MM/yyyy'}}</td><td>{{attendance.curso}}</td><td>{{attendance.estado}}</td>
                </tr>
                <tr *ngIf="!selectedAttendance.length">
                  <td colspan="3" class="text-muted">No hay registros de asistencia.</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
        <div class="panel competency-panel">
          <h3>Logros por competencias</h3>
          <table class="table table-hover">
            <thead><tr><th>Competencia</th><th>Periodo</th><th>Nivel</th><th>Conclusión descriptiva</th></tr></thead>
            <tbody>
              <tr *ngFor="let result of selectedCompetencies">
                <td>{{result.competencia}}</td><td>{{result.periodo}}</td>
                <td><span class="grade-pill">{{result.nivel}}</span></td><td>{{result.conclusion || '—'}}</td>
              </tr>
              <tr *ngIf="!selectedCompetencies.length">
                <td colspan="4" class="text-muted">No hay logros por competencias registrados.</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="split mt-3">
          <div class="panel">
            <h3>Trayectoria de matrículas</h3>
            <div class="alert alert-danger" *ngIf="historyError">{{historyError}}</div>
            <table class="table table-hover"><thead><tr><th>Año</th><th>Curso</th><th>Grado / sección</th><th>Estado</th></tr></thead>
              <tbody><tr *ngFor="let item of enrollmentHistory"><td>{{item.academicYear||'—'}}</td><td>{{item.course}}</td><td>{{item.grade||'—'}} {{item.section||''}}</td><td>{{item.active?'Activa':'Histórica'}}</td></tr>
                <tr *ngIf="!enrollmentHistory.length"><td colspan="4" class="text-muted">No hay matrículas históricas disponibles.</td></tr></tbody>
            </table>
          </div>
          <div class="panel">
            <h3>Acompañamiento pedagógico</h3>
            <table class="table table-hover"><thead><tr><th>Periodo / área</th><th>Acción de refuerzo</th><th>Seguimiento</th><th>Resultado</th></tr></thead>
              <tbody><tr *ngFor="let item of selectedFollowUps"><td>{{item.academicYear}} · {{item.course}} · {{item.competency}}</td><td>{{item.reinforcementAction}}</td><td>{{item.followUpDate?(item.followUpDate|date:'dd/MM/yyyy'):'—'}} · {{item.status}}</td><td>{{item.outcome||'Pendiente'}}</td></tr>
                <tr *ngIf="!selectedFollowUps.length"><td colspan="4" class="text-muted">No hay acciones de acompañamiento registradas.</td></tr></tbody>
            </table>
          </div>
        </div>
        <div class="panel mt-3">
          <h3>Apoderados vinculados</h3>
          <ng-container *ngIf="auth.role==='ADMINISTRADOR'; else guardianRestricted">
            <div class="table-responsive"><table class="table table-hover"><thead><tr><th>Apoderado</th><th>Parentesco</th><th>Teléfono</th><th>Correo</th></tr></thead>
              <tbody><tr *ngFor="let guardian of guardians"><td>{{guardian.name}}</td><td>{{guardian.relationship}}</td><td>{{guardian.phone||'—'}}</td><td>{{guardian.email||'—'}}</td></tr>
                <tr *ngIf="!guardians.length"><td colspan="4" class="text-muted">No hay apoderados autorizados vinculados.</td></tr></tbody>
            </table></div>
          </ng-container>
          <ng-template #guardianRestricted><p class="text-muted mb-0">Los datos de contacto de apoderados están restringidos a Administración.</p></ng-template>
        </div>
        <p class="report-disclaimer">Reporte generado con los datos académicos registrados en el sistema.</p>
      </section>
    </div>
  `,
  styles: [`
    .records-filters {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
      gap: 14px;
      margin-bottom: 16px;
    }
    .records-filters .form-label { margin-bottom: 5px; }
    .report-heading {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 16px;
      margin-bottom: 14px;
    }
    .report-heading h2 { margin: 0 0 4px; font-size: 21px; font-weight: 800; }
    .report-heading p, .report-heading small { margin: 0; color: var(--muted); font-size: 12px; }
    .record-summary {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
      gap: 12px;
      margin-bottom: 16px;
    }
    .record-summary .panel { display: flex; flex-direction: column; gap: 5px; }
    .record-summary span { color: var(--muted); font-size: 12px; }
    .record-summary strong { font-size: 21px; }
    .competency-panel { margin-top: 16px; }
    .report-disclaimer { margin: 14px 0 0; color: var(--muted); font-size: 11px; }
    @media (max-width: 700px) {
      .record-summary { grid-template-columns: 1fr; }
      .report-heading { flex-direction: column; }
    }
    @media print {
      .records-page > :not(.student-report) { display: none !important; }
      .student-report { display: block !important; }
      .records-page, .student-report { width: 100%; margin: 0; padding: 0; }
      .student-banner, .panel, .report-heading { break-inside: avoid; box-shadow: none !important; }
      .split { grid-template-columns: 1fr 1fr; gap: 10px; }
      .panel { padding: 10px; }
      table { width: 100%; }
      th, td { font-size: 10px !important; }
    }
  `]
})
export class StudentRecordsComponent implements OnInit {
  private api = inject(StudentApiService);
  private pedagogyApi=inject(PedagogyApiService);
  auth=inject(AuthService);
  students: any[] = [];
  grades: any[] = [];
  attendance: any[] = [];
  competencyResults: any[] = [];
  enrollmentHistory:any[]=[];
  guardians:any[]=[];
  followUps:any[]=[];
  historyError='';
  studentId: number | null = null;
  search = '';
  gradeFilter = '';
  sectionFilter = '';
  statusFilter: 'all' | 'active' | 'inactive' = 'all';
  loading = true;
  error = '';
  printedAt = '';

  get availableGrades(): string[] {
    return [...new Set(this.students.map(student => student.grado).filter(Boolean))]
      .sort((first, second) => first.localeCompare(second, 'es'));
  }

  get availableSections(): string[] {
    return [...new Set(this.students
      .filter(student => !this.gradeFilter || student.grado === this.gradeFilter)
      .map(student => student.seccion)
      .filter(Boolean))]
      .sort((first, second) => first.localeCompare(second, 'es'));
  }

  get filteredStudents(): any[] {
    const query = this.search.trim().toLocaleLowerCase();
    return this.students.filter(student => {
      const matchesQuery = !query || [
        student.apellidos, student.nombres, student.dni, student.codigo
      ].some(value => String(value || '').toLocaleLowerCase().includes(query));
      const matchesGrade = !this.gradeFilter || student.grado === this.gradeFilter;
      const matchesSection = !this.sectionFilter || student.seccion === this.sectionFilter;
      const matchesStatus = this.statusFilter === 'all'
        || (this.statusFilter === 'active' && student.activo)
        || (this.statusFilter === 'inactive' && !student.activo);
      return matchesQuery && matchesGrade && matchesSection && matchesStatus;
    });
  }

  get selected(): any | undefined {
    return this.students.find(student => student.id === this.studentId);
  }

  get selectedGrades(): any[] {
    return this.grades.filter(grade => grade.estudianteId === this.studentId);
  }

  get selectedAttendance(): any[] {
    return this.attendance.filter(item => item.estudianteId === this.studentId);
  }

  get selectedCompetencies(): any[] {
    return this.competencyResults.filter(item => item.estudianteId === this.studentId);
  }

  get selectedFollowUps():any[]{
    return this.followUps.filter(item=>item.studentId===this.studentId);
  }

  get gradeAverage(): number | null {
    const grades = this.selectedGrades
      .map(grade => Number(grade.nota))
      .filter(grade => Number.isFinite(grade));
    if (!grades.length) {
      return null;
    }
    return grades.reduce((total, grade) => total + grade, 0) / grades.length;
  }

  ngOnInit(): void {
    forkJoin({
      students: this.api.students(),
      grades: this.api.grades(),
      attendance: this.api.attendance(),
      competencyResults: this.api.competencyResults()
    }).subscribe({
      next: data => {
        this.students = data.students;
        this.grades = data.grades;
        this.attendance = data.attendance;
        this.competencyResults = data.competencyResults;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.error = 'No se pudo cargar la ficha del estudiante. Verifica tu sesión e inténtalo nuevamente.';
      }
    });
  }

  onFiltersChanged(): void {
    if (this.sectionFilter && !this.availableSections.includes(this.sectionFilter)) {
      this.sectionFilter = '';
    }
    if (this.studentId !== null && !this.filteredStudents.some(student => student.id === this.studentId)) {
      this.studentId = null;
      this.clearStudentDetails();
    }
  }

  loadStudentDetails(id:number|null):void{
    this.clearStudentDetails();
    if(id===null)return;
    forkJoin({
      history:this.api.academicHistory(id),
      followUps:this.pedagogyApi.followUps({studentId:id})
    }).subscribe({
      next:data=>{this.enrollmentHistory=data.history.enrollments;this.guardians=data.history.guardians;this.followUps=data.followUps;},
      error:error=>{this.historyError=error?.error?.message||'No se pudo cargar la trayectoria integral del estudiante.';}
    });
  }

  private clearStudentDetails():void{
    this.enrollmentHistory=[];this.guardians=[];this.followUps=[];this.historyError='';
  }

  printReport(): void {
    if (!this.selected) {
      return;
    }
    this.printedAt = new Intl.DateTimeFormat('es-PE', {
      dateStyle: 'long',
      timeStyle: 'short'
    }).format(new Date());
    window.print();
  }
}
