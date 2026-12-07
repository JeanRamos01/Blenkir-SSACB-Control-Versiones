import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { InstitutionalApiService } from '../../core/services/institutional-api.service';
import { AuthService } from '../../core/auth.service';

@Component({
  selector:'app-institutional-management',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
<div class="page-head"><div><h2>Gestión institucional</h2><p>Documentos informativos, trámites de estudiantes y seguimiento confidencial.</p></div></div>
<div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
<section *ngIf="canManage" class="panel mb-3"><h3>Emisión de documentos académicos</h3><div class="row g-2 align-items-end"><div class="col-md-5"><label class="form-label">Estudiante</label><select class="form-select" [(ngModel)]="documentForm.studentId"><option [ngValue]="null">Seleccionar estudiante</option><option *ngFor="let s of students" [ngValue]="s.id">{{s.apellidos}}, {{s.nombres}} · {{s.codigo}}</option></select></div><div class="col-md-4"><label class="form-label">Documento</label><select class="form-select" [(ngModel)]="documentForm.type"><option *ngFor="let d of documentTypes" [value]="d.value">{{d.label}}</option></select></div><div class="col-md-3"><button class="btn btn-primary w-100" [disabled]="!documentForm.studentId" (click)="issue()">Preparar documento</button></div></div>
<div *ngIf="issued" class="document-print panel mt-3"><div class="d-flex justify-content-between align-items-start"><div><h3>{{documentLabel(issued.type)}}</h3><p>{{documentPayload?.institution?.name}} · Emitido {{issued.issuedAt|date:'medium'}}</p></div><button class="btn btn-outline-primary no-print" (click)="print()">Imprimir / Guardar PDF</button></div><p><strong>Estudiante:</strong> {{issued.student}}</p><p><strong>Código verificable:</strong> {{issued.code}} <a [href]="verificationUrl(issued.code)" target="_blank" rel="noopener">Verificar</a></p><p class="text-muted">{{documentPayload?.notice}}</p><pre class="document-data">{{documentPayload|json}}</pre></div>
<h4 class="mt-4">Historial de emisiones</h4><div class="table-responsive"><table class="table"><thead><tr><th>Fecha</th><th>Estudiante</th><th>Tipo</th><th>Emisor</th><th>Código</th><th></th></tr></thead><tbody><tr *ngFor="let d of documents"><td>{{d.issuedAt|date:'short'}}</td><td>{{d.student}}</td><td>{{documentLabel(d.type)}}</td><td>{{d.issuedBy}}</td><td>{{d.code}}</td><td><button class="btn btn-sm btn-outline-secondary" (click)="showDocument(d)">Ver</button></td></tr></tbody></table></div></section>

<section *ngIf="canManage" class="panel mb-3"><h3>Traslados y retiros</h3><div class="row g-2"><div class="col-md-4"><select class="form-select" [(ngModel)]="procedureForm.studentId"><option [ngValue]="null">Estudiante</option><option *ngFor="let s of students" [ngValue]="s.id">{{s.apellidos}}, {{s.nombres}}</option></select></div><div class="col-md-3"><select class="form-select" [(ngModel)]="procedureForm.type"><option value="TRANSFER">Traslado</option><option value="WITHDRAWAL">Retiro</option></select></div><div class="col-md-5"><input class="form-control" *ngIf="procedureForm.type==='TRANSFER'" placeholder="Institución de destino" [(ngModel)]="procedureForm.destinationInstitution"></div><div class="col-md-4"><input class="form-control" type="date" [(ngModel)]="procedureForm.requestedAt"></div><div class="col-md-8"><input class="form-control" maxlength="2000" placeholder="Motivo" [(ngModel)]="procedureForm.reason"></div><div class="col-md-6"><input class="form-control" maxlength="500" placeholder="Referencia del documento de sustento (opcional)" [(ngModel)]="procedureForm.documentReference"></div><div class="col-md-4"><input class="form-control" placeholder="Responsable" [(ngModel)]="procedureForm.responsibleUser"></div><div class="col-md-2"><button class="btn btn-primary w-100" (click)="createProcedure()">Registrar</button></div></div>
<div class="table-responsive mt-3"><table class="table"><thead><tr><th>Fecha</th><th>Estudiante</th><th>Trámite</th><th>Destino</th><th>Estado</th><th>Acción</th></tr></thead><tbody><tr *ngFor="let p of procedures"><td>{{p.requestedAt}}</td><td>{{p.student}}</td><td>{{p.type==='TRANSFER'?'Traslado':'Retiro'}}</td><td>{{p.destinationInstitution||'—'}}</td><td>{{p.status}}</td><td><button class="btn btn-sm btn-outline-primary" *ngIf="nextProcedureStatus(p.status)" (click)="advanceProcedure(p)">{{nextProcedureStatus(p.status)}}</button></td></tr></tbody></table></div></section>

<section class="panel mb-3"><h3>Seguimiento de convivencia escolar</h3><p class="text-muted">Registro confidencial de hechos y acciones de seguimiento; no es un sistema de sanciones ni reemplaza los protocolos vigentes del MINEDU.</p><div class="row g-2"><div class="col-md-4"><label class="form-label">Estudiantes involucrados</label><select class="form-select" multiple size="4" [(ngModel)]="incidentForm.studentIds"><option *ngFor="let s of students" [ngValue]="s.id">{{s.apellidos}}, {{s.nombres}} · {{s.grado}} {{s.seccion}}</option></select></div><div class="col-md-8"><div class="row g-2"><div class="col-md-6"><input class="form-control" type="datetime-local" [(ngModel)]="incidentForm.occurredAt"></div><div class="col-md-6"><input class="form-control" maxlength="200" placeholder="Lugar" [(ngModel)]="incidentForm.place"></div><div class="col-12"><textarea class="form-control" maxlength="4000" rows="3" placeholder="Descripción objetiva" [(ngModel)]="incidentForm.description"></textarea></div><div class="col-md-6"><textarea class="form-control" maxlength="4000" rows="2" placeholder="Acciones realizadas" [(ngModel)]="incidentForm.actionsTaken"></textarea></div><div class="col-md-6"><textarea class="form-control" maxlength="4000" rows="2" placeholder="Seguimiento" [(ngModel)]="incidentForm.followUp"></textarea></div><div class="col-md-8"><input class="form-control" placeholder="Responsable del seguimiento" [(ngModel)]="incidentForm.responsibleUser"></div><div class="col-md-4"><button class="btn btn-primary w-100" (click)="createIncident()">Registrar caso</button></div></div></div></div>
<div class="table-responsive mt-3"><table class="table"><thead><tr><th>Fecha</th><th>Lugar</th><th>Descripción</th><th>Estudiantes</th><th>Estado / acciones</th><th>Seguimiento</th></tr></thead><tbody><tr *ngFor="let i of incidents"><td>{{i.occurredAt|date:'short'}}</td><td>{{i.place}}</td><td>{{i.description}}</td><td>{{studentNames(i.studentIds)}}</td><td><select class="form-select form-select-sm mb-1" [(ngModel)]="i.status"><option value="OPEN">Abierto</option><option value="IN_PROGRESS">En seguimiento</option><option value="REFERRED">Derivado</option><option value="CLOSED">Cerrado</option></select><textarea class="form-control form-control-sm" maxlength="4000" [(ngModel)]="i.actionsTaken" placeholder="Acciones"></textarea></td><td><textarea class="form-control form-control-sm mb-1" maxlength="4000" [(ngModel)]="i.followUp" placeholder="Seguimiento"></textarea><button class="btn btn-sm btn-outline-primary" (click)="saveIncident(i)">Guardar · v{{i.version}}</button></td></tr></tbody></table></div></section>

<section *ngIf="auth.role==='ADMINISTRADOR'" class="panel"><h3>Configuración institucional</h3><div class="row g-2"><div class="col-md-6"><input class="form-control" placeholder="Nombre institucional" [(ngModel)]="config.institutionName"></div><div class="col-md-6"><input class="form-control" placeholder="Dirección" [(ngModel)]="config.address"></div><div class="col-md-4"><input class="form-control" placeholder="Teléfono" [(ngModel)]="config.phone"></div><div class="col-md-4"><input class="form-control" placeholder="Correo" [(ngModel)]="config.email"></div><div class="col-md-4"><input class="form-control" placeholder="RUC" [(ngModel)]="config.ruc"></div><div class="col-md-6"><label class="form-label">Umbral de inasistencias consecutivas</label><input class="form-control" type="number" min="1" max="20" [(ngModel)]="config.consecutiveAbsenceThreshold"></div><div class="col-md-6 d-flex align-items-end"><button class="btn btn-primary" (click)="saveConfig()">Guardar configuración</button></div></div></section>`,
  styles:[`.document-data{white-space:pre-wrap;overflow-wrap:anywhere;max-height:360px;overflow:auto}@media print{body *{visibility:hidden}.document-print,.document-print *{visibility:visible}.document-print{position:absolute;left:0;top:0;width:100%;border:0}.no-print{display:none!important}}`]
})
export class InstitutionalManagementComponent implements OnInit {
  private api=inject(InstitutionalApiService);
  auth=inject(AuthService);
  students:any[]=[];documents:any[]=[];procedures:any[]=[];incidents:any[]=[];
  issued:any=null;documentPayload:any=null;message='';error=false;
  documentTypes=[{value:'ENROLLMENT',label:'Constancia informativa de matrícula'},{value:'STUDIES',label:'Constancia informativa de estudios'},{value:'ENROLLMENT_FORM',label:'Ficha de matrícula'},{value:'GRADES',label:'Reporte de notas'},{value:'ACADEMIC_HISTORY',label:'Historial académico'},{value:'ATTENDANCE',label:'Reporte de asistencia'},{value:'ACCOUNT',label:'Estado de cuenta'}];
  documentForm:any={studentId:null,type:'ENROLLMENT'};
  procedureForm:any={studentId:null,type:'TRANSFER',requestedAt:this.today(),reason:'',destinationInstitution:'',responsibleUser:'',documentReference:''};
  incidentForm:any={occurredAt:this.currentDateTime(),place:'',description:'',responsibleUser:'',actionsTaken:'',followUp:'',studentIds:[]};
  config:any={institutionName:'',address:'',phone:'',email:'',ruc:'',consecutiveAbsenceThreshold:3};
  get canManage(){return this.auth.role==='ADMINISTRADOR'||this.auth.role==='SECRETARIA';}

  ngOnInit(){
    this.api.students().subscribe({next:x=>this.students=x,error:e=>this.fail(e,'No se pudo cargar el padrón de estudiantes.')});
    this.api.incidents().subscribe({next:x=>this.incidents=x,error:e=>this.fail(e,'No se pudieron cargar los casos de convivencia.')});
    if(this.canManage){
      this.loadDocuments();this.loadProcedures();
      if(this.auth.role==='ADMINISTRADOR')this.api.institution().subscribe({next:x=>this.config=x,error:e=>this.fail(e,'No se pudo cargar la configuración institucional.')});
    }
  }
  loadDocuments(){this.api.documents().subscribe({next:x=>this.documents=x,error:e=>this.fail(e,'No se pudieron cargar los documentos.')});}
  loadProcedures(){this.api.procedures().subscribe({next:x=>this.procedures=x,error:e=>this.fail(e,'No se pudieron cargar los trámites.')});}
  issue(){
    this.api.issueDocument(Number(this.documentForm.studentId),this.documentForm.type).subscribe({next:x=>{
      this.showDocument(x);this.message='Documento informativo emitido.';this.error=false;this.loadDocuments();
    },error:e=>this.fail(e,'No se pudo emitir el documento.')});
  }
  showDocument(document:any){this.issued=document;try{this.documentPayload=JSON.parse(document.payload);}catch(e){this.fail(e,'El contenido del documento no se pudo interpretar.');}}
  documentLabel(type:string){return this.documentTypes.find(x=>x.value===type)?.label||type;}
  verificationUrl(code:string){return this.api.verificationUrl(code);}
  print(){window.print();}
  createProcedure(){
    const request={...this.procedureForm,studentId:Number(this.procedureForm.studentId),responsibleUser:this.procedureForm.responsibleUser||this.auth.session?.username};
    this.api.createProcedure(request).subscribe({next:()=>{this.message='Trámite registrado.';this.error=false;this.loadProcedures();},error:e=>this.fail(e,'No se pudo registrar el trámite.')});
  }
  nextProcedureStatus(status:string){return ({REQUESTED:'IN_REVIEW',IN_REVIEW:'APPROVED',APPROVED:'COMPLETED'} as Record<string,string>)[status]||'';}
  advanceProcedure(item:any){
    const status=this.nextProcedureStatus(item.status);if(!status)return;
    this.api.updateProcedure(item.id,{status}).subscribe({next:()=>{this.message='Estado del trámite actualizado.';this.error=false;this.loadProcedures();},error:e=>this.fail(e,'No se pudo actualizar el trámite.')});
  }
  createIncident(){
    const request={...this.incidentForm,responsibleUser:this.incidentForm.responsibleUser||this.auth.session?.username};
    this.api.createIncident(request).subscribe({next:()=>{this.message='Caso de seguimiento registrado.';this.error=false;this.incidentForm={...this.incidentForm,place:'',description:'',actionsTaken:'',followUp:'',studentIds:[]};this.loadIncidents();},error:e=>this.fail(e,'No se pudo registrar el caso.')});
  }
  saveIncident(item:any){
    this.api.updateIncident(item.id,{version:item.version,status:item.status,actionsTaken:item.actionsTaken,followUp:item.followUp}).subscribe({next:()=>{this.message='Seguimiento actualizado.';this.error=false;this.loadIncidents();},error:e=>this.fail(e,'El caso pudo cambiar; actualice la vista e intente nuevamente.')});
  }
  loadIncidents(){this.api.incidents().subscribe({next:x=>this.incidents=x,error:e=>this.fail(e,'No se pudieron actualizar los casos.')});}
  studentNames(ids:number[]){return (ids||[]).map(id=>{const s=this.students.find(x=>x.id===id);return s?`${s.nombres} ${s.apellidos}`:`Estudiante ${id}`;}).join(', ');}
  saveConfig(){this.api.updateInstitution(this.config).subscribe({next:x=>{this.config=x;this.message='Configuración institucional guardada.';this.error=false;},error:e=>this.fail(e,'No se pudo guardar la configuración.')});}
  private fail(e:any,fallback:string){this.error=true;this.message=e?.error?.message||fallback;}
  private today(){return new Intl.DateTimeFormat('en-CA',{timeZone:'America/Lima',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());}
  private currentDateTime(){const d=new Date();return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}T${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`;}
}
