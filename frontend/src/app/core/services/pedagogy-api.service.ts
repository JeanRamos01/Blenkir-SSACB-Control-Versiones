import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class PedagogyApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api/pedagogy`;

  private params(filters:any):HttpParams{
    let params=new HttpParams();
    Object.keys(filters).forEach(key=>{
      const value=filters[key];
      if(value!==null&&value!==undefined&&value!=='')params=params.set(key,value);
    });
    return params;
  }

  plans(filters:any={}){return this.http.get<any[]>(`${this.base}/plans`,{params:this.params(filters)});}
  createPlan(value:any){return this.http.post<any>(`${this.base}/plans`,value);}
  updatePlan(id:number,value:any){return this.http.put<any>(`${this.base}/plans/${id}`,value);}
  instruments(filters:any={}){return this.http.get<any[]>(`${this.base}/instruments`,{params:this.params(filters)});}
  createInstrument(value:any){return this.http.post<any>(`${this.base}/instruments`,value);}
  updateInstrument(id:number,value:any){return this.http.put<any>(`${this.base}/instruments/${id}`,value);}
  followUps(filters:any={}){return this.http.get<any[]>(`${this.base}/follow-ups`,{params:this.params(filters)});}
  createFollowUp(value:any){return this.http.post<any>(`${this.base}/follow-ups`,value);}
  updateFollowUp(id:number,value:any){return this.http.put<any>(`${this.base}/follow-ups/${id}`,value);}
}
