import axios from 'axios';
const api=axios.create({baseURL:import.meta.env.VITE_API_BASE_URL||'http://localhost:8080/api',timeout:120000});
api.interceptors.request.use(config=>{const token=localStorage.getItem('motorcare_token');if(token)config.headers.Authorization=`Bearer ${token}`;return config;});
export const login=async(data)=>{const r=(await api.post('/auth/login',data)).data;localStorage.setItem('motorcare_token',r.token);return r;};
export const register=async(data)=>{const r=(await api.post('/auth/register',data)).data;localStorage.setItem('motorcare_token',r.token);return r;};
export const getMe=async()=> (await api.get('/auth/me')).data;
export const logout=()=>localStorage.removeItem('motorcare_token');
export const getHealth=async()=> (await api.get('/health')).data;
export const getMotors=async(params)=> (await api.get('/motors',{params})).data;
export const saveMotor=async(data)=> (await api.post('/motors',data)).data;
export const updateMotor=async(id,data)=> (await api.put(`/motors/${id}`,data)).data;
export const deleteMotor=async(id)=>api.delete(`/motors/${id}`);
export const getDashboard=async()=> (await api.get('/dashboard')).data;
export const analyzeCsv=async(file,motorId)=>{const fd=new FormData();fd.append('file',file);if(motorId)fd.append('motorId',motorId);return (await api.post('/predictions/analyze',fd)).data;};
export const getAnalyses=async(params)=> (await api.get('/analyses',{params})).data;
export const getAnalysisAnalytics=async()=> (await api.get('/analyses/analytics')).data;
export const getMaintenance=async(params)=> (await api.get('/maintenance',{params})).data;
export const getMotorMaintenance=async(motorId)=> (await api.get(`/maintenance/motors/${motorId}`)).data;
export const createMaintenance=async(data)=> (await api.post('/maintenance',data)).data;
export const updateTaskStatus=async(id,status)=> (await api.patch(`/maintenance/${id}/status`,{status})).data;
export const deleteTask=async(id)=>api.delete(`/maintenance/${id}`);

export const trainCwru=async(files,labels)=>{const fd=new FormData();files.forEach(f=>fd.append('files',f));fd.append('labels',JSON.stringify(labels.split(',').map(x=>x.trim()).filter(Boolean)));return (await api.post('/ml/cwru/train',fd)).data;};
export const predictCwru=async(file)=>{const fd=new FormData();fd.append('file',file);return (await api.post('/ml/cwru/predict',fd)).data;};

export const changePassword=async(data)=> (await api.post('/auth/change-password',data)).data;
export const downloadAnalysesCsv=async()=>{const r=await api.get('/analyses/export.csv',{responseType:'blob'});const u=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=u;a.download='motorcare-analyses.csv';a.click();URL.revokeObjectURL(u);};
export const downloadMaintenanceCsv=async()=>{const r=await api.get('/maintenance/export.csv',{responseType:'blob'});const u=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=u;a.download='motorcare-maintenance.csv';a.click();URL.revokeObjectURL(u);};

export const downloadAnalysisPdf=async(id)=>{const r=await api.get(`/reports/analysis/${id}.pdf`,{responseType:'blob'});const u=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=u;a.download=`motorcare-analysis-${id}.pdf`;a.click();URL.revokeObjectURL(u);};
export const downloadMaintenancePdf=async()=>{const r=await api.get('/reports/maintenance.pdf',{responseType:'blob'});const u=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=u;a.download='motorcare-maintenance.pdf';a.click();URL.revokeObjectURL(u);};
export const getAuditEvents=async(params)=> (await api.get('/admin/audit-events',{params})).data;

export const getNotifications=async()=> (await api.get('/notifications')).data;
export const getNotificationPreferences=async()=> (await api.get('/notification-preferences')).data;
export const saveNotificationPreferences=async(data)=> (await api.put('/notification-preferences',data)).data;
export const markNotificationRead=async(id)=>api.patch(`/notifications/${id}/read`);
export const markAllNotificationsRead=async()=>api.patch('/notifications/read-all');
export const getUnreadNotificationCount=async()=> (await api.get('/notifications/unread-count')).data;

export const requestPasswordReset=async(email)=> (await api.post('/auth/forgot-password',{email})).data;
export const confirmPasswordReset=async(data)=> (await api.post('/auth/reset-password',data)).data;

// Phase 10 local synthetic telemetry simulator (not a physical sensor connection).
export const getLiveReadings=async(limit=60)=> (await api.get('/ml/simulator/readings',{params:{limit}})).data;
export const stepLiveSimulator=async(motorId='DEMO-MOTOR-01',faultMode='normal')=> (await api.post('/ml/simulator/step',null,{params:{motor_id:motorId,fault_mode:faultMode}})).data;
export const resetLiveSimulator=async()=> (await api.post('/ml/simulator/reset')).data;

