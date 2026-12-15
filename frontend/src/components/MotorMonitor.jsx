import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Activity, Download, Pause, Play, RefreshCw, Thermometer, Waves, Zap } from 'lucide-react';
import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { getMotorHealthSummary, getMotorTelemetry, subscribeTelemetry } from '../services/api';

const sensors = [
  { key: 'temperatureC', label: 'Temperature', unit: '°C', icon: Thermometer, description: 'Surface temperature reading recorded by the telemetry source.' },
  { key: 'vibrationMmS', label: 'Vibration', unit: 'mm/s', icon: Waves, description: 'Vibration velocity reading recorded by the telemetry source.' },
  { key: 'currentA', label: 'Current', unit: 'A', icon: Zap, description: 'Electrical current reading recorded by the telemetry source.' },
  { key: 'speedRpm', label: 'Speed', unit: 'RPM', icon: Activity, description: 'Rotational speed reading recorded by the telemetry source.' },
  { key: 'voltageV', label: 'Voltage', unit: 'V', icon: Zap, description: 'Voltage reading recorded by the telemetry source, when provided.' },
];
const number = value => value == null ? '—' : Number(value).toLocaleString(undefined, { maximumFractionDigits: 2 });
const timestamp = value => value ? new Date(value).toLocaleString() : '—';

function MotorIllustration({ selected, onSelect }) {
  return <div className="digital-twin-card">
    <div className="monitor-panel-heading"><div><span className="eyebrow">MOTOR VIEW</span><h3>Sensor map</h3></div><span className="muted">Illustrative view</span></div>
    <svg className="digital-motor" viewBox="0 0 600 245" role="img" aria-label="Illustration of an industrial motor with selectable sensor locations">
      <defs><linearGradient id="motor-metal" x1="0" x2="1"><stop stopColor="#dce7f2"/><stop offset=".5" stopColor="#f8fbff"/><stop offset="1" stopColor="#b8c9da"/></linearGradient></defs>
      <path d="M66 93h45V73h270v104H111v-19H66z" fill="url(#motor-metal)" stroke="#7890a8" strokeWidth="3"/>
      <path d="M122 82v86m35-86v86m35-86v86m35-86v86m35-86v86m35-86v86m35-86v86" stroke="#91a5b9" strokeWidth="7"/>
      <path d="M381 91h38v68h-38m39-57h66v46h-66m66-30h40v14h-40" fill="#d9e4ee" stroke="#7890a8" strokeWidth="3"/>
      <path d="M148 177v20m158-20v20m-178 0h200" stroke="#7890a8" strokeWidth="5" strokeLinecap="round"/>
      <circle cx="111" cy="125" r="34" fill="#e7eff7" stroke="#7890a8" strokeWidth="3"/><circle cx="111" cy="125" r="8" fill="#91a5b9"/>
      <path d="M196 73V45h78v28" fill="#dce7f2" stroke="#7890a8" strokeWidth="3"/><path d="M209 45v-9m18 9v-9m18 9v-9m18 9v-9" stroke="#7890a8" strokeWidth="4"/>
      {[
        { key: 'temperatureC', x: 237, y: 115, color: '#1768d4', label: 'Temperature sensor location' },
        { key: 'vibrationMmS', x: 381, y: 130, color: '#d58b30', label: 'Vibration sensor location' },
        { key: 'currentA', x: 459, y: 112, color: '#219b70', label: 'Current sensor location' },
        { key: 'speedRpm', x: 331, y: 95, color: '#8268d7', label: 'Speed sensor location' },
        { key: 'voltageV', x: 493, y: 142, color: '#c44f8b', label: 'Voltage sensor location' },
      ].map(point => <g key={point.key} className="motor-sensor-point" role="button" tabIndex="0" aria-label={point.label} aria-pressed={selected === point.key} onClick={() => onSelect(point.key)} onKeyDown={event => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); onSelect(point.key); } }}>
        <circle cx={point.x} cy={point.y} r={selected === point.key ? 15 : 11} fill={point.color} opacity={selected === point.key ? 1 : .82}/><circle cx={point.x} cy={point.y} r="4" fill="#fff"/>
      </g>)}
    </svg>
    <div className="sensor-pickers" aria-label="Inspect sensor readings">
      {sensors.map(({ key, label, unit, icon: Icon }) => <button key={key} type="button" className={selected === key ? 'sensor-chip selected' : 'sensor-chip'} onClick={() => onSelect(key)} aria-pressed={selected === key}>
        <Icon size={15}/><span>{label}</span>
      </button>)}
    </div>
  </div>;
}

