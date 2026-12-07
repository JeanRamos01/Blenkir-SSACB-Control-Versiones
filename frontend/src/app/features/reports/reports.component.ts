import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReportingApiService } from '../../core/services/reporting-api.service';

type ExportKey = 'students' | 'enrollments' | 'competencies';

interface ExportGroup {
  grado: string;
  seccion: string;
}

@Component({
  selector: 'app-reports',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-head">
      <div>
        <h2>Reportes académicos</h2>
        <p>Consulta consolidada de calificaciones y asistencia.</p>
      </div>
      <button class="btn btn-outline-primary" onclick="window.print()">
        <i class="bi bi-printer"></i> Imprimir
      </button>
    </div>
    <section class="panel mb-4 d-print-none">
      <h3>Ranking académico interno</h3>
      <p class="text-muted">Promedio por curso con ponderación institucional por año. No constituye una clasificación oficial del MINEDU.</p>
      <div class="filter-bar">
        <label class="form-label">Año escolar</label>
        <select class="form-select" [(ngModel)]="rankingYearId" (ngModelChange)="loadPeriods()">
          <option [ngValue]="null">Seleccionar año</option>
          <option *ngFor="let year of years" [ngValue]="year.id">{{year.year}} · {{year.status}}</option>
        </select>
        <label class="form-label">Periodo (opcional: año completo)</label>
        <select class="form-select" [(ngModel)]="rankingPeriodId">
          <option [ngValue]="null">Año completo</option>
          <option *ngFor="let period of periods" [ngValue]="period.id">{{period.name}} · {{period.status}}</option>
        </select>
        <label class="form-label">Grado</label>
        <select class="form-select" [(ngModel)]="rankingGrade" (ngModelChange)="onRankingGradeChange()">
          <option value="">Seleccionar grado</option>
          <option *ngFor="let grade of availableRankingGrades" [value]="grade">{{grade}}</option>
        </select>
        <label class="form-label">Sección</label>
        <select class="form-select" [(ngModel)]="rankingSection">
          <option value="">Todas las secciones del grado</option>
          <option *ngFor="let section of availableRankingSections" [value]="section">{{section}}</option>
        </select>
        <label class="form-label">Curso (opcional)</label>
        <select class="form-select" [(ngModel)]="rankingCourseId">
          <option [ngValue]="null">Todos los cursos del aula</option>
          <option *ngFor="let course of rankingCourses" [ngValue]="course.id">{{course.nombre}} · {{course.grado}} {{course.seccion}}</option>
        </select>
        <button class="btn btn-primary" [disabled]="rankingBusy || !rankingYearId || (!rankingGrade && !rankingCourseId)" (click)="runRanking()">
          {{rankingBusy?'Calculando…':'Consultar ranking'}}
        </button>
      </div>
      <div class="alert alert-info mt-3" *ngIf="rankingResult?.status==='PROVISIONAL'">
        Ranking provisional: el periodo o año escolar todavía no está cerrado. Los estudiantes con evaluaciones pendientes aparecen sin posición.
      </div>
      <div class="alert alert-danger mt-3" *ngIf="rankingError">{{rankingError}}</div>
      <div class="table-responsive mt-3" *ngIf="rankingResult">
        <table class="table table-sm">
          <thead><tr><th>Posición</th><th>Estudiante</th><th>Grado / sección</th><th>Promedio</th><th>Estado</th><th>Rendimiento por curso</th></tr></thead>
          <tbody><tr *ngFor="let item of rankingResult.items">
            <td>{{item.position ?? '—'}}</td><td>{{item.lastName}}, {{item.firstName}}</td><td>{{item.grade}} {{item.section}}</td>
            <td>{{item.average ?? '—'}}</td><td>{{item.status}}</td>
            <td><span *ngFor="let course of item.courses; let last=last">{{course.courseName}}: {{course.average ?? '—'}}{{course.complete?'':' (incompleto)'}}<span *ngIf="!last"> · </span></span></td>
          </tr><tr *ngIf="!rankingResult.items.length"><td colspan="6" class="text-center text-muted">No hay matrículas para los filtros seleccionados.</td></tr></tbody>
        </table>
      </div>
    </section>
    <section class="mb-4 d-print-none">
      <h3>Exportaciones Excel</h3>
      <div class="panel filter-bar">
        <label class="form-label" for="reports-export-grade">Grado</label>
        <select id="reports-export-grade" class="form-select" [(ngModel)]="selectedGrade"
          (ngModelChange)="onExportGradeChange($event)" [disabled]="exportBusy || !availableGrades.length">
          <option *ngFor="let grade of availableGrades" [ngValue]="grade">{{grade}}</option>
        </select>
        <label class="form-label" for="reports-export-section">Sección</label>
        <select id="reports-export-section" class="form-select" [(ngModel)]="selectedSection"
          [disabled]="exportBusy || !availableSections.length">
          <option *ngFor="let section of availableSections" [ngValue]="section">{{section}}</option>
        </select>
        <small class="text-muted">Cada descarga corresponde solo al grado y sección elegidos.</small>
      </div>
      <div class="export-grid">
        <div class="panel" *ngFor="let item of exports">
          <h4>{{item.title}}</h4>
          <button class="btn btn-orange" [disabled]="exportBusy || !selectedGrade || !selectedSection"
            (click)="downloadExport(item.key)">
            <i class="bi bi-file-earmark-excel"></i> Descargar Excel
          </button>
        </div>
      </div>
    </section>
    <div class="alert alert-danger" *ngIf="exportError">{{exportError}}</div>
    <section class="panel mt-4">
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div><h3>Informe académico consolidado</h3><p class="text-muted mb-0">Resultados, competencias y asistencia consultados desde el servidor.</p></div>
        <div class="d-flex gap-2">
          <button class="btn btn-outline-secondary" [disabled]="reportBusy || !rankingYearId" (click)="downloadReport('csv')">CSV UTF-8</button>
          <button class="btn btn-orange" [disabled]="reportBusy || !rankingYearId" (click)="downloadReport('xlsx')">XLSX</button>
        </div>
      </div>
      <div class="filter-bar mt-3">
        <label class="form-label">Docente</label>
        <select class="form-select" [(ngModel)]="reportTeacherId">
          <option [ngValue]="null">Todos</option>
          <option *ngFor="let teacher of availableTeachers" [ngValue]="teacher.id">{{teacher.name}}</option>
        </select>
        <label class="form-label">Estado de matrícula</label>
        <select class="form-select" [(ngModel)]="reportEnrollmentActive">
          <option [ngValue]="null">Todos</option><option [ngValue]="true">Activa</option><option [ngValue]="false">Inactiva</option>
        </select>
        <button class="btn btn-primary" [disabled]="reportBusy || !rankingYearId" (click)="loadReport(0)">
          {{reportBusy?'Cargando…':'Generar informe'}}
        </button>
      </div>
      <div class="alert alert-danger mt-3" *ngIf="reportError">{{reportError}}</div>
      <div class="table-responsive mt-3" *ngIf="reportPage">
        <table class="table table-sm">
          <thead><tr><th>DNI</th><th>Estudiante</th><th>Grado / sección</th><th>Curso / docente</th><th>Nota promedio</th><th>Evaluaciones</th><th>Competencias</th><th>Asistencia</th><th>Matrícula</th></tr></thead>
          <tbody><tr *ngFor="let row of reportPage.content">
            <td>{{row.dni || '—'}}</td><td>{{row.lastName}}, {{row.firstName}}</td><td>{{row.grade}} {{row.section}}</td>
            <td>{{row.courseName}}<small class="d-block text-muted">{{row.teacherName || 'Sin docente'}}</small></td>
            <td>{{row.average ?? '—'}}<small class="d-block text-muted">{{row.evaluationStatus}}</small></td>
            <td><span *ngFor="let evaluation of row.evaluations; let last=last">{{evaluation.name}}: {{evaluation.score ?? 'Pendiente'}}<span *ngIf="!last"> · </span></span></td>
            <td><span *ngFor="let result of row.competencies; let last=last">{{result.competency}} ({{result.level}})<span *ngIf="result.conclusion">: {{result.conclusion}}</span><span *ngIf="!last"> · </span></span></td>
            <td>{{row.attendance.total}} registros · {{row.attendance.attendancePercent ?? '—'}}%</td>
            <td>{{row.enrollmentActive?'Activa':'Inactiva'}}</td>
          </tr><tr *ngIf="!reportPage.content.length"><td colspan="9" class="text-center text-muted">Sin registros para los filtros seleccionados.</td></tr></tbody>
        </table>
      </div>
      <div class="d-flex justify-content-between align-items-center mt-2" *ngIf="reportPage">
        <small>{{reportPage.totalElements}} registros · página {{reportPage.number + 1}} de {{reportPage.totalPages || 1}}</small>
        <div class="d-flex gap-2">
          <button class="btn btn-sm btn-outline-secondary" [disabled]="reportPage.first || reportBusy" (click)="loadReport(reportPage.number - 1)">Anterior</button>
          <button class="btn btn-sm btn-outline-secondary" [disabled]="reportPage.last || reportBusy" (click)="loadReport(reportPage.number + 1)">Siguiente</button>
        </div>
      </div>
    </section>
  `
})
export class ReportsComponent implements OnInit {
  api = inject(ReportingApiService);
  courses: any[] = [];
  years: any[] = [];
  periods: any[] = [];
  groups: ExportGroup[] = [];
  selectedGrade = '';
  selectedSection = '';
  exportBusy = false;
  exportError = '';
  rankingYearId: number | null = null;
  rankingPeriodId: number | null = null;
  rankingGrade = '';
  rankingSection = '';
  rankingCourseId: number | null = null;
  rankingBusy = false;
  rankingError = '';
  rankingResult: any = null;
  reportTeacherId: number | null = null;
  reportEnrollmentActive: boolean | null = null;
  reportBusy = false;
  reportError = '';
  reportPage: any = null;

  exports: { key: ExportKey; title: string }[] = [
    { key: 'students', title: 'Padrón de estudiantes' },
    { key: 'enrollments', title: 'Matrículas por curso' },
    { key: 'competencies', title: 'Logros por competencias' }
  ];

  get availableGrades(): string[] {
    return [...new Set(this.groups.map(group => group.grado))];
  }

  get availableSections(): string[] {
    return this.groups
      .filter(group => group.grado === this.selectedGrade)
      .map(group => group.seccion);
  }

  get rankingCourses(): any[] {
    return this.yearCourses
      .filter(course => !this.rankingGrade || course.grado === this.rankingGrade)
      .filter(course => !this.rankingSection || course.seccion === this.rankingSection);
  }

  private get yearCourses(): any[] {
    return this.courses.filter(course => !this.rankingYearId || course.academicYearId === this.rankingYearId);
  }

  get availableRankingGrades(): string[] {
    return [...new Set(this.yearCourses.map(course => course.grado).filter(Boolean))].sort();
  }

  get availableRankingSections(): string[] {
    return [...new Set(this.yearCourses.filter(course => course.grado === this.rankingGrade)
      .map(course => course.seccion).filter(Boolean))].sort();
  }

  get availableTeachers(): {id:number;name:string}[] {
    const teachers = new Map<number,string>();
    this.yearCourses.forEach(course => {
      if (course.docenteId) teachers.set(course.docenteId, course.docente || `Docente ${course.docenteId}`);
    });
    return [...teachers.entries()].map(([id,name]) => ({id,name}));
  }

  ngOnInit(): void {
    this.api.courses().subscribe(courses => {
      this.courses = courses;
      this.setDefaultRankingGroup();
    });
    this.api.academicYears().subscribe({
      next: years => {
        this.years = years;
        const selected = years.find(year => year.status === 'ACTIVE') ?? years[0];
        if (selected) this.rankingYearId = selected.id;
        this.setDefaultRankingGroup();
        this.loadPeriods();
      },
      error: () => this.rankingError = 'No se pudieron cargar los años escolares.'
    });
    this.api.exportGroups().subscribe({
      next: groups => {
        this.groups = groups;
        this.selectedGrade = this.availableGrades[0] ?? '';
        this.selectedSection = this.availableSections[0] ?? '';
      },
      error: () => this.exportError = 'No se pudieron cargar los grados y secciones disponibles.'
    });
    this.load();
  }

  loadPeriods(): void {
    this.periods = [];
    this.rankingPeriodId = null;
    this.rankingResult = null;
    this.setDefaultRankingGroup();
    if (!this.rankingYearId) return;
    this.api.periods(this.rankingYearId).subscribe({
      next: periods => { this.periods = periods; this.loadReport(0); },
      error: () => this.rankingError = 'No se pudieron cargar los periodos del año escolar.'
    });
  }

  private setDefaultRankingGroup(): void {
    const groupStillAvailable = this.yearCourses.some(course => course.grado === this.rankingGrade);
    if (groupStillAvailable) return;
    const course = this.yearCourses.find(item => item.grado);
    this.rankingGrade = course?.grado ?? '';
    this.rankingSection = course?.seccion ?? '';
    this.rankingCourseId = null;
  }

  onRankingGradeChange(): void {
    this.rankingSection = '';
    this.rankingCourseId = null;
  }

  runRanking(): void {
    if (!this.rankingYearId || (!this.rankingGrade && !this.rankingCourseId)) return;
    this.rankingBusy = true;
    this.rankingError = '';
    this.api.ranking({
      academicYearId: this.rankingYearId,
      periodId: this.rankingPeriodId,
      grade: this.rankingGrade,
      section: this.rankingSection,
      courseId: this.rankingCourseId,
      page: 0,
      size: 100
    }).subscribe({
      next: result => { this.rankingResult = result; this.rankingBusy = false; },
      error: error => {
        this.rankingBusy = false;
        this.rankingError = error?.error?.message || 'No se pudo calcular el ranking para los filtros seleccionados.';
      }
    });
  }

  load(): void {
    if (this.rankingYearId) this.loadReport(0);
  }

  private reportFilters(page:number): any {
    return {
      academicYearId: this.rankingYearId,
      periodId: this.rankingPeriodId,
      grade: this.rankingGrade,
      section: this.rankingSection,
      courseId: this.rankingCourseId,
      teacherId: this.reportTeacherId,
      enrollmentActive: this.reportEnrollmentActive,
      page,
      size: 50
    };
  }

  loadReport(page:number): void {
    if (!this.rankingYearId) return;
    this.reportBusy = true;
    this.reportError = '';
    this.api.consolidated(this.reportFilters(page)).subscribe({
      next: result => { this.reportPage = result; this.reportBusy = false; },
      error: error => {
        this.reportBusy = false;
        this.reportError = error?.error?.message || 'No se pudo generar el informe académico.';
      }
    });
  }

  downloadReport(format:'csv'|'xlsx'): void {
    if (!this.rankingYearId || this.reportBusy) return;
    this.reportBusy = true;
    this.reportError = '';
    const filters = this.reportFilters(0);
    delete filters.page;
    delete filters.size;
    this.api.exportConsolidated(format,filters).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `informe_academico_${this.rankingYearId}.${format}`;
        document.body.appendChild(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
        this.reportBusy = false;
      },
      error: error => {
        this.reportBusy = false;
        this.reportError = error?.error?.message || 'No se pudo descargar el informe. Aplica filtros adicionales.';
      }
    });
  }

  onExportGradeChange(grade: string): void {
    this.selectedGrade = grade;
    this.selectedSection = this.availableSections[0] ?? '';
  }

  downloadExport(key: ExportKey): void {
    if (this.exportBusy || !this.selectedGrade || !this.selectedSection) {
      return;
    }

    const fileNames: Record<ExportKey, string> = {
      students: 'padron_estudiantes',
      enrollments: 'matriculas_por_curso',
      competencies: 'logros_por_competencias'
    };
    this.exportBusy = true;
    this.exportError = '';
    this.api.downloadExport(key, 'xlsx', this.selectedGrade, this.selectedSection).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `${fileNames[key]}_${this.filePart(this.selectedGrade)}_${this.filePart(this.selectedSection)}.xlsx`;
        document.body.appendChild(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
        this.exportBusy = false;
      },
      error: () => {
        this.exportBusy = false;
        this.exportError = 'No se pudo descargar el Excel del grado y sección seleccionados. Verifica tu sesión.';
      }
    });
  }

  private filePart(value: string): string {
    const part = value.normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[^A-Za-z0-9_-]+/g, '_')
      .replace(/^_+|_+$/g, '');
    return part || 'grupo';
  }
}
