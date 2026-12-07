import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class CalendarApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  years(){return this.http.get<any[]>(`${this.base}/calendar/years`);}
  calendar(academicYearId?:number,start?:string,end?:string){let p=new HttpParams();if(academicYearId)p=p.set('academicYearId',academicYearId);if(start)p=p.set('start',start);if(end)p=p.set('end',end);return this.http.get<any[]>(`${this.base}/calendar`,{params:p});}
  createCalendarEvent(x:any){return this.http.post<any>(`${this.base}/calendar`,x);}
  updateCalendarEvent(id:number,x:any){return this.http.put<any>(`${this.base}/calendar/${id}`,x);}
  deleteCalendarEvent(id:number){return this.http.delete(`${this.base}/calendar/${id}`);}
}
