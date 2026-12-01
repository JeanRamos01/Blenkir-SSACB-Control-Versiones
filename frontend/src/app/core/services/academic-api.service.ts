import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class AcademicApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  courses(){return this.http.get<any[]>(`${this.base}/courses`);}
  courseStudents(id:number){return this.http.get<any[]>(`${this.base}/courses/${id}/students`);}
  evaluations(courseId?:number){let p=new HttpParams();if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/evaluations`,{params:p});}
  addEvaluation(x:any){return this.http.post(`${this.base}/academic/evaluations`,x);}
  grades(courseId?:number){let p=new HttpParams();if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/grades`,{params:p});}
  saveGrade(x:any){return this.http.post(`${this.base}/academic/grades`,x);}
  attendance(courseId?:number){let p=new HttpParams();if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/attendance`,{params:p});}
  saveAttendance(x:any){return this.http.post(`${this.base}/academic/attendance`,x);}
  saveBulkAttendance(x:any){return this.http.post<any[]>(`${this.base}/academic/attendance/bulk`,x);}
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
  academicAlerts(){return this.http.get<any[]>(`${this.base}/academic/alerts`);}
  updateAcademicAlertStatus(id:number,estado:string){return this.http.patch<any>(`${this.base}/academic/alerts/${id}/status`,{estado});}
}
