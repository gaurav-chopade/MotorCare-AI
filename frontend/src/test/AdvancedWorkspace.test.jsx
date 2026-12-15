import React from 'react';
import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import CommandPalette from '../components/CommandPalette';
import AdvancedTable from '../components/AdvancedTable';
import MaintenanceCalendar from '../components/MaintenanceCalendar';
import MotorComparison from '../components/MotorComparison';
import { searchWorkspace } from '../services/api';
vi.mock('../services/api', () => ({
  searchWorkspace: vi.fn(async () => ({ page: 0, size: 5, query: '', categories: {} })),
  getMotorTelemetry: vi.fn(async id => [{ id: Number(id), motorId: Number(id), temperatureC: Number(id) * 10, vibrationMmS: 1.5, currentA: 3, speedRpm: 1200, recordedAt: '2026-12-01T10:00:00', source: 'REST' }]),
  getMotorHealthSummary: vi.fn(async () => ({ motors: [{ motorId: 1, condition: 'HEALTHY', healthScore: 94 }, { motorId: 2, condition: 'WARNING', healthScore: 78 }] })),
  getMotorAlerts: vi.fn(async () => []),
  getMotorModelSignals: vi.fn(async () => []),
}));
vi.mock('recharts', () => { const passthrough = ({ children }) => children; return { CartesianGrid: () => null, Line: () => null, LineChart: passthrough, ResponsiveContainer: passthrough, Tooltip: () => null, XAxis: () => null, YAxis: () => null }; });

describe('Advanced workspace controls', () => {
  it('uses backend pages and sends search and filter parameters', async () => {
    const loadPage = vi.fn(async params => ({
      content: [{ id: 1, name: 'Motor A' }], totalPages: 2, totalElements: 11, number: params.page,
    }));
    render(<AdvancedTable rows={[]} columns={[{ key: 'name', label: 'MOTOR' }]} loadPage={loadPage}
      serverSortMap={{ name: 'name' }} serverFilters={[{ key: 'status', label: 'Status', options: [{ value: 'ACTIVE', label: 'Active' }] }]}/>);
    expect(await screen.findByText('Motor A')).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('Status'), { target: { value: 'ACTIVE' } });
    await waitFor(() => expect(loadPage).toHaveBeenLastCalledWith(expect.objectContaining({ status: 'ACTIVE', page: 0, size: 10 })));
    fireEvent.click(screen.getByRole('button', { name: /Next/i }));
    await waitFor(() => expect(loadPage).toHaveBeenLastCalledWith(expect.objectContaining({ status: 'ACTIVE', page: 1, size: 10 })));
  });

  it('supports keyboard selection in the command palette', () => {
    const onRun = vi.fn(); const onClose = vi.fn();
    render(<CommandPalette open onClose={onClose} onRun={onRun}/>);
    const input = screen.getByPlaceholderText(/Search motors, alerts, tasks/i);
    fireEvent.change(input, { target: { value: 'Live Monitor' } });
    fireEvent.keyDown(input, { key: 'Enter' });
    expect(onRun).toHaveBeenCalledWith('Live Monitor', 'Live Monitor', expect.objectContaining({ command: true }));
    expect(onClose).toHaveBeenCalled();
  });

  it('finds a paginated backend motor result from the command palette', async () => {
    const onRun = vi.fn();
    searchWorkspace.mockResolvedValue({ page: 0, size: 5, query: 'M-09', categories: { MOTORS: { content: [{ id: '9', category: 'MOTORS', title: 'Motor · M-09', subtitle: 'Mixer · West bay', destination: 'Motor Inventory' }] } } });
    render(<CommandPalette open onClose={()=>{}} onRun={onRun}/>);
    fireEvent.change(screen.getByPlaceholderText(/Search motors, alerts, tasks/i), { target: { value: 'M-09' } });
    fireEvent.click(await screen.findByRole('option', { name: /Motor · M-09/ }));
    expect(searchWorkspace).toHaveBeenCalledWith({ q: 'M-09', page: 0, size: 5, category: 'ALL' }, expect.any(AbortSignal));
    expect(onRun).toHaveBeenCalledWith('Motor Inventory', 'Motor · M-09', expect.objectContaining({ id: '9' }));
  });

  it('shows the selected date work orders and sends status changes to the backend handler', () => {
    const onStatusUpdate = vi.fn(); const onNewTask = vi.fn();
    const dueDate = new Date(); const dueDateText = `${dueDate.getFullYear()}-${String(dueDate.getMonth()+1).padStart(2,'0')}-${String(dueDate.getDate()).padStart(2,'0')}`;
    render(<MaintenanceCalendar tasks={[{ id: 1, title: 'Inspect pump motor', dueDate: dueDateText, status: 'OPEN', priority: 'HIGH', motor: { motorCode: 'M-01', name: 'Pump motor' } }]} onStatusUpdate={onStatusUpdate} onNewTask={onNewTask}/>);
    expect(screen.getAllByText('Inspect pump motor').length).toBeGreaterThan(0);
    fireEvent.change(screen.getByLabelText('Update Inspect pump motor status'), { target: { value: 'IN_PROGRESS' } });
    expect(onStatusUpdate).toHaveBeenCalledWith(1, 'IN_PROGRESS');
    fireEvent.click(screen.getByRole('button', { name: /New task/i }));
    expect(onNewTask).toHaveBeenCalled();
  });

  it('compares live backend records for selected motors', async () => {
    render(<MotorComparison motors={[{ id: 1, motorCode: 'M-01', name: 'Pump' }, { id: 2, motorCode: 'M-02', name: 'Fan' }]}/>);
    fireEvent.click(screen.getByRole('checkbox', { name: /M-01/ }));
    fireEvent.click(screen.getByRole('checkbox', { name: /M-02/ }));
    expect(await screen.findByText('20 °C')).toBeInTheDocument();
    expect(screen.getByText('94/100')).toBeInTheDocument();
    expect(screen.getByText('78/100')).toBeInTheDocument();
  });
});
