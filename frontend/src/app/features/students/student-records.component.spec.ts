/// <reference types="jasmine" />

import { TestBed, ComponentFixture } from '@angular/core/testing';
import { of } from 'rxjs';
import { StudentApiService } from '../../core/services/student-api.service';
import { PedagogyApiService } from '../../core/services/pedagogy-api.service';
import { AuthService } from '../../core/auth.service';
import { StudentRecordsComponent } from './student-records.component';

describe('StudentRecordsComponent', () => {
  let fixture: ComponentFixture<StudentRecordsComponent>;
  let component: StudentRecordsComponent;

  beforeEach(async () => {
    const api = jasmine.createSpyObj<StudentApiService>(
      'StudentApiService',
      ['students', 'grades', 'attendance', 'competencyResults']
    );
    api.students.and.returnValue(of([
      { id: 1, codigo: 'EST-1', dni: '11111111', nombres: 'Ana', apellidos: 'Pérez', grado: 'Primero', seccion: 'A', activo: true },
      { id: 2, codigo: 'EST-2', dni: '22222222', nombres: 'Luis', apellidos: 'Rojas', grado: 'Primero', seccion: 'B', activo: false }
    ]));
    api.grades.and.returnValue(of([
      { estudianteId: 1, nota: 18 },
      { estudianteId: 1, nota: 16 },
      { estudianteId: 2, nota: 12 }
    ]));
    api.attendance.and.returnValue(of([{ estudianteId: 1, estado: 'PRESENTE' }]));
    api.competencyResults.and.returnValue(of([{ estudianteId: 1, nivel: 'A' }]));
    const pedagogyApi=jasmine.createSpyObj<PedagogyApiService>('PedagogyApiService',['followUps']);
    pedagogyApi.followUps.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [StudentRecordsComponent],
      providers: [
        { provide: StudentApiService, useValue: api },
        { provide: PedagogyApiService, useValue: pedagogyApi },
        { provide: AuthService, useValue: { role: 'ADMINISTRADOR' } }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(StudentRecordsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('filters students and keeps the selected section consistent with the grade', () => {
    component.gradeFilter = 'Primero';
    component.sectionFilter = 'B';
    component.statusFilter = 'inactive';
    component.search = 'Luis';
    component.onFiltersChanged();

    expect(component.availableSections).toEqual(['A', 'B']);
    expect(component.filteredStudents.map(student => student.id)).toEqual([2]);

    component.gradeFilter = 'Segundo';
    component.onFiltersChanged();

    expect(component.sectionFilter).toBe('');
    expect(component.filteredStudents).toEqual([]);
  });

  it('shows only the selected student records and computes their average', () => {
    component.studentId = 1;

    expect(component.selectedGrades.length).toBe(2);
    expect(component.selectedAttendance.length).toBe(1);
    expect(component.selectedCompetencies.length).toBe(1);
    expect(component.gradeAverage).toBe(17);
  });
});
