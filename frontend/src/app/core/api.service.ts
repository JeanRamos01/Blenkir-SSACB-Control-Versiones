import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../environments/environment';
@Injectable({providedIn:'root'})
export class ApiService{
  private http=inject(HttpClient); private base=`${environment.apiBaseUrl}/api`;
  dashboard(filters:any={}){
  let p=new HttpParams();
  Object.keys(filters).forEach(key=>{const value=filters[key];if(value!==null&&value!==undefined&&value!=='')p=p.set(key,value);});
  return this.http.get<any>(`${this.base}/dashboard`,{params:p});
}
  students(){return this.http.get<any[]>(`${this.base}/students`);}
  addStudent(x:any){return this.http.post(`${this.base}/students`,x);}
  updateStudent(id:number,x:any){return this.http.put<any>(`${this.base}/students/${id}`,x);}
  studentStatus(id:number,active:boolean,version:number){return this.http.patch<any>(`${this.base}/students/${id}/status`,{}, {params:{active,version}});}
  teachers(){return this.http.get<any[]>(`${this.base}/teachers`);}
  addTeacher(x:any){return this.http.post(`${this.base}/teachers`,x);}
  updateTeacher(id:number,x:any){return this.http.put<any>(`${this.base}/teachers/${id}`,x);}
  teacherStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/teachers/${id}/status`,{}, {params:{active}});}
  courses(){return this.http.get<any[]>(`${this.base}/courses`);}
  addCourse(x:any){return this.http.post(`${this.base}/courses`,x);}
  updateCourse(id:number,x:any){return this.http.put<any>(`${this.base}/courses/${id}`,x);}
  courseStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/courses/${id}/status`,{}, {params:{active}});}
  courseStudents(id:number){return this.http.get<any[]>(`${this.base}/courses/${id}/students`);}
  enroll(courseId:number,studentId:number){return this.http.post(`${this.base}/courses/${courseId}/enroll/${studentId}`,{});}
  evaluations(courseId?:number){let p=new HttpParams(); if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/evaluations`,{params:p});}
  addEvaluation(x:any){return this.http.post(`${this.base}/academic/evaluations`,x);}
  grades(courseId?:number){let p=new HttpParams(); if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/grades`,{params:p});}
  saveGrade(x:any){return this.http.post(`${this.base}/academic/grades`,x);}
  attendance(courseId?:number){let p=new HttpParams(); if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/attendance`,{params:p});}
  saveAttendance(x:any){return this.http.post(`${this.base}/academic/attendance`,x);}
  guardians(){return this.http.get<any[]>(`${this.base}/guardians`);}
  addGuardian(x:any){return this.http.post(`${this.base}/guardians`,x);}
  updateGuardian(id:number,x:any){return this.http.put<any>(`${this.base}/guardians/${id}`,x);}
  guardianStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/guardians/${id}/status`,{}, {params:{active}});}
  linkGuardian(guardianId:number,studentId:number,parentesco:string){return this.http.post(`${this.base}/guardians/${guardianId}/link/${studentId}`,{}, {params:{parentesco}});}
  myChildren(){return this.http.get<any[]>(`${this.base}/guardians/me/children`);}
  childSummary(dni:string){return this.http.get<any>(`${this.base}/guardians/me/children/dni/${dni}/summary`);}
  studentSummary(){return this.http.get<any>(`${this.base}/student/me/summary`);}
  enrollmentList(){return this.http.get<any[]>(`${this.base}/enrollments`);}
  registerEnrollment(studentId:number,courseId:number){return this.http.post<any>(`${this.base}/enrollments`,{},{params:{studentId,courseId}});}
  enrollmentStatus(id:number,active:boolean,version:number){return this.http.patch<any>(`${this.base}/enrollments/${id}/status`,{},{params:{active,version}});}
  curriculum(){return this.http.get<any[]>(`${this.base}/curriculum`);}
  assignTeacher(cursoId:number,docenteId:number|null){return this.http.put<any>(`${this.base}/curriculum/assignment`,{cursoId,docenteId});}
  schedules(){return this.http.get<any[]>(`${this.base}/schedules`);}
  addSchedule(x:any){return this.http.post<any>(`${this.base}/schedules`,x);}
  updateSchedule(id:number,x:any){return this.http.put<any>(`${this.base}/schedules/${id}`,x);}
  deleteSchedule(id:number){return this.http.delete(`${this.base}/schedules/${id}`);}
  staff(){return this.http.get<any[]>(`${this.base}/staff`);}
  saveStaff(x:any){return x.id?this.http.put<any>(`${this.base}/staff/${x.id}`,x):this.http.post<any>(`${this.base}/staff`,x);}
  staffStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/staff/${id}/status`,{}, {params:{active}});}
  secretariatUsers(){return this.http.get<any[]>(`${this.base}/secretariat-users`);}
  createSecretariatUser(x:any){return this.http.post<any>(`${this.base}/secretariat-users`,x);}
  secretariatStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/secretariat-users/${id}/status`,{},{params:{active}});}
  concepts(){return this.http.get<any[]>(`${this.base}/finance/concepts`);}
  createConcept(x:any){return this.http.post<any>(`${this.base}/finance/concepts`,x);}
  updateConcept(id:number,x:any){return this.http.put<any>(`${this.base}/finance/concepts/${id}`,x);}
  conceptStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/finance/concepts/${id}/status`,{}, {params:{active}});}
  charges(){return this.http.get<any[]>(`${this.base}/finance/charges`);}
  createCharge(x:any){return this.http.post<any>(`${this.base}/finance/charges`,x);}
  payments(){return this.http.get<any[]>(`${this.base}/finance/payments`);}
  recordPayment(x:any,idempotencyKey:string){return this.http.post<any>(`${this.base}/finance/payments`,x,{headers:{'Idempotency-Key':idempotencyKey}});}
  cash(){return this.http.get<any>(`${this.base}/finance/cash`);}
  manualCash(x:any){return this.http.post<any>(`${this.base}/finance/cash`,x);}
  notifications(){return this.http.get<any[]>(`${this.base}/notifications`);}
  postNotification(x:any){return this.http.post<any>(`${this.base}/notifications`,x);}
  updateNotification(id:number,x:any){return this.http.put<any>(`${this.base}/notifications/${id}`,x);}
  deleteNotification(id:number){return this.http.delete(`${this.base}/notifications/${id}`);}
  audit(){return this.http.get<any[]>(`${this.base}/audit`);}
  academicAlerts(){return this.http.get<any[]>(`${this.base}/academic/alerts`);}
  updateAcademicAlertStatus(id:number,estado:string){return this.http.patch<any>(`${this.base}/academic/alerts/${id}/status`,{estado});}
  adminUsers(q=''){let p=new HttpParams();if(q.trim())p=p.set('q',q.trim());return this.http.get<any[]>(`${this.base}/admin/users`,{params:p});}
  resetUserPassword(id:number,password:string){return this.http.patch<any>(`${this.base}/admin/users/${id}/password`,{password});}
  competencies(){return this.http.get<any[]>(`${this.base}/competencies`);}
  createCompetency(x:any){return this.http.post<any>(`${this.base}/competencies`,x);}
  competencyResults(){return this.http.get<any[]>(`${this.base}/competencies/results`);}
  saveCompetencyResult(x:any){return this.http.post<any>(`${this.base}/competencies/results`,x);}
  academicYears(){return this.http.get<any[]>(`${this.base}/academic-periods/years`);}
  createAcademicYear(x:any){return this.http.post<any>(`${this.base}/academic-periods/years`,x);}
  academicPeriods(yearId:number){return this.http.get<any[]>(`${this.base}/academic-periods/years/${yearId}`);}
  configureAcademicPeriod(id:number,x:any){return this.http.put<any>(`${this.base}/academic-periods/${id}`,x);}
  openAcademicPeriod(id:number){return this.http.post<any>(`${this.base}/academic-periods/${id}/open`,{});}
  closeAcademicPeriod(id:number,reason:string){return this.http.post<any>(`${this.base}/academic-periods/${id}/close`,{reason});}
  pendingCorrections(page=0,size=20){return this.http.get<any>(`${this.base}/academic/corrections/pending?page=${page}&size=${size}`);}
  myCorrections(page=0,size=20){return this.http.get<any>(`${this.base}/academic/corrections/mine?page=${page}&size=${size}`);}
  approveCorrection(id:number,response?:string){return this.http.post<any>(`${this.base}/academic/corrections/${id}/approve`,{response});}
  rejectCorrection(id:number,response?:string){return this.http.post<any>(`${this.base}/academic/corrections/${id}/reject`,{response});}
  requestNumericCorrection(gradeId:number,proposedValue:string,reason:string){return this.http.post<any>(`${this.base}/academic/corrections/numeric`,{gradeId,proposedValue,reason});}
  requestCompetencyCorrection(resultId:number,proposedValue:string,reason:string){return this.http.post<any>(`${this.base}/academic/corrections/competency`,{resultId,proposedValue,reason});}
  saveBulkAttendance(x:any){return this.http.post<any[]>(`${this.base}/academic/attendance/bulk`,x);}
  calendar(start?:string,end?:string){
    let p=new HttpParams();if(start)p=p.set('start',start);if(end)p=p.set('end',end);
    return this.http.get<any[]>(`${this.base}/calendar`,{params:p});
  }
  createCalendarEvent(x:any){return this.http.post<any>(`${this.base}/calendar`,x);}
  updateCalendarEvent(id:number,x:any){return this.http.put<any>(`${this.base}/calendar/${id}`,x);}
  deleteCalendarEvent(id:number){return this.http.delete(`${this.base}/calendar/${id}`);}
  reversePayment(id:number,reason:string){return this.http.post<any>(`${this.base}/finance/payments/${id}/reverse`,{reason});}
  pagedStudents(page=0,size=20,q='',active?:boolean){
    let p=new HttpParams().set('page',page).set('size',size);
    if(q)p=p.set('q',q);if(active!==undefined)p=p.set('active',active);
    return this.http.get<any>(`${this.base}/students/page`,{params:p});
  }
  pagedCourses(page=0,size=20,q='',active?:boolean){
    let p=new HttpParams().set('page',page).set('size',size);
    if(q)p=p.set('q',q);if(active!==undefined)p=p.set('active',active);
    return this.http.get<any>(`${this.base}/courses/page`,{params:p});
  }
  pagedEnrollments(page=0,size=20,active?:boolean){
    let p=new HttpParams().set('page',page).set('size',size);
    if(active!==undefined)p=p.set('active',active);
    return this.http.get<any>(`${this.base}/enrollments/page`,{params:p});
  }
  revokeGuardianLink(guardianId:number,studentId:number){return this.http.patch(`${this.base}/guardians/${guardianId}/link/${studentId}/revoke`,{});}
  pagedAudit(page=0,size=20,usuario='',entidad='',desde='',hasta=''){
    let p=new HttpParams().set('page',page).set('size',size);
    if(usuario)p=p.set('usuario',usuario);if(entidad)p=p.set('entidad',entidad);
    if(desde)p=p.set('desde',desde);if(hasta)p=p.set('hasta',hasta);
    return this.http.get<any>(`${this.base}/audit/page`,{params:p});
  }
}
