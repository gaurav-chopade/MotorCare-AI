import React from 'react';
import { Activity, ShieldCheck } from 'lucide-react';

export default function AuthVisual() {
  return <aside className="auth-visual" aria-label="MotorCare AI reliability platform">
    <div className="auth-visual-inner">
      <span className="auth-visual-label"><ShieldCheck size={14}/> Reliability intelligence</span>
      <h2>Keep critical equipment ahead of failure.</h2>
      <p>Bring motor condition, maintenance activity and operating signals into one clear view for your team.</p>
      <svg className="motor-illustration" viewBox="0 0 540 300" role="img" aria-label="Illustration of an industrial motor and telemetry signal">
        <defs>
          <linearGradient id="motorBody" x1="0" x2="1" y1="0" y2="1"><stop stopColor="#d9e9f7"/><stop offset="1" stopColor="#7998b5"/></linearGradient>
          <linearGradient id="motorCap" x1="0" x2="1"><stop stopColor="#8fb0ca"/><stop offset="1" stopColor="#d7e6f1"/></linearGradient>
        </defs>
        <path d="M44 236H495" stroke="#8cb0d0" strokeOpacity=".42" strokeWidth="2"/>
        <rect x="102" y="102" width="286" height="126" rx="20" fill="url(#motorBody)" stroke="#e4f2ff" strokeWidth="2"/>
        <path d="M132 107v116m24-116v116m24-116v116m24-116v116m24-116v116m24-116v116m24-116v116m24-116v116" stroke="#537896" strokeOpacity=".65" strokeWidth="8"/>
        <rect x="70" y="125" width="38" height="82" rx="16" fill="url(#motorCap)" stroke="#e4f2ff" strokeWidth="2"/>
        <circle cx="84" cy="166" r="9" fill="#315879" stroke="#d9edff" strokeWidth="3"/>
        <path d="M388 137h53v56h-53" fill="#a8c2d7" stroke="#e4f2ff" strokeWidth="2"/>
        <path d="M442 163h49" stroke="#d9e9f7" strokeWidth="10" strokeLinecap="round"/>
        <path d="M147 228v15m195-15v15m-214 0h230" stroke="#c6d9e8" strokeWidth="9" strokeLinecap="round"/>
        <rect x="215" y="72" width="62" height="30" rx="7" fill="#163b61" stroke="#84b5df"/>
        <circle cx="230" cy="87" r="4" fill="#52d6aa"/><path d="M241 87h24" stroke="#9ec9e9" strokeWidth="3" strokeLinecap="round"/>
        <path d="M72 53h58l12 14 14-28 17 30 14-14h65" fill="none" stroke="#69d8bb" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" opacity=".9"/>
        <circle cx="252" cy="55" r="5" fill="#69d8bb"/>
        <g transform="translate(367 27)"><rect width="112" height="57" rx="12" fill="#d5e9fb" fillOpacity=".12" stroke="#b9dbf3" strokeOpacity=".3"/><text x="15" y="23" fill="#b8d9f2" fontSize="10" fontFamily="sans-serif">LIVE CONDITION</text><text x="15" y="43" fill="#ffffff" fontSize="14" fontWeight="700" fontFamily="sans-serif">Connected</text><circle cx="95" cy="19" r="4" fill="#55d5a9"/></g>
        <Activity x={465} y={205} size={24} color="#80d6c0" strokeWidth={1.7}/>
      </svg>
      <span className="auth-visual-caption">Operational clarity for every motor in your fleet</span>
    </div>
  </aside>;
}
