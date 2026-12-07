import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CourseApiService } from '../../core/services/course-api.service';

@Component({selector:'app-curriculum',standalone:true,imports:[CommonModule,FormsModule,RouterLink],template:`
<div class="page-head"><div><h2>Carga curricular</h2><p>Asignaciones de docentes, horas, tutorías y horarios por año escolar.</p></div><div class="d-flex gap-2"><a routerLink="/pedagogy" class="btn btn-outline-primary">Planificación pedagógica</a><a routerLink="/courses" class="btn btn-orange">Gestionar cursos</a></div></div>
<div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
<div class="panel mb-3"><label class="form-label">Año escolar</label><select class="form-select" [(ngModel)]="yearId" (change)="load()"><option [ngValue]="null">Todos los años</option><option *ngFor="let y of years" [ngValue]="y.id">{{y.year}}</option></select><div class="d-flex flex-wrap gap-3 mt-3"><span class="status" [class.warn]="loadData?.cursosSinDocente">Cursos sin docente: {{loadData?.cursosSinDocente||0}}</span><span class="status" [class.warn]="loadData?.cursosSinHorario">Cursos sin horario: {{loadData?.cursosSinHorario||0}}</span><span class="status" [class.warn]="loadData?.cursosSinHoras">Cursos sin horas: {{loadData?.cursosSinHoras||0}}</span><span class="status">Tutorías: {{loadData?.tutores||0}}</span></div></div>
<div class="panel"><div class="table-responsive"><table class="table table-hover"><thead><tr><th>Curso</th><th>Grado / Sección</th><th>Docente</th><th>Horas semanales</th><th>Tutoría</th><th>Horario</th><th></th></tr></thead><tbody><tr *ngFor="let c of courses"><td><strong>{{c.curso}}</strong><br><small>{{c.periodo||'Sin periodo'}}</small></td><td>{{c.grado}} · {{c.seccion}}</td><td><select class="form-select form-select-sm" [(ngModel)]="c.docenteId"><option [ngValue]="null">Sin docente</option><option *ngFor="let t of teachers" [ngValue]="t.id">{{t.nombres}} {{t.apellidos}}</option></select></td><td><input class="form-control form-control-sm" type="number" min="1" max="60" [(ngModel)]="c.weeklyHours"></td><td><input type="checkbox" class="form-check-input" [(ngModel)]="c.tutor" aria-label="Tutoría"></td><td><span class="status" [class.warn]="c.sinHorario">{{c.sinHorario?'Sin horario':'Programado'}}</span></td><td><button class="btn btn-sm btn-outline-primary" (click)="assign(c)">Guardar</button></td></tr><tr *ngIf="!courses.length"><td colspan="7" class="text-muted text-center">No hay cursos activos para el año seleccionado.</td></tr></tbody></table></div></div>
<div class="panel"><h3>Horarios asociados</h3><div class="table-responsive"><table class="table"><thead><tr><th>Curso</th><th>Docente</th><th>Día</th><th>Hora</th><th>Aula</th></tr></thead><tbody><tr *ngFor="let s of loadData?.horarios"><td>{{s.curso}}</td><td>{{s.docente||'Sin docente'}}</td><td>{{dayName(s.diaSemana)}}</td><td>{{s.horaInicio}} – {{s.horaFin}}</td><td>{{s.aula||'—'}}</td></tr><tr *ngIf="!loadData?.horarios?.length"><td colspan="5" class="text-muted">No se registraron horarios para el filtro seleccionado.</td></tr></tbody></table></div></div>`})
export class CurriculumComponent implements OnInit {
  private api=inject(CourseApiService);
  courses:any[]=[];teachers:any[]=[];years:any[]=[];loadData:any;yearId:number|null=null;message='';error=false;
  ngOnInit(){this.api.academicYears().subscribe({next:x=>this.years=x,error:e=>this.fail(e)});this.api.teachers().subscribe({next:x=>this.teachers=x,error:e=>this.fail(e)});this.load();}
  load(){
    this.api.curriculumLoad(this.yearId||undefined).subscribe({next:data=>{
      this.loadData=data;this.courses=data.cursos;
    },error:e=>this.fail(e)});
  }
  assign(c:any){
    const hours=c.weeklyHours==null||c.weeklyHours===''?null:Number(c.weeklyHours);
    this.api.assignTeacher(c.id,c.docenteId,hours,c.tutor).subscribe({next:()=>{
      this.error=false;this.message='Asignación curricular actualizada.';this.load();
    },error:e=>this.fail(e)});
  }
  dayName(day:number){return ['','Lunes','Martes','Miércoles','Jueves','Viernes','Sábado','Domingo'][day]||`Día ${day}`;}
  private fail(e:any){this.error=true;this.message=e?.error?.message||'No se pudo cargar o guardar la carga curricular.';}
}
