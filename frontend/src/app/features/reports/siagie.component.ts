import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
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
  imports: [CommonModule],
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
      <small class="text-muted">Cada archivo incluirá únicamente estudiantes y registros del grado y sección seleccionados.</small>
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
  selectedGrade = '';
  selectedSection = '';
  loadingGroups = true;
  busy = false;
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
    return !this.loadingGroups && !this.busy && !!this.selectedGrade && !!this.selectedSection;
  }

  ngOnInit(): void {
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
  }

  onSectionChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.selectedSection = select.value;
  }

  download(key: ExportKey, format: ExportFormat): void {
    if (!this.canDownload) {
      return;
    }

    this.busy = true;
    this.error = '';
    this.api.downloadExport(key, format, this.selectedGrade, this.selectedSection).subscribe({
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
