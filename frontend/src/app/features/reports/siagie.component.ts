import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReportingApiService } from '../../core/services/reporting-api.service';

type ExportKey = 'students' | 'enrollments' | 'competencies';
type ExportFormat = 'csv' | 'xlsx';

interface ExportGroup {
  grado: string;
  seccion: string;
}

@Component({
  selector: 'app-siagie',
  standalone: true,
  imports: [CommonModule,FormsModule],
  template: `
    <div class="page-head">
      <div>
        <h2>Preparación de datos para SIAGIE</h2>
        <p>Exportaciones académicas de Blenkir en CSV UTF-8 o Excel para validación administrativa.</p>
      </div>
    </div>
    <div class="alert alert-warning">
      <i class="bi bi-exclamation-triangle"></i>
      Los archivos son reportes preparatorios, no plantillas oficiales ni una integración con MINEDU.
      Comprueba el formato vigente y los campos oficiales de SIAGIE antes de utilizarlos.
    </div>
    <div class="panel filter-bar">
      <label class="form-label" for="export-grade">Grado</label>
      <select id="export-grade" class="form-select" [value]="selectedGrade" (change)="onGradeChange($event)"
        [disabled]="loadingGroups || busy || availableGrades.length === 0">
        <option *ngFor="let grade of availableGrades" [value]="grade">{{grade}}</option>
      </select>
      <label class="form-label" for="export-section">Sección</label>
      <select id="export-section" class="form-select" [value]="selectedSection" (change)="onSectionChange($event)"
        [disabled]="loadingGroups || busy || availableSections.length === 0">
        <option *ngFor="let section of availableSections" [value]="section">{{section}}</option>
      </select>
      <label class="form-label">Año escolar</label>
      <select class="form-select" [(ngModel)]="academicYearId" (ngModelChange)="loadPeriods()" [disabled]="busy">
        <option [ngValue]="null">Todos los años</option><option *ngFor="let year of years" [ngValue]="year.id">{{year.year}}</option>
      </select>
      <label class="form-label">Periodo</label>
      <select class="form-select" [(ngModel)]="periodId" (ngModelChange)="invalidateValidation()" [disabled]="busy || !academicYearId">
        <option [ngValue]="null">Todos los periodos</option><option *ngFor="let period of periods" [ngValue]="period.id">{{period.name}}</option>
      </select>
      <label class="form-label">Curso</label>
      <select class="form-select" [(ngModel)]="courseId" (ngModelChange)="invalidateValidation()" [disabled]="busy">
        <option [ngValue]="null">Todos los cursos</option><option *ngFor="let course of availableCourses" [ngValue]="course.id">{{course.nombre}}</option>
      </select>
      <label class="form-label">Estado de matrícula</label>
      <select class="form-select" [(ngModel)]="enrollmentActive" (ngModelChange)="invalidateValidation()" [disabled]="busy">
        <option [ngValue]="null">Todos</option><option [ngValue]="true">Activa</option><option [ngValue]="false">Inactiva</option>
      </select>
      <small class="text-muted">Los archivos se limitan a los filtros elegidos. Ejecuta la prevalidación para revisar errores antes de exportar.</small>
    </div>
    <div class="d-flex align-items-center gap-2 mt-3">
      <button class="btn btn-primary" [disabled]="!canValidate || validationBusy || busy" (click)="validate()">
        {{validationBusy?'Validando…':'Validar datos'}}
      </button>
      <span *ngIf="validation" [class.text-success]="validation.ready" [class.text-danger]="!validation.ready">
        {{validation.ready?'Validación sin errores':'Corrige los errores antes de exportar'}}
      </span>
    </div>
    <div class="alert alert-danger mt-3" *ngIf="validation?.errors?.length">
      <strong>Errores ({{validation.errors.length}})</strong>
      <ul class="mb-0"><li *ngFor="let issue of validation.errors">{{issue.studentCode ? issue.studentCode + ': ' : ''}}{{issue.message}}</li></ul>
    </div>
    <div class="alert alert-warning mt-3" *ngIf="validation?.warnings?.length">
      <strong>Advertencias</strong>
      <ul class="mb-0"><li *ngFor="let issue of validation.warnings">{{issue.studentCode ? issue.studentCode + ': ' : ''}}{{issue.message}}</li></ul>
    </div>
    <div class="alert alert-info" *ngIf="loadingGroups">Cargando grados y secciones disponibles...</div>
    <div class="alert alert-warning" *ngIf="!loadingGroups && !groups.length && !error">
      No hay estudiantes con grado y sección registrados para exportar.
    </div>
    <div class="export-grid">
      <div class="panel" *ngFor="let item of exports">
        <i class="bi bi-file-earmark-arrow-down export-icon"></i>
        <h3>{{item.title}}</h3>
        <p class="text-muted">{{item.description}}</p>
        <div class="d-flex flex-wrap gap-2">
          <button class="btn btn-outline-secondary" [disabled]="!canDownload" (click)="download(item.key, 'csv')">
            <i class="bi bi-filetype-csv"></i> CSV
          </button>
          <button class="btn btn-orange" [disabled]="!canDownload" (click)="download(item.key, 'xlsx')">
            <i class="bi bi-file-earmark-excel"></i> Excel
          </button>
        </div>
      </div>
    </div>
    <div class="alert alert-danger mt-3" *ngIf="error">{{error}}</div>
  `
})
export class SiagieComponent implements OnInit {
  private api = inject(ReportingApiService);
  groups: ExportGroup[] = [];
  years: any[] = [];
  periods: any[] = [];
  courses: any[] = [];
  selectedGrade = '';
  selectedSection = '';
  academicYearId: number | null = null;
  periodId: number | null = null;
  courseId: number | null = null;
  enrollmentActive: boolean | null = null;
  loadingGroups = true;
  busy = false;
  validationBusy = false;
  validation: any = null;
  error = '';