// Phase 13: rule-based health screening and persistent alert workflow.
export const getMotorHealthSummary=async(params)=> (await api.get('/telemetry/health-summary',{params})).data;
export const getMotorHealthSummaryPage=async(params)=> (await api.get('/telemetry/health-summary/page',{params})).data;
export const getMotorTelemetry=async(motorId,limit=250)=> (await api.get(`/telemetry/motors/${motorId}`,{params:{limit}})).data;
export const getMotorAlerts=async(params)=> (await api.get('/motor-alerts',{params})).data;
export const searchWorkspace=async(params,signal)=> (await api.get('/search',{params,signal})).data;
export const acknowledgeMotorAlert=async(id)=>api.patch(`/motor-alerts/${id}/acknowledge`);

// Phase 14: historical telemetry trend screening and maintenance suggestions.
export const getPredictiveInsights=async()=> (await api.get('/telemetry/predictive-insights')).data;
export const createMaintenanceSuggestion=async(motorId)=> (await api.post(`/telemetry/motors/${motorId}/maintenance-suggestion`)).data;

export const trainRul=async(file)=>{const fd=new FormData();fd.append("file",file);return (await api.post("/ml/rul/train",fd)).data;};

// Phase 15: supervised RUL research predictions (requires a separately trained run-to-failure model).
export const predictRul=async(file)=>{const fd=new FormData();fd.append("file",file);return (await api.post("/ml/rul/predict",fd)).data;};

// Phase 17: Java model registry and model-management workflows.
export const getModelVersions=async()=> (await api.get('/ml/models')).data;
export const trainOperationalModel=async(file)=>{const fd=new FormData();fd.append('file',file);return (await api.post('/ml/train',fd)).data;};
export const downloadFleetHealthCsv=async()=>{const r=await api.get('/reports/fleet.csv',{responseType:'blob'});const u=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=u;a.download='motorcare-fleet-health.csv';a.click();URL.revokeObjectURL(u);};

export const downloadFleetDiagnosticsPdf=async()=>{const r=await api.get('/reports/fleet-diagnostics.pdf',{responseType:'blob'});const u=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=u;a.download='motorcare-fleet-diagnostics-rul.pdf';a.click();URL.revokeObjectURL(u);};
export const submitMotorModelSignals=async(motorId,signals)=>api.post(`/telemetry/motors/${motorId}/model-signals`,signals);
export const getMotorModelSignals=async(motorId)=> (await api.get(`/telemetry/motors/${motorId}/model-signals`)).data;
/** Authenticated SSE reader. Fetch is used instead of EventSource because EventSource cannot set a Bearer header. */
export async function subscribeTelemetry(onEvent,onStatus,signal){
 let retry=1000;const cursor={telemetry:-1,alert:-1};
 while(!signal.aborted){
  try{
   onStatus?.('connecting');
   const token=localStorage.getItem('motorcare_token');
   const base=import.meta.env.VITE_API_BASE_URL||'http://localhost:8080/api';const response=await fetch(`${base}/telemetry/stream?lastTelemetryId=${cursor.telemetry}&lastAlertId=${cursor.alert}`,{headers:{Accept:'text/event-stream',...(token?{Authorization:`Bearer ${token}`}:{})},signal});
   if(response.status===401||response.status===403){onStatus?.('unauthorized');return}
   if(!response.ok||!response.body)throw new Error(`SSE connection failed (${response.status})`);
   onStatus?.('connected');retry=1000;
   const reader=response.body.getReader(),decoder=new TextDecoder();let buffer='';
   while(!signal.aborted){const {value,done}=await reader.read();if(done)break;buffer=(buffer+decoder.decode(value,{stream:true})).replaceAll('\r\n','\n');let boundary;
    while((boundary=buffer.indexOf('\n\n'))>=0){const block=buffer.slice(0,boundary).replaceAll('\r','');buffer=buffer.slice(boundary+2);let event='message',data=[];for(const line of block.split('\n')){if(line.startsWith('event:'))event=line.slice(6).trim();if(line.startsWith('data:'))data.push(line.slice(5).trim());}if(data.length){try{const parsed=JSON.parse(data.join('\n'));if(event==='telemetry'&&Number.isFinite(Number(parsed.id)))cursor.telemetry=Math.max(cursor.telemetry,Number(parsed.id));if((event==='alert'||event==='alert-status')&&Number.isFinite(Number(parsed.id)))cursor.alert=Math.max(cursor.alert,Number(parsed.id));onEvent?.(event,parsed)}catch{onEvent?.(event,{raw:data.join('\n')})}}}
   }
   if(!signal.aborted){onStatus?.('reconnecting');await new Promise(resolve=>{const id=setTimeout(resolve,retry);signal.addEventListener('abort',()=>{clearTimeout(id);resolve()},{once:true})});retry=Math.min(retry*2,15000)}
  }catch(error){if(signal.aborted)break;onStatus?.('reconnecting');await new Promise(resolve=>{const id=setTimeout(resolve,retry);signal.addEventListener('abort',()=>{clearTimeout(id);resolve()},{once:true})});retry=Math.min(retry*2,15000);}
 }
 onStatus?.('disconnected');
}
