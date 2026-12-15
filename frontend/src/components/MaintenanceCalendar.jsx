import React, { useMemo, useState } from 'react';
import { CalendarDays, ChevronLeft, ChevronRight, Clock3, Plus, Wrench } from 'lucide-react';
import AdvancedTable from './AdvancedTable';

const keyOf = date => `${date.getFullYear()}-${String(date.getMonth()+1).padStart(2,'0')}-${String(date.getDate()).padStart(2,'0')}`;
const sameDay = (left, right) => keyOf(left) === keyOf(right);
const startOfWeek = date => { const value = new Date(date); value.setDate(value.getDate() - ((value.getDay()+6)%7)); value.setHours(0,0,0,0); return value; };

export default function MaintenanceCalendar({ tasks = [], motors = [], onNewTask = () => {}, onStatusUpdate = () => {}, loadMaintenancePage }) {
  const [cursor, setCursor] = useState(() => new Date());
  const [selectedDate, setSelectedDate] = useState(() => new Date());
  const [view, setView] = useState('month');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const monthDays = useMemo(() => {
    const first = new Date(cursor.getFullYear(), cursor.getMonth(), 1);
    const start = startOfWeek(first);
    return Array.from({ length: 42 }, (_, index) => { const day = new Date(start); day.setDate(start.getDate()+index); return day; });
  }, [cursor]);
  const visibleDays = view === 'month' ? monthDays : view === 'week' ? Array.from({length:7},(_,index)=>{const day=startOfWeek(cursor);day.setDate(day.getDate()+index);return day;}) : [selectedDate];
  const scopedTasks = tasks.filter(task => statusFilter === 'ALL' || task.status === statusFilter);
  const tasksForDay = date => scopedTasks.filter(task => task.dueDate === keyOf(date));
  const dayTasks = tasksForDay(selectedDate);
  const move = direction => {
    const next = new Date(cursor);
    if (view === 'month') next.setMonth(next.getMonth()+direction);
    else next.setDate(next.getDate()+(view === 'week' ? direction*7 : direction));
    setCursor(next); if (view === 'day') setSelectedDate(next);
  };
  const monthLabel = cursor.toLocaleDateString(undefined,{month:'long',year:'numeric'});

  return <div className="maintenance-calendar">
    <section className="panel"><div className="calendar-toolbar"><div className="calendar-title"><CalendarDays size={19}/><div><h3>{view === 'month' ? monthLabel : view === 'week' ? `Week of ${startOfWeek(cursor).toLocaleDateString()}` : view === 'day' ? selectedDate.toLocaleDateString(undefined,{weekday:'long',month:'long',day:'numeric',year:'numeric'}) : 'Maintenance work orders'}</h3><p>Schedule from saved maintenance work orders</p></div></div>
      <div className="calendar-controls"><div className="calendar-view-toggle">{['month','week','day','list'].map(mode=><button type="button" key={mode} className={view===mode?'active':''} onClick={()=>setView(mode)}>{mode[0].toUpperCase()+mode.slice(1)}</button>)}</div>{view!=='list'&&<><button className="icon-btn" onClick={()=>move(-1)} aria-label="Previous period"><ChevronLeft size={17}/></button><button className="secondary" onClick={()=>{const today=new Date();setCursor(today);setSelectedDate(today)}}>Today</button><button className="icon-btn" onClick={()=>move(1)} aria-label="Next period"><ChevronRight size={17}/></button></>}<select aria-label="Filter maintenance status" value={statusFilter} onChange={e=>setStatusFilter(e.target.value)}><option value="ALL">All statuses</option><option value="OPEN">Open</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETED">Completed</option></select><button className="primary" onClick={onNewTask}><Plus size={15}/> New task</button></div>
    </div>
    {view!=='list'&&<div className={'calendar-grid '+(view==='month'?'month-view':view==='week'?'week-view':'day-view')}>
      {view === 'month' && ['Mon','Tue','Wed','Thu','Fri','Sat','Sun'].map(day=><div className="calendar-weekday" key={day}>{day}</div>)}
      {visibleDays.map(day=>{
        const events=tasksForDay(day);
        return <button type="button" key={keyOf(day)} className={'calendar-day '+(day.getMonth()!==cursor.getMonth()&&view==='month'?'outside-month ':'')+(sameDay(day,selectedDate)?'selected ':'')+(sameDay(day,new Date())?'today':'')} onClick={()=>{setSelectedDate(day);if(view==='day')setCursor(day)}}>
          <span className="calendar-day-number">{day.getDate()}</span><span className="calendar-day-count">{events.length ? `${events.length} task${events.length===1?'':'s'}` : ''}</span>
          <span className="calendar-event-list">{events.slice(0,3).map(task=><span key={task.id} className={'calendar-event '+(task.status==='COMPLETED'?'complete':task.status==='IN_PROGRESS'?'progress':new Date(`${task.dueDate}T00:00:00`)<new Date(new Date().toDateString())?'overdue':'open')}><b>{task.motor?.motorCode || motors.find(m=>String(m.id)===String(task.motorId))?.motorCode || 'Motor'}</b> {task.title}</span>)}{events.length>3&&<span className="calendar-more">+{events.length-3} more</span>}</span>
        </button>;
      })}
    </div>}</section>
    {view==='list'&&<section className="panel"><div className="panel-head"><div><h3>Work order list</h3><p>Search, sort, filter, paginate and export saved maintenance records.</p></div></div><AdvancedTable rows={scopedTasks} loadPage={loadMaintenancePage} serverDateRange serverSortMap={{title:'title',motorCode:false,dueDate:'dueDate',priority:'priority',status:'status'}} serverFilters={[{key:'status',label:'Task status',options:[{value:'OPEN',label:'Open'},{value:'IN_PROGRESS',label:'In progress'},{value:'COMPLETED',label:'Completed'},{value:'CANCELLED',label:'Cancelled'}]},{key:'motorId',label:'Motor',options:motors.map(m=>({value:String(m.id),label:`${m.motorCode} — ${m.name}`}))}]} searchLabel="Search maintenance records" emptyText="No maintenance records match this filter." columns={[{key:'title',label:'TASK',searchValue:t=>`${t.title} ${t.motor?.motorCode||''} ${t.description||''}`},{key:'motorCode',label:'MOTOR',render:t=>t.motor?.motorCode||'—'},{key:'dueDate',label:'DUE DATE'},{key:'priority',label:'PRIORITY'},{key:'status',label:'STATUS',render:t=><select className="inline-select" aria-label={`Update ${t.title} status`} value={t.status} onChange={e=>onStatusUpdate(t.id,e.target.value)}><option>OPEN</option><option>IN_PROGRESS</option><option>COMPLETED</option><option>CANCELLED</option></select>}]}/></section>}
    <section className="panel"><div className="panel-head"><div><h3>{selectedDate.toLocaleDateString(undefined,{weekday:'long',month:'long',day:'numeric'})}</h3><p>{dayTasks.length} scheduled work order{dayTasks.length===1?'':'s'} on this date</p></div><div className="calendar-legend"><span><i className="open"/>Open</span><span><i className="progress"/>In progress</span><span><i className="complete"/>Completed</span><span><i className="overdue"/>Overdue</span></div></div>
      {dayTasks.length ? <div className="calendar-task-list">{dayTasks.map(task=><article key={task.id} className="calendar-task"><div className="calendar-task-icon"><Wrench size={17}/></div><div className="calendar-task-body"><b>{task.title}</b><p>{task.motor?.motorCode || 'Motor'} · {task.motor?.name || 'Registered motor'}{task.description ? ` · ${task.description}` : ''}</p><small><Clock3 size={13}/> Due {task.dueDate} · {task.priority} priority</small></div><span className={'status '+(task.status==='COMPLETED'?'healthy':task.status==='IN_PROGRESS'?'warning':'warning')}>{task.status.replaceAll('_',' ')}</span><select className="inline-select" aria-label={`Update ${task.title} status`} value={task.status} onChange={e=>onStatusUpdate(task.id,e.target.value)}><option>OPEN</option><option>IN_PROGRESS</option><option>COMPLETED</option></select></article>)}</div> : <div className="empty"><div><CalendarDays size={18}/></div>No work orders on this date. Use New task to schedule maintenance.</div>}
    </section>
  </div>;
}
