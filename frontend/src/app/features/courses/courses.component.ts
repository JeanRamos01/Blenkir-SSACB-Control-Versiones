import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CourseApiService } from '../../core/services/course-api.service';
import { AuthService } from '../../core/auth.service';
import { RouterLink } from '@angular/router';

@Component({selector:'app-courses',standalone:true,imports:[CommonModule,FormsModule,RouterLink],template:`
<div class="page-head"><div><h2>{{auth.role==='DOCENTE'?'Mis cursos':'Gestión de Cursos'}}</h2><p>Cursos, grados, secciones y asignación de docentes responsables.</p></div><button *ngIf="auth.role==='ADMINISTRADOR'" class="btn btn-orange" (click)="show=!show;form=empty()">Nuevo curso</button></div>
<div class="panel mb-3" *ngIf="auth.role==='ADMINISTRADOR'"><div class="d-flex gap-2"><button class="btn" [class.btn-primary]="tab==='courses'" [class.btn-outline-primary]="tab!== 'courses'" (click)="tab='courses'">Cursos</button><button class="btn" [class.btn-primary]="tab==='teachers'" [class.btn-outline-primary]="tab!=='teachers'" (click)="tab='teachers'">Asignación de docentes</button></div></div>
<ng-container *ngIf="tab==='courses'">
<div class="panel" *ngIf="show&&auth.role==='ADMINISTRADOR'"><div class="form-grid"><input class="form-control" placeholder="Código" [(ngModel)]="form.codigo"><input class="form-control" placeholder="Nombre" [(ngModel)]="form.nombre">
<input class="form-control" placeholder="Grado" [(ngModel)]="form.grado"><input class="form-control" placeholder="Sección" [(ngModel)]="form.seccion"><select class="form-select" [(ngModel)]="form.academicYearId"><option [ngValue]="null">Año escolar</option><option *ngFor="let y of academicYears" [ngValue]="y.id">{{y.year}} · {{y.status}}</option></select>
<select class="form-select" [(ngModel)]="form.docenteId"><option [ngValue]="null">Docente</option><option *ngFor="let t of teachers" [ngValue]="t.id">{{t.nombres}} {{t.apellidos}}</option></select></div><button class="btn btn-primary mt-3" [disabled]="!form.codigo||!form.nombre||!form.academicYearId" (click)="save()">Guardar</button></div>
<div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
<div class="panel mb-3"><div class="form-grid"><input class="form-control search-input" [(ngModel)]="query" placeholder="Buscar nombre, código, grado, sección o periodo">
<select class="form-select" [(ngModel)]="teacherFilter"><option value="">Todos los docentes</option><option *ngFor="let t of teachers" [value]="t.nombres+' '+t.apellidos">{{t.nombres}} {{t.apellidos}}</option></select>
<select class="form-select" [(ngModel)]="statusFilter"><option value="">Todos los estados</option><option value="activo">Activos</option><option value="inactivo">Inactivos</option></select></div></div>
<div class="course-grid"><div class="course-card" *ngFor="let c of filtered"><div class="course-icon"><i class="bi bi-book-half"></i></div><div><h3>{{c.nombre}}</h3><p>{{c.grado}} {{c.seccion}} · Año {{c.academicYear||'sin asociar'}}</p><small>{{c.docente||'Sin docente asignado'}} · {{c.activo?'Activo':'Inactivo'}}</small><div class="mt-2" *ngIf="auth.role==='ADMINISTRADOR'"><button class="btn btn-sm btn-outline-primary me-1" (click)="edit(c)">Editar</button><button class="btn btn-sm btn-outline-secondary" (click)="toggle(c)">{{c.activo?'Desactivar':'Activar'}}</button></div></div></div></div>
<div class="panel mt-3" *ngIf="!filtered.length">No existen coincidencias.</div>
<div class="panel mt-3" *ngIf="auth.role==='ADMINISTRADOR'"><h3>Matrículas</h3><p>Administra las matrículas desde la sección oficial <a routerLink="/enrollments">Matrículas</a>.</p></div>
</ng-container>
<ng-container *ngIf="tab==='teachers'&&auth.role==='ADMINISTRADOR'">
<div class="panel"><h3>Asignación de docentes</h3><div class="course-grid"><div class="course-card" *ngFor="let c of items"><div><h3>{{c.nombre}}</h3><p>{{c.grado}} {{c.seccion}}</p><select class="form-select" [(ngModel)]="c.docenteId"><option [ngValue]="null">Sin docente</option><option *ngFor="let t of teachers" [ngValue]="t.id" [disabled]="!t.activo">{{t.nombres}} {{t.apellidos}}</option></select><button class="btn btn-sm btn-primary mt-2" (click)="assign(c)">Guardar asignación</button></div></div></div></div>
</ng-container>`})
export class CoursesComponent implements OnInit {
  api=inject(CourseApiService);auth=inject(AuthService);items:any[]=[];teachers:any[]=[];academicYears:any[]=[];show=false;tab='courses';form:any={};query='';teacherFilter='';statusFilter='';message='';error=false;
  ngOnInit(){this.load();if(this.auth.role==='ADMINISTRADOR'){this.api.teachers().subscribe(x=>this.teachers=x);this.api.academicYears().subscribe(x=>this.academicYears=x);}}
  empty(){return {codigo:'',nombre:'',grado:'',seccion:'',periodo:null,academicYearId:null,docenteId:null};}
  load(){this.api.courses().subscribe({next:x=>this.items=x,error:e=>this.fail(e)});}
  get filtered(){const q=(this.query||'').toLowerCase().trim();return this.items.filter(c=>{
    const text=`${c.nombre} ${c.codigo} ${c.grado} ${c.seccion} ${c.periodo}`.toLowerCase();
    return (!q||text.includes(q))&&(!this.teacherFilter||c.docente===this.teacherFilter)&&(!this.statusFilter||(this.statusFilter==='activo'?c.activo:!c.activo));
  });}
  edit(c:any){this.form={...c,academicYearId:c.academicYearId,docenteId:c.docenteId};this.show=true;}
  save(){const req=this.form.id?this.api.updateCourse(this.form.id,this.form):this.api.addCourse(this.form);req.subscribe({next:()=>{this.message='Curso guardado.';this.error=false;this.show=false;this.load();},error:e=>this.fail(e)});}
  toggle(c:any){this.api.courseStatus(c.id,!c.activo).subscribe({next:()=>this.load(),error:e=>this.fail(e)});}
  assign(c:any){this.api.assignTeacher(c.id,c.docenteId).subscribe({next:()=>{this.message='Asignación actualizada.';this.error=false;this.load()},error:e=>this.fail(e)});}
  fail(e:any){this.message=e?.error?.message||'No se pudo completar la operación.';this.error=true;}
}
