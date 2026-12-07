import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AcademicApiService } from '../../core/services/academic-api.service';
import { CourseApiService } from '../../core/services/course-api.service';

@Component({
  selector:'app-academic-period-submission',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
  <div class="page-head"><div><h2>Confirmación de registro académico</h2><p>Confirma cada curso cuando sus calificaciones y resultados por competencias estén completos.</p></div></div>
  <div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
  <section class="panel"><div class="form-grid">
    <div><label class="form-label">Año escolar</label><select class="form-select" [(ngModel)]="yearId" (ngModelChange)="loadPeriods()">
      <option [ngValue]="null">Seleccionar año</option><option *ngFor="let year of years" [ngValue]="year.id">{{year.year}} · {{year.status}}</option>
    </select></div>
    <div><label class="form-label">Periodo</label><select class="form-select" [(ngModel)]="periodId" (ngModelChange)="loadSubmissions()" [disabled]="!yearId">
      <option [ngValue]="null">Seleccionar periodo</option><option *ngFor="let period of periods" [ngValue]="period.id">{{period.name}} · {{period.status}}</option>
    </select></div>
  </div></section>
  <section class="panel mt-3" *ngIf="periodId">
    <div *ngIf="selectedPeriod?.status!=='OPEN'" class="alert alert-info">La confirmación solo está disponible mientras el periodo está abierto.</div>
    <div class="table-responsive"><table class="table"><thead><tr><th>Curso</th><th>Grado / sección</th><th>Estado</th><th>Confirmación</th></tr></thead>
      <tbody><tr *ngFor="let course of visibleCourses">
        <td>{{course.nombre}}</td><td>{{course.grado}} {{course.seccion}}</td>
        <td><span *ngIf="submittedAt[course.id]">Confirmado el {{submittedAt[course.id]|date:'short'}}</span><span *ngIf="!submittedAt[course.id]">Pendiente</span></td>
        <td><button class="btn btn-sm btn-primary" [disabled]="selectedPeriod?.status!=='OPEN'||!!submittedAt[course.id]" (click)="submit(course)">Confirmar registro</button></td>
      </tr><tr *ngIf="!visibleCourses.length"><td colspan="4" class="text-center text-muted">No tienes cursos activos asignados en este año.</td></tr></tbody>
    </table></div>
  </section>`
})
export class AcademicPeriodSubmissionComponent implements OnInit {
  private academicApi=inject(AcademicApiService);
  private courseApi=inject(CourseApiService);
  years:any[]=[];
  periods:any[]=[];
  courses:any[]=[];
  yearId:number|null=null;
  periodId:number|null=null;
  submittedAt:Record<number,string>={};
  message='';
  error=false;

  get visibleCourses(){return this.courses.filter(course=>course.academicYearId===this.yearId&&course.activo);}
  get selectedPeriod(){return this.periods.find(period=>period.id===this.periodId);}

  ngOnInit():void{
    this.academicApi.academicYears().subscribe({next:years=>{this.years=years;},error:error=>this.failure(error)});
    this.courseApi.courses().subscribe({next:courses=>{this.courses=courses;},error:error=>this.failure(error)});
  }

  loadPeriods():void{
    this.periodId=null;this.periods=[];this.submittedAt={};
    if(!this.yearId)return;
    this.academicApi.academicPeriods(this.yearId).subscribe({next:periods=>this.periods=periods,error:error=>this.failure(error)});
  }

  loadSubmissions():void{
    this.submittedAt={};
    if(!this.periodId)return;
    this.academicApi.myAcademicPeriodSubmissions(this.periodId).subscribe({
      next:submissions=>{for(const item of submissions)this.submittedAt[item.courseId]=item.submittedAt;},
      error:error=>this.failure(error)
    });
  }

  submit(course:any):void{
    if(!this.periodId||!this.selectedPeriod||this.selectedPeriod.status!=='OPEN')return;
    if(!confirm(`¿Confirmas que el registro académico de ${course.nombre} está completo?`))return;
    this.academicApi.submitAcademicPeriodCourse(this.periodId,course.id).subscribe({
      next:result=>{this.submittedAt[result.courseId]=result.submittedAt;this.message=`Registro de ${course.nombre} confirmado.`;this.error=false;},
      error:error=>this.failure(error)
    });
  }

  private failure(error:any):void{
    this.message=error?.error?.message||'No se pudo completar la operación.';
    this.error=true;
  }
}
