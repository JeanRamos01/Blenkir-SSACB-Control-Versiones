import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin, Observable } from 'rxjs';
import { AcademicApiService } from '../../core/services/academic-api.service';
import { PedagogyApiService } from '../../core/services/pedagogy-api.service';

@Component({
  selector:'app-pedagogy',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
  <div class="page-head"><div><h2>Planificación y acompañamiento pedagógico</h2><p>Planes, instrumentos de evaluación y seguimiento individual vinculados a los cursos existentes.</p></div></div>
  <div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
  <section class="panel"><div class="form-grid">
    <div><label class="form-label">Curso</label><select class="form-select" [(ngModel)]="courseId" (ngModelChange)="selectCourse()"><option [ngValue]="null">Seleccionar curso</option><option *ngFor="let c of courses" [ngValue]="c.id">{{c.nombre}} · {{c.grado}} {{c.seccion}} · {{c.academicYear||'sin año'}}</option></select></div>
    <div><label class="form-label">Periodo</label><select class="form-select" [(ngModel)]="periodId"><option [ngValue]="null">Seleccionar periodo si aplica</option><option *ngFor="let p of periods" [ngValue]="p.id">{{p.name}}</option></select></div>
  </div></section>
  <div class="panel d-flex gap-2 flex-wrap">
    <button class="btn" [class.btn-primary]="tab==='plans'" [class.btn-outline-primary]="tab!=='plans'" (click)="tab='plans'">Programación</button>
    <button class="btn" [class.btn-primary]="tab==='instruments'" [class.btn-outline-primary]="tab!=='instruments'" (click)="tab='instruments'">Instrumentos</button>
    <button class="btn" [class.btn-primary]="tab==='followups'" [class.btn-outline-primary]="tab!=='followups'" (click)="tab='followups'">Recuperación y acompañamiento</button>
  </div>

  <ng-container *ngIf="tab==='plans'">
    <section class="panel"><h3>{{plan.id?'Editar planificación':'Nueva planificación'}}</h3>
      <div class="form-grid">
        <select class="form-select" [(ngModel)]="plan.planType" (ngModelChange)="plan.parentPlanId=null"><option value="ANNUAL">Programación anual</option><option value="UNIT">Unidad / experiencia</option><option value="SESSION">Sesión de aprendizaje</option></select>
        <select class="form-select" [(ngModel)]="plan.parentPlanId" *ngIf="plan.planType!=='ANNUAL'"><option [ngValue]="null">Seleccionar plan principal</option><option *ngFor="let p of parentPlans" [ngValue]="p.id">{{p.title}}</option></select>
        <input class="form-control" placeholder="Título" [(ngModel)]="plan.title">
        <select class="form-select" multiple [(ngModel)]="plan.competencyIds" (ngModelChange)="loadPlanCapacities()"><option *ngFor="let c of courseCompetencies" [ngValue]="c.id">{{c.nombre}}</option></select>
        <select class="form-select" multiple [(ngModel)]="plan.capacityIds"><option *ngFor="let c of availableCapacities" [ngValue]="c.id">{{c.name}}</option></select>
        <textarea class="form-control" rows="2" placeholder="Propósito de aprendizaje" [(ngModel)]="plan.learningPurpose"></textarea>
        <textarea class="form-control" rows="2" placeholder="Criterios de evaluación" [(ngModel)]="plan.criteria"></textarea>
        <textarea class="form-control" rows="2" placeholder="Evidencias" [(ngModel)]="plan.evidence"></textarea>
        <textarea class="form-control" rows="2" placeholder="Instrumentos previstos" [(ngModel)]="plan.instruments"></textarea>
      </div>
      <div class="d-flex gap-2 mt-3"><button class="btn btn-primary" [disabled]="!courseId||!plan.title||!plan.competencyIds.length||(plan.planType!=='ANNUAL'&&!plan.parentPlanId)" (click)="savePlan()">Guardar planificación</button><button class="btn btn-outline-secondary" *ngIf="plan.id" (click)="resetPlan()">Cancelar edición</button></div>
    </section>
    <section class="panel"><h3>Programaciones del curso</h3><div class="table-responsive"><table class="table"><thead><tr><th>Tipo</th><th>Título</th><th>Periodo</th><th>Competencias</th><th></th></tr></thead><tbody><tr *ngFor="let p of plans"><td>{{p.planType}}</td><td>{{p.title}}</td><td>{{periodName(p.academicPeriodId)}}</td><td>{{p.competencyIds.length}}</td><td><button class="btn btn-sm btn-outline-primary" (click)="editPlan(p)">Editar</button></td></tr><tr *ngIf="!plans.length"><td colspan="5" class="text-muted text-center">No hay planificaciones para este curso.</td></tr></tbody></table></div></section>
  </ng-container>

  <ng-container *ngIf="tab==='instruments'">
    <section class="panel"><h3>{{instrument.id?'Editar instrumento':'Nuevo instrumento de evaluación'}}</h3><div class="form-grid">
      <select class="form-select" [(ngModel)]="instrument.instrumentType"><option value="RUBRIC">Rúbrica</option><option value="CHECKLIST">Lista de cotejo</option><option value="OBSERVATION">Ficha de observación</option><option value="RATING_SCALE">Escala de valoración</option></select>
      <input class="form-control" placeholder="Nombre del instrumento" [(ngModel)]="instrument.title">
      <select class="form-select" [(ngModel)]="instrument.competencyId"><option [ngValue]="null">Competencia (opcional)</option><option *ngFor="let c of courseCompetencies" [ngValue]="c.id">{{c.nombre}}</option></select>
      <select class="form-select" [(ngModel)]="instrument.evaluationId"><option [ngValue]="null">Actividad/evaluación vinculada (opcional)</option><option *ngFor="let e of evaluations" [ngValue]="e.id">{{e.nombre}} · {{e.fecha}}</option></select>
      <textarea class="form-control" rows="2" placeholder="Criterios" [(ngModel)]="instrument.criteria"></textarea>
      <textarea class="form-control" rows="2" placeholder="Evidencia de aprendizaje" [(ngModel)]="instrument.evidence"></textarea>
      <textarea class="form-control" rows="4" placeholder="Rúbrica o niveles de valoración" [(ngModel)]="instrument.rubric"></textarea>
    </div><div class="d-flex gap-2 mt-3"><button class="btn btn-primary" [disabled]="!courseId||!periodId||!instrument.title||!instrument.criteria" (click)="saveInstrument()">Guardar instrumento</button><button class="btn btn-outline-secondary" *ngIf="instrument.id" (click)="resetInstrument()">Cancelar edición</button></div></section>
    <section class="panel"><h3>Instrumentos registrados</h3><div class="table-responsive"><table class="table"><thead><tr><th>Tipo</th><th>Nombre</th><th>Periodo</th><th>Competencia / evaluación</th><th></th></tr></thead><tbody><tr *ngFor="let item of instruments"><td>{{item.instrumentType}}</td><td>{{item.title}}</td><td>{{periodName(item.academicPeriodId)}}</td><td>{{item.competency||'—'}} · {{item.evaluationId||'—'}}</td><td><button class="btn btn-sm btn-outline-primary" (click)="editInstrument(item)">Editar</button></td></tr><tr *ngIf="!instruments.length"><td colspan="5" class="text-muted text-center">No hay instrumentos registrados para este curso.</td></tr></tbody></table></div></section>
  </ng-container>

  <ng-container *ngIf="tab==='followups'">
    <section class="panel"><h3>Registrar acción de acompañamiento</h3><div class="form-grid">
      <select class="form-select" [(ngModel)]="followUp.studentId"><option [ngValue]="null">Estudiante matriculado</option><option *ngFor="let s of students" [ngValue]="s.id">{{s.nombres}} {{s.apellidos}}</option></select>
      <select class="form-select" [(ngModel)]="followUp.competencyId"><option [ngValue]="null">Competencia</option><option *ngFor="let c of courseCompetencies" [ngValue]="c.id">{{c.nombre}}</option></select>
      <input class="form-control" type="date" [(ngModel)]="followUp.identifiedAt">
      <input class="form-control" type="date" [(ngModel)]="followUp.followUpDate">
      <textarea class="form-control" rows="2" placeholder="Motivo observado para el seguimiento (no es diagnóstico)" [(ngModel)]="followUp.reason"></textarea>
      <textarea class="form-control" rows="2" placeholder="Acción de refuerzo" [(ngModel)]="followUp.reinforcementAction"></textarea>
      <textarea class="form-control" rows="2" placeholder="Observaciones iniciales" [(ngModel)]="followUp.observations"></textarea>
    </div><button class="btn btn-primary mt-3" [disabled]="!courseId||!periodId||!followUp.studentId||!followUp.competencyId||!followUp.reason||!followUp.reinforcementAction" (click)="createFollowUp()">Registrar seguimiento</button></section>
    <section class="panel"><h3>Seguimientos del curso</h3><div class="table-responsive"><table class="table"><thead><tr><th>Estudiante</th><th>Competencia / año</th><th>Motivo</th><th>Acción / fecha</th><th>Estado / resultado</th><th></th></tr></thead><tbody><tr *ngFor="let item of followUps"><td>{{item.student}}</td><td>{{item.competency}} · {{item.academicYear}}</td><td>{{item.reason}}</td><td>{{item.reinforcementAction}}<small class="d-block">{{item.followUpDate||'Sin fecha'}}</small></td><td>{{item.status}} · {{item.outcome||'Sin resultado'}}</td><td><button class="btn btn-sm btn-outline-primary" *ngIf="item.status!=='CLOSED'" (click)="advanceFollowUp(item)">Actualizar</button></td></tr><tr *ngIf="!followUps.length"><td colspan="6" class="text-muted text-center">No hay seguimientos registrados para este curso.</td></tr></tbody></table></div></section>
  </ng-container>`
})
export class PedagogyComponent implements OnInit {
  private academic=inject(AcademicApiService);
  private api=inject(PedagogyApiService);
  courses:any[]=[];years:any[]=[];periods:any[]=[];competencies:any[]=[];students:any[]=[];evaluations:any[]=[];
  plans:any[]=[];instruments:any[]=[];followUps:any[]=[];availableCapacities:any[]=[];
  courseId:number|null=null;periodId:number|null=null;tab='plans';message='';error=false;
  plan:any=this.emptyPlan();instrument:any=this.emptyInstrument();
  followUp:any={studentId:null,competencyId:null,identifiedAt:new Date().toISOString().slice(0,10),followUpDate:'',reason:'',reinforcementAction:'',observations:''};

  ngOnInit():void{
    this.academic.courses().subscribe({next:x=>this.courses=x,error:e=>this.failure(e)});
    this.academic.academicYears().subscribe({next:x=>this.years=x,error:e=>this.failure(e)});
    this.academic.competencies().subscribe({next:x=>this.competencies=x,error:e=>this.failure(e)});
  }
  get courseCompetencies(){return this.competencies.filter(c=>c.cursoId===this.courseId);}
  get parentPlans(){return this.plans.filter(p=>this.plan.planType==='UNIT'?p.planType==='ANNUAL':p.planType==='UNIT');}
  selectCourse():void{
    this.periodId=null;this.periods=[];this.students=[];this.evaluations=[];
    if(!this.courseId){this.plans=[];this.instruments=[];this.followUps=[];return;}
    const course=this.courses.find(c=>c.id===this.courseId);
    if(course?.academicYearId)this.academic.academicPeriods(course.academicYearId).subscribe({next:x=>this.periods=x,error:e=>this.failure(e)});
    this.academic.courseStudents(this.courseId).subscribe({next:x=>this.students=x,error:e=>this.failure(e)});
    this.academic.evaluations(this.courseId).subscribe({next:x=>this.evaluations=x,error:e=>this.failure(e)});
    this.loadLists();
  }
  loadLists():void{
    if(!this.courseId){return;}
    this.api.plans({courseId:this.courseId}).subscribe({next:x=>this.plans=x,error:e=>this.failure(e)});
    this.api.instruments({courseId:this.courseId}).subscribe({next:x=>this.instruments=x,error:e=>this.failure(e)});
    this.api.followUps({courseId:this.courseId}).subscribe({next:x=>this.followUps=x,error:e=>this.failure(e)});
  }
  periodName(id:number|null):string{return this.periods.find(p=>p.id===id)?.name||'Anual';}
  emptyPlan():any{return {courseId:null,academicPeriodId:null,parentPlanId:null,planType:'ANNUAL',title:'',learningPurpose:'',criteria:'',evidence:'',instruments:'',competencyIds:[],capacityIds:[],version:null};}
  emptyInstrument():any{return {courseId:null,academicPeriodId:null,competencyId:null,evaluationId:null,instrumentType:'RUBRIC',title:'',criteria:'',evidence:'',rubric:'',version:null};}
  loadPlanCapacities():void{
    const ids=this.plan.competencyIds||[];
    if(!ids.length){this.availableCapacities=[];this.plan.capacityIds=[];return;}
    const requests:Observable<any[]>[]=ids.map((id:number)=>this.academic.competencyCapacities(id));
    forkJoin(requests).subscribe({
      next:values=>{this.availableCapacities=values.reduce((all,current)=>all.concat(current),[]);this.plan.capacityIds=this.plan.capacityIds.filter((id:number)=>this.availableCapacities.some(c=>c.id===id));},
      error:e=>this.failure(e)
    });
  }
  savePlan():void{
    this.plan.courseId=this.courseId;this.plan.academicPeriodId=this.plan.planType==='ANNUAL'?null:this.periodId;
    const request=this.plan.id?this.api.updatePlan(this.plan.id,this.plan):this.api.createPlan(this.plan);
    request.subscribe({next:()=>{this.message='Planificación guardada.';this.error=false;this.resetPlan();this.loadLists();},error:e=>this.failure(e)});
  }
  editPlan(item:any):void{
    this.plan={...item,courseId:item.courseId,competencyIds:[...item.competencyIds],capacityIds:[...item.capacityIds]};
    this.periodId=item.academicPeriodId;this.loadPlanCapacities();
  }
  resetPlan():void{this.plan=this.emptyPlan();}
  saveInstrument():void{
    this.instrument.courseId=this.courseId;this.instrument.academicPeriodId=this.periodId;
    const request=this.instrument.id?this.api.updateInstrument(this.instrument.id,this.instrument):this.api.createInstrument(this.instrument);
    request.subscribe({next:()=>{this.message='Instrumento guardado.';this.error=false;this.resetInstrument();this.loadLists();},error:e=>this.failure(e)});
  }
  editInstrument(item:any):void{this.instrument={...item,courseId:item.courseId,academicPeriodId:item.academicPeriodId};this.periodId=item.academicPeriodId;}
  resetInstrument():void{this.instrument=this.emptyInstrument();}
  createFollowUp():void{
    this.api.createFollowUp({...this.followUp,courseId:this.courseId,academicPeriodId:this.periodId}).subscribe({
      next:()=>{this.message='Seguimiento pedagógico registrado.';this.error=false;this.followUp={studentId:null,competencyId:null,identifiedAt:new Date().toISOString().slice(0,10),followUpDate:'',reason:'',reinforcementAction:'',observations:''};this.loadLists();},
      error:e=>this.failure(e)
    });
  }
  advanceFollowUp(item:any):void{
    const reinforcementAction=prompt('Acción de refuerzo actualizada:',item.reinforcementAction);
    if(!reinforcementAction?.trim())return;
    const outcome=prompt('Resultado del seguimiento (obligatorio para cerrar):',item.outcome||'');
    const status=confirm('¿Marcar el seguimiento como cerrado?')?'CLOSED':'IN_PROGRESS';
    this.api.updateFollowUp(item.id,{version:item.version,reinforcementAction:reinforcementAction.trim(),
      followUpDate:item.followUpDate,outcome:outcome?.trim()||'',observations:item.observations||'',status})
      .subscribe({next:()=>{this.message='Seguimiento actualizado.';this.error=false;this.loadLists();},error:e=>this.failure(e)});
  }
  failure(e:any):void{this.message=e?.error?.message||'No se pudo completar la operación.';this.error=true;}
}
