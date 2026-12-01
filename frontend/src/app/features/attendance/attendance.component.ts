import { Component, inject, OnInit } from '@angular/core';import { CommonModule } from '@angular/common';import { FormsModule } from '@angular/forms';import { AcademicApiService } from '../../core/services/academic-api.service';
@Component({selector:'app-attendance',standalone:true,imports:[CommonModule,FormsModule],template:`<div class="page-head"><div><h2>Asistencia</h2><p>Registro de presencia, ausencia, tardanza o justificación.</p></div></div><div class="panel filter-bar"><select class="form-select" [(ngModel)]="courseId" (change)="courseChanged()"><option [ngValue]="null">Selecciona un curso</option><option *ngFor="let c of courses" [ngValue]="c.id">{{c.nombre}} · {{c.grado}} {{c.seccion}}</option></select></div><div class="panel filter-bar"><button class="btn btn-outline-primary" [disabled]="!courseId" (click)="loadBulk()">Preparar registro masivo</button></div><div class="split" *ngIf="courseId"><div class="panel"><h3>Registro masivo por curso</h3><input class="form-control mb-2" type="date" [(ngModel)]="bulk.fecha"><button class="btn btn-success mb-2" (click)="markAllPresent()">Marcar todos presentes</button><div *ngFor="let s of bulk.estudiantes" class="d-flex gap-2 mb-2"><span class="flex-grow-1">{{studentName(s.estudianteId)}}</span><select class="form-select form-select-sm" [(ngModel)]="s.estado"><option value="PRESENTE">Presente</option><option value="AUSENTE">Ausente</option><option value="TARDANZA">Tardanza</option><option value="JUSTIFICADO">Justificado</option></select></div><button class="btn btn-primary" [disabled]="!bulk.estudiantes.length" (click)="saveBulk()">Guardar asistencia masiva</button></div><div class="panel"><h3>Registrar asistencia individual</h3><select class="form-select mb-2" [(ngModel)]="form.estudianteId"><option [ngValue]="null">Estudiante</option><option *ngFor="let s of students" [ngValue]="s.id">{{s.nombres}} {{s.apellidos}}</option></select><input class="form-control mb-2" type="date" [(ngModel)]="form.fecha"><select class="form-select mb-2" [(ngModel)]="form.estado"><option value="PRESENTE">Presente</option><option value="AUSENTE">Ausente</option><option value="TARDANZA">Tardanza</option><option value="JUSTIFICADO">Justificado</option></select><textarea class="form-control mb-2" placeholder="Observación" [(ngModel)]="form.observacion"></textarea><button class="btn btn-primary" (click)="save()">Guardar asistencia</button></div></div><div class="panel" *ngIf="courseId"><h3>Registros</h3><div class="table-responsive"><table class="table"><thead><tr><th>Fecha</th><th>Estudiante</th><th>Estado</th></tr></thead><tbody><tr *ngFor="let x of items"><td>{{x.fecha}}</td><td>{{x.estudiante}}</td><td><span class="status" [ngClass]="x.estado==='PRESENTE'?'ok':x.estado==='TARDANZA'?'warn':'bad'">{{x.estado}}</span></td></tr></tbody></table></div></div>`})
export class AttendanceComponent implements OnInit{
  api=inject(AcademicApiService);
  courses:any[]=[];
  students:any[]=[];
  items:any[]=[];
  courseId:number|null=null;
  form:any={estado:'PRESENTE',fecha:this.todayInLima()};
  bulk:any={cursoId:null,fecha:this.todayInLima(),estudiantes:[]};

  ngOnInit(){this.api.courses().subscribe(x=>this.courses=x)}

  courseChanged(){
    if(!this.courseId)return;
    this.api.courseStudents(this.courseId).subscribe(x=>{this.students=x;this.loadBulk();});
    this.api.attendance(this.courseId).subscribe(x=>this.items=x);
  }

  loadBulk(){
    if(!this.courseId)return;
    this.bulk={cursoId:this.courseId,fecha:this.todayInLima(),estudiantes:this.students.map(s=>({
      estudianteId:s.id,estado:'PRESENTE',observacion:''
    }))};
  }

  markAllPresent(){this.bulk.estudiantes.forEach((x:any)=>x.estado='PRESENTE');}
  studentName(id:number){const s=this.students.find(x=>x.id===id);return s?`${s.nombres} ${s.apellidos}`:'';}
  saveBulk(){
    this.api.saveBulkAttendance(this.bulk).subscribe(()=>this.courseChanged());
  }

  save(){
    this.api.saveAttendance({...this.form,cursoId:this.courseId}).subscribe(()=>{
      this.form={estado:'PRESENTE',fecha:this.todayInLima()};
      this.courseChanged();
    });
  }

  private todayInLima(): string {
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone:'America/Lima',
      year:'numeric',
      month:'2-digit',
      day:'2-digit'
    }).formatToParts(new Date());
    const value = (type:'year'|'month'|'day') => parts.find(p=>p.type===type)?.value ?? '';
    return `${value('year')}-${value('month')}-${value('day')}`;
  }
}
