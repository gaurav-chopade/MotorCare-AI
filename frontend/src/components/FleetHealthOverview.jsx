import React, { useEffect, useState } from 'react';
import { AlertTriangle, CheckCircle2, Cpu, Gauge, RefreshCw } from 'lucide-react';
import { getMotorHealthSummary } from '../services/api';

const tiles = [
  { key: 'healthy', label: 'Healthy motors', icon: CheckCircle2, tone: 'healthy' },
  { key: 'warning', label: 'Needs attention', icon: Gauge, tone: 'warning' },
  { key: 'critical', label: 'Critical condition', icon: AlertTriangle, tone: 'critical' },
  { key: 'openAlerts', label: 'Active alerts', icon: AlertTriangle, tone: 'blue' },
];

export default function FleetHealthOverview() {
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const refresh = async () => {
    setLoading(true);
    setError('');
    try { setSummary(await getMotorHealthSummary()); }
    catch (e) { setError(e.response?.data?.message || 'Could not load fleet health.'); }
    finally { setLoading(false); }
  };
  useEffect(() => { refresh(); }, []);

  return <section className="fleet-health-overview" aria-labelledby="fleet-health-title">
    <div className="fleet-health-heading">
      <div><span className="eyebrow">LIVE FLEET CONDITION</span><h2 id="fleet-health-title">Health at a glance</h2><p>Latest stored telemetry screened against your configured limits.</p></div>
      <button className="icon-btn" type="button" onClick={refresh} disabled={loading} aria-label="Refresh fleet health"><RefreshCw size={16} className={loading ? 'spin' : ''}/></button>
    </div>
    {error && <div className="alert" role="alert">{error}<button className="text-btn" type="button" onClick={refresh}>Retry</button></div>}
    <div className="health-kpi-grid">
      {tiles.map(({ key, label, icon: Icon, tone }) => <article className="health-kpi" key={key}>
        <span className={'health-kpi-icon '+tone}><Icon size={17}/></span>
        <span className="health-kpi-label">{label}</span>
        <strong>{loading || error ? '—' : (summary?.[key] ?? 0)}</strong>
      </article>)}
    </div>
    {!loading && summary?.motors?.length > 0 && <div className="health-preview">
      <div className="health-preview-title"><Cpu size={16}/><b>Motors to review</b><span>Lowest latest health scores</span></div>
      {summary.motors.filter(m => m.condition !== 'HEALTHY').sort((a,b) => (a.healthScore ?? 101) - (b.healthScore ?? 101)).slice(0,4).map(m => <div className="health-preview-row" key={m.motorId}>
        <div><b>{m.motorName}</b><small>{m.motorCode} · {m.healthScore == null ? 'No telemetry yet' : `Health score ${m.healthScore}`}</small></div>
        <span className={'status '+(m.condition === 'CRITICAL' ? 'critical' : m.condition === 'WARNING' ? 'warning' : '')}>{m.condition === 'NO_DATA' ? 'NO DATA' : m.condition}</span>
      </div>)}
      {!summary.motors.some(m => m.condition !== 'HEALTHY') && <p className="health-all-clear">All motors with telemetry are within configured screening limits.</p>}
    </div>}
    {!loading && summary?.motors?.length === 0 && <p className="health-all-clear">Register a motor and collect telemetry to see condition screening.</p>}
    {!loading && summary?.motors?.length > 0 && summary.motors.every(m => m.condition === 'NO_DATA') && <p className="health-all-clear">Motors are registered, but no telemetry has been stored yet.</p>}
  </section>;
}
