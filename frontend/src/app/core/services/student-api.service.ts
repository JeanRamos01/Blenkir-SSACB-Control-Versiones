import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class StudentApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  students(){return this.http.get<any[]>(`${this.base}/students`);}
  addStudent(x:any){return this.http.post(`${this.base}/students`,x);}
  updateStudent(id:number,x:any){return this.http.put<any>(`${this.base}/students/${id}`,x);}
  studentStatus(id:number,active:boolean,version:number){return this.http.patch<any>(`${this.base}/students/${id}/status`,{}, {params:{active,version}});}
  academicHistory(id:number){return this.http.get<any>(`${this.base}/students/${id}/history`);}
  pagedStudents(page=0,size=20,q='',active?:boolean){
    let p=new HttpParams().set('page',page).set('size',size);
    if(q)p=p.set('q',q);if(active!==undefined)p=p.set('active',active);
    return this.http.get<any>(`${this.base}/students/page`,{params:p});
  }
  studentSummary(){return this.http.get<any>(`${this.base}/student/me/summary`);}
  grades(courseId?:number){let p=new HttpParams();if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/grades`,{params:p});}
  attendance(courseId?:number){let p=new HttpParams();if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/attendance`,{params:p});}
  competencyResults(){return this.http.get<any[]>(`${this.base}/competencies/results`);}
}