export default function MotorMonitor({ motors = [] }) {
  const [motorId, setMotorId] = useState('');
  const [readings, setReadings] = useState([]);
  const [health, setHealth] = useState(null);
  const [range, setRange] = useState('24h');
  const [selectedSensor, setSelectedSensor] = useState('temperatureC');
  const [streamEnabled, setStreamEnabled] = useState(true);
  const [streamStatus, setStreamStatus] = useState('disconnected');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!motorId && motors.length) setMotorId(String(motors[0].id));
    if (motorId && !motors.some(m => String(m.id) === motorId)) setMotorId(motors.length ? String(motors[0].id) : '');
  }, [motors, motorId]);

  const load = useCallback(async () => {
    if (!motorId) { setReadings([]); return; }
    setLoading(true); setError('');
    try {
      const [history, summary] = await Promise.all([getMotorTelemetry(motorId, 1000), getMotorHealthSummary()]);
      setReadings([...history].reverse());
      setHealth(summary.motors?.find(m => String(m.motorId) === motorId) || null);
    } catch (e) {
      setError(e.response?.data?.message || 'Could not load saved motor telemetry.');
    } finally { setLoading(false); }
  }, [motorId]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => {
    if (!streamEnabled || !motorId) { setStreamStatus('disconnected'); return undefined; }
    const controller = new AbortController();
    subscribeTelemetry((event, row) => {
      if (event === 'telemetry' && String(row.motorId) === motorId) {
        setReadings(old => [...old.filter(r => r.id !== row.id), row].sort((a, b) => new Date(a.recordedAt) - new Date(b.recordedAt)).slice(-1000));
        setHealth(current => current ? { ...current, temperatureC: row.temperatureC, vibrationMmS: row.vibrationMmS, currentA: row.currentA, recordedAt: row.recordedAt } : current);
      }
    }, setStreamStatus, controller.signal);
    return () => controller.abort();
  }, [motorId, streamEnabled]);

  const motor = motors.find(m => String(m.id) === motorId);
  const visibleReadings = useMemo(() => {
    const duration = range === 'all' ? Infinity : range === '24h' ? 24 : range === '7d' ? 168 : 720;
    const cutoff = Date.now() - duration * 60 * 60 * 1000;
    return readings.filter(r => new Date(r.recordedAt).getTime() >= cutoff);
  }, [readings, range]);
  const chartData = visibleReadings.map(row => ({
    time: row.recordedAt ? new Date(row.recordedAt).toLocaleString() : '',
    temperatureC: row.temperatureC, vibrationMmS: row.vibrationMmS, currentA: row.currentA, speedRpm: row.speedRpm,
  }));
  const latest = readings.at(-1);
  const sensor = sensors.find(item => item.key === selectedSensor) || sensors[0];
  const exportCsv = () => {
    const columns = ['recordedAt', 'temperatureC', 'vibrationMmS', 'currentA', 'voltageV', 'speedRpm', 'source'];
    const rows = [columns, ...visibleReadings.map(row => columns.map(key => row[key] ?? ''))];
    const csv = rows.map(row => row.map(value => `"${String(value).replaceAll('"', '""')}"`).join(',')).join('\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    const link = document.createElement('a'); link.href = url; link.download = `motor-${motor?.motorCode || motorId}-telemetry.csv`; link.click(); URL.revokeObjectURL(url);
  };

  return <div className="motor-monitor">
    <section className="panel monitor-toolbar">
      <label className="form-label">Select motor<select value={motorId} onChange={e => setMotorId(e.target.value)} aria-label="Select motor">
        {!motors.length && <option value="">No motors registered</option>}{motors.map(item => <option key={item.id} value={item.id}>{item.motorCode} — {item.name}</option>)}
      </select></label>
      <div className="monitor-toolbar-actions"><span className={'status '+(streamStatus === 'connected' ? 'healthy' : 'warning')}><i className="stream-dot"/> {streamEnabled ? streamStatus : 'paused'}</span>
        <button className="secondary" type="button" onClick={() => setStreamEnabled(value => !value)} disabled={!motorId}>{streamEnabled ? <><Pause size={15}/> Pause updates</> : <><Play size={15}/> Resume updates</>}</button>
        <button className="icon-btn" type="button" onClick={load} disabled={loading} aria-label="Refresh telemetry"><RefreshCw size={16} className={loading ? 'spin' : ''}/></button>
      </div>
    </section>
    {error && <div className="alert" role="alert">{error}</div>}
    {!motors.length ? <div className="panel"><div className="empty"><div><Activity size={18}/></div>Register a motor before viewing its telemetry.</div></div> : <>
      <div className="monitor-summary-grid">
        <article className="monitor-reading-card"><span>Motor condition</span><strong className={health?.condition === 'CRITICAL' ? 'red' : health?.condition === 'WARNING' ? 'amber' : health?.condition === 'HEALTHY' ? 'green' : ''}>{health?.condition?.replace('_', ' ') || 'NO DATA'}</strong><small>{health?.healthScore == null ? 'No screening score available' : `Rule-based score ${health.healthScore}/100`}</small></article>
        <article className="monitor-reading-card"><span>Latest temperature</span><strong>{number(latest?.temperatureC)} <small>°C</small></strong><small>{timestamp(latest?.recordedAt)}</small></article>
        <article className="monitor-reading-card"><span>Latest vibration</span><strong>{number(latest?.vibrationMmS)} <small>mm/s</small></strong><small>Source: {latest?.source || '—'}</small></article>
        <article className="monitor-reading-card"><span>Latest speed</span><strong>{number(latest?.speedRpm)} <small>RPM</small></strong><small>{visibleReadings.length} readings in range</small></article>
        <article className="monitor-reading-card"><span>Latest voltage</span><strong>{number(latest?.voltageV)} <small>V</small></strong><small>{latest?.voltageV == null ? 'Not included in latest sample' : 'Saved telemetry'}</small></article>
      </div>
      <div className="monitor-two-col">
        <MotorIllustration selected={selectedSensor} onSelect={setSelectedSensor}/>
        <section className="panel selected-sensor-panel"><div className="monitor-panel-heading"><div><span className="eyebrow">SELECTED SIGNAL</span><h3>{sensor.label}</h3></div><sensor.icon size={20}/></div>
          <strong className="sensor-current-value">{number(latest?.[sensor.key])} <small>{sensor.unit}</small></strong>
          <p>{sensor.description}</p><div className="reading-meta"><span>Motor</span><b>{motor?.motorCode || '—'}</b></div><div className="reading-meta"><span>Latest sample</span><b>{timestamp(latest?.recordedAt)}</b></div><div className="reading-meta"><span>Source</span><b>{latest?.source || 'No saved sample'}</b></div>
        </section>
      </div>
      <section className="panel"><div className="panel-head"><div><h3>Telemetry history</h3><p>Saved readings for {motor?.motorCode || 'selected motor'}; new persisted readings arrive over authenticated SSE.</p></div><div className="trend-actions"><select aria-label="Telemetry date range" value={range} onChange={e => setRange(e.target.value)}><option value="24h">24 hours</option><option value="7d">7 days</option><option value="30d">30 days</option><option value="all">All loaded</option></select><button className="secondary" type="button" onClick={exportCsv} disabled={!visibleReadings.length}><Download size={15}/> Export CSV</button></div></div>
        {loading && !readings.length ? <div className="loading">Loading saved readings…</div> : chartData.length ? <div className="telemetry-chart"><ResponsiveContainer><LineChart data={chartData}><CartesianGrid strokeDasharray="3 3"/><XAxis dataKey="time" minTickGap={40}/><YAxis yAxisId="left"/><YAxis yAxisId="right" orientation="right"/><Tooltip/><Legend/><Line yAxisId="left" type="monotone" dataKey="temperatureC" name="Temperature °C" dot={false} stroke="#1768d4" connectNulls/><Line yAxisId="right" type="monotone" dataKey="vibrationMmS" name="Vibration mm/s" dot={false} stroke="#d58b30" connectNulls/><Line yAxisId="right" type="monotone" dataKey="currentA" name="Current A" dot={false} stroke="#219b70" connectNulls/><Line yAxisId="right" type="monotone" dataKey="speedRpm" name="Speed RPM" dot={false} stroke="#8268d7" connectNulls/><Line yAxisId="right" type="monotone" dataKey="voltageV" name="Voltage V" dot={false} stroke="#c44f8b" connectNulls/></LineChart></ResponsiveContainer></div> : <div className="empty"><div><Activity size={18}/></div>No saved telemetry in this date range.</div>}
      </section>
      <div className="notice"><Activity size={17}/><p><b>Data context:</b> This view shows readings saved by the backend for the selected motor. Connection status indicates the authenticated telemetry event stream; a connected stream does not by itself confirm a physical sensor is online. Health labels are rule-based screening results.</p></div>
    </>}
  </div>;
}
