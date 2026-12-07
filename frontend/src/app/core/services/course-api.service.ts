import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class CourseApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  teachers(){return this.http.get<any[]>(`${this.base}/teachers`);}
  students(){return this.http.get<any[]>(`${this.base}/students`);}
  curriculum(){return this.http.get<any[]>(`${this.base}/curriculum`);}
  curriculumLoad(yearId?:number){let p=new HttpParams();if(yearId)p=p.set('yearId',yearId);return this.http.get<any>(`${this.base}/curriculum/load`,{params:p});}
  courses(){return this.http.get<any[]>(`${this.base}/courses`);}
  addCourse(x:any){return this.http.post(`${this.base}/courses`,x);}
  updateCourse(id:number,x:any){return this.http.put<any>(`${this.base}/courses/${id}`,x);}
  courseStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/courses/${id}/status`,{}, {params:{active}});}
  courseStudents(id:number){return this.http.get<any[]>(`${this.base}/courses/${id}/students`);}
  pagedCourses(page=0,size=20,q='',active?:boolean){
    let p=new HttpParams().set('page',page).set('size',size);
    if(q)p=p.set('q',q);if(active!==undefined)p=p.set('active',active);
    return this.http.get<any>(`${this.base}/courses/page`,{params:p});
  }
  academicYears(){return this.http.get<any[]>(`${this.base}/academic-periods/years`);}
  academicPeriods(yearId:number){return this.http.get<any[]>(`${this.base}/academic-periods/years/${yearId}`);}
  assignTeacher(cursoId:number,docenteId:number|null,weeklyHours?:number|null,tutor?:boolean){return this.http.put<any>(`${this.base}/curriculum/assignment`,{cursoId,docenteId,weeklyHours,tutor});}
  enrollmentList(){return this.http.get<any[]>(`${this.base}/enrollments`);}
  registerEnrollment(studentId:number,courseId:number){return this.http.post<any>(`${this.base}/enrollments`,{},{params:{studentId,courseId}});}
  enrollmentStatus(id:number,active:boolean,version:number){return this.http.patch<any>(`${this.base}/enrollments/${id}/status`,{},{params:{active,version}});}
  pagedEnrollments(page=0,size=20,active?:boolean){
    let p=new HttpParams().set('page',page).set('size',size);
    if(active!==undefined)p=p.set('active',active);
    return this.http.get<any>(`${this.base}/enrollments/page`,{params:p});
  }
  schedules(){return this.http.get<any[]>(`${this.base}/schedules`);}
  addSchedule(x:any){return this.http.post<any>(`${this.base}/schedules`,x);}
  updateSchedule(id:number,x:any){return this.http.put<any>(`${this.base}/schedules/${id}`,x);}
  deleteSchedule(id:number){return this.http.delete(`${this.base}/schedules/${id}`);}
}
