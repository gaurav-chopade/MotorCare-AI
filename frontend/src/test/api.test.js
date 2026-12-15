import {describe,it,expect,vi} from 'vitest';
import {subscribeTelemetry} from '../services/api';

describe('authenticated telemetry SSE reader',()=>{
 it('parses telemetry, new alert and alert-status events',async()=>{
  const controller=new AbortController();const seen=[];
  const payload=['event: telemetry','data: {"id":7,"motorId":3}','','event: alert','data: {"id":9,"severity":"CRITICAL"}','','event: alert-status','data: {"id":9,"status":"ACKNOWLEDGED"}','',''].join('\r\n');
  let sent=false;globalThis.fetch=vi.fn(async()=>({ok:true,status:200,body:{getReader:()=>({read:async()=>{if(sent)return {done:true};sent=true;return {done:false,value:new TextEncoder().encode(payload)}}})}}));
  await subscribeTelemetry((event,data)=>{seen.push([event,data]);if(seen.length===3)controller.abort()},()=>{},controller.signal);
  expect(seen).toHaveLength(3);expect(seen[0][0]).toBe('telemetry');expect(seen[1][1].severity).toBe('CRITICAL');expect(seen[2][0]).toBe('alert-status');
 });
 it('stops reconnecting when the saved bearer token is no longer authorized',async()=>{
  const controller=new AbortController(),statuses=[];globalThis.fetch=vi.fn(async()=>({ok:false,status:401,body:null}));
  await subscribeTelemetry(()=>{},status=>statuses.push(status),controller.signal);
  expect(globalThis.fetch).toHaveBeenCalledTimes(1);expect(statuses).toContain('unauthorized');
 });
});
