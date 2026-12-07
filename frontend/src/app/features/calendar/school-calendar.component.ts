import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CalendarApiService } from '../../core/services/calendar-api.service';
import { AuthService } from '../../core/auth.service';

@Component({
  selector:'app-school-calendar',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
  <div class="page-head"><div><h2>Calendario escolar</h2><p>Exámenes, reuniones, feriados y actividades institucionales.</p></div></div>
  <div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
  <section class="panel form-panel"><div class="form-grid"><div><label class="form-label">Año escolar</label><select class="form-select" [(ngModel)]="selectedYearId" (ngModelChange)="onYearChanged()"><option [ngValue]="null">Seleccionar año</option><option *ngFor="let y of years" [ngValue]="y.id">{{y.year}} · {{y.status}}</option></select></div>
  <ng-container *ngIf="admin"><div><h3>{{form.id?'Editar evento':'Nuevo evento'}}</h3></div>
    <input class="form-control" placeholder="Título" [(ngModel)]="form.title">
    <select class="form-select" [(ngModel)]="form.eventType"><option *ngFor="let t of types" [value]="t">{{t}}</option></select>
    <input class="form-control" type="date" [(ngModel)]="form.startDate">
    <input class="form-control" type="date" [(ngModel)]="form.endDate">
    <textarea class="form-control" placeholder="Descripción" [(ngModel)]="form.description"></textarea>
    <button class="btn btn-primary" [disabled]="!selectedYearId||!form.title||!form.eventType||!form.startDate||!form.endDate" (click)="save()">Guardar evento</button></ng-container></div></section>
  <section class="panel"><div class="d-flex justify-content-between align-items-center"><h3 class="mb-0">Vista mensual</h3><div class="d-flex gap-2"><button class="btn btn-sm btn-outline-secondary" (click)="previousMonth()">Anterior</button><strong>{{monthLabel}}</strong><button class="btn btn-sm btn-outline-secondary" (click)="nextMonth()">Siguiente</button></div></div><div class="calendar-grid mt-3"><div class="calendar-day header" *ngFor="let d of weekDays">{{d}}</div><div class="calendar-day" [class.muted]="d.monthOffset!==0" *ngFor="let d of monthDays"><strong>{{d.day}}</strong><div class="calendar-event" *ngFor="let e of eventsFor(d.date)" [title]="e.description||e.title">{{e.title}}</div></div></div></section>
  <section class="panel"><h3>Eventos</h3><div class="table-responsive"><table class="table"><thead><tr><th>Tipo</th><th>Título</th><th>Inicio</th><th>Fin</th><th *ngIf="admin">Acciones</th></tr></thead><tbody>
    <tr *ngFor="let e of events"><td>{{e.eventType}}</td><td>{{e.title}}</td><td>{{e.startDate}}</td><td>{{e.endDate}}</td><td *ngIf="admin"><button class="btn btn-sm btn-outline-primary me-1" (click)="edit(e)">Editar</button><button class="btn btn-sm btn-outline-danger" (click)="remove(e)">Eliminar</button></td></tr>
    <tr *ngIf="!events.length"><td [attr.colspan]="admin?5:4" class="text-center text-muted">No hay eventos registrados.</td></tr>
  </tbody></table></div></section>`
})
export class SchoolCalendarComponent implements OnInit {
  private api=inject(CalendarApiService); auth=inject(AuthService);
  types=['EXAMEN','REUNION','ACTIVIDAD','FERIADO','VACACIONES','NO_LABORABLE','INSTITUCIONAL','SEMANA_LECTIVA','SEMANA_GESTION','FECHA_LIMITE_NOTAS','CIERRE_ACADEMICO'];
  years:any[]=[];selectedYearId:number|null=null;events:any[]=[];message='';error=false;
  form:any={title:'',description:'',eventType:'ACTIVIDAD',startDate:'',endDate:'',allDay:true,academicYearId:null};
  weekDays=['Lun','Mar','Mié','Jue','Vie','Sáb','Dom'];
  monthDate=new Date(new Date().getFullYear(),new Date().getMonth(),1);
  monthDays:any[]=[];
  get monthLabel(){return new Intl.DateTimeFormat('es-PE',{month:'long',year:'numeric'}).format(this.monthDate);}
  get admin(){return this.auth.role==='ADMINISTRADOR';}
  ngOnInit(){this.buildMonth();this.api.years().subscribe({next:x=>{this.years=x;const active=x.find(y=>y.status==='ACTIVE');this.selectedYearId=active?.id??x[0]?.id??null;this.form.academicYearId=this.selectedYearId;this.load()},error:e=>this.failure(e)});}
  onYearChanged(){this.form.academicYearId=this.selectedYearId;this.load();}
  load(){if(!this.selectedYearId){this.events=[];return;}this.api.calendar(this.selectedYearId).subscribe({next:x=>{this.events=x;this.buildMonth()},error:e=>this.failure(e)});}
  buildMonth(){
    this.monthDays=[];
    const year=this.monthDate.getFullYear(),month=this.monthDate.getMonth();
    const first=new Date(year,month,1);
    const mondayOffset=(first.getDay()+6)%7;
    const start=new Date(year,month,1-mondayOffset);
    for(let i=0;i<42;i++){
      const date=new Date(start);date.setDate(start.getDate()+i);
      this.monthDays.push({date:this.toIso(date),day:date.getDate(),monthOffset:date.getMonth()===month?0:date.getMonth()<month?-1:1});
    }
  }
  previousMonth(){this.monthDate=new Date(this.monthDate.getFullYear(),this.monthDate.getMonth()-1,1);this.buildMonth();}
  nextMonth(){this.monthDate=new Date(this.monthDate.getFullYear(),this.monthDate.getMonth()+1,1);this.buildMonth();}
  eventsFor(date:string){return this.events.filter((e:any)=>date>=e.startDate&&date<=e.endDate);}
  toIso(date:Date){const y=date.getFullYear(),m=String(date.getMonth()+1).padStart(2,'0'),d=String(date.getDate()).padStart(2,'0');return `${y}-${m}-${d}`;}
  save(){this.form.academicYearId=this.selectedYearId;const request=this.form.id?this.api.updateCalendarEvent(this.form.id,this.form):this.api.createCalendarEvent(this.form);request.subscribe({next:()=>{this.message='Evento guardado.';this.error=false;this.reset();this.load()},error:e=>this.failure(e)});}
  edit(e:any){this.form={...e};}
  remove(e:any){if(!confirm(`¿Eliminar el evento "${e.title}"?`))return;this.api.deleteCalendarEvent(e.id).subscribe({next:()=>this.load(),error:x=>this.failure(x)});}
  reset(){this.form={title:'',description:'',eventType:'ACTIVIDAD',startDate:'',endDate:'',allDay:true,academicYearId:this.selectedYearId};}
  failure(e:any){this.message=e?.error?.message||'No se pudo completar la operación.';this.error=true;}
}
