import React from 'react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import MotorMonitor from '../components/MotorMonitor';

vi.mock('../services/api', () => ({
  getMotorTelemetry: vi.fn(),
  getMotorHealthSummary: vi.fn(),
  subscribeTelemetry: vi.fn(() => Promise.resolve()),
}));
vi.mock('recharts', () => {
  const passthrough = ({ children }) => children;
  return { CartesianGrid: () => null, Legend: () => null, Line: () => null, LineChart: passthrough, ResponsiveContainer: passthrough, Tooltip: () => null, XAxis: () => null, YAxis: () => null };
});
import { getMotorTelemetry, getMotorHealthSummary } from '../services/api';

describe('MotorMonitor', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    getMotorTelemetry.mockResolvedValue([
      { id: 4, motorId: 7, temperatureC: 61.4, vibrationMmS: 2.1, currentA: 4.8, speedRpm: 1450, voltageV: 400, recordedAt: new Date().toISOString(), source: 'REST' },
    ]);
    getMotorHealthSummary.mockResolvedValue({ motors: [{ motorId: 7, condition: 'HEALTHY', healthScore: 96 }] });
  });

  it('loads real saved motor readings and lets the user inspect a sensor', async () => {
    render(<MotorMonitor motors={[{ id: 7, motorCode: 'M-07', name: 'Mixer motor' }]}/>);
    await waitFor(() => expect(screen.getAllByText('61.4').length).toBeGreaterThan(0));
    expect(screen.getByText('Rule-based score 96/100')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Vibration sensor location' }));
    expect(screen.getByText('Vibration velocity reading recorded by the telemetry source.')).toBeInTheDocument();
    expect(getMotorTelemetry).toHaveBeenCalledWith('7', 1000);
  });

  it('can pause live updates while keeping the saved history available', async () => {
    render(<MotorMonitor motors={[{ id: 7, motorCode: 'M-07', name: 'Mixer motor' }]}/>);
    await waitFor(() => expect(screen.getAllByText('61.4').length).toBeGreaterThan(0));
    fireEvent.click(screen.getByRole('button', { name: /Pause updates/i }));
    expect(screen.getByRole('button', { name: /Resume updates/i })).toBeInTheDocument();
    expect(screen.getByText(/Saved readings for M-07/)).toBeInTheDocument();
  });
});
