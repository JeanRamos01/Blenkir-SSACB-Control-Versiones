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
    <div class="panel filter-bar">
      <select class="form-select" [(ngModel)]="courseId" (ngModelChange)="load()">
        <option [ngValue]="null">Todos los cursos</option>
        <option *ngFor="let course of courses" [ngValue]="course.id">
          {{course.nombre}} · {{course.grado}} {{course.seccion}}
        </option>
      </select>
    </div>
    <div class="split">
      <div class="panel">
        <h3>Calificaciones</h3>
        <table class="table">
          <thead><tr><th>Estudiante</th><th>Curso</th><th>Evaluación</th><th>Nota</th></tr></thead>
          <tbody>
            <tr *ngFor="let item of grades">
              <td>{{item.estudiante}}</td><td>{{item.curso}}</td><td>{{item.evaluacion}}</td><td>{{item.nota}}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="panel">
        <h3>Asistencia</h3>
        <table class="table">
          <thead><tr><th>Fecha</th><th>Estudiante</th><th>Curso</th><th>Estado</th></tr></thead>
          <tbody>
            <tr *ngFor="let item of attendance">
              <td>{{item.fecha}}</td><td>{{item.estudiante}}</td><td>{{item.curso}}</td><td>{{item.estado}}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  `
})
export class ReportsComponent implements OnInit {
  api = inject(ReportingApiService);
  courses: any[] = [];
  grades: any[] = [];
  attendance: any[] = [];
  groups: ExportGroup[] = [];
  courseId: number | null = null;
  selectedGrade = '';
  selectedSection = '';
  exportBusy = false;
  exportError = '';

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

  ngOnInit(): void {
    this.api.courses().subscribe(courses => this.courses = courses);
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

  load(): void {
    this.api.grades(this.courseId || undefined).subscribe(grades => this.grades = grades);
    this.api.attendance(this.courseId || undefined).subscribe(attendance => this.attendance = attendance);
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
