import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AcademicApiService } from '../../core/services/academic-api.service';

@Component({
  selector:'app-attendance',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
<div class="page-head"><div><h2>Asistencia</h2><p>Registro y seguimiento diario, mensual y por estudiante.</p></div></div>
<div class="panel filter-bar"><select class="form-select" [(ngModel)]="courseId" (change)="courseChanged()"><option [ngValue]="null">Selecciona un curso</option><option *ngFor="let c of courses" [ngValue]="c.id">{{c.nombre}} · {{c.grado}} {{c.seccion}}</option></select><input class="form-control" type="date" [(ngModel)]="filters.from" (change)="loadReports()" aria-label="Desde"><input class="form-control" type="date" [(ngModel)]="filters.to" (change)="loadReports()" aria-label="Hasta"></div>
<div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
<div class="split" *ngIf="courseId"><div class="panel"><h3>Registro masivo por curso</h3><input class="form-control mb-2" type="date" [(ngModel)]="bulk.fecha"><button class="btn btn-success mb-2" (click)="markAllPresent()">Marcar todos presentes</button><div *ngFor="let s of bulk.estudiantes" class="border-bottom py-2"><div class="d-flex gap-2 mb-2"><span class="flex-grow-1">{{studentName(s.estudianteId)}}</span><select class="form-select form-select-sm" [(ngModel)]="s.estado"><option value="PRESENTE">Presente</option><option value="AUSENTE">Ausente</option><option value="TARDANZA">Tardanza</option><option value="JUSTIFICADO">Justificado</option></select></div><input *ngIf="s.estado==='JUSTIFICADO'" class="form-control form-control-sm mb-1" maxlength="500" placeholder="Referencia del sustento" [(ngModel)]="s.justificationReference"><input class="form-control form-control-sm" type="time" aria-label="Salida anticipada" [(ngModel)]="s.earlyDepartureTime"></div><button class="btn btn-primary mt-3" [disabled]="!bulk.estudiantes.length" (click)="saveBulk()">Guardar asistencia masiva</button></div>
<div class="panel"><h3>Registrar asistencia individual</h3><select class="form-select mb-2" [(ngModel)]="form.estudianteId"><option [ngValue]="null">Estudiante</option><option *ngFor="let s of students" [ngValue]="s.id">{{s.nombres}} {{s.apellidos}}</option></select><input class="form-control mb-2" type="date" [(ngModel)]="form.fecha"><select class="form-select mb-2" [(ngModel)]="form.estado"><option value="PRESENTE">Presente</option><option value="AUSENTE">Ausente</option><option value="TARDANZA">Tardanza</option><option value="JUSTIFICADO">Justificado</option></select><input *ngIf="form.estado==='JUSTIFICADO'" class="form-control mb-2" maxlength="500" placeholder="Referencia del sustento" [(ngModel)]="form.justificationReference"><label class="form-label">Salida anticipada (opcional)</label><input class="form-control mb-2" type="time" [(ngModel)]="form.earlyDepartureTime"><textarea class="form-control mb-2" maxlength="240" placeholder="Observación" [(ngModel)]="form.observacion"></textarea><button class="btn btn-primary" [disabled]="!form.estudianteId" (click)="save()">Guardar asistencia</button></div></div>
<div class="panel" *ngIf="courseId"><h3>Resumen de seguimiento</h3><div class="table-responsive"><table class="table"><thead><tr><th>Estudiante</th><th>Grado / sección</th><th>Asistencia</th><th>Ausencias</th><th>Tardanzas</th><th>Ausencias consecutivas</th></tr></thead><tbody><tr *ngFor="let x of summaries"><td>{{x.estudiante}}</td><td>{{x.grado}} {{x.seccion}}</td><td>{{x.attendancePercentage}}%</td><td>{{x.ausencias}}</td><td>{{x.tardanzas}}</td><td><span class="status" [class.warn]="x.consecutiveAbsences>=x.alertThreshold">{{x.consecutiveAbsences}} / {{x.alertThreshold}}</span></td></tr></tbody></table></div></div>
<div class="panel" *ngIf="courseId"><h3>Registros</h3><div class="table-responsive"><table class="table"><thead><tr><th>Fecha</th><th>Estudiante</th><th>Estado</th><th>Sustento</th><th>Salida anticipada</th></tr></thead><tbody><tr *ngFor="let x of items"><td>{{x.fecha}}</td><td>{{x.estudiante}}</td><td><span class="status" [ngClass]="x.estado==='PRESENTE'?'ok':x.estado==='TARDANZA'?'warn':'bad'">{{x.estado}}</span></td><td>{{x.justificationReference||'—'}}</td><td>{{x.earlyDepartureTime||'—'}}</td></tr></tbody></table></div></div>`
})
export class AttendanceComponent implements OnInit {
  api=inject(AcademicApiService);
  courses:any[]=[];
  students:any[]=[];
  items:any[]=[];
  summaries:any[]=[];
  courseId:number|null=null;
  message='';
  error=false;
  filters:any={from:'',to:''};
  form:any={estado:'PRESENTE',fecha:this.todayInLima(),justificationReference:'',earlyDepartureTime:''};
  bulk:any={cursoId:null,fecha:this.todayInLima(),estudiantes:[]};

  ngOnInit(){this.api.courses().subscribe({next:x=>this.courses=x,error:()=>this.showError('No se pudieron cargar los cursos.')});}

  courseChanged(){
    if(!this.courseId){this.students=[];this.items=[];this.summaries=[];return;}
    this.api.courseStudents(this.courseId).subscribe({next:x=>{this.students=x;this.loadBulk();},error:()=>this.showError('No se pudo cargar el padrón del curso.')});
    this.loadReports();
  }

  loadReports(){
    if(!this.courseId)return;
    this.api.attendance(this.courseId,this.filters).subscribe({next:x=>this.items=x,error:()=>this.showError('No se pudieron cargar las asistencias.')});
    this.api.attendanceSummary(this.courseId,this.filters).subscribe({next:x=>this.summaries=x,error:()=>this.showError('No se pudo cargar el resumen de asistencia.')});
  }

  loadBulk(){
    if(!this.courseId)return;
    this.bulk={cursoId:this.courseId,fecha:this.todayInLima(),estudiantes:this.students.map(s=>({
      estudianteId:s.id,estado:'PRESENTE',observacion:'',justificationReference:'',earlyDepartureTime:''
    }))};
  }

  markAllPresent(){this.bulk.estudiantes.forEach((x:any)=>x.estado='PRESENTE');}
  studentName(id:number){const s=this.students.find(x=>x.id===id);return s?`${s.nombres} ${s.apellidos}`:'';}
  saveBulk(){
    this.api.saveBulkAttendance(this.bulk).subscribe({next:()=>{this.message='Asistencia guardada.';this.error=false;this.loadReports();},error:e=>this.showError(e?.error?.message||'No se pudo guardar la asistencia.')});
  }

  save(){
    this.api.saveAttendance({...this.form,cursoId:this.courseId}).subscribe({next:()=>{
      this.form={estado:'PRESENTE',fecha:this.todayInLima(),justificationReference:'',earlyDepartureTime:''};
      this.message='Asistencia guardada.';this.error=false;this.loadReports();
    },error:e=>this.showError(e?.error?.message||'No se pudo guardar la asistencia.')});
  }

  private showError(message:string){this.message=message;this.error=true;}
  private todayInLima(): string {
    const parts = new Intl.DateTimeFormat('en-CA', {timeZone:'America/Lima',year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(new Date());
    const value = (type:'year'|'month'|'day') => parts.find(p=>p.type===type)?.value ?? '';
    return `${value('year')}-${value('month')}-${value('day')}`;
  }
}
