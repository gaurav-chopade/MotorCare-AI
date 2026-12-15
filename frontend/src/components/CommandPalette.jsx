import React, { useEffect, useRef, useState } from 'react';
import { ArrowRight, Command, Search, X } from 'lucide-react';
import { searchWorkspace } from '../services/api';

const commands = [
  ['Overview', 'Open fleet dashboard'], ['Live Monitor', 'View saved telemetry and live stream'],
  ['Motor Comparison', 'Compare registered motors'], ['Find a motor', 'Search registered motor inventory'],
  ['AI Analysis', 'Upload data for Java ML analysis'], ['Motor Health', 'Review health screening and alerts'],
  ['Maintenance', 'Open maintenance calendar'], ['Notifications', 'Review maintenance reminders'],
  ['Reports', 'Export fleet and maintenance reports'], ['Analysis History', 'Review analytics and saved runs'],
  ['Account Settings', 'Change account password'],
];
const escapeRegex = value => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
function Highlight({ text, query }) {
  const source = String(text || ''); if (!query.trim()) return source;
  const parts = source.split(new RegExp(`(${escapeRegex(query.trim())})`, 'ig'));
  return <>{parts.map((part,index)=>part.toLowerCase()===query.trim().toLowerCase() ? <mark key={index}>{part}</mark> : part)}</>;
}

export default function CommandPalette({ open, onClose, onRun }) {
  const [query,setQuery]=useState(''),[category,setCategory]=useState('ALL'),[active,setActive]=useState(0),[data,setData]=useState(null),[loading,setLoading]=useState(false),[error,setError]=useState(''),[retryKey,setRetryKey]=useState(0),[recentSearches,setRecentSearches]=useState([]);
  const inputRef=useRef(null);
  const queryText=query.trim();
  const commandResults=commands.filter(([label,hint])=>`${label} ${hint}`.toLowerCase().includes(queryText.toLowerCase())).map(([label,hint])=>({key:`command-${label}`,label,hint,command:true}));
  const recordResults=Object.values(data?.categories||{}).flatMap(page=>page.content||[]).map(item=>({...item,key:`${item.category}-${item.id}`,label:item.title,hint:item.subtitle}));
  const results=[...recordResults,...commandResults];

  useEffect(()=>{if(open){setQuery('');setError('');setActive(0);requestAnimationFrame(()=>inputRef.current?.focus())}},[open]);
  useEffect(()=>setActive(0),[query,category]);
  useEffect(()=>{
    if(!open||queryText.length<2){setData(null);setLoading(false);setError('');return undefined;}
    const controller=new AbortController();const timer=setTimeout(()=>{setLoading(true);setError('');searchWorkspace({q:queryText,page:0,size:5,category},controller.signal).then(setData).catch(e=>{if(!controller.signal.aborted)setError(e.response?.data?.message||'Search is unavailable right now.')}).finally(()=>{if(!controller.signal.aborted)setLoading(false)})},220);
    return ()=>{clearTimeout(timer);controller.abort()};
  },[open,queryText,category,retryKey]);
  if(!open)return null;
  const remember=value=>setRecentSearches(old=>[value,...old.filter(item=>item!==value)].slice(0,5));
  const run=item=>{if(!item.command)remember(queryText);onRun(item.command?item.label:item.destination,item.command?queryText:item.title,item);onClose()};
  return <div className="command-backdrop" onMouseDown={event=>{if(event.target===event.currentTarget)onClose()}}>
    <section className="command-palette" role="dialog" aria-modal="true" aria-label="Global search and command palette">
      <label className="command-input-wrap"><Search size={18}/><input ref={inputRef} value={query} onChange={event=>setQuery(event.target.value)} placeholder="Search motors, alerts, tasks and predictions…" aria-label="Global search" onKeyDown={event=>{
        if(event.key==='ArrowDown'){event.preventDefault();setActive(index=>Math.min(index+1,results.length-1))}
        if(event.key==='ArrowUp'){event.preventDefault();setActive(index=>Math.max(index-1,0))}
        if(event.key==='Enter'&&results[active]){event.preventDefault();run(results[active])}
        if(event.key==='Escape')onClose();
      }}/>{query&&<button type="button" className="clear-search" aria-label="Clear search" onClick={()=>setQuery('')}><X size={15}/></button>}<kbd>ESC</kbd></label>
      <div className="command-filter-row"><span>{queryText.length>=2?'Search category':'Quick actions'}</span><select aria-label="Search category" value={category} onChange={event=>setCategory(event.target.value)}><option value="ALL">All categories</option><option value="MOTORS">Motors</option><option value="PREDICTIONS">Prediction history</option><option value="ALERTS">Alerts</option><option value="MAINTENANCE">Maintenance</option><option value="NOTIFICATIONS">Notifications</option></select></div>
      {loading&&<div className="command-feedback" role="status">Searching your workspace…</div>}{error&&<div className="command-feedback error" role="alert">{error}<button type="button" onClick={()=>setRetryKey(value=>value+1)}>Retry</button></div>}
      <div className="command-results" role="listbox" aria-label="Search results and actions">{results.length?results.map((item,index)=><button type="button" role="option" aria-selected={active===index} className={active===index?'command-option active':'command-option'} key={item.key} onMouseEnter={()=>setActive(index)} onClick={()=>run(item)}><span className="command-option-icon"><Command size={15}/></span><span><b><Highlight text={item.label} query={queryText}/></b><small><Highlight text={item.hint} query={queryText}/></small></span><ArrowRight size={15}/></button>):queryText.length>=2&&!loading&&!error?<p className="command-empty">No matching records or actions.</p>:queryText.length<2&&recentSearches.length>0?<><p className="command-section-label">Recent searches</p>{recentSearches.map(value=><button className="command-option recent-search" type="button" key={value} onClick={()=>setQuery(value)}><Search size={14}/><span>{value}</span></button>)}</>:<p className="command-empty">Type at least two characters to search records, or choose an action.</p>}</div>
      {data&&queryText.length>=2&&<div className="command-result-count">Showing up to {data.size} results per category · {data.query}</div>}
      <footer><span><kbd>↑</kbd><kbd>↓</kbd> to navigate</span><span><kbd>↵</kbd> to open</span><span><kbd>Ctrl</kbd><kbd>K</kbd> to toggle</span></footer>
    </section>
  </div>;
}
