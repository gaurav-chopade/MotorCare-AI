import React, { useEffect, useMemo, useState } from 'react';
import { Download, GitCompare, RefreshCw } from 'lucide-react';
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { getMotorAlerts, getMotorHealthSummary, getMotorModelSignals, getMotorTelemetry } from '../services/api';

const colors = ['#1768d4', '#d58b30', '#219b70'];
const latestById = (rows, id) => rows.find(row => String(row.motorId) === String(id));

export default function MotorComparison({ motors = [], tasks = [], analyses = [] }) {
  const [selected, setSelected] = useState([]);
  const [histories, setHistories] = useState({});
  const [health, setHealth] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [modelSignals, setModelSignals] = useState({});
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => setSelected(old => old.filter(id => motors.some(m => String(m.id) === String(id))).slice(0, 3)), [motors]);
  useEffect(() => {
    let active = true;
    if (!selected.length) { setHistories({}); setHealth([]); return () => { active = false; }; }
    setBusy(true); setError('');
    Promise.all([
      Promise.all(selected.map(async id => [String(id), await getMotorTelemetry(id, 250)])),
      getMotorHealthSummary(), getMotorAlerts(),
      Promise.all(selected.map(async id => [String(id), await getMotorModelSignals(id)])),
    ]).then(([historyRows, summary, alertRows, signalRows]) => {
      if (!active) return;
      setHistories(Object.fromEntries(historyRows.map(([id, rows]) => [id, [...rows].reverse()])));
      setHealth(summary.motors || []); setAlerts(alertRows || []);
      setModelSignals(Object.fromEntries(signalRows.map(([id, rows]) => [id, rows || []])));
    }).catch(e => { if (active) setError(e.response?.data?.message || 'Could not load comparison data.'); })
      .finally(() => { if (active) setBusy(false); });
    return () => { active = false; };
  }, [selected]);

  const chosen = selected.map(id => motors.find(m => String(m.id) === String(id))).filter(Boolean);
  const latest = id => histories[String(id)]?.at(-1);
  const latestRul = id => modelSignals[String(id)]?.find(signal => signal.rulHours != null);
  const chartData = useMemo(() => {
    const timestamps = [...new Set(chosen.flatMap(m => (histories[String(m.id)] || []).slice(-100).map(r => r.recordedAt)))].sort((a, b) => new Date(a) - new Date(b));
    return timestamps.map(at => {
      const point = { time: new Date(at).toLocaleString() };
      chosen.forEach((motor, index) => {
        const match = histories[String(motor.id)]?.find(row => row.recordedAt === at);
        point[`${motor.motorCode} · vibration`] = match?.vibrationMmS ?? null;
        point[`${motor.motorCode} · temp`] = match?.temperatureC ?? null;
        point[`${motor.motorCode} · color`] = colors[index];
      });
      return point;
    });
  }, [chosen, histories]);

  const toggle = id => setSelected(old => old.includes(String(id)) ? old.filter(value => value !== String(id)) : old.length < 3 ? [...old, String(id)] : old);
  const exportCsv = () => {
    const rows = [['Motor', 'Condition', 'Health score', 'Temperature C', 'Vibration mm/s', 'Current A', 'Speed RPM', 'Saved readings', 'Open alerts', 'Latest analysis', 'Maintenance tasks']];
    chosen.forEach(m => {
      const reading = latest(m.id); const condition = latestById(health, m.id);
      rows.push([m.motorCode, condition?.condition || 'NO_DATA', condition?.healthScore ?? '', reading?.temperatureC ?? '', reading?.vibrationMmS ?? '', reading?.currentA ?? '', reading?.speedRpm ?? '', histories[String(m.id)]?.length || 0, alerts.filter(a => String(a.motorId) === String(m.id) && a.status !== 'RESOLVED').length, analyses.find(a => String(a.motor?.id) === String(m.id))?.overallStatus || '', tasks.filter(t => String(t.motor?.id) === String(m.id)).length]);
    });
    const csv = rows.map(row => row.map(value => `"${String(value).replaceAll('"', '""')}"`).join(',')).join('\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' })); const link = document.createElement('a'); link.href = url; link.download = 'motorcare-motor-comparison.csv'; link.click(); URL.revokeObjectURL(url);
  };

  return <div className="comparison-page">
    <section className="panel"><div className="panel-head"><div><h3>Choose motors to compare</h3><p>Select up to three registered motors. Comparison uses stored history and current workspace records.</p></div><button className="secondary" type="button" onClick={() => setSelected(motors.slice(0, 3).map(m => String(m.id)))} disabled={!motors.length}><GitCompare size={15}/> Compare first three</button></div>
      <div className="compare-motor-picker">{motors.map((motor, index) => <label key={motor.id} className="compare-motor-option"><input type="checkbox" checked={selected.includes(String(motor.id))} onChange={() => toggle(motor.id)} disabled={!selected.includes(String(motor.id)) && selected.length >= 3}/><span className="compare-color" style={{ background: colors[selected.indexOf(String(motor.id))] || colors[index % colors.length] }}/><span><b>{motor.motorCode}</b><small>{motor.name} · {motor.location || 'No location'}</small></span></label>)}{!motors.length&&<p className="muted">Register motors to compare them.</p>}</div>
    </section>
    {error&&<div className="alert" role="alert">{error}</div>}
    {chosen.length > 0 && <>
      <section className="panel"><div className="panel-head"><div><h3>Side-by-side readings</h3><p>{busy?'Loading current records…':'Most recent saved telemetry for each selected motor'}</p></div><button className="secondary" onClick={exportCsv} disabled={busy}><Download size={15}/> Export comparison</button></div>
        <div className="table-wrap"><table><thead><tr><th>MEASURE</th>{chosen.map(m=><th key={m.id}>{m.motorCode}</th>)}</tr></thead><tbody>
          {[['Condition',m=>latestById(health,m.id)?.condition||'NO DATA'],['Health score',m=>latestById(health,m.id)?.healthScore==null?'—':`${latestById(health,m.id).healthScore}/100`],['Temperature',m=>latest(m.id)?.temperatureC==null?'—':`${latest(m.id).temperatureC} °C`],['Vibration',m=>latest(m.id)?.vibrationMmS==null?'—':`${latest(m.id).vibrationMmS} mm/s`],['Current',m=>latest(m.id)?.currentA==null?'—':`${latest(m.id).currentA} A`],['Speed',m=>latest(m.id)?.speedRpm==null?'—':`${latest(m.id).speedRpm} RPM`],['Latest sample',m=>latest(m.id)?.recordedAt?new Date(latest(m.id).recordedAt).toLocaleString():'—'],['Remaining useful life',m=>latestRul(m.id)?`${latestRul(m.id).rulHours} ${latestRul(m.id).rulUnit||'hours'}`:'Not available'],['RUL prediction timestamp',m=>latestRul(m.id)?.recordedAt?new Date(latestRul(m.id).recordedAt).toLocaleString():'Not available'],['RUL model status',m=>latestRul(m.id)?.modelStatus||'Not available'],['Open condition alerts',m=>alerts.filter(a=>String(a.motorId)===String(m.id)&&a.status!=='RESOLVED').length],['Saved analysis',m=>analyses.find(a=>String(a.motor?.id)===String(m.id))?.overallStatus||'None recorded'],['Maintenance tasks',m=>tasks.filter(t=>String(t.motor?.id)===String(m.id)).length]].map(([label, get])=><tr key={label}><th>{label}</th>{chosen.map(m=><td key={m.id}>{get(m)}</td>)}</tr>)}
        </tbody></table></div>
      </section>
      <section className="panel"><div className="panel-head"><div><h3>Vibration history</h3><p>Last 100 readings loaded per motor. Missing timestamps are left as gaps.</p></div><span className="muted">{chartData.length} timestamps</span></div>{chartData.length?<div className="telemetry-chart"><ResponsiveContainer><LineChart data={chartData}><CartesianGrid strokeDasharray="3 3"/><XAxis dataKey="time" minTickGap={35}/><YAxis/><Tooltip/>{chosen.map((motor,index)=><Line key={motor.id} type="monotone" dataKey={`${motor.motorCode} · vibration`} name={`${motor.motorCode} vibration mm/s`} stroke={colors[index]} dot={false} connectNulls={false}/>)}</LineChart></ResponsiveContainer></div>:<div className="empty"><div><RefreshCw size={17}/></div>No saved telemetry is available for these motors.</div>}</section>
      <div className="notice"><GitCompare size={17}/><p><b>Comparison scope:</b> RUL appears only when a saved per-motor model signal exists; its value, unit and timestamp come from backend records. No estimate is generated by this view. Other counts reflect loaded workspace records.</p></div>
    </>}
  </div>;
}