  exports: { key: ExportKey; title: string; description: string }[] = [
    { key: 'students', title: 'Padrón de estudiantes', description: 'DNI, código, nombres, grado, sección y estado de matrícula institucional.' },
    { key: 'enrollments', title: 'Matrículas por curso', description: 'Relación de estudiantes inscritos en cursos y periodos escolares del aula seleccionada.' },
    { key: 'competencies', title: 'Logros por competencias', description: 'Escala AD/A/B/C, periodo y conclusiones descriptivas registradas para el aula.' }
  ];

  get availableGrades(): string[] {
    return [...new Set(this.groups.map(group => group.grado))];
  }

  get availableSections(): string[] {
    return this.groups
      .filter(group => group.grado === this.selectedGrade)
      .map(group => group.seccion);
  }

  get canDownload(): boolean {
    return !this.loadingGroups && !this.busy && !this.validationBusy
      && !!this.selectedGrade && !!this.selectedSection && this.validation?.ready === true;
  }

  get canValidate(): boolean {
    return !this.loadingGroups && !!this.selectedGrade && !!this.selectedSection;
  }

  get availableCourses(): any[] {
    return this.courses.filter(course => course.grado === this.selectedGrade
      && course.seccion === this.selectedSection
      && (!this.academicYearId || course.academicYearId === this.academicYearId));
  }

  ngOnInit(): void {
    this.api.academicYears().subscribe({next:years=>this.years=years,error:()=>this.error='No se pudieron cargar los años escolares.'});
    this.api.courses().subscribe({next:courses=>this.courses=courses,error:()=>this.error='No se pudieron cargar los cursos.'});
    this.api.exportGroups().subscribe({
      next: groups => {
        this.groups = groups;
        this.selectedGrade = this.availableGrades[0] ?? '';
        this.selectedSection = this.availableSections[0] ?? '';
        this.loadingGroups = false;
      },
      error: () => {
        this.loadingGroups = false;
        this.error = 'No se pudieron cargar los grados y secciones. Verifica tu sesión e inténtalo nuevamente.';
      }
    });
  }

  onGradeChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.selectedGrade = select.value;
    this.selectedSection = this.availableSections[0] ?? '';
    this.courseId = null;
    this.invalidateValidation();
  }

  onSectionChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.selectedSection = select.value;
    this.courseId = null;
    this.invalidateValidation();
  }

  loadPeriods(): void {
    this.periods=[];
    this.periodId=null;
    this.courseId=null;
    this.invalidateValidation();
    if(!this.academicYearId)return;
    this.api.periods(this.academicYearId).subscribe({
      next:periods=>this.periods=periods,
      error:()=>this.error='No se pudieron cargar los periodos del año escolar.'
    });
  }

  invalidateValidation(): void {
    this.validation=null;
  }

  private filters(): any {
    return {
      grado:this.selectedGrade,seccion:this.selectedSection,academicYearId:this.academicYearId,
      periodId:this.periodId,courseId:this.courseId,enrollmentActive:this.enrollmentActive
    };
  }

  validate(): void {
    if(!this.canValidate)return;
    this.validationBusy=true;
    this.error='';
    this.api.validateExport(this.filters()).subscribe({
      next:report=>{this.validation=report;this.validationBusy=false;},
      error:err=>{this.validationBusy=false;this.error=err?.error?.message||'No se pudo validar la selección.';}
    });
  }

  download(key: ExportKey, format: ExportFormat): void {
    if (!this.canDownload) {
      return;
    }

    this.busy = true;
    this.error = '';
    this.api.downloadExport(key, format, this.selectedGrade, this.selectedSection,this.filters()).subscribe({
      next: blob => {
        const csvNames: Record<ExportKey, string> = {
          students: 'blenkir_padron_siagie_preparacion',
          enrollments: 'blenkir_matriculas_siagie_preparacion',
          competencies: 'blenkir_competencias_siagie_preparacion'
        };
        const excelNames: Record<ExportKey, string> = {
          students: 'padron_estudiantes',
          enrollments: 'matriculas_por_curso',
          competencies: 'logros_por_competencias'
        };
        const baseName = format === 'csv' ? csvNames[key] : excelNames[key];
        const grade = this.filePart(this.selectedGrade);
        const section = this.filePart(this.selectedSection);
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `${baseName}_${grade}_${section}.${format}`;
        document.body.appendChild(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
        this.busy = false;
      },
      error: () => {
        this.busy = false;
        this.error = 'No se pudo descargar el archivo del aula seleccionada. Verifica tu sesión e inténtalo nuevamente.';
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
