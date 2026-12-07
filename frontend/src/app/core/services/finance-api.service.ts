import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class FinanceApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  students(){return this.http.get<any[]>(`${this.base}/students`);}
  concepts(){return this.http.get<any[]>(`${this.base}/finance/concepts`);}
  createConcept(x:any){return this.http.post<any>(`${this.base}/finance/concepts`,x);}
  charges(){return this.http.get<any[]>(`${this.base}/finance/charges`);}
  createCharge(x:any){return this.http.post<any>(`${this.base}/finance/charges`,x);}
  payments(){return this.http.get<any[]>(`${this.base}/finance/payments`);}
  recordPayment(x:any,idempotencyKey:string){return this.http.post<any>(`${this.base}/finance/payments`,x,{headers:{'Idempotency-Key':idempotencyKey}});}
  reversePayment(id:number,reason:string){return this.http.post<any>(`${this.base}/finance/payments/${id}/reverse`,{reason});}
  cash(){return this.http.get<any>(`${this.base}/finance/cash`);}
  manualCash(x:any){return this.http.post<any>(`${this.base}/finance/cash`,x);}
}
