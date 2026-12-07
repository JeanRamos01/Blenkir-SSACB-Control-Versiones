import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AcademicApiService } from '../../core/services/academic-api.service';

@Component({
  selector:'app-academic-periods',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
  <div class="page-head"><div><h2>Años y periodos académicos</h2><p>Configuración anual institucional. Cuatro periodos es el valor predeterminado de Blenkir, no una regla general.</p></div></div>
  <div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
  <div class="split">
    <section class="panel"><h3>Crear año escolar</h3><div class="d-grid gap-2">
      <input class="form-control" type="number" placeholder="Año" [(ngModel)]="year.year">
      <input class="form-control" placeholder="Nivel educativo (p. ej., EBR)" [(ngModel)]="year.educationLevel">
      <input class="form-control" type="date" [(ngModel)]="year.startDate">
      <input class="form-control" type="date" [(ngModel)]="year.endDate">
      <label class="form-label">Periodos de evaluación para este año</label><input class="form-control" type="number" min="1" max="12" [(ngModel)]="year.periodCount">
      <button class="btn btn-primary" [disabled]="!year.year||!year.educationLevel||!year.startDate||!year.endDate||year.periodCount<1||year.periodCount>12" (click)="createYear()">Crear año y periodos</button>
    </div></section>
    <section class="panel"><h3>Años registrados</h3><select class="form-select" [(ngModel)]="selectedYear" (ngModelChange)="loadPeriods()"><option [ngValue]="null">Selecciona año</option><option *ngFor="let y of years" [ngValue]="y.id">{{y.year}} · {{y.status}}</option></select>
      <div *ngIf="selectedYear" class="mt-3"><label class="form-label">Método de ranking interno</label>
        <select class="form-select" [(ngModel)]="selectedRankingMethod"><option value="WEIGHTED">Ponderado por evaluación</option><option value="ARITHMETIC">Promedio aritmético</option></select>
        <button class="btn btn-outline-primary mt-2" [disabled]="!selectedRankingMethod" (click)="saveRankingMethod()">Guardar método del año</button>
        <small class="d-block text-muted mt-2">Es una clasificación institucional, no oficial del MINEDU.</small>
      </div>
    </section>
  </div>
  <section class="panel mt-3"><h3>Reutilizar configuración anual</h3><div class="form-grid">
    <select class="form-select" [(ngModel)]="sourceYearId"><option [ngValue]="null">Año de origen</option><option *ngFor="let y of years" [ngValue]="y.id" [disabled]="y.id===selectedYear">{{y.year}} · {{y.status}}</option></select>
    <label class="form-check"><input class="form-check-input" type="checkbox" [(ngModel)]="copyTeacherAssignments"><span class="form-check-label">Copiar asignaciones docentes</span></label>
    <button class="btn btn-outline-primary" [disabled]="!selectedYear||!sourceYearId||targetYearStatus!=='PLANNING'" (click)="copyStructure()">Copiar cursos, competencias y capacidades al año destino</button>
  </div><small class="text-muted">No se copian matrículas, evaluaciones, notas, asistencias, logros ni eventos con fechas específicas.</small></section>
  <div class="panel mt-3"><h3>Periodos</h3><div class="table-responsive"><table class="table"><thead><tr><th>Periodo</th><th>Inicio</th><th>Fin</th><th>Estado</th><th>Revisión</th><th>Acciones</th></tr></thead><tbody>
    <tr *ngFor="let p of periods">
      <td>{{p.name}}</td><td><input class="form-control" type="date" [(ngModel)]="p.startDate"></td><td><input class="form-control" type="date" [(ngModel)]="p.endDate"></td><td>{{p.status}}</td>
      <td><button class="btn btn-sm btn-outline-secondary" (click)="review(p)">Revisar cierre</button></td>
      <td class="d-flex gap-1"><button class="btn btn-sm btn-outline-primary" [disabled]="p.status==='CLOSED'" (click)="configure(p)">Guardar</button><button class="btn btn-sm btn-outline-success" [disabled]="p.status==='CLOSED'||p.status==='OPEN'" (click)="open(p)">Abrir</button><button class="btn btn-sm btn-outline-danger" [disabled]="p.status==='CLOSED'" (click)="close(p)">Cerrar</button><button class="btn btn-sm btn-outline-warning" *ngIf="p.status==='CLOSED'" (click)="reopen(p)">Reabrir</button></td>
    </tr><tr *ngIf="!periods.length"><td colspan="6" class="text-center text-muted">Selecciona un año escolar.</td></tr>
  </tbody></table></div></div>
  <section class="panel mt-3" *ngIf="readiness">
    <div class="d-flex justify-content-between align-items-center"><h3>Revisión: {{readiness.period}}</h3>
      <span class="badge" [class.text-bg-success]="readiness.ready" [class.text-bg-warning]="!readiness.ready">{{readiness.ready?'Listo para cierre':'Pendiente de completar'}}</span>
    </div>
    <p class="text-muted">Cursos confirmados: {{readiness.submissions}} / {{readiness.courses}} · Calificaciones pendientes: {{readiness.missingGrades}} · Resultados por competencias pendientes: {{readiness.missingCompetencyResults}}</p>
    <div class="table-responsive"><table class="table table-sm"><thead><tr><th>Curso</th><th>Docente</th><th>Estado</th><th>Notas pendientes</th><th>Competencias pendientes</th></tr></thead>
      <tbody><tr *ngFor="let item of readiness.details"><td>{{item.course}}</td><td>{{item.teacher||'Sin asignar'}}</td><td>{{item.status}}</td><td>{{item.missingGrades}}</td><td>{{item.missingCompetencyResults}}</td></tr></tbody>
    </table></div>
    <button class="btn btn-outline-primary btn-sm" *ngIf="selectedPeriod?.status==='CLOSED'" (click)="viewSnapshots(selectedPeriod.id)">Consultar versión histórica</button>
    <div class="mt-3" *ngIf="snapshots.length"><h4>Resultados conservados</h4>
      <div class="table-responsive"><table class="table table-sm"><thead><tr><th>Tipo</th><th>Estudiante</th><th>Curso</th><th>Versión</th><th>Valor</th></tr></thead>
        <tbody><tr *ngFor="let item of snapshots"><td>{{item.recordType}}</td><td>{{item.studentId}}</td><td>{{item.courseId}}</td><td>{{item.closureRevision}}</td><td><code>{{item.value}}</code></td></tr></tbody>
      </table></div>
    </div>
  </section>`
})
export class AcademicPeriodsComponent implements OnInit {
  private api=inject(AcademicApiService);
  years:any[]=[]; periods:any[]=[]; selectedYear:number|null=null;sourceYearId:number|null=null;
  selectedRankingMethod:'WEIGHTED'|'ARITHMETIC'='WEIGHTED';
  copyTeacherAssignments=false;
  year:any={year:new Date().getFullYear(),educationLevel:'EBR',periodCount:4,startDate:'',endDate:''};
  message='';error=false;
  readiness:any=null;selectedPeriod:any=null;snapshots:any[]=[];
  get targetYearStatus(){return this.years.find(x=>x.id===this.selectedYear)?.status;}

  ngOnInit(){this.loadYears();}
  loadYears(){this.api.configuredAcademicYears().subscribe({next:x=>{this.years=x;if(!this.selectedYear&&x.length)this.selectedYear=x[0].id;this.loadPeriods()},error:e=>this.failure(e)});}
  loadPeriods(){this.readiness=null;this.selectedPeriod=null;this.snapshots=[];this.selectedRankingMethod=this.years.find(x=>x.id===this.selectedYear)?.rankingMethod||'WEIGHTED';if(!this.selectedYear){this.periods=[];return;}this.api.academicPeriods(this.selectedYear).subscribe({next:x=>this.periods=x,error:e=>this.failure(e)});}
  saveRankingMethod(){if(!this.selectedYear)return;this.api.configureAcademicYearRankingMethod(this.selectedYear,this.selectedRankingMethod).subscribe({next:updated=>{const year=this.years.find(x=>x.id===this.selectedYear);if(year)year.rankingMethod=updated.rankingMethod;this.message='Método de ranking actualizado y auditado.';this.error=false},error:e=>this.failure(e)});}
  createYear(){this.api.createAcademicYear(this.year).subscribe({next:()=>{this.message='Año y periodos creados.';this.error=false;this.loadYears()},error:e=>this.failure(e)});}
  copyStructure(){if(!this.selectedYear||!this.sourceYearId)return;this.api.copyAcademicYearStructure(this.selectedYear,{sourceYearId:this.sourceYearId,copyTeacherAssignments:this.copyTeacherAssignments}).subscribe({next:r=>{this.message=`Configuración reutilizada: ${r.courses} cursos, ${r.competencies} competencias y ${r.capacities} capacidades.`;this.error=false;this.copyTeacherAssignments=false},error:e=>this.failure(e)});}
  configure(p:any){this.api.configureAcademicPeriod(p.id,{startDate:p.startDate,endDate:p.endDate}).subscribe({next:()=>{this.message='Fechas actualizadas.';this.error=false},error:e=>this.failure(e)});}
  open(p:any){this.api.openAcademicPeriod(p.id).subscribe({next:()=>{this.message='Periodo abierto.';this.error=false;this.loadPeriods()},error:e=>this.failure(e)});}
  review(p:any){this.selectedPeriod=p;this.snapshots=[];this.api.academicPeriodReadiness(p.id).subscribe({next:x=>this.readiness=x,error:e=>this.failure(e)});}
  close(p:any){
    this.api.academicPeriodReadiness(p.id).subscribe({next:state=>{
      this.selectedPeriod=p;this.readiness=state;
      if(!state.ready){this.message='No se puede cerrar: revisa las confirmaciones y registros pendientes.';this.error=true;return;}
      const reason=prompt('Motivo obligatorio del cierre del periodo:');if(!reason?.trim())return;
      this.api.closeAcademicPeriod(p.id,reason.trim()).subscribe({next:()=>{this.message='Periodo cerrado y versión histórica conservada.';this.error=false;this.loadPeriods()},error:e=>this.failure(e)});
    },error:e=>this.failure(e)});
  }
  reopen(p:any){const reason=prompt('Motivo obligatorio para reabrir el periodo:');if(!reason?.trim())return;this.api.reopenAcademicPeriod(p.id,reason.trim()).subscribe({next:()=>{this.message='Periodo reabierto; se requerirán nuevas confirmaciones docentes.';this.error=false;this.loadPeriods()},error:e=>this.failure(e)});}
  viewSnapshots(id:number){this.api.academicPeriodSnapshots(id).subscribe({next:x=>this.snapshots=x,error:e=>this.failure(e)});}
  failure(e:any){this.message=e?.error?.message||'No se pudo completar la operación.';this.error=true;}
}
